package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.time.DayOfWeek

/** 0.41: somewhere the athlete trains, with what is really there. */
data class TrainingPlace(
    val id: String,
    val name: String,
    val kind: Kind,
    val equipment: Set<Equipment>,
) {
    enum class Kind(val label: String) {
        GYM("Gym"),
        HOME("Home"),
        PARK("Park"),
        HOTEL("Hotel"),
        TRAVEL("Travel"),
        OWN("Other place"),
    }

    init {
        GymWorkoutDefinition.requireId(id, "place")
        require(name == name.trim() && name.length in 1..NAME_LENGTH && name.none { it < ' ' }) {
            "Name the place in 1 to $NAME_LENGTH characters."
        }
    }

    companion object {
        const val NAME_LENGTH = 40
        const val LIMIT = 20
    }
}

/**
 * 0.41: what is different about one training day. Null and empty always mean "as the rest of the
 * programme". [equipment] and [placeName] are copies made when the day was planned, so changing a
 * place later never rewrites a programme or its history.
 */
data class TrainingDay(
    val minutes: Int? = null,
    val placeId: String? = null,
    val placeName: String? = null,
    val equipment: Set<Equipment>? = null,
    val favour: Set<BodyArea> = emptySet(),
    val spare: Set<BodyArea> = emptySet(),
    val format: WorkoutFormat? = null,
) {
    init {
        require(minutes == null || minutes in TrainingWeek.MINUTES) { TrainingWeek.MINUTES_WORDS }
        require(
            (placeId == null) == (placeName == null) && (placeId == null || equipment != null)
        ) {
            "A day at a place needs its name and equipment."
        }
        if (placeId != null)
            TrainingPlace(placeId, placeName!!, TrainingPlace.Kind.OWN, equipment!!)
        requireApart(favour, spare)
    }

    fun isEmpty(): Boolean = this == NONE

    fun at(place: TrainingPlace): TrainingDay =
        copy(placeId = place.id, placeName = place.name, equipment = place.equipment)

    companion object {
        val NONE = TrainingDay()
    }
}

/** 0.41: the athlete's own week and wishes. A programme without one means what it always meant. */
data class TrainingWeek(
    val days: Map<DayOfWeek, TrainingDay> = emptyMap(),
    /** Muscles to favour or to spare on every day that does not say otherwise. */
    val favour: Set<BodyArea> = emptySet(),
    val spare: Set<BodyArea> = emptySet(),
    /** Preferred ways to train; empty leaves the choice to the coach. */
    val formats: Set<WorkoutFormat> = emptySet(),
) {
    init {
        requireApart(favour, spare)
        require(days.values.none { it.isEmpty() }) { "Leave out days that are not different." }
    }

    fun isEmpty(): Boolean = this == NONE

    companion object {
        val NONE = TrainingWeek()
        val MINUTES = 10..180
        const val MINUTES_WORDS = "Choose 10 to 180 minutes."
    }
}

private fun requireApart(favour: Set<BodyArea>, spare: Set<BodyArea>) =
    require(favour.none { it in spare }) { "A muscle cannot be both favoured and spared." }
