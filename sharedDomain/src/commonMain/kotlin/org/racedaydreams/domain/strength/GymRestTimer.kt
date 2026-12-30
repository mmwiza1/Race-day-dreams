package org.racedaydreams.domain.strength

import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import kotlin.math.max
import kotlin.math.min

/** Existing advisory monotonic countdown; never changes workout actuals or prescriptions. */
data class GymRestTimer
@JvmOverloads
constructor(
    private val executionId: String,
    private val triggerId: String,
    private val phase: Phase,
    private val epoch: String,
    private val observedMillis: Long,
    private val remainingMillis: Long,
    private val durationMillis: Long,
    /** 0.41: what is being timed. One timer runs at a time in a workout. */
    private val purpose: Purpose = Purpose.REST,
    /** 0.41: the exercise it belongs to, when it belongs to one. */
    private val slotId: String? = null,
) {
    enum class Purpose {
        REST,
        /** Time to get into position before an exercise. */
        READY,
        /** The same before a time that is counted up. */
        READY_STOPWATCH,
        /** A planned time counted down. */
        EXERCISE,
        /** Time to set up between two blocks; it never starts the next one. */
        SETUP,
        /** Time counted up: what has gone from the longest time a timer can run. */
        STOPWATCH;

        fun ready(): Boolean = this == READY || this == READY_STOPWATCH
    }

    enum class Phase {
        RUNNING,
        PAUSED,
        COMPLETE,
        SKIPPED,
        INTERRUPTED,
    }

    data class Clock(private val epoch: String, private val millis: Long) {
        init {
            requireRestId(epoch, "rest clock epoch")
            require(millis >= 0) { "Invalid monotonic clock." }
        }

        fun epoch(): String = epoch

        fun millis(): Long = millis

        override fun toString(): String = "Clock[epoch=$epoch, millis=$millis]"
    }

    data class Preferences
    @JvmOverloads
    constructor(
        private val defaultSeconds: Int,
        private val suggestAfterSet: Boolean,
        private val notifications: Boolean,
        private val vibration: Boolean,
        private val audio: Boolean,
        /** 0.41: rest starts by itself after a saved set. Off unless the athlete asks for it. */
        private val startsItself: Boolean = false,
        /** 0.41: seconds to get ready before a timed exercise; 0 for none. */
        private val readySeconds: Int = 0,
        /** 0.41: the athlete's own rest instead of the planned one. */
        private val ownRest: Boolean = false,
    ) {
        init {
            require(defaultSeconds in 0..1800) { "Choose 0–30 minutes of optional rest." }
            require(readySeconds in 0..60) { "Choose up to 60 seconds to get ready." }
        }

        fun defaultSeconds(): Int = defaultSeconds

        fun suggestAfterSet(): Boolean = suggestAfterSet

        fun notifications(): Boolean = notifications

        fun vibration(): Boolean = vibration

        fun audio(): Boolean = audio

        fun startsItself(): Boolean = startsItself

        fun readySeconds(): Int = readySeconds

        fun ownRest(): Boolean = ownRest

        override fun toString(): String =
            "Preferences[defaultSeconds=$defaultSeconds, suggestAfterSet=$suggestAfterSet, notifications=$notifications, vibration=$vibration, audio=$audio, startsItself=$startsItself, readySeconds=$readySeconds, ownRest=$ownRest]"

        companion object {
            @JvmStatic fun defaults(): Preferences = Preferences(90, true, false, false, false)
        }
    }

    init {
        requireRestId(executionId, "rest workout")
        requireRestId(triggerId, "rest start")
        if (slotId != null) requireRestId(slotId, "exercise slot")
        Clock(epoch, observedMillis)
        require(
            !(observedMillis > Long.MAX_VALUE - durationMillis ||
                durationMillis < 0 ||
                durationMillis > 3_600_000 ||
                remainingMillis < 0 ||
                remainingMillis > durationMillis ||
                (phase == Phase.COMPLETE || phase == Phase.SKIPPED) && remainingMillis != 0L)
        ) {
            "Invalid rest duration/state."
        }
    }

    fun executionId(): String = executionId

    fun triggerId(): String = triggerId

    fun phase(): Phase = phase

    fun epoch(): String = epoch

    fun observedMillis(): Long = observedMillis

    fun remainingMillis(): Long = remainingMillis

    fun durationMillis(): Long = durationMillis

    fun purpose(): Purpose = purpose

    fun slotId(): String? = slotId

    /** Time gone since the start, without pauses. */
    fun elapsedMillis(): Long = durationMillis - remainingMillis

    /**
     * 0.41: the timer that follows getting ready. It counts from the moment getting ready ended,
     * even if the app was not on the screen then. Starting before that begins it now.
     */
    fun afterReady(trigger: String, seconds: Int?, now: Clock): GymRestTimer {
        require(purpose.ready()) { "Nothing follows this timer." }
        val counted = purpose == Purpose.READY && seconds != null
        val ended =
            when {
                epoch != now.epoch() -> now.millis()
                phase == Phase.RUNNING -> minOf(now.millis(), observedMillis + remainingMillis)
                phase == Phase.COMPLETE -> minOf(now.millis(), observedMillis)
                else -> now.millis()
            }
        return start(
                executionId,
                trigger,
                if (counted) seconds!! else LONGEST_SECONDS,
                Clock(now.epoch(), ended),
                if (counted) Purpose.EXERCISE else Purpose.STOPWATCH,
                slotId,
            )
            .observe(now)
    }

    fun secondsRemaining(): Long = (remainingMillis + 999) / 1000

    /** Read-only observation; wall-clock changes never change remaining rest. */
    fun observe(now: Clock): GymRestTimer {
        if (phase != Phase.RUNNING) return this
        if (epoch != now.epoch() || now.millis() < observedMillis)
            return transition(Phase.INTERRUPTED, now, remainingMillis, durationMillis)
        val remaining = max(0, remainingMillis - (now.millis() - observedMillis))
        return transition(
            if (remaining == 0L) Phase.COMPLETE else Phase.RUNNING,
            now,
            remaining,
            durationMillis,
        )
    }

    fun pause(now: Clock): GymRestTimer {
        val current = observe(now)
        return if (current.phase == Phase.RUNNING)
            current.transition(Phase.PAUSED, now, current.remainingMillis, durationMillis)
        else current
    }

    /** Explicitly resumes interruptions without inventing an unknown elapsed interval. */
    fun resume(now: Clock): GymRestTimer {
        if (phase != Phase.PAUSED && phase != Phase.INTERRUPTED) return observe(now)
        return transition(
            if (remainingMillis == 0L) Phase.COMPLETE else Phase.RUNNING,
            now,
            remainingMillis,
            durationMillis,
        )
    }

    fun reset(now: Clock): GymRestTimer =
        transition(
            if (durationMillis == 0L) Phase.COMPLETE else Phase.RUNNING,
            now,
            durationMillis,
            durationMillis,
        )

    fun skip(now: Clock): GymRestTimer = transition(Phase.SKIPPED, now, 0, durationMillis)

    fun adjust(seconds: Int, now: Clock): GymRestTimer {
        require(seconds in -1800..1800) { "Adjust up to30minutes." }
        val current = observe(now)
        val remaining = max(0, min(3_600_000, current.remainingMillis + seconds * 1000L))
        val next =
            when {
                remaining == 0L -> Phase.COMPLETE
                current.phase == Phase.PAUSED || current.phase == Phase.INTERRUPTED -> current.phase
                else -> Phase.RUNNING
            }
        val duration = max(0, min(3_600_000, current.durationMillis + seconds * 1000L))
        return transition(next, now, remaining, duration)
    }

    private fun transition(next: Phase, now: Clock, remaining: Long, duration: Long): GymRestTimer =
        GymRestTimer(
            executionId,
            triggerId,
            next,
            now.epoch(),
            now.millis(),
            remaining,
            duration,
            purpose,
            slotId,
        )

    override fun toString(): String =
        "GymRestTimer[executionId=$executionId, triggerId=$triggerId, phase=$phase, epoch=$epoch, observedMillis=$observedMillis, remainingMillis=$remainingMillis, durationMillis=$durationMillis" +
            (if (purpose != Purpose.REST) ", purpose=$purpose" else "") +
            (if (slotId != null) ", slotId=$slotId" else "") +
            "]"

    companion object {
        /**
         * The platform caller projects the optional prescription; no workout model is duplicated.
         */
        @JvmStatic
        fun suggestedSeconds(prescribedSeconds: Int?, preferences: Preferences): Int =
            if (preferences.ownRest()) preferences.defaultSeconds()
            else prescribedSeconds ?: preferences.defaultSeconds()

        @JvmStatic
        @JvmOverloads
        fun start(
            execution: String,
            trigger: String,
            seconds: Int,
            now: Clock,
            purpose: Purpose = Purpose.REST,
            slotId: String? = null,
        ): GymRestTimer {
            if (purpose == Purpose.REST) require(seconds in 0..1800) { "Choose 0–30 minutes." }
            else require(seconds in 1..LONGEST_SECONDS) { "Choose up to 60 minutes." }
            return GymRestTimer(
                execution,
                trigger,
                if (seconds == 0) Phase.COMPLETE else Phase.RUNNING,
                now.epoch(),
                now.millis(),
                seconds * 1000L,
                seconds * 1000L,
                purpose,
                slotId,
            )
        }

        const val LONGEST_SECONDS = 3600
    }
}

private fun requireRestId(value: String?, label: String) {
    require(value != null && value.trim { it <= ' ' }.isNotEmpty() && value.length <= 256) {
        "A stable $label ID is required."
    }
}
