package org.racedaydreams.storage

import org.racedaydreams.domain.presentation.UnfinishedWork

/**
 * 0.29 UX26-005: one read-only view over the recovery state each discipline already keeps. It adds
 * no second recovery system: saving, resuming and discarding stay on each discipline's own screen,
 * so an item disappears here as soon as its owner clears it.
 */
class SqliteUnfinishedWork(database: SqlDatabase, private val recordingNow: () -> Boolean) {
    private val recordings = SqliteRecordingStaging(database)
    private val gym = SqliteGymExecutionRecords(database)
    private val climbing = SqliteClimbing(database)

    /** Run, then strength, then bouldering: a fixed order, whichever was started first. */
    fun read(): List<UnfinishedWork> = buildList {
        recordings.unfinished()?.let {
            add(
                UnfinishedWork(
                    UnfinishedWork.Kind.RUN,
                    it.start,
                    ((it.lastMono - it.startedMono).coerceAtLeast(0)) / 1000,
                    live = recordingNow(),
                )
            )
        }
        val workouts = gym.unfinished()
        workouts.firstOrNull()?.let {
            add(
                UnfinishedWork(
                    UnfinishedWork.Kind.STRENGTH,
                    requireNotNull(it.startedAt()),
                    it.activeMillis() / 1000,
                    title = it.title()?.takeIf(String::isNotBlank),
                    items = workouts.sumOf { row -> row.actualSetCount() },
                )
            )
        }
        climbing.draft()?.let {
            add(
                UnfinishedWork(
                    UnfinishedWork.Kind.BOULDERING,
                    it.startedAt,
                    it.durationSeconds,
                    items = it.problems.size,
                )
            )
        }
    }
}
