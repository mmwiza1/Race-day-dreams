package org.racedaydreams.storage

import kotlinx.serialization.json.*
import org.racedaydreams.domain.journeys.*
import org.racedaydreams.domain.journeys.DreamJourney.*
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.Instants
import org.racedaydreams.storage.GymStoredJson.array
import org.racedaydreams.storage.GymStoredJson.bool
import org.racedaydreams.storage.GymStoredJson.child
import org.racedaydreams.storage.GymStoredJson.choice
import org.racedaydreams.storage.GymStoredJson.fields
import org.racedaydreams.storage.GymStoredJson.integer
import org.racedaydreams.storage.GymStoredJson.row
import org.racedaydreams.storage.GymStoredJson.text
import org.racedaydreams.storage.GymStoredJson.version

/**
 * Virtual journeys (schema 29). Only the athlete's choices are kept; how far a journey is comes
 * from the runs each time it is read. It reads runs and never writes one.
 */
class SqliteDreamJourneys(private val database: SqlDatabase, private val now: () -> Instant) {
    private val activities = SqliteActivities(database, now)

    fun all(): List<DreamJourney> =
        database
            .query("SELECT payload FROM dream_journeys ORDER BY rowid")
            .map { DreamJourneysJson.journey(GymStoredJson.read(it[0].sqlText())) }
            .sortedWith(compareBy({ it.createdAt }, { it.id }))

    /** Every journey with its present distance. A course that is now covered is completed here. */
    fun progress(): List<JourneyProgress> = database.transaction { settled(all()) }

    fun create(id: String, routeId: String, start: Boolean) = change {
        DreamJourneys.create(it, id, routeId, now(), start)
    }

    fun start(id: String) = change { DreamJourneys.start(it, id, now()) }

    fun pause(id: String) = change { DreamJourneys.pause(it, id, now()) }

    fun resume(id: String) = change { DreamJourneys.resume(it, id, now()) }

    fun carryOn(id: String) = change { DreamJourneys.carryOn(it, id, now()) }

    fun archive(id: String) = change { DreamJourneys.archive(it, id, now()) }

    fun unarchive(id: String) = change { DreamJourneys.unarchive(it, id, now()) }

    fun primary(id: String) = change { DreamJourneys.primary(it, id, now()) }

    fun automatic(id: String, value: Boolean) = change {
        DreamJourneys.automatic(it, id, now(), value)
    }

    /** Only the journey goes. Its runs are training records and stay. */
    fun remove(id: String) = change { DreamJourneys.remove(it, id) }

    fun include(id: String, activityId: String, move: Boolean): List<JourneyProgress> =
        database.transaction {
            val run = run(activityId)
            val all = all()
            val before = settled(all, run).first { it.journey.id == id }
            val next = DreamJourneys.include(all, id, run, now(), move)
            write(all, next)
            val after = settled(next, run)
            val share = after.first { it.journey.id == id }.shares.any { it.run.id == run.id }
            require(share) {
                if (before.covered) "This course is already covered."
                else "Another journey already uses all of this run."
            }
            after
        }

    fun exclude(id: String, activityId: String) = change {
        DreamJourneys.exclude(it, id, run(activityId))
    }

    /** Runs that could still be added, newest first: their own distance, and what is left of it. */
    fun available(id: String, limit: Int): List<Available> =
        database.transaction {
            val runs = JourneyEligibility.runs(activities.activitySummaries())
            val progress = DreamJourneys.progress(all(), runs)
            val here = progress.first { it.journey.id == id }.shares.map { it.run.id }.toSet()
            val used =
                progress
                    .flatMap { one -> one.shares.map { Triple(it.run.id, it.metres, one) } }
                    .groupBy { it.first }
            runs
                .filter { it.id !in here }
                .sortedWith(compareByDescending<JourneyRun> { it.at }.thenBy { it.id })
                .take(limit)
                .map { run ->
                    val taken = used[run.id].orEmpty()
                    Available(
                        run,
                        (run.metres - taken.sumOf { it.second }).coerceAtLeast(0.0),
                        taken.map { it.third.course.name },
                    )
                }
        }

    data class Available(val run: JourneyRun, val left: Double, val usedBy: List<String>)

    /** Whether a run that starts now goes to a journey, and from where on its course. */
    fun receiving(): JourneyProgress? =
        if (all().none { it.primary }) null
        else
            progress().firstOrNull {
                it.journey.open.lastOrNull()?.let { window -> window.to == null } == true
            }

    fun replaceFromBackup(journeys: List<DreamJourney>) =
        database.transaction {
            database.execute("DELETE FROM dream_journeys")
            journeys.forEach(::write)
        }

    private fun change(edit: (List<DreamJourney>) -> List<DreamJourney>): List<JourneyProgress> =
        database.transaction {
            val before = all()
            val after = edit(before)
            write(before, after)
            settled(after)
        }

    private fun settled(all: List<DreamJourney>, also: JourneyRun? = null): List<JourneyProgress> {
        if (all.isEmpty()) return emptyList()
        val runs = runs(all, also)
        val progress = DreamJourneys.progress(all, runs)
        val next = DreamJourneys.completed(progress)
        if (next == all) return progress
        write(all, next)
        return DreamJourneys.progress(next, runs)
    }

