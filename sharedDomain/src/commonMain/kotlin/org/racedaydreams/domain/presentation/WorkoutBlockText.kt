package org.racedaydreams.domain.presentation

import org.racedaydreams.domain.strength.*

/** 0.34: one wording for blocks in the builder, the live workout and the history. */
object WorkoutBlockText {
    /** "45 s", "5 min", "1 min 30 s". */
    fun time(seconds: Int): String {
        val minutes = seconds / 60
        val rest = seconds % 60
        return when {
            minutes == 0 -> "$rest s"
            rest == 0 -> "$minutes min"
            else -> "$minutes min $rest s"
        }
    }

    /** "4:05", or "1:04:05" from an hour. */
    fun clock(millis: Long): String {
        val total = millis.coerceAtLeast(0) / 1000
        fun two(value: Long) = value.toString().padStart(2, '0')
        return if (total < 3600) "${total / 60}:${two(total % 60)}"
        else "${total / 3600}:${two(total / 60 % 60)}:${two(total % 60)}"
    }

    /** A second stays on a countdown until it has fully passed. */
    fun countdown(millis: Long): String = clock((millis + 999) / 1000 * 1000)

    fun rounds(count: Int): String = if (count == 1) "1 round" else "$count rounds"

    /** What the block asks for, in one line. */
    fun summary(block: WorkoutBlock): String =
        when (block.kind) {
            WorkoutBlock.Kind.SETS ->
                "Sets and rest as usual" + (block.seconds?.let { " · about ${time(it)}" } ?: "")
            WorkoutBlock.Kind.ROUNDS ->
                rounds(block.rounds!!) +
                    (block.restSeconds?.takeIf { it > 0 }?.let { " · ${time(it)} rest" } ?: "")
            WorkoutBlock.Kind.TIMED -> "${time(block.seconds!!)} of work at your pace"
            WorkoutBlock.Kind.AMRAP -> "As many rounds as you can in ${time(block.seconds!!)}"
            WorkoutBlock.Kind.EMOM ->
                "${block.rounds} × ${time(block.workSeconds!!)}" +
                    if (block.alternating) " · one exercise each time" else " · start on the clock"
            WorkoutBlock.Kind.INTERVALS ->
                "${block.rounds} × ${time(block.workSeconds!!)} work" +
                    (block.restSeconds?.takeIf { it > 0 }?.let { ", ${time(it)} easy" } ?: "")
            WorkoutBlock.Kind.FOR_TIME ->
                "${rounds(block.rounds!!)} for time" +
                    (block.seconds?.let { " · ${time(it)} cap" } ?: "")
        }

    fun explanation(kind: WorkoutBlock.Kind): String =
        when (kind) {
            WorkoutBlock.Kind.SETS -> "Ordinary sets and supersets, with rest when you need it."
            WorkoutBlock.Kind.ROUNDS -> "One effort of each exercise is a round. Repeat the round."
            WorkoutBlock.Kind.TIMED ->
                "Work through the exercises for a set time, at your own pace."
            WorkoutBlock.Kind.AMRAP ->
                "As many rounds as possible, with good form, before time is up."
            WorkoutBlock.Kind.EMOM ->
                "Start on every interval, usually each minute. What is left of it is your rest."
            WorkoutBlock.Kind.INTERVALS -> "Fixed work and easy periods. The exercises take turns."
            WorkoutBlock.Kind.FOR_TIME -> "Complete the rounds; the clock counts up."
        }

    /** 0.34.1: a finished workout's time in words, without guessing how much of it was work. */
    fun timeUse(time: ConditioningAnalytics.TimeUse): List<String> {
        fun clock(seconds: Double) = clock((seconds * 1000).toLong())
        return listOf(
            "Whole workout: ${clock(time.workout)}. Pauses are not counted.",
            "In blocks: ${clock(time.inBlocks)}. This includes any rest you took inside them.",
            "Before, between and after blocks: ${clock(time.outside)}.",
            time.measured?.let {
                "Efforts you recorded with a time: ${clock(it)}. The rest is not split into work and rest."
            } ?: "No effort was recorded with a time, so work and rest are not told apart.",
        )
    }

    /** 0.35: running, stations and the time around them. Nothing when none of it is known. */
    fun partTimes(time: BlockParts.Time): List<String> {
        fun line(label: String, seconds: Double?) =
            seconds?.let { "$label ${clock((it * 1000).toLong())}" }
        val known =
            listOfNotNull(
                line("Running", time.running),
                line("Stations", time.stations),
                line("Between parts", time.transitions),
                line("Rest", time.rest),
            )
        if (known.isEmpty() || time.running == null && time.transitions == null) return emptyList()
        return listOfNotNull(
            known.joinToString(" · "),
            line("Not explained by what was recorded:", time.unknown?.takeIf { it >= 5 }),
        )
    }

    /** A finished block: how it ended, then only what was recorded. */
    fun result(record: BlockRecord): String =
        listOfNotNull(
                record.outcome.label,
                record.rounds?.let { whole ->
                    rounds(whole) + (record.partialRepetitions?.let { " + $it reps" } ?: "")
                } ?: record.partialRepetitions?.let { "$it reps of an unfinished round" },
                record.intervals
                    .takeIf { it.isNotEmpty() }
                    ?.let { all ->
                        val done = all.count { it.outcome == IntervalResult.Outcome.COMPLETED }
                        "$done of ${record.block.rounds} intervals done"
                    },
                record.elapsedSeconds?.let { clock((it * 1000).toLong()) },
            )
            .joinToString(" · ")
}
