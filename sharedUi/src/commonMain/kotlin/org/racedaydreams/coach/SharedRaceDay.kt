package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.racedaydreams.coach.hyrox.HyroxRaceDay
import org.racedaydreams.domain.PaceCalculator
import org.racedaydreams.domain.RaceGoal
import org.racedaydreams.domain.coaching.goalFor
import org.racedaydreams.domain.presentation.CalendarData
import org.racedaydreams.domain.race.RacePredictionEngine
import org.racedaydreams.domain.race.RaceStrategyEngine
import org.racedaydreams.domain.time.Durations
import org.racedaydreams.domain.time.LocalDate

/**
 * The hero's countdown line. The hero's eyebrow already says "Race day", so the day itself reads
 * "Today" rather than repeating it.
 */
internal fun raceCountdown(days: Long): String =
    when {
        days > 1 -> "$days days to race day"
        days == 1L -> "1 day to race day"
        days == 0L -> "Today"
        days == -1L -> "Race date was 1 day ago"
        else -> "Race date was ${-days} days ago"
    }

/** A stage's distance span, converted from stored metres to the user's unit (B-04). */
internal fun stageDistanceLabel(
    fromMetres: Double,
    toMetres: Double,
    imperial: Boolean,
    decimal: (Double) -> String,
): String {
    fun shown(metres: Double) =
        decimal(kotlin.math.round(DisplayUnits.distance(metres / 1000, imperial) * 100) / 100)
    return "${shown(fromMetres)}–${shown(toMetres)} ${DisplayUnits.distanceUnit(imperial)}"
}

/** A stage's pace range, converted from stored s/km to the user's unit (B-04). */
internal fun stagePaceLabel(
    fastSecondsPerKm: Double,
    slowSecondsPerKm: Double,
    imperial: Boolean,
    formatPaceSeconds: (Double) -> String,
): String =
    "${formatPaceSeconds(DisplayUnits.pace(fastSecondsPerKm, imperial))}–" +
        "${formatPaceSeconds(DisplayUnits.pace(slowSecondsPerKm, imperial))}/" +
        DisplayUnits.distanceUnit(imperial)

/**
 * B-R3: the average pace, in s/km, that the final open stage needs for the race to finish on
 * [targetSeconds] when the earlier stages are run at the middle of their ranges. The opening range
 * is deliberately conservative, so this is usually a little quicker than the target average; the
 * runner sees the figure instead of finishing slower than their goal without knowing why. Null
 * without a target, for effort-only strategies, or when the arithmetic is not meaningful.
 */
internal fun closingPaceForTarget(
    stages: List<org.racedaydreams.domain.race.RaceStrategyEngine.Stage>,
    targetSeconds: Long?,
): Double? {
    if (targetSeconds == null || stages.size < 2) return null
    val closing = stages.last()
    if (closing.fastPace() != null) return null
    val paced = stages.dropLast(1)
    if (paced.any { it.fastPace() == null || it.slowPace() == null }) return null
    val used =
        paced.sumOf {
            (requireNotNull(it.fastPace()) + requireNotNull(it.slowPace())) / 2 *
                (it.to() - it.from()) / 1000
        }
    val kilometres = (closing.to() - closing.from()) / 1000
    val remaining = targetSeconds - used
    return if (kilometres > 0 && remaining > 0) remaining / kilometres else null
}

/** The chosen race, else the next one, else the last one still without an outcome. */
internal fun raceDayRace(state: CoachUiState, today: LocalDate, id: String?) =
    state.season.let { season ->
        season.races.firstOrNull { it.id == id }
            ?: season.next(today)
            ?: season.unresolved(today).lastOrNull()
    }

