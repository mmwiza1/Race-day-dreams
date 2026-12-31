package org.racedaydreams.coach

import org.racedaydreams.domain.health.HealthMeasure

/**
 * The name in Android's top bar for each page below the five tabs, in the iPhone app's words
 * (NAV-02). Keys are the navigation patterns; `PageTitleTest` fails when a page is added without a
 * name.
 */
private val pageTitles =
    mapOf(
        "welcome" to APP_NAME,
        "settings" to "Settings",
        "settings/storage" to "Stored recordings",
        "settings/widgets" to "Widgets",
        "settings/widgets/standard" to "Standard setup",
        "settings/widgets/{id}" to "Widget setup",
        // Running
        "goals" to "Goal and routine",
        "running-plan" to "Running plan",
        "workout/{id}" to "Workout",
        "activity/{id}" to "Activity",
        "history?kind={kind}" to "Activity history",
        "weekly" to "Weekly review",
        "baseline" to "Baseline",
        "manual" to "Enter a baseline",
        "assessment" to "Assessment run",
        "check-in" to "Check in",
        "run-now" to "Run now",
        "record-run" to "Record",
        "spontaneous-run" to "Record",
        "execute/{version}/{workout}" to "Record",
        "race-run/{version}/{workout}/{hilly}" to "Record",
        "races" to "Your races",
        "race?id={id}" to "Race day",
        "shoes" to "Your shoes",
        "journeys" to "Virtual journeys",
        "journey/{id}" to "Journey",
        "routines" to "Warm-ups and mobility",
        "routine/{id}?related={related}" to "Routine",
        // Progress
        "progress/pbs" to "Race results",
        "progress/trends" to "Training trends",
        "progress/weight" to "Body weight",
        "progress/body" to "Body measurements",
        "progress/health" to "Health and recovery",
        "achievements" to "Milestones",
        // Strength
        "gym" to "Strength programmes",
        "gym-programme-builder" to "Build a programme",
        "gym-programme-templates" to "Programme templates",
        "gym-programme-change" to "Change future workouts",
        "gym-programme-weeks" to "A few different weeks",
        "gym-programme-review/{draftId}" to "Programme preview",
        "gym-now" to "Gym now",
        "gym-workout" to "Workout",
        "gym-workout-builder" to "Build a workout",
        "gym/session/{id}" to "Strength workout",
        "exercises" to "Exercises",
        "exercise/{id}?section={section}" to "Exercise",
        "strength-custom-exercise" to "Your own exercise",
        "strength/log" to "Log a past workout",
        "strength/source/{id}" to "Strength workout",
        "strength/analytics" to "Strength trends",
        "strength/pbs" to "PBs & progression",
        "strength/pbs/history" to "Historical PBs",
        "strength/recovery" to "Recovery and balance",
        "strength/goals" to "Your goals",
        "strength/goal/{id}" to "Goal",
        "strength/goal-form?id={id}&replaces={replaces}" to "Goal",
        // Bouldering
        "bouldering" to "Bouldering",
        "bouldering/projects" to "Projects",
        "bouldering/project/{id}" to "Project",
        "bouldering/session" to "Bouldering session",
        "bouldering/detail/{id}" to "Bouldering session",
        "bouldering/review" to "Review session",
        "bouldering/history" to "Bouldering history",
    )

const val APP_NAME = "Race Day Dreams"

/** The page's name, or null for the tabs, which keep the app's name above their own heading. */
fun pageTitle(route: String?, measure: String? = null): String? =
    if (route == "progress/health/{measure}")
        HealthMeasure.entries.firstOrNull { it.name == measure }?.label ?: "Health and recovery"
    else pageTitles[route]
