package org.racedaydreams.domain.journeys

import org.racedaydreams.domain.journeys.DreamJourney.*
import org.racedaydreams.domain.support.DreamCourses
import org.racedaydreams.domain.time.Instant

/**
 * Every rule about journeys, as plain functions over all of them. The storage only keeps results.
 */
object DreamJourneys {
    /**
     * Shares every run out. No metre counts twice: a run belongs first to the journey that was
     * receiving when it started, then to those it was added to, oldest choice first, and each takes
     * only what is left of the run and of its own course.
     */
    fun progress(journeys: List<DreamJourney>, runs: List<JourneyRun>): List<JourneyProgress> {
        val covered = journeys.associate { it.id to 0.0 }.toMutableMap()
        val shares = journeys.associate { it.id to mutableListOf<JourneyShare>() }
        for (run in runs.sortedWith(compareBy({ it.at }, { it.id }))) {
            var left = run.metres
            for (journey in claims(journeys, run)) {
                val before = covered.getValue(journey.id)
                val metres = minOf(left, DreamCourses.METRES - before)
                if (metres <= 0) continue
                shares.getValue(journey.id).add(JourneyShare(run, metres, before))
                covered[journey.id] = before + metres
                left -= metres
            }
        }
        return journeys.map { JourneyProgress(it, shares.getValue(it.id)) }
    }

    private fun claims(journeys: List<DreamJourney>, run: JourneyRun): List<DreamJourney> {
        val wanted = journeys.filter { it.left.none(run.ids::contains) }
        val received = wanted.filter { j -> j.open.any { it.holds(run.at) } }
        val added =
            wanted
                .filter { it !in received }
                .mapNotNull { j ->
                    j.added
                        .filter { it.activityId in run.ids }
                        .minByOrNull { it.at }
                        ?.let { j to it.at }
                }
                .sortedWith(compareBy({ it.second }, { it.first.createdAt }, { it.first.id }))
        return received + added.map { it.first }
    }

    /** Marks a covered course as completed, by the run that reached the finish. */
    fun completed(progress: List<JourneyProgress>): List<DreamJourney> =
        progress.map {
            if (!it.covered || it.journey.status !in listOf(Status.ACTIVE, Status.PAUSED))
                it.journey
            else {
                val last = it.shares.last().run.at
                it.journey.copy(
                    status = Status.COMPLETED,
                    primary = false,
                    // Later runs were never part of it, even if an earlier one is corrected.
                    open =
                        it.journey.open.mapNotNull { window ->
                            when {
                                window.from.isAfter(last) -> null
                                window.to == null || window.to.isAfter(last) ->
                                    window.copy(to = last)
                                else -> window
                            }
                        },
                    completion = Completion(it.shares.first().run.at, last, it.shares.size),
                )
            }
        }

    fun create(
        all: List<DreamJourney>,
        id: String,
        routeId: String,
        now: Instant,
        start: Boolean,
    ): List<DreamJourney> {
        require(all.none { it.id == id }) { "This journey already exists." }
        require(all.size < DreamJourney.MOST) {
            "You have ${DreamJourney.MOST} journeys. Remove one first."
        }
        require(DreamCourses.current().any { it.routeId == routeId }) { "Choose a course." }
        val made = DreamJourney(id, routeId, now, Status.PLANNED)
        return if (start) start(all + made, id, now) else all + made
    }

    /** A started journey receives new runs; the one that did so before keeps what it has. */
    fun start(all: List<DreamJourney>, id: String, now: Instant) =
        change(all, id, now) {
            require(it.status == Status.PLANNED) { "This journey has already started." }
            it.copy(status = Status.ACTIVE, primary = true)
        }

    fun pause(all: List<DreamJourney>, id: String, now: Instant) =
        change(all, id, now) {
            require(it.status == Status.ACTIVE) { "Only a journey in progress can be paused." }
            it.copy(status = Status.PAUSED)
        }

    fun resume(all: List<DreamJourney>, id: String, now: Instant) =
        change(all, id, now) {
            require(it.status == Status.PAUSED) { "This journey is not paused." }
            it.copy(status = Status.ACTIVE, primary = it.primary || all.none { j -> j.primary })
        }

