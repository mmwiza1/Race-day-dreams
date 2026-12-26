package org.racedaydreams.domain.presentation

/** What "Delete all app data" says on both platforms, before and after. */
object DeletionText {
    enum class Platform {
        ANDROID,
        IPHONE,
    }

    const val ACTION = "Delete all app data"
    const val TITLE = "Delete all app data?"
    const val SUMMARY =
        "This empties the app on this phone. It cannot be undone unless you have saved a backup."

    val REMOVED =
        listOf(
            "Your goals, races, running plans, strength programmes and strength goals",
            "Runs, routes, strength, conditioning, HYROX and climbing sessions, and personal bests",
            "Imported runs and health readings, weight and body measurements",
            "Shoes, check-ins, unfinished workouts, drafts, saved workouts and templates",
            "Reminders, colours, widget choices and other settings",
            "Import history and diagnostic reports",
        )

    fun kept(platform: Platform): List<String> {
        val health = if (platform == Platform.IPHONE) "Apple Health" else "Health Connect"
        val others =
            if (platform == Platform.IPHONE) "Everything in Apple Health"
            else "Everything in Health Connect, Samsung Health and other apps"
        return listOf(
            "$others, including workouts this app added there",
            "Backups and files you have saved outside the app",
            "Permissions you gave the app. Change them in your phone's settings or in $health",
        ) +
            if (platform == Platform.ANDROID)
                listOf("Your choice about checking for app updates and using your phone's colours")
            else emptyList()
    }

    const val AFTERWARDS =
        "The app then starts again as if new. Nothing is imported again until you connect your health app yourself."

    const val RECORDING = "Finish or discard the current run first. Nothing was deleted."

    val DONE =
        BackupText.Outcome(
            true,
            "All app data deleted",
            "The app is empty and ready to set up. Your health app, saved backups and phone permissions were not changed.",
        )

    val FAILED =
        BackupText.Outcome(
            false,
            "App data not deleted",
            "Something stopped the app from deleting its data completely. Close and open the app: it finishes the deletion as it starts. If your data is still here, try again.",
        )
}
