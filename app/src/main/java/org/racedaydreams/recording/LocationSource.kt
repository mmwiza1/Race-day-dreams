package org.racedaydreams.recording

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.location.LocationRequest
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import java.time.Instant
import org.racedaydreams.domain.recording.RunMetricsEngine

interface LocationSource {
    /**
     * Registers for location and returns the provider actually registered, or null when no provider
     * could be registered. [onEvent] receives short diagnostic event names.
     */
    fun start(
        onBatch: (Int, Long?) -> Unit,
        onFix: (RunMetricsEngine.Fix) -> Unit,
        onEvent: (String) -> Unit,
    ): String?

    fun stop()

    /**
     * Asks the provider to deliver observations it is still holding, waiting at most
     * [timeoutMillis]. Returns false when unsupported (before API 31), refused or timed out; Finish
     * never waits longer than the timeout (Part 1C).
     */
    suspend fun flush(timeoutMillis: Long): Boolean = false
}

/**
 * One authoritative Android location provider per recording, with no Play services dependency.
 *
 * The default is the satellite provider (GPS_PROVIDER), as in OpenTracks, FitoTrack and GPSLogger.
 * The platform fused provider (API 31+, no extra library) can be chosen for comparison testing; if
 * it is absent or its registration fails the satellite provider is used instead. Requests follow
 * OpenTracks' high-accuracy request with no permitted batching delay (maxUpdateDelay 0); the system
 * may still batch or throttle under power restrictions, which the engine tolerates.
 *
 * Each registration has its own listener object, so a callback still queued from an earlier
 * registration or a finished recording is ignored (the fence).
 */
class AndroidLocationSource(context: Context, private val requested: () -> String = { GPS }) :
    LocationSource {
    private val manager = context.getSystemService(LocationManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var current: Registration? = null

    @SuppressLint("MissingPermission")
    override fun start(
        onBatch: (Int, Long?) -> Unit,
        onFix: (RunMetricsEngine.Fix) -> Unit,
        onEvent: (String) -> Unit,
    ): String? {
        stop()
        val wanted = requested()
        val candidates =
            if (wanted == FUSED && fusedAvailable()) listOf(LocationManager.FUSED_PROVIDER, GPS)
            else {
                if (wanted == FUSED) onEvent("location_fused_unavailable")
                listOf(GPS)
            }
        for (provider in candidates) {
            val registration = Registration(provider, onBatch, onFix, onEvent)
            current = registration
            try {
                register(provider, registration)
                onEvent("location_registered_${provider.lowercase()}")
                if (!manager.isProviderEnabled(provider)) onEvent("location_provider_disabled")
                return provider
            } catch (failure: RuntimeException) {
                // SecurityException (permission withdrawn) or IllegalArgumentException (provider
                // missing). Fence and remove the failed listener so no orphaned subscription can
                // deliver into the fallback, then try the next candidate; never retry in a loop.
                registration.active = false
                current = null
                runCatching { manager.removeUpdates(registration) }
                onEvent("location_registration_failed_${provider.lowercase()}")
            }
        }
        return null
    }

    private fun fusedAvailable() =
        Build.VERSION.SDK_INT >= 31 && manager.hasProvider(LocationManager.FUSED_PROVIDER)

    @SuppressLint("MissingPermission")
    private fun register(provider: String, listener: LocationListener) {
        if (Build.VERSION.SDK_INT >= 31) {
            val request =
                LocationRequest.Builder(INTERVAL_MILLIS)
                    .setQuality(LocationRequest.QUALITY_HIGH_ACCURACY)
                    .setMinUpdateIntervalMillis(INTERVAL_MILLIS)
                    .setMaxUpdateDelayMillis(0)
                    .build()
            manager.requestLocationUpdates(provider, request, { handler.post(it) }, listener)
        } else {
            manager.requestLocationUpdates(provider, INTERVAL_MILLIS, 0f, listener, handler.looper)
        }
    }

    override suspend fun flush(timeoutMillis: Long): Boolean {
        val registration = current ?: return false
        if (Build.VERSION.SDK_INT < 31) return false
        val done = kotlinx.coroutines.CompletableDeferred<Unit>()
        registration.flushed = done
        return try {
            manager.requestFlush(registration.provider, registration, FLUSH_REQUEST)
            kotlinx.coroutines.withTimeoutOrNull(timeoutMillis) { done.await() } != null
        } catch (_: RuntimeException) {
            false
        } finally {
            registration.flushed = null
        }
    }

    override fun stop() {
        val registration = current ?: return
        current = null
        registration.active = false
        runCatching { manager.removeUpdates(registration) }
    }

    private inner class Registration(
        val provider: String,
        private val onBatch: (Int, Long?) -> Unit,
        private val onFix: (RunMetricsEngine.Fix) -> Unit,
        private val onEvent: (String) -> Unit,
    ) : LocationListener {
        var active = true
        var flushed: kotlinx.coroutines.CompletableDeferred<Unit>? = null

        override fun onFlushComplete(requestCode: Int) {
            if (requestCode == FLUSH_REQUEST) flushed?.complete(Unit)
        }

        private fun live() = active && current === this

        override fun onLocationChanged(location: Location) {
            if (!live()) return
            onBatch(1, location.elapsedRealtimeNanos / 1_000_000)
            deliver(location)
        }

        // Android may deliver batches. Each original observation is qualified in chronological
        // order; the engine decides from its observation time whether it is late.
        override fun onLocationChanged(locations: MutableList<Location>) {
            if (!live() || locations.isEmpty()) return
            onBatch(locations.size, locations.minOf { it.elapsedRealtimeNanos } / 1_000_000)
            for (location in locations.sortedBy { it.elapsedRealtimeNanos }) {
                if (!live()) return
                deliver(location)
            }
        }

        private fun deliver(l: Location) {
            val fix =
                runCatching {
                        RunMetricsEngine.Fix(
                            Instant.ofEpochMilli(l.time),
                            l.elapsedRealtimeNanos / 1000000,
                            l.latitude,
                            l.longitude,
                            if (l.hasAccuracy()) l.accuracy.toDouble() else null,
                            if (l.hasAltitude()) l.altitude else null,
                            if (l.hasVerticalAccuracy()) l.verticalAccuracyMeters.toDouble()
                            else null,
                            if (l.hasSpeed()) l.speed.toDouble() else null,
                        )
                    }
                    .getOrNull() ?: return
            onFix(fix)
        }

        @Deprecated("Platform callback")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}

        // Registrations survive the provider being switched off and on, so nothing is
        // re-registered; the change is recorded and shown to the runner.
        override fun onProviderEnabled(provider: String) {
            if (live() && provider == this.provider) onEvent("location_provider_enabled")
        }

        override fun onProviderDisabled(provider: String) {
            if (live() && provider == this.provider) onEvent("location_provider_disabled")
        }
    }

    companion object {
        const val GPS = LocationManager.GPS_PROVIDER
        const val FUSED = "fused"
        private const val INTERVAL_MILLIS = 1000L
        private const val FLUSH_REQUEST = 1
    }
}
