package org.racedaydreams.coach.strength

import kotlin.math.abs
import org.racedaydreams.coach.CoachUiState
import org.racedaydreams.domain.hyrox.RunSegment
import org.racedaydreams.domain.strength.GymWorkoutDefinition
import org.racedaydreams.domain.strength.StrengthProgramme
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.LocalDate

/** 0.42: workouts that can remind the athlete what was in a past one. */
object HistoricalStarts {
    enum class From(val label: String) {
        PLANNED("Planned"),
        SAVED("Saved workout"),
        EARLIER("Done before"),
    }

    data class Start(val from: From, val date: LocalDate?, val definition: GymWorkoutDefinition)

    /** The plan nearest to [day] first, then saved workouts, then what was done lately. */
    fun of(
        day: LocalDate,
        programme: StrengthProgramme?,
        favourites: List<GymWorkoutDefinition>,
        earlier: List<StrengthSession>,
        except: String?,
    ): List<Start> {
        val planned =
            programme
                ?.workouts()
                .orEmpty()
                .filter { abs(it.date().toEpochDay() - day.toEpochDay()) <= NEAR_DAYS }
                .sortedBy { abs(it.date().toEpochDay() - day.toEpochDay()) }
                .map { Start(From.PLANNED, it.date(), it.definition()) }
        val done =
            earlier
                .filter { it.id() != except && it.exercises().isNotEmpty() }
                .take(EARLIER)
                .map { session ->
                    Start(
                        From.EARLIER,
                        CalendarDates.atOffset(session.startedAt(), session.offset()),
                        outline(session),
                    )
                }
        return planned + favourites.map { Start(From.SAVED, null, it) } + done
    }

    /** Only which exercises there were: another day's results are never suggested as today's. */
    private fun outline(session: StrengthSession): GymWorkoutDefinition {
        val exercises = session.exercises().map { it.exercise() }.distinctBy { it.id() }
        val names = exercises.filterNot { RunSegment.matches(it.id()) }.map { it.name() }
        return GymWorkoutDefinition(
            "earlier-${session.id()}".take(120),
            1,
            session.startedAt(),
            names.take(3).joinToString(", ").ifEmpty { "Workout" }.take(120),
            exercises.mapIndexed { i, e -> GymWorkoutDefinition.Slot("earlier-$i", e, null, null) },
        )
    }

    private const val NEAR_DAYS = 7L
    private const val EARLIER = 10
}

/** Reminders for a past workout on [day]; [id] is the workout being corrected, if any. */
fun CoachUiState.historicalStarts(day: LocalDate, id: String?): List<HistoricalStarts.Start> =
    HistoricalStarts.of(day, gymProgramme, savedWorkouts, strengthSessions, id)
