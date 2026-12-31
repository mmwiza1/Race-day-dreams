package org.racedaydreams.domain.health

import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.climbing.ClimbingSession
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.time.*
import org.racedaydreams.domain.workouts.ImportedWorkouts

/** What the person may choose to add to Health Connect or Apple Health (0.32). */
enum class HealthExportKind(val label: String) {
    RUN("Runs"),
    STRENGTH("Strength workouts"),
    CLIMB("Bouldering sessions"),
}

/**
 * One finished workout as it may be written: only what was recorded or typed in. Heart rate,
 * calories and routes are never part of it, because the app would have to guess the first two and
 * the third shows where someone lives.
 */
data class HealthExportWorkout(
    val id: String,
    val kind: HealthExportKind,
    val start: Instant,
    val end: Instant,
    val offsetSeconds: Int,
    val distanceMetres: Double? = null,
    val indoor: Boolean = false,
    val typedIn: Boolean = false,
    /** 0.35: runs and stations in one workout. It is written once, as one mixed workout. */
    val mixed: Boolean = false,
) {
    init {
        require(HealthExports.owns(id) && end.isAfter(start))
    }

    /** Changes only when something that is written changes. */
    val fingerprint: String
        get() =
            "$start|$end|$offsetSeconds|${distanceMetres ?: "-"}|$indoor|$typedIn" +
                if (mixed) "|mixed" else ""
}

data class HealthExportRecord(
    val id: String,
    val kind: HealthExportKind,
    val version: Long,
    val fingerprint: String,
    val state: State,
    val updatedAt: Instant,
) {
    enum class State {
        WRITTEN,
        /** Deleted in this app; its copy in the health app still has to go. */
        DELETING,
        REMOVED,
    }
}

/** What this app has added to the health app on this phone. It is not part of a backup. */
interface HealthExportLedger {
    fun records(): List<HealthExportRecord>

    fun save(record: HealthExportRecord)
}

object HealthExports {
    private const val OWN = "rdd:"

    /** Every record this app writes carries an identifier like this, so imports can skip it. */
    fun owns(externalId: String?): Boolean = externalId?.startsWith(OWN) == true

    /** The form published versions already used for recorded runs, so none is written twice. */
    fun runId(provider: String, recordId: String): String =
        if (provider == "rdd") "$OWN$recordId" else "$OWN$provider:$recordId"

    fun strengthId(id: String): String = "${OWN}strength:$id"

    fun climbId(id: String): String = "${OWN}climb:$id"

    /**
     * Runs recorded or typed in here. An imported run is already in the health app, and so is any
     * run a watch recorded at the same time.
     */
    fun runs(activities: List<ActivityRecord>): List<HealthExportWorkout> {
        val (own, others) = activities.partition { isOwn(it) }
        return own.filter { run -> others.none { sameTime(run, it) } }.map { workout(it) }
    }

    fun isOwn(run: ActivityRecord): Boolean =
        run.source().provider() == "manual" ||
            // A route file may come from another app that writes to the health app itself.
            run.source().provider() == "rdd" && !run.source().recordId().startsWith("gpx-")

    fun workout(run: ActivityRecord) =
        HealthExportWorkout(
            runId(run.source().provider(), run.source().recordId()),
            HealthExportKind.RUN,
            run.start(),
            run.end(),
            run.startOffset()?.getTotalSeconds() ?: 0,
            run.distanceMetres()?.takeIf { it > 0 },
            run.environment() != null,
            run.source().provider() == "manual",
        )

    /**
     * One record for each workout. A mixed workout that was also recorded as a run is already in
     * the health app as that run, so it is not written a second time over the same minutes.
     */
    fun strength(
        sessions: List<StrengthSession>,
        runs: List<ActivityRecord> = emptyList(),
    ): List<HealthExportWorkout> =
        sessions
            .filter { it.duration().getSeconds() > 0 }
            // 0.42: it came from the health app, so adding exercises does not make it a new one.
            .filterNot { ImportedWorkouts.owns(it.id()) }
            .filter { session ->
                !mixed(session) ||
                    runs.none { run ->
                        val start = session.startedAt().getEpochSecond()
                        val length = session.duration().getSeconds()
                        val shared =
                            minOf(run.end().getEpochSecond(), start + length) -
                                maxOf(run.start().getEpochSecond(), start)
                        shared * 2 > length
                    }
            }
            .map {
                HealthExportWorkout(
                    strengthId(it.id()),
                    HealthExportKind.STRENGTH,
                    it.startedAt(),
                    after(it.startedAt(), it.duration().getSeconds()),
                    it.offset().getTotalSeconds(),
                    mixed = mixed(it),
                )
            }

    private fun mixed(session: StrengthSession): Boolean =
        session.exercises().any {
            org.racedaydreams.domain.hyrox.RunSegment.matches(it.exercise().id())
        }

    fun climbs(sessions: List<ClimbingSession>): List<HealthExportWorkout> =
        sessions
            .filter { it.durationSeconds > 0 }
            .map {
                HealthExportWorkout(
                    climbId(it.id),
                    HealthExportKind.CLIMB,
                    it.startedAt,
                    after(it.startedAt, it.durationSeconds),
                    it.offset.getTotalSeconds(),
                )
            }

    private fun after(start: Instant, seconds: Long) =
        Instants.ofEpochSecond(start.getEpochSecond() + seconds, start.getNano().toLong())

    private fun sameTime(own: ActivityRecord, other: ActivityRecord): Boolean {
        val shared =
            minOf(own.end().getEpochSecond(), other.end().getEpochSecond()) -
                maxOf(own.start().getEpochSecond(), other.start().getEpochSecond())
        return shared * 2 > own.end().getEpochSecond() - own.start().getEpochSecond()
    }
}
