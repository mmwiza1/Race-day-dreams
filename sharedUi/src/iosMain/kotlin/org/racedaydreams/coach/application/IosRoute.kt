package org.racedaydreams.coach.application

import org.racedaydreams.domain.settings.ColourDiscipline
import org.racedaydreams.domain.time.LocalDate

/**
 * The five primary iOS tabs. Labels match Android ("Home", not "Today"). Symbols are SF Symbols
 * available from iOS 16, the deployment target; [fallbackSymbol] (iOS 13) is used only if the
 * system cannot supply [symbol].
 */
enum class IosTab(val title: String, val symbol: String, val fallbackSymbol: String) {
    HOME("Home", "house", "house"),
    PLAN("Plan", "list.bullet.rectangle", "list.bullet"),
    CALENDAR("Calendar", "calendar", "calendar"),
    PROGRESS("Progress", "chart.line.uptrend.xyaxis", "chart.bar"),
    STRENGTH("Strength", "dumbbell", "bolt");

    /** The first screen of this tab's navigation stack. */
    val root: IosRoute
        get() =
            when (this) {
                HOME -> IosRoute.Home
                PLAN -> IosRoute.Plan
                CALENDAR -> IosRoute.Calendar()
                PROGRESS -> IosRoute.Progress
                STRENGTH -> IosRoute.StrengthHome
            }

    /** The discipline whose accent tints this tab's navigation bar actions (owner decision 5). */
    val barDiscipline: ColourDiscipline?
        get() = if (this == PROGRESS) ColourDiscipline.PROGRESS else null
}

/** How the native shell shows a route. */
enum class IosPresentation {
    /** The first screen of a tab: selecting the tab shows it. */
    TAB_ROOT,
    /** Pushed onto the current navigation stack, with native Back and swipe-back. */
    PUSH,
    /** The Settings page sheet, with Done and its own navigation stack. */
    SETTINGS_SHEET,
    /** Recording, presented full screen and minimisable while a run is active. */
    FULL_SCREEN,
}

/**
 * One typed destination for every screen the iOS app can show. It replaces the former `ApplePage`
 * enum and its separate argument variables (workout, activity, exercise, date and session IDs), so
 * each screen's arguments travel with its route and stay correct on Back.
 */
