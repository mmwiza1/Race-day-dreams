package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import org.racedaydreams.coach.*
import org.racedaydreams.coach.activity.AnalysisCard
import org.racedaydreams.coach.activity.AnalysisCards
import org.racedaydreams.coach.activity.AnalysisLineChart
import org.racedaydreams.coach.activity.AnalysisScale
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.presentation.DashboardAnalytics
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.workouts.*

internal fun clock(seconds: Int): String =
    "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"

private fun one(value: Double): String {
    val tenths = (value * 10).roundToInt()
    return if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
}

/**
 * 0.42: the run analysis cards for a gym workout. Each card exists only with something to show, so
 * a workout without a watch or without details has fewer cards, never empty ones.
 */
@Composable
fun GymAnalysis(session: StrengthSession, measures: WorkoutMeasures, mass: MassUnit) {
    val curve = remember(measures) { WorkoutAnalysis.heartRate(measures.heart) }
    val parts = remember(measures) { WorkoutAnalysis.parts(measures) }
    val muscles = remember(session) { WorkoutAnalysis.muscles(session) }
    val sets = remember(session) { DashboardAnalytics.workout(session) }
    val weight = { kg: Double -> "${mass.fromKilograms(kg).roundToInt()} ${mass.name.lowercase()}" }
    val cards = buildList {
        curve?.let { add(AnalysisCard("HEART_RATE", "Heart rate") { HeartCard(it) }) }
        if (parts.isNotEmpty()) add(AnalysisCard("PARTS", "Timed parts") { PartsCard(parts) })
        if (sets.workingSets > 0)
            add(
                AnalysisCard("SETS", "Sets") {
                    SectionLabel("Working sets", Glyph.DUMBBELL, ChartHue.BLUE)
                    KpiGrid(
                        listOfNotNull(
                            Kpi("Working sets", "${sets.workingSets}", "Without warm-ups"),
                            sets.loadVolumeKg
                                ?.takeIf { it > 0 }
                                ?.let { Kpi("Volume", weight(it), "Weight × reps") },
                            sets.topSet?.let {
                                Kpi(
                                    "Heaviest set",
                                    weight(it.kilograms),
                                    "${it.reps} reps · ${it.exerciseName}",
                                )
                            },
                        )
                    )
                }
            )
        if (muscles.isNotEmpty()) add(AnalysisCard("MUSCLES", "Muscles") { MuscleCard(muscles) })
    }
    AnalysisCards(cards, session.id())
}

@Composable
private fun HeartCard(curve: org.racedaydreams.domain.activity.RunAnalysis.Curve) {
    SectionLabel("Heart rate", Glyph.HEART, ChartHue.CORAL)
    Panel {
        AnalysisLineChart(
            "Heart rate",
            curve,
            AnalysisScale(
                ChartHue.CORAL,
                listOf(5.0, 10.0, 20.0, 25.0, 50.0),
                { "${it.roundToInt()} bpm" },
            ),
            60.0,
            "min",
            at = { "${clock(it.roundToInt())} into the workout" },
        )
        Text(
            "Beats per minute over the whole workout." +
                if (curve.hasGaps) " Gaps in the readings are left blank." else "",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        WhyDetails(
            "Heart rate shows how hard your heart and lungs worked. It does not show how heavy or useful strength work was: a hard set of squats can have a low heart rate. Gripping a bar can also disturb a watch. It never changes your weights, records or plan, and it is not matched to exercises you add later, because their times are not known.",
            "What this does and does not say",
        )
    }
}

@Composable
private fun PartsCard(parts: List<WorkoutAnalysis.TimedPart>) {
    SectionLabel("Timed by your watch", Glyph.GAUGE, ChartHue.TEAL)
    Panel {
        for (timed in parts) Column(Modifier.semantics(mergeDescendants = true) {}) {
            Text(timed.part.name, style = MaterialTheme.typography.titleSmall)
            Text(
                listOfNotNull(
                        "${clock(timed.part.fromSeconds)}–${clock(timed.part.toSeconds)}",
                        timed.part.repetitions?.let { "$it reps counted" },
                        timed.averageHeartRate?.let { "average ${it.roundToInt()} bpm" },
                    )
                    .joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Text(
            "As your watch recorded it. These are not saved as sets, because a watch can misread an exercise.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MuscleCard(muscles: List<WorkoutAnalysis.MuscleShare>) {
    SectionLabel("Muscle groups", Glyph.BODY, ChartHue.VIOLET)
    Panel {
        val most = muscles.first().sets
        val tones = chartAccent(ChartHue.VIOLET)
        for (row in muscles) Column(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(row.group.label)
                Text("${one(row.sets)} ${if (row.sets == 1.0) "set" else "sets"}")
            }
            LinearProgressIndicator(
                progress = { (row.sets / most).toFloat() },
                modifier = Modifier.fillMaxWidth().clearProgress(),
                color = tones.strong,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                drawStopIndicator = {},
            )
        }
        Text(
            "Working sets by main muscle group. A set for two main groups is shared between them.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The number beside the bar says it already. */
private fun Modifier.clearProgress() = clearAndSetSemantics {}