@Composable
fun SharedRaceDay(
    state: CoachUiState,
    today: LocalDate,
    dateLabel: (LocalDate) -> String,
    decimal: (Double) -> String,
    formatPaceSeconds: (Double) -> String,
    start: (String, String, Boolean) -> Unit,
    results: () -> Unit,
    routine: (String) -> Unit,
    checklist: @Composable (RaceGoal) -> Unit = {},
    preparation: org.racedaydreams.coach.application.PreparationSettingsCoordinator? = null,
    openExercise: ((String) -> Unit)? = null,
    /** 0.30: the race to show; null means the next one. */
    raceId: String? = null,
    allRaces: (() -> Unit)? = null,
    /** 0.35: what the HYROX screen can start and save. */
    hyrox: org.racedaydreams.coach.hyrox.HyroxActions =
        org.racedaydreams.coach.hyrox.HyroxActions(openExercise = openExercise),
) = CoachPage {
    val selected = raceDayRace(state, today, raceId)
    val goal = selected?.goal ?: state.profile?.raceGoal()
    val raceDate = goal?.raceDate()
    if (goal == null || raceDate == null) {
        ScreenHeader(Discipline.RUNNING, Glyph.FLAG, "Your race", "Race Day")
        QuietNote("Add a race with a date to prepare for an event. Recording works without a race.")
        allRaces?.let { CoachButton("Your races", it) }
        return@CoachPage
    }
    selected?.hyrox?.let {
        HyroxRaceDay(state, selected, today, dateLabel, decimal, allRaces, hyrox) {
            checklist(goal)
        }
        return@CoachPage
    }
    val metres = goal.distance().kilometres() * 1000
    val predictionImperial = DisplayUnits.imperial(state)
    val prediction by
        produceState<RacePredictionEngine.Prediction?>(
            null,
            goal,
            state.results,
            state.activities,
            predictionImperial,
        ) {
            value =
                withContext(Dispatchers.Default) {
                    RacePredictionEngine.predict(
                        metres,
                        state.results,
                        state.activities,
                        today,
                        predictionImperial,
                    )
                }
        }
    var hilly by rememberSaveable { mutableStateOf(false) }
    val days = raceDate.toEpochDay() - today.toEpochDay()
    val imperial = DisplayUnits.imperial(state)
    // The race itself leads: name, countdown, date and the chosen goal in one running-colour hero.
    HeroSurface(Discipline.RUNNING, Glyph.FLAG, "Race day", Modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            HeroTitle(goal.raceName().ifBlank { goal.distance().label() })
            Text(
                raceCountdown(days),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                dateLabel(raceDate),
                style = MaterialTheme.typography.bodyLarge,
                color = LocalContentColor.current.copy(alpha = 0.85f),
            )
        }
        StatRow(
            buildList {
                add(
                    Stat(
                        "Your goal",
                        goal.targetTime()?.let { PaceCalculator.formatTime(it) }
                            ?: goal.mode().label(),
                    )
                )
                goal.targetTime()?.let {
                    add(
                        Stat(
                            "Target average",
                            formatPaceSeconds(
                                DisplayUnits.pace(it.getSeconds() / (metres / 1000), imperial)
                            ),
                            "/${DisplayUnits.distanceUnit(imperial)}",
                            unitGap = false,
                        )
                    )
                }
            }
        )
    }
    ExpressiveSection(
        "Estimated capability",
        Glyph.TREND,
        ChartHue.TEAL,
        caption = "From your comparable recorded runs and results",
    ) {
        prediction?.let { p ->
            Text(
                if (p.lowSeconds() == null) "Not enough comparable evidence yet"
                else
                    "${PaceCalculator.formatTime(Durations.ofSeconds(requireNotNull(p.lowSeconds())))}–${PaceCalculator.formatTime(Durations.ofSeconds(requireNotNull(p.highSeconds())))}",
                style =
                    if (p.lowSeconds() == null) MaterialTheme.typography.titleMedium
                    else MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text("Confidence: ${p.confidence()}", style = MaterialTheme.typography.bodyLarge)
            WhyDetails(requireNotNull(p.reasons()).joinToString("\n"), "Why this range?")
        }
        QuietNote("Your chosen target stays unchanged. This range is not a guarantee.")
    }
    val stages =
        remember(goal, hilly) {
            RaceStrategyEngine.create(metres, goal.targetTime()?.getSeconds(), hilly)
        }
    SectionLabel(
        "Your pacing strategy",
        Glyph.RUN,
        ChartHue.VIOLET,
        caption = "Stage by stage, from start to finish",
    )
    Panel {
        CheckRow("Hilly course / uncertain elevation — use effort guidance", hilly) { hilly = it }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        val closingPace = closingPaceForTarget(stages, goal.targetTime()?.getSeconds())
        StageTimeline(
            stages.map { stage ->
                TimelineStage(
                    stageDistanceLabel(stage.from(), stage.to(), imperial, decimal),
                    if (stage.fastPace() != null)
                        stagePaceLabel(
                            requireNotNull(stage.fastPace()),
                            requireNotNull(stage.slowPace()),
                            imperial,
                            formatPaceSeconds,
                        )
                    else if (stage === stages.last() && closingPace != null)
                        "About ${formatPaceSeconds(DisplayUnits.pace(closingPace, imperial))}/" +
                            "${DisplayUnits.distanceUnit(imperial)} finishes on your target"
                    else null,
                    stage.guidance(),
                )
            },
            Discipline.RUNNING,
        )
    }
    val race =
        state.currentPlan?.plan()?.workouts()?.firstOrNull {
            it.category() == org.racedaydreams.domain.WorkoutCategory.RACE &&
                it.date() == raceDate &&
                it.distanceKm() == goal.distance().kilometres()
        }
    // The recording follows this race's own target, so an outdated programme cannot start it.
    val linked = race != null && state.currentPlan?.goalFor(race, state.races) == goal
    if (linked)
        HeroPrimaryAction(Discipline.RUNNING, "Prepare / start race") {
            start(state.currentPlan!!.id(), race!!.id(), hilly)
        }
    else
        QuietNote(
            "This race is not in your programme yet. Update the programme in Your races to link Race Day. You can still record a run from Home."
        )
    // 0.26 Part 9E: the linked race gets the same optional preparation as any planned run. A
    // recorded warm-up jog stays its own activity and never counts toward the race result.
    val preparedRace =
        linked &&
            preparation != null &&
            days >= 0 &&
            state.activities.none { it.plannedWorkoutId() == race!!.id() }
    if (preparedRace)
        RunningPreparationPanel(
            preparation!!,
            race!!,
            goal.distance().kilometres(),
            state.activities,
            state.strengthSessions,
            onGuide = openExercise,
        )
    ActionGroup(null) {
        if (!preparedRace)
            ActionRow("Race warm-up", "A warm-up routine for this distance") {
                routine(
                    org.racedaydreams.domain.support.RunningRoutines.warmup(
                        org.racedaydreams.domain.WorkoutCategory.RACE,
                        goal.distance().kilometres(),
                    )
                )
            }
        ActionRow("Add or view official result", onClick = results)
        allRaces?.let { open ->
            ActionRow("Your races", "Add, edit or reprioritise races", onClick = open)
        }
    }
    if (days in 0L..7L) {
        checklist(goal)
        ExpressiveSection("Remaining taper sessions", Glyph.CALENDAR, ChartHue.BLUE) {
            val taper =
                state.currentPlan?.plan()?.workouts()?.filter {
                    it.date().toEpochDay() >= today.toEpochDay() &&
                        it.date().toEpochDay() < raceDate.toEpochDay()
                }
            if (taper.isNullOrEmpty()) QuietNote("No planned sessions remain before the race.")
            GlossaryLink(
                listOf(org.racedaydreams.domain.presentation.TrainingGlossary.Term.TAPER),
                "What is a taper?",
            )
            taper?.forEach {
                Text(
                    "${dateLabel(it.date())} · ${CalendarData.label(it.category())}",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        ExpressiveSection("Race-week preparation", Glyph.SPARK, ChartHue.TEAL) {
            Text(
                if (days > 3)
                    "The taper prioritises arriving recovered. Avoid adding missed mileage."
                else
                    "Prepare familiar kit, eat normally, hydrate appropriately and check your travel plan. Avoid last-minute experiments.",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
    WhyDetails(
        "Shoes · socks · number · timing chip if used · phone · headphones if allowed · familiar fuel/hydration plan · weather-appropriate kit · travel arrangements. Adapt this checklist to your event.",
        "Race-morning checklist",
    )
}
