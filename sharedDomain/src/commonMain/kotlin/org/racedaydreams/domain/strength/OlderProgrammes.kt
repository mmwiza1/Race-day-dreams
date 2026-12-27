package org.racedaydreams.domain.strength

import org.racedaydreams.domain.isJavaBlank

/**
 * 0.36: six-week blocks made before there was one programme type, carried into [StrengthProgramme].
 *
 * Nothing is generated or adjusted. Session identities, dates, titles, exercises, sets,
 * repetitions, effort, rest and load references are copied. The original versions stay stored, so
 * anything the current type has no place for can still be read there.
 */
object OlderProgrammes {
    /** Marks a converted programme and its workouts; the rest is the older identity. */
    const val PREFIX = "converted:"

    fun convertedId(olderId: String): String = PREFIX + olderId

    /** The block a converted programme came from, or null for any other programme. */
    fun olderId(programmeId: String): String? =
        programmeId.takeIf { it.startsWith(PREFIX) }?.removePrefix(PREFIX)

    /**
     * True when a workout linked to [versionKey] ("id:v3") belongs to this programme, up to
     * [revision]. Work done before the conversion is linked to the older block and still counts.
     */
    fun counts(versionKey: String, programmeId: String, revision: Int): Boolean {
        fun version(id: String) =
            versionKey.takeIf { it.startsWith("$id:v") }?.removePrefix("$id:v")?.toIntOrNull()
        version(programmeId)?.let {
            return it in 1..revision
        }
        return olderId(programmeId)?.let(::version)?.let { it >= 1 } == true
    }

    /**
     * The same block as a [StrengthProgramme]. Null when every session was skipped, because there
     * is nothing left to train. Throws when something cannot be carried over exactly.
     */
    fun convert(
        older: GymProgramme,
        custom: Map<String, StrengthExercise> = emptyMap(),
    ): StrengthProgramme? {
        if (older.sessions().isEmpty()) return null
        val settings = older.settings()
        val id = convertedId(older.id())
        val days = older.end().toEpochDay() - older.start().toEpochDay() + 1
        val workouts =
            older
                .sessions()
                .sortedBy { it.date().toEpochDay() }
                .map { session ->
                    val slots =
                        session.exercises().mapIndexed { index, prescription ->
                            val exercise =
                                ExerciseCatalog.definition(prescription.exerciseId())?.exercise()
                                    ?: custom[prescription.exerciseId()]
                            require(
                                exercise != null && exercise.id() == prescription.exerciseId()
                            ) {
                                "The preserved exercise definition is unavailable."
                            }
                            GymWorkoutAdapter.prescribedSlot(
                                "slot-$index",
                                exercise,
                                prescription,
                                settings.effort(),
                            )
                        }
                    StrengthProgramme.Workout(
                        session.id(),
                        session.date(),
                        StrengthWorkoutBudget.workoutMinutes(slots),
                        GymWorkoutDefinition(
                            PREFIX + session.id(),
                            1,
                            older.createdAt(),
                            session.title(),
                            slots,
                        ),
                        notes(session, slots),
                    )
                }
        return StrengthProgramme(
            id,
            1,
            0,
            older.createdAt(),
            "Six-week strength block",
            StrengthProgramme.Origin.GENERATED,
            null,
            StrengthProgramme.Settings(
                settings.goal(),
                settings.priority(),
                settings.experience(),
                settings.days(),
                settings.frequency(),
                settings.minutes(),
                GymNowWorkouts.capabilities(settings.equipment()),
            ),
            listOf(
                StrengthProgramme.Block(
                    "$id-block-0",
                    StrengthProgramme.Phase.DEVELOPMENT,
                    "Strength block",
                    older.start(),
                    ((days + 6) / 7).toInt(),
                    workouts,
                    "Your original block, with every session as you left it.",
                )
            ),
            older.start(),
            older.reason().takeUnless(::isJavaBlank)?.take(2000) ?: "Your original block.",
            older.tradeoffs().filterNot(::isJavaBlank).take(100).map { it.take(2000) },
        )
    }

    /** The session's explanation, then the advice for each exercise, once if it is the same. */
    private fun notes(
        session: GymProgramme.Session,
        slots: List<GymWorkoutDefinition.Slot>,
    ): String? {
        val intents = session.exercises().map { it.intent().trim() }
        val advice =
            if (intents.distinct().size == 1) intents.first()
            else
                intents
                    .withIndex()
                    .filter { it.value.isNotEmpty() }
                    .groupBy({ it.value }, { slots[it.index].exercise().name() })
                    .entries
                    .joinToString(" ") { (text, names) -> "${names.joinToString(", ")}: $text" }
        val whole = listOf(session.explanation().trim(), advice).filter { it.isNotEmpty() }
        return whole.joinToString(" ").takeIf { it.isNotEmpty() }?.take(2000)
    }
}