    /** After a correction took distance away from a completed journey. The record of it stays. */
    fun carryOn(all: List<DreamJourney>, id: String, now: Instant) =
        change(all, id, now) {
            require(it.status == Status.COMPLETED) { "This journey is not completed." }
            it.copy(status = Status.ACTIVE, primary = all.none { j -> j.primary })
        }

    fun archive(all: List<DreamJourney>, id: String, now: Instant) =
        change(all, id, now) { it.copy(status = Status.ARCHIVED, primary = false) }

    fun unarchive(all: List<DreamJourney>, id: String, now: Instant) =
        change(all, id, now) {
            require(it.status == Status.ARCHIVED) { "This journey is not archived." }
            it.copy(
                status =
                    when {
                        it.completion != null -> Status.COMPLETED
                        it.open.isEmpty() && it.added.isEmpty() -> Status.PLANNED
                        else -> Status.PAUSED
                    }
            )
        }

    fun primary(all: List<DreamJourney>, id: String, now: Instant) =
        change(all, id, now) { it.copy(primary = true) }

    fun automatic(all: List<DreamJourney>, id: String, now: Instant, value: Boolean) =
        change(all, id, now) { it.copy(automatic = value) }

    fun remove(all: List<DreamJourney>, id: String): List<DreamJourney> = all.filter { it.id != id }

    /**
     * Counts a run here because the athlete said so. Without [move], only what no other journey
     * uses is taken; with it, the run leaves the others first.
     */
    fun include(
        all: List<DreamJourney>,
        id: String,
        run: JourneyRun,
        now: Instant,
        move: Boolean = false,
    ): List<DreamJourney> {
        val from = if (!move) all else all.map { if (it.id == id) it else without(it, run) }
        val next =
            change(from, id, now) {
                require(it.status == Status.ACTIVE || it.status == Status.PAUSED) {
                    "Start this journey before adding runs."
                }
                val clean = it.copy(left = it.left - run.ids)
                if (
                    clean.open.any { w -> w.holds(run.at) } ||
                        clean.added.any { a -> a.activityId in run.ids }
                )
                    clean
                else clean.copy(added = clean.added + Added(run.id, run.at, now))
            }
        return next
    }

    fun exclude(all: List<DreamJourney>, id: String, run: JourneyRun): List<DreamJourney> {
        require(all.any { it.id == id }) { UNKNOWN }
        return all.map { if (it.id == id) without(it, run) else it }
    }

    private fun without(journey: DreamJourney, run: JourneyRun): DreamJourney {
        val added = journey.added.filter { it.activityId !in run.ids }
        return if (journey.open.any { it.holds(run.at) })
            journey.copy(added = added, left = journey.left + run.id)
        else journey.copy(added = added)
    }

    private fun change(
        all: List<DreamJourney>,
        id: String,
        now: Instant,
        edit: (DreamJourney) -> DreamJourney,
    ): List<DreamJourney> {
        val edited =
            edit(all.firstOrNull { it.id == id } ?: throw IllegalArgumentException(UNKNOWN))
        val one =
            all.map {
                when {
                    it.id == id -> edited
                    edited.primary && it.primary -> it.copy(primary = false)
                    else -> it
                }
            }
        // A phone clock that went back must not make two journeys receive the same moment.
        val latest = one.flatMap { it.open }.flatMap { listOfNotNull(it.from, it.to) }.maxOrNull()
        val at = if (latest != null && latest.isAfter(now)) latest else now
        return one.map { settle(it, at) }
    }

    private fun settle(journey: DreamJourney, now: Instant): DreamJourney {
        val last = journey.open.lastOrNull()
        val isOpen = last != null && last.to == null
        return when {
            journey.receiving && !isOpen -> journey.copy(open = journey.open + Window(now, null))
            !journey.receiving && isOpen ->
                journey.copy(open = journey.open.dropLast(1) + last!!.copy(to = now))
            else -> journey
        }
    }

    private const val UNKNOWN = "This journey is no longer here."
}
