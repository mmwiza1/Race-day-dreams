package org.racedaydreams.coach

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Before a run: conditions that can stop GPS with the screen locked. Nothing here blocks starting.
 *
 * - Battery Saver: a warning only, with the location mode it applies (defect D4).
 * - Battery optimisation: an optional, one-time request for an exemption, explained first, as
 *   GPSLogger offers it. "Not now", or declining in the system dialog, is remembered and the
 *   request is never shown again; Android settings remain available to change it later.
 */
@Composable
fun RecordingReadiness() {
    val context = LocalContext.current
    val power = remember { context.getSystemService(PowerManager::class.java) }
    val preferences =
        remember { context.getSharedPreferences(READINESS, Context.MODE_PRIVATE) }
    // Bumped to re-read the system state after returning from the system dialog.
    var refresh by remember { mutableIntStateOf(0) }
    val exempt = remember(refresh) { power.isIgnoringBatteryOptimizations(context.packageName) }
    val declined = remember(refresh) { preferences.getBoolean(DECLINED, false) }
    val saver = remember(refresh) { power.isPowerSaveMode }
    val request =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (!power.isIgnoringBatteryOptimizations(context.packageName)) {
                preferences.edit().putBoolean(DECLINED, true).apply()
            }
            refresh++
        }
    if (saver) {
        GuidanceCard(colour = guidancePink()) {
            Text(
                "Battery Saver is on",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                "${locationModeText(power.locationPowerSaveMode)} For a complete route, turn " +
                    "Battery Saver off before you start. You can still record with it on."
            )
        }
    }
    if (!exempt && !declined) {
        GuidanceCard {
            Text(
                "Keep recording with the screen locked",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                "To save battery, Android can pause apps while your phone is locked, which can " +
                    "leave gaps in your route. You can allow Race Day Dreams to run without " +
                    "battery optimisation. GPS is only used while you record, but Android may " +
                    "let the app do a little more in the background, so battery use can be " +
                    "slightly higher. You can change this at any time in Android settings."
            )
            if (Build.MANUFACTURER.equals("samsung", ignoreCase = true)) {
                Text(
                    "On Samsung phones, also check Settings › Battery › Background usage limits " +
                        "and make sure Race Day Dreams is not a sleeping app.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Row {
                OutlinedButton(
                    onClick = {
                        val asked =
                            runCatching {
                                    request.launch(
                                        Intent(
                                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                            Uri.parse("package:${context.packageName}"),
                                        )
                                    )
                                }
                                .isSuccess
                        if (!asked) {
                            runCatching {
                                request.launch(
                                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                )
                            }
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Allow")
                }
                Spacer(Modifier.width(8.dp))
                TextButton(
                    onClick = {
                        preferences.edit().putBoolean(DECLINED, true).apply()
                        refresh++
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Not now")
                }
            }
        }
    }
}

private fun locationModeText(mode: Int): String =
    when (mode) {
        PowerManager.LOCATION_MODE_GPS_DISABLED_WHEN_SCREEN_OFF ->
            "It turns GPS off while the screen is locked."
        PowerManager.LOCATION_MODE_ALL_DISABLED_WHEN_SCREEN_OFF ->
            "It turns location off while the screen is locked."
        PowerManager.LOCATION_MODE_FOREGROUND_ONLY ->
            "It limits location to apps on screen."
        PowerManager.LOCATION_MODE_THROTTLE_REQUESTS_WHEN_SCREEN_OFF ->
            "It reduces location updates while the screen is locked."
        else -> "It can limit apps while the screen is locked."
    }

private const val READINESS = "recording-readiness"
private const val DECLINED = "battery-exemption-declined"