sealed class IosRoute(
    val title: String,
    /** The content accent, exactly as the former page used (null keeps the base colours). */
    val discipline: ColourDiscipline?,
    /** The former `ApplePage` value this route replaces, for the route-coverage check. */
    val legacyPage: String,
) {
    open val presentation: IosPresentation
        get() = IosPresentation.PUSH

    // Tab roots.
    data object Home : IosRoute("Home", null, "START") {
        override val presentation = IosPresentation.TAB_ROOT
    }

    data object Plan : IosRoute("Plan", ColourDiscipline.RUNNING, "PLAN") {
        override val presentation = IosPresentation.TAB_ROOT
    }

    /**
     * The calendar. With no arguments it is the Calendar tab's root. With a planned workout or a
     * strength session it is a detail pushed from the screen that opened it (Plan, Home or
     * Strength), so Back returns there instead of leaving the person on another tab.
     */
    data class Calendar(val workoutId: String? = null, val strengthId: String? = null) :
        IosRoute(
            if (workoutId == null && strengthId == null) "Calendar"
            else if (workoutId != null) "Planned workout" else "Strength session",
            null,
            "HISTORY",
        ) {
        override val presentation: IosPresentation
            get() =
                if (workoutId == null && strengthId == null) IosPresentation.TAB_ROOT
                else IosPresentation.PUSH
    }

    /** 0.37 (NAV-03): recorded workouts, pushed from Home and Progress, as on Android. */
    data object ActivityHistory : IosRoute("Activity history", null, "ACTIVITY_HISTORY")

    data object Progress : IosRoute("Progress", ColourDiscipline.PROGRESS, "PROGRESS") {
        override val presentation = IosPresentation.TAB_ROOT
    }

    data object StrengthHome : IosRoute("Strength", ColourDiscipline.STRENGTH, "STRENGTH_HOME") {
        override val presentation = IosPresentation.TAB_ROOT
    }

    // Modal destinations.
    data object Settings : IosRoute("Settings", ColourDiscipline.SETTINGS, "SETTINGS") {
        override val presentation = IosPresentation.SETTINGS_SHEET
    }

    /** 0.31: what the Home Screen widgets show; pushed on the Settings sheet. */
    data object Widgets : IosRoute("Widgets", ColourDiscipline.SETTINGS, "WIDGETS")

    /** [id] is null for the standard setup and empty for a new one. */
    data class WidgetSetup(val id: String?) :
        IosRoute(
            if (id == null) "Standard setup" else "Widget setup",
            ColourDiscipline.SETTINGS,
            "WIDGET_SETUP",
        )

    data class Recording(
        val workoutId: String? = null,
        val raceVersion: String? = null,
        val hilly: Boolean = false,
    ) : IosRoute("Record", ColourDiscipline.RUNNING, "RECORD") {
        override val presentation = IosPresentation.FULL_SCREEN
    }

    // Running.
    /** 0.35.1: the goal steps, opened from the screen that asked for them. */
    data object Goals : IosRoute("Goal and routine", ColourDiscipline.RUNNING, "GOALS")

    data object Weekly : IosRoute("Weekly review", ColourDiscipline.RUNNING, "WEEKLY")

    data object Baseline : IosRoute("Baseline", ColourDiscipline.RUNNING, "BASELINE")

    data object ManualBaseline :
        IosRoute("Enter a baseline", ColourDiscipline.RUNNING, "MANUAL_BASELINE")

    data object Assessment : IosRoute("Assessment run", ColourDiscipline.RUNNING, "ASSESSMENT")

    data object Race : IosRoute("Race day", ColourDiscipline.RUNNING, "RACE")

    /** 0.30: Race Day for one chosen race. */
    data class RaceDay(val raceId: String) :
        IosRoute("Race day", ColourDiscipline.RUNNING, "RACE_DAY")

    /** 0.30: how the runner feels, and changes for the next day or two. */
    data object CheckIn : IosRoute("Check in", ColourDiscipline.RUNNING, "CHECK_IN")

    /** 0.30: the race season. */
    data object Races : IosRoute("Your races", ColourDiscipline.RUNNING, "RACES")

    data object RunningTrends :
        IosRoute("Training trends", ColourDiscipline.PROGRESS, "RUNNING_TRENDS")

    data object Results : IosRoute("Race results", ColourDiscipline.PROGRESS, "RESULTS")

    data object Routines : IosRoute("Warm-ups and mobility", null, "ROUTINES")

    data class Routine(val routineId: String?) : IosRoute("Routine", null, "ROUTINE")

    data class Activity(val activityId: String) :
        IosRoute("Activity", ColourDiscipline.RUNNING, "ACTIVITY")

    // Strength.
    /** Gym Now; with a [date], the dated (planned or historical) strength session. */
    data class Gym(val date: LocalDate? = null, val builder: Boolean = false) :
        IosRoute(
            if (date == null) "Gym now" else "Strength session",
            ColourDiscipline.STRENGTH,
            if (date == null) "GYM" else "DATED_GYM",
        )

    data object TrainingRecovery : IosRoute("Recovery and balance", null, "TRAINING_RECOVERY")

    data class RecoveryPreview(val draftId: String) :
        IosRoute("Programme preview", null, "RECOVERY_PREVIEW")

    data object Programmes :
        IosRoute("Strength programmes", ColourDiscipline.STRENGTH, "PROGRAMMES")

    data object Exercises : IosRoute("Exercises", ColourDiscipline.STRENGTH, "EXERCISES")

    data object StrengthHistory :
        IosRoute("Strength history", ColourDiscipline.STRENGTH, "STRENGTH_HISTORY")

    data object StrengthAnalytics :
        IosRoute("Strength trends", ColourDiscipline.STRENGTH, "STRENGTH_ANALYTICS")

    data class StrengthRecord(val activityId: String) :
        IosRoute("Strength workout", ColourDiscipline.STRENGTH, "STRENGTH_RECORD")

    data object Achievements : IosRoute("Milestones", null, "ACHIEVEMENTS")

    /** 0.25 Part 8F.4: one exercise opened on its Progress tab; no former page. */
    data class ExerciseProgress(val exerciseId: String, val section: String = "Progress") :
        IosRoute("Exercise", ColourDiscipline.STRENGTH, "EXERCISE_PROGRESS")

    /** 0.24 Part 7D: strength personal bests (Android parity); no former page. */
    data object StrengthRecords :
        IosRoute("PBs & progression", ColourDiscipline.STRENGTH, "STRENGTH_RECORDS")

    /** 0.25 Part 8G.2 (F25-20): self-reported historical PBs (Android parity); no former page. */
    data object StrengthHistoricalPbs :
        IosRoute("Historical PBs", ColourDiscipline.STRENGTH, "STRENGTH_HISTORICAL_PBS")

    /**
     * 0.24 Part 7D: log a past strength workout, or edit one when [activityId] is set (Android
     * parity); no former page.
     */
    data class StrengthLog(val activityId: String? = null, val plannedDate: LocalDate? = null) :
        IosRoute(
            if (activityId == null) "Log a past workout" else "Edit workout",
            ColourDiscipline.STRENGTH,
            "STRENGTH_LOG",
        )

    /** 0.33: strength goals, one goal, and the form that creates, edits or replaces one. */
    data object StrengthGoals : IosRoute("Your goals", ColourDiscipline.STRENGTH, "STRENGTH_GOALS")

    data class StrengthGoal(val goalId: String) :
        IosRoute("Goal", ColourDiscipline.STRENGTH, "STRENGTH_GOAL")

    data class StrengthGoalForm(val goalId: String? = null, val replaces: String? = null) :
        IosRoute(
            if (goalId != null) "Edit goal"
            else if (replaces != null) "Replace goal" else "New goal",
            ColourDiscipline.STRENGTH,
            "STRENGTH_GOAL_FORM",
        )

    // Bouldering.
    data object Bouldering : IosRoute("Bouldering", ColourDiscipline.BOULDERING, "BOULDERING")

    /** 0.30: problems followed across sessions. */
    data object ClimbingProjects :
        IosRoute("Projects", ColourDiscipline.BOULDERING, "CLIMBING_PROJECTS")

    data class ClimbingProject(val projectId: String) :
        IosRoute("Project", ColourDiscipline.BOULDERING, "CLIMBING_PROJECT")

    data object BoulderingSession :
        IosRoute("Bouldering session", ColourDiscipline.BOULDERING, "BOULDERING_SESSION")

    data object BoulderingReview :
        IosRoute("Review session", ColourDiscipline.BOULDERING, "BOULDERING_REVIEW")

    data class BoulderingDetail(val sessionId: String) :
        IosRoute("Bouldering session", ColourDiscipline.BOULDERING, "BOULDERING_DETAIL")

    data object BoulderingHistory :
        IosRoute("Bouldering history", ColourDiscipline.BOULDERING, "BOULDERING_HISTORY")

    // Settings pages, pushed inside the Settings sheet.
    data object Body : IosRoute("Body measurements", null, "BODY")

    /** 0.44: virtual journeys, and one of them. */
    data object Journeys : IosRoute("Virtual journeys", ColourDiscipline.RUNNING, "JOURNEYS")

    data class Journey(val journeyId: String) :
        IosRoute("Journey", ColourDiscipline.RUNNING, "JOURNEY")

    data object Shoes : IosRoute("Your shoes", null, "SHOES")

    // 0.32: Progress > Health and recovery.
    data object Health :
        IosRoute("Health and recovery", ColourDiscipline.PROGRESS, "HEALTH_OVERVIEW")

    data class HealthDetail(val measure: org.racedaydreams.domain.health.HealthMeasure) :
        IosRoute(measure.label, ColourDiscipline.PROGRESS, "HEALTH_DETAIL")

    companion object {
        /**
         * Every former `ApplePage` value, so a test can prove each still has a route. Kept as text
         * because the enum itself no longer exists.
         */
        val legacyPages =
            listOf(
                "START",
                "RECORD",
                "HISTORY",
                "PLAN",
                "WEEKLY",
                "BASELINE",
                "MANUAL_BASELINE",
                "ASSESSMENT",
                "BODY",
                "GYM",
                "DATED_GYM",
                "TRAINING_RECOVERY",
                "RECOVERY_PREVIEW",
                "PROGRAMMES",
                "EXERCISES",
                "STRENGTH_HISTORY",
                "STRENGTH_ANALYTICS",
                "ACHIEVEMENTS",
                "PROGRESS",
                "STRENGTH_HOME",
                "BOULDERING",
                "BOULDERING_SESSION",
                "BOULDERING_REVIEW",
                "BOULDERING_DETAIL",
                "BOULDERING_HISTORY",
                "RUNNING_TRENDS",
                "RACE",
                "ROUTINE",
                "ROUTINES",
                "RESULTS",
                "STRENGTH_RECORD",
                // 0.24 Part 7D additions, with no former page.
                "STRENGTH_RECORDS",
                "STRENGTH_LOG",
                // 0.25 Part 8F.4 addition, with no former page.
                "EXERCISE_PROGRESS",
                // 0.25 Part 8G.2 addition, with no former page.
                "STRENGTH_HISTORICAL_PBS",
                "ACTIVITY",
                "SETTINGS",
                "SHOES",
                // 0.30 additions, with no former page.
                "RACE_DAY",
                "RACES",
                "CHECK_IN",
                "CLIMBING_PROJECTS",
                "CLIMBING_PROJECT",
                // 0.31 additions, with no former page.
                "WIDGETS",
                "WIDGET_SETUP",
                // 0.32 additions, with no former page.
                "HEALTH_OVERVIEW",
                "HEALTH_DETAIL",
                // 0.33 additions, with no former page.
                "STRENGTH_GOALS",
                "STRENGTH_GOAL",
                "STRENGTH_GOAL_FORM",
                // 0.35.1 additions, with no former page.
                "GOALS",
                // 0.37 additions, with no former page.
                "ACTIVITY_HISTORY",
                // 0.44 additions, with no former page.
                "JOURNEYS",
                "JOURNEY",
            )

        /** One representative route per former page (arguments are sample values). */
        fun samples(date: LocalDate): List<IosRoute> =
            listOf(
                Home,
                Goals,
                Recording(),
                Calendar(),
                ActivityHistory,
                Plan,
                Weekly,
                Baseline,
                ManualBaseline,
                Assessment,
                Body,
                Gym(),
                Gym(date),
                TrainingRecovery,
                RecoveryPreview("draft"),
                Programmes,
                Exercises,
                StrengthHistory,
                StrengthAnalytics,
                Achievements,
                Progress,
                StrengthHome,
                Bouldering,
                BoulderingSession,
                BoulderingReview,
                BoulderingDetail("session"),
                BoulderingHistory,
                RunningTrends,
                Race,
                Routine("routine"),
                Routines,
                Results,
                StrengthRecord("workout"),
                StrengthRecords,
                StrengthHistoricalPbs,
                StrengthLog(),
                ExerciseProgress("exercise"),
                Activity("run"),
                Settings,
                Shoes,
                RaceDay("race"),
                Races,
                CheckIn,
                ClimbingProjects,
                ClimbingProject("project"),
                Widgets,
                WidgetSetup("setup"),
                Health,
                HealthDetail(org.racedaydreams.domain.health.HealthMeasure.SLEEP_MINUTES),
                StrengthGoals,
                StrengthGoal("goal"),
                StrengthGoalForm(),
                Journeys,
                Journey("journey"),
            )
    }
}