    /** Only the part of the history that a journey can use, with room for a run's duplicates. */
    private fun runs(all: List<DreamJourney>, also: JourneyRun?): List<JourneyRun> {
        val from =
            (all.flatMap { j -> j.open.map { it.from } + j.added.map { it.runAt } } +
                    listOfNotNull(also?.at))
                .minOrNull() ?: return emptyList()
        return JourneyEligibility.runs(
            activities.activitySummariesFrom(
                dayBefore(from),
                all.flatMap { j -> j.added.map { it.activityId } }.toSet(),
            )
        )
    }

    private fun dayBefore(at: Instant) = Instants.ofEpochSecond(at.getEpochSecond() - DAY)

    private fun run(activityId: String): JourneyRun {
        val activity =
            requireNotNull(activities.activitySummary(activityId)) { "This run is unavailable." }
        return requireNotNull(
            JourneyEligibility.runs(
                    activities.activitySummariesFrom(
                        dayBefore(activity.start()),
                        emptySet(),
                        activity.end(),
                    )
                )
                .firstOrNull { activityId in it.ids }
        ) {
            "This run has no measured distance, so it cannot count."
        }
    }

    private fun write(before: List<DreamJourney>, after: List<DreamJourney>) {
        for (gone in before.map { it.id } - after.map { it.id }.toSet()) database.execute(
            "DELETE FROM dream_journeys WHERE id=?",
            listOf(SqlValue.Text(gone)),
        )
        for (journey in after) if (journey !in before) write(journey)
    }

    private fun write(journey: DreamJourney) =
        database.execute(
            "INSERT OR REPLACE INTO dream_journeys(id,payload) VALUES(?,?)",
            listOf(
                SqlValue.Text(journey.id),
                SqlValue.Text(GymStoredJson.write(DreamJourneysJson.journey(journey))),
            ),
        )

    private companion object {
        const val DAY = 86_400L
    }
}

/** The stored journey, and the backup "dreamJourneys" section (root 22+). */
object DreamJourneysJson {
    /** A backup made before 0.44 has none. A run it no longer holds is simply not counted. */
    fun decode(input: JsonObject?): List<DreamJourney> {
        if (input == null) return emptyList()
        fields(input, "version", "journeys")
        version(input, 1)
        val all = array(input, "journeys", DreamJourney.MOST).map { journey(row(it)) }
        require(all.map { it.id }.toSet().size == all.size) { "Duplicate journey." }
        require(all.count { it.primary } <= 1) { "Two main journeys." }
        require(all.count { it.open.lastOrNull()?.let { w -> w.to == null } == true } <= 1) {
            "Two journeys receive runs."
        }
        return all
    }

    fun element(journeys: List<DreamJourney>): JsonObject =
        buildJsonObject {
                put("version", 1)
                put("journeys", buildJsonArray { journeys.forEach { add(journey(it)) } })
            }
            .also { decode(it) }

    internal fun journey(value: DreamJourney): JsonObject = buildJsonObject {
        put("version", 1)
        put("id", value.id)
        put("route", value.routeId)
        put("createdAt", value.createdAt.toString())
        put("status", value.status.name)
        put("primary", value.primary)
        put("automatic", value.automatic)
        put(
            "open",
            buildJsonArray {
                for (window in value.open) addJsonObject {
                    put("from", window.from.toString())
                    window.to?.let { put("to", it.toString()) }
                }
            },
        )
        put(
            "added",
            buildJsonArray {
                for (one in value.added) addJsonObject {
                    put("activity", one.activityId)
                    put("runAt", one.runAt.toString())
                    put("at", one.at.toString())
                }
            },
        )
        put("left", buildJsonArray { value.left.sorted().forEach { add(it) } })
        value.completion?.let {
            putJsonObject("completion") {
                put("firstRun", it.firstRun.toString())
                put("lastRun", it.lastRun.toString())
                put("runs", it.runs)
            }
        }
    }

    internal fun journey(value: JsonObject): DreamJourney {
        WorkoutStructureJson.fieldsWith(
            value,
            setOf("completion"),
            "version",
            "id",
            "route",
            "createdAt",
            "status",
            "primary",
            "automatic",
            "open",
            "added",
            "left",
        )
        version(value, 1)
        return DreamJourney(
            text(value, "id", 256),
            text(value, "route", 64),
            instant(value, "createdAt"),
            choice(value, "status"),
            bool(value, "primary"),
            bool(value, "automatic"),
            array(value, "open", DreamJourney.MOST_RUNS).map {
                val window = row(it)
                WorkoutStructureJson.fieldsWith(window, setOf("to"), "from")
                Window(instant(window, "from"), if ("to" in window) instant(window, "to") else null)
            },
            array(value, "added", DreamJourney.MOST_RUNS).map {
                val one = row(it)
                fields(one, "activity", "runAt", "at")
                Added(text(one, "activity", 256), instant(one, "runAt"), instant(one, "at"))
            },
            array(value, "left", DreamJourney.MOST_RUNS)
                .map { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content }
                .map { requireNotNull(it) { "Invalid journey run." } }
                .toSet(),
            if ("completion" !in value) null
            else
                child(value, "completion").let {
                    fields(it, "firstRun", "lastRun", "runs")
                    Completion(instant(it, "firstRun"), instant(it, "lastRun"), integer(it, "runs"))
                },
        )
    }

    private fun instant(value: JsonObject, key: String): Instant =
        StoredInstant.parse(text(value, key, 64))
}
