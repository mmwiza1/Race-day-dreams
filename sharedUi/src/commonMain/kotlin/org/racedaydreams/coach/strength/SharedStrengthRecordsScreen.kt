package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.racedaydreams.coach.*
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.Instant

/**
 * Strength personal bests, shared by Android and iOS (0.24 Part 7D; moved from the Android app
 * without behaviour change). [now] supplies the record cutoff; dates and numbers use the platform
 * formatters.
 */
@Composable
fun SharedStrengthRecordsScreen(
    sessions: List<StrengthSession>,
    unit: MassUnit,
    historicalCount: Int,
    onHistory: () -> Unit,
    onWorkout: (String) -> Unit,
    onBack: () -> Unit,
    now: () -> Instant,
    friendlyDate: (org.racedaydreams.domain.time.LocalDate) -> String,
    decimal: (Double) -> String,
) {
    val text = remember(unit) { RecordText(unit, friendlyDate, decimal) }
    val cutoff = remember(sessions) { now() }
    val history by
        produceState<List<StrengthRecords.Point>?>(null, sessions, cutoff) {
            value =
                withContext(Dispatchers.Default) { StrengthRecords.progression(sessions, cutoff) }
        }
    CoachPage {
        ScreenHeader(Discipline.STRENGTH, Glyph.TREND, "Personal bests", "Strength records")
        Text(
            "What you recorded and what we estimate are kept separate. No maximal test is needed.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val points = history
        if (points == null) CoachLoading("Reading your personal bests…")
        else if (points.isEmpty())
            Panel {
                Text(
                    "No recorded working-set records yet.",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "Record your actual performance in Gym Now or log a workout. Warm-ups do not award these records."
                )
            }
        else {
            // progression() produces these rows only from complete retained source actuals.
            val best = remember(points) { StrengthRecords.best(points) }
            val groups =
                remember(best) {
                    best
                        .groupBy {
                            Triple(
                                it.key()!!.exerciseId(),
                                it.key()!!.mode(),
                                it.key()!!.measurement(),
                            )
                        }
                        .entries
                        .sortedByDescending { entry -> entry.value.maxOf { it.at()!! } }
                }
            val historyByKey = remember(points) { points.groupBy { it.key() } }
            var exerciseLimit by rememberSaveable { mutableIntStateOf(12) }
            groups.take(exerciseLimit).forEach { (identity, records) ->
                val primary =
                    records.filter {
                        !it.estimated() &&
                            it.key()!!.kind() != StrengthRecords.Kind.EXACT_REPETITIONS_LOAD &&
                            it.key()!!.kind() != StrengthRecords.Kind.REPETITIONS_AT_LOAD
                    }
                var details by rememberSaveable(identity.toString()) { mutableStateOf(false) }
                // Each exercise is a labelled section; its best recorded figure leads the panel.
                SectionLabel(
                    records.first().exercise()!!.name(),
                    Glyph.DUMBBELL,
                    ChartHue.PLUM,
                    caption = "Recorded performance",
                )
                Panel {
                    primary.take(if (details) Int.MAX_VALUE else 3).forEachIndexed { index, record
                        ->
                        if (index > 0) HorizontalDivider()
                        RecordResult(record, text, onWorkout)
                    }
                    TextButton(
                        onClick = { details = !details },
                        modifier =
                            Modifier.heightIn(min = 48.dp).semantics {
                                stateDescription = if (details) "Expanded" else "Collapsed"
                            },
                    ) {
                        Text(if (details) "Hide measured history" else "View measured history")
                    }
                    if (details) {
                        Text(
                            "Repetition records and progression",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        var shown by rememberSaveable(identity.toString()) { mutableIntStateOf(12) }
                        val measured = records.filter { !it.estimated() }
                        measured.take(shown).forEach { record ->
                            HorizontalDivider()
                            Text(text.label(record), style = MaterialTheme.typography.titleSmall)
                            val progression = historyByKey[record.key()].orEmpty()
                            var historyCount by
                                rememberSaveable(record.key()!!.toString()) { mutableIntStateOf(8) }
                            progression.takeLast(historyCount).forEach { previous ->
                                Text(
                                    "${text.date(requireNotNull(previous.date()))} · ${text.value(previous)}"
                                )
                                LinearProgressIndicator(
                                    progress = {
                                        (previous.value() / record.value())
                                            .toFloat()
                                            .coerceIn(0f, 1f)
                                    },
                                    modifier =
                                        Modifier.fillMaxWidth()
                                            .height(8.dp)
                                            .clearAndSetSemantics {},
                                    color = chartAccent(ChartHue.PLUM).strong,
                                    trackColor = chartAccent(ChartHue.PLUM).soft.copy(alpha = 0.22f),
                                )
                            }
                            if (progression.size > historyCount)
                                TextButton(onClick = { historyCount += 20 }) {
                                    Text("Show earlier improvements")
                                }
                            TextButton(
                                onClick = { onWorkout(requireNotNull(record.workoutId())) }
                            ) {
                                Text("View supporting workout")
                            }
                        }
                        if (measured.size > shown)
                            TextButton(onClick = { shown += 12 }) {
                                Text("Show more measured tasks")
                            }
                        Text(
                            "Each line compares the same exercise, measurement and task. Different carry loads and repetition counts are not merged.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                records
                    .firstOrNull { it.estimated() }
                    ?.let { estimate ->
                        // Estimates stay visibly separate from recorded evidence: an outlined,
                        // untinted panel rather than the strength figure styling.
                        OutlinedCard(
                            shape = RoundedCornerShape(28.dp),
                            colors =
                                CardDefaults.outlinedCardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    "${estimate.exercise()!!.name()} · estimated single-repetition maximum",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    "About ${text.value(estimate)}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "A calculation of a possible single-repetition maximum, not a recorded lift or a training-weight suggestion."
                                )
                                Text(
                                    "Source: recorded ${text.date(requireNotNull(estimate.date()))}"
                                )
                                Text(
                                    "Based on ${estimate.actual()!!.reps()} recorded repetitions at ${text.mass(estimate.actual()!!.kilograms())}."
                                )
                                WhyDetails(
                                    StrengthRecords.estimateExplanation(),
                                    "How is this estimated?",
                                )
                                TextButton(
                                    onClick = { onWorkout(requireNotNull(estimate.workoutId())) }
                                ) {
                                    Text("View estimate's source workout")
                                }
                            }
                        }
                    }
            }
            if (groups.size > exerciseLimit)
                TextButton(
                    onClick = { exerciseLimit += 12 },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Show more exercises")
                }
        }
        OutlinedButton(
            onClick = onHistory,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("Historical entries & full PB history")
        }
        if (historicalCount > 0)
            Text(
                "$historicalCount self-reported historical entries are available in full PB history. They are separate from your recorded workouts."
            )
    }
}

@Composable
private fun RecordResult(
    record: StrengthRecords.Point,
    text: RecordText,
    onWorkout: (String) -> Unit,
) {
    Text(
        text.label(record),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        text.value(record),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = chartAccent(ChartHue.PLUM).strong,
    )
    Text(
        "Recorded ${text.date(requireNotNull(record.date()))}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    TextButton(
        onClick = { onWorkout(requireNotNull(record.workoutId())) },
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Text("View supporting workout")
    }
}

/** Record text with injected platform date and number formatting. */
internal class RecordText(
    val unit: MassUnit,
    val date: (org.racedaydreams.domain.time.LocalDate) -> String,
    val decimal: (Double) -> String,
) {
    fun mass(kg: Double) = "${decimal(unit.fromKilograms(kg))} ${unit.name.lowercase()}"

    /** The record label plus its history qualifier, such as "(each weight)" (0.25 Part 8C). */
    fun label(record: StrengthRecords.Point): String {
        val qualifiers = StrengthRecords.qualifiers(record.key()!!)
        val base = baseLabel(record)
        return if (qualifiers.isEmpty()) base else "$base (${qualifiers.joinToString(", ")})"
    }

    private fun baseLabel(record: StrengthRecords.Point): String =
        when (record.key()!!.kind()!!) {
            StrengthRecords.Kind.HEAVIEST_LOAD ->
                if (record.exercise()!!.mode() == StrengthExercise.Mode.WEIGHTED_BODYWEIGHT)
                    "Heaviest recorded added load"
                else "Heaviest recorded working set"
            StrengthRecords.Kind.EXACT_REPETITIONS_LOAD ->
                "Best recorded load for ${record.key()!!.repetitions()} repetitions"
            StrengthRecords.Kind.REPETITIONS_AT_LOAD ->
                "Most recorded repetitions at ${mass(record.key()!!.load()!!)}"
            StrengthRecords.Kind.BODYWEIGHT_REPETITIONS -> "Most recorded bodyweight repetitions"
            StrengthRecords.Kind.DURATION ->
                "Longest recorded hold" + (record.key()!!.load()?.let { " at ${mass(it)}" } ?: "")
            StrengthRecords.Kind.DISTANCE ->
                "Furthest recorded distance" +
                    (record.key()!!.load()?.let { " at ${mass(it)}" } ?: "")
            StrengthRecords.Kind.ESTIMATED_ONE_REP_MAX -> "Estimated one-repetition maximum"
            StrengthRecords.Kind.FASTEST_DISTANCE -> "Fastest ${over(record.key()!!)}"
            StrengthRecords.Kind.DISTANCE_IN_TIME -> "Furthest in ${over(record.key()!!)}"
            StrengthRecords.Kind.REPETITIONS_IN_TIME ->
                "Most repetitions in ${over(record.key()!!)}"
            StrengthRecords.Kind.FASTEST_REPETITIONS -> "Fastest ${over(record.key()!!)}"
            StrengthRecords.Kind.LOAD_FOR_DISTANCE -> "Heaviest over ${over(record.key()!!)}"
        }

    /** The exact distance or time a record is for, with its load: "40 m at 24 kg". */
    fun over(key: StrengthRecords.Key): String =
        listOfNotNull(
                key.metres()?.let { "${decimal(it)} m" },
                key.repetitions()
                    ?.takeIf { key.kind() == StrengthRecords.Kind.FASTEST_REPETITIONS }
                    ?.let { "$it repetitions" },
                key.seconds()?.let { StrengthMeasurementPolicy.duration(it) },
                key.load()?.takeIf { it > 0 }?.let { "at ${mass(it)}" },
            )
            .joinToString(" ")

    /** Short form for tiles and rows, such as "75 kg × 5"; [value] spells it out. */
    fun compactValue(record: StrengthRecords.Point): String =
        when (record.key()!!.kind()!!) {
            StrengthRecords.Kind.HEAVIEST_LOAD,
            StrengthRecords.Kind.EXACT_REPETITIONS_LOAD ->
                "${mass(record.actual()!!.kilograms())} × ${record.actual()!!.reps()}"
            StrengthRecords.Kind.REPETITIONS_AT_LOAD,
            StrengthRecords.Kind.BODYWEIGHT_REPETITIONS -> "${record.actual()!!.reps()} reps"
            else -> value(record)
        }

    /** An earlier best [value] of the same history as [record], such as "72.5 kg". */
    fun previous(record: StrengthRecords.Point, value: Double): String =
        when (record.key()!!.kind()!!) {
            StrengthRecords.Kind.HEAVIEST_LOAD,
            StrengthRecords.Kind.EXACT_REPETITIONS_LOAD -> mass(value)
            StrengthRecords.Kind.REPETITIONS_AT_LOAD,
            StrengthRecords.Kind.BODYWEIGHT_REPETITIONS -> "${value.toLong()} reps"
            StrengthRecords.Kind.DURATION -> StrengthMeasurementPolicy.duration(value.toLong())
            StrengthRecords.Kind.DISTANCE -> "${decimal(value)} m"
            StrengthRecords.Kind.ESTIMATED_ONE_REP_MAX,
            StrengthRecords.Kind.LOAD_FOR_DISTANCE -> mass(value)
            StrengthRecords.Kind.FASTEST_DISTANCE,
            StrengthRecords.Kind.FASTEST_REPETITIONS ->
                StrengthMeasurementPolicy.duration(value.toLong())
            StrengthRecords.Kind.DISTANCE_IN_TIME -> "${decimal(value)} m"
            StrengthRecords.Kind.REPETITIONS_IN_TIME -> "${value.toLong()} reps"
        }

    fun value(record: StrengthRecords.Point): String =
        when (record.key()!!.kind()!!) {
            StrengthRecords.Kind.HEAVIEST_LOAD,
            StrengthRecords.Kind.EXACT_REPETITIONS_LOAD ->
                "${mass(record.actual()!!.kilograms())} for ${record.actual()!!.reps()} repetitions"
            StrengthRecords.Kind.REPETITIONS_AT_LOAD,
            StrengthRecords.Kind.BODYWEIGHT_REPETITIONS -> "${record.actual()!!.reps()} repetitions"
            StrengthRecords.Kind.DURATION ->
                StrengthMeasurementPolicy.duration(record.value().toLong())
            StrengthRecords.Kind.DISTANCE -> "${decimal(record.value())} m"
            StrengthRecords.Kind.FASTEST_DISTANCE,
            StrengthRecords.Kind.FASTEST_REPETITIONS,
            StrengthRecords.Kind.DISTANCE_IN_TIME,
            StrengthRecords.Kind.REPETITIONS_IN_TIME,
            StrengthRecords.Kind.LOAD_FOR_DISTANCE -> previous(record, record.value())
            StrengthRecords.Kind.ESTIMATED_ONE_REP_MAX ->
                "${kotlin.math.round(unit.fromKilograms(record.value())).toLong()} ${unit.name.lowercase()}"
        }
}
