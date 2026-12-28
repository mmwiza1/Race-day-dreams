package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.racedaydreams.domain.PlannedWorkout
import org.racedaydreams.domain.TrainingPlan
import org.racedaydreams.domain.coaching.WeeklyCoaching
import org.racedaydreams.domain.presentation.DashboardAnalytics
import org.racedaydreams.domain.presentation.RecordedTraining
import org.racedaydreams.domain.presentation.WeeklyReviewData
import org.racedaydreams.domain.time.LocalDate

/** The review's headline distance, converted from stored km to the user's unit (B-04). */
internal fun weeklyDistanceHeadline(
    kilometres: Double,
    longestKm: Double?,
    imperial: Boolean,
    formatNumber: (Double) -> String,
): String {
    val unit = DisplayUnits.distanceUnit(imperial)
    return "${formatNumber(DisplayUnits.distance(kilometres, imperial))} $unit" +
        (longestKm?.let { " · longest ${formatNumber(DisplayUnits.distance(it, imperial))} $unit" }
            ?: "")
}

/** Last Monday to Sunday, the week the review covers, as recorded. */
internal fun lastWeekTraining(state: CoachUiState, today: LocalDate): RecordedTraining {
    val monday = today.minusDays((today.getDayOfWeek().getValue() - 1).toLong())
    return RecordedTraining.of(
        state.activities,
        state.strengthSessions,
        DashboardAnalytics.Window(monday.minusDays(7), monday.minusDays(1)),
    )
}

/**
 * UX-02: the review page without a running plan. It says what was recorded and what a review needs,
 * instead of asking for more training.
 */
@Composable
fun WeeklyReviewWithoutPlan(state: CoachUiState, today: LocalDate, distance: (Double) -> String) {
    val text = lastWeekTraining(state, today).text(distance)
    SectionLabel("Your week", Glyph.RUN, ChartHue.BLUE, "Last week")
    Panel {
        Text(
            "You have no running plan",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text?.let { "Last week you did $it." } ?: "Nothing was recorded last week.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            "This review compares your runs with a plan. Create a running plan to use it. Your recorded training is in Progress."
        )
    }
}

/** Actual weekly review and explicit preview/accept flow; platform owns storage and formatting. */
@Composable
fun SharedWeeklyReviewContent(
    review: WeeklyCoaching.Review,
    currentPlan: TrainingPlan?,
    decision: String?,
    busy: Boolean,
    editRoutine: () -> Unit,
    onDecision: (String) -> Unit,
    formatDate: (LocalDate) -> String,
    formatShortDate: (LocalDate) -> String,
    formatNumber: (Double) -> String,
    workoutSummary: (PlannedWorkout) -> String,
    /** The user's distance unit; the review's figures are stored in km (B-04). */
    imperial: Boolean = false,
    /** Set while a recent check-in should be followed before this review (0.30). */
    checkInNote: String? = null,
) {
    val presentation = WeeklyReviewData.of(review)
    val attention = requireNotNull(presentation.attention())
    val positives = requireNotNull(presentation.positives())
    val recommendation = requireNotNull(review.recommendation())
    SectionLabel(
        "Your week",
        Glyph.RUN,
        ChartHue.BLUE,
        "Week of ${formatDate(requireNotNull(review.week()))}",
    )
    Panel {
        Text(
            presentation.headline(review.completed(), decision != null, review.planned()),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        // The week's distance is the headline figure; completion and the longest run support it.
        Text(
            weeklyDistanceHeadline(review.kilometres(), review.longestKm(), imperial, formatNumber),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = chartAccent(ChartHue.BLUE).strong,
        )
        Text(
            if (review.planned() > 0)
                "${review.completed()} of ${review.planned()} planned runs completed"
            else
                "Nothing was missed." +
                    when (val gym = review.strengthSessions()) {
                        0 -> ""
                        1 -> " You also did 1 strength workout."
                        else -> " You also did $gym strength workouts."
                    },
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            if (attention.isNotEmpty()) attention.first()
            else if (review.planned() == 0)
                "The review compares runs with your plan, so it starts with the first week that has planned runs."
            else if (review.completed() < 2)
                "More recorded training will help us understand your response."
            else "No meaningful warning signals in this week's recorded evidence."
        )
        WhyDetails(
            (positives.map { "✓ $it" } + attention.map { "△ $it" }).joinToString("\n\n").ifBlank {
                "More recorded training will help us see your response."
            },
            "Why?",
        )
    }
    WhyDetails(review.observations().joinToString("\n\n"), "Week observations")
    if (review.observations().any { it.contains("missed or moved") })
        TextButton(onClick = editRoutine) { Text("Review training days") }
    WhyDetails(
        review.channels().joinToString("\n\n") {
            "${it.name()}: ${it.state()?.name?.lowercase()?.replace('_', ' ')}\n${it.reason()}"
        },
        "Evidence channels",
    )
    ExpressiveSection("Recommendation", Glyph.SPARK, ChartHue.TEAL) {
        Text(
            presentation.recommendationTitle(decision != null),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        checkInNote?.let { Text(it, fontWeight = FontWeight.SemiBold) }
        Text(
            if (presentation.noChange()) {
                if (review.completed() >= 2)
                    "Your recent training supports continuing the current plan."
                else if (review.planned() == 0) "Continue with the runs in your plan."
                else "Continue the current plan while more training evidence becomes available."
            } else recommendation
        )
    }
    var previewId by rememberSaveable(review.id()) { mutableStateOf<String?>(null) }
    val preview = review.choices().firstOrNull { it.id() == previewId }
    if (decision != null) Text("Your decision: $decision. Your choice is retained.")
    else
        review.choices().forEach { choice ->
            OutlinedButton(
                onClick = {
                    if (choice.replacements().isEmpty()) onDecision(requireNotNull(choice.id()))
                    else previewId = choice.id()
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                choice.label()?.let { Text(it) }
            }
        }
    if (preview != null)
        AlertDialog(
            onDismissRequest = { previewId = null },
            title = { Text("Preview plan change") },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        if (preview.id() == "paces") "Optional quality-pace reassessment"
                        else recommendation
                    )
                    review
                        .channels()
                        .firstOrNull { it.name() == "Performance trend" }
                        ?.takeIf { preview.id() == "paces" }
                        ?.reason()
                        ?.let {
                            Text(it.substringBefore("."))
                            WhyDetails(it, "Why these pace ranges?")
                        }
                    if (preview.id() != "paces") {
                        review
                            .observations()
                            .firstOrNull {
                                it.contains("effort increased", true) ||
                                    it.contains("below 80%") ||
                                    it.contains("slowed")
                            }
                            ?.let { Text(it) }
                        WhyDetails(review.observations().joinToString("\n\n"), "Why this change?")
                    }
                    preview.replacements().forEach { next ->
                        val current = currentPlan?.workouts()?.firstOrNull { it.id() == next.id() }
                        Text(
                            formatShortDate(next.date()),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            "Current: ${current?.let(workoutSummary) ?: "Preserved workout unavailable"}"
                        )
                        Text("Proposed: ${workoutSummary(next)}")
                    }
                    Text("Other sessions stay unchanged. Your race goal stays unchanged.")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDecision(requireNotNull(preview.id()))
                        previewId = null
                    },
                    enabled = !busy,
                ) {
                    Text("Accept change")
                }
            },
            dismissButton = {
                TextButton(onClick = { previewId = null }) { Text("Keep original plan") }
            },
        )
}
