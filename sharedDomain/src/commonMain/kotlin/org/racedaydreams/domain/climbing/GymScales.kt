package org.racedaydreams.domain.climbing

/** Colours a gym grade can carry. The grade's name is always shown too, never colour alone. */
enum class GymColour(val label: String) {
    WHITE("White"),
    YELLOW("Yellow"),
    ORANGE("Orange"),
    RED("Red"),
    PINK("Pink"),
    PURPLE("Purple"),
    BLUE("Blue"),
    TURQUOISE("Turquoise"),
    GREEN("Green"),
    BROWN("Brown"),
    GREY("Grey"),
    BLACK("Black"),
}

/** One grade of a gym's own scale. [id] never changes, so it can be renamed or recoloured. */
data class GymGrade(val id: String, val name: String, val colour: GymColour? = null) {
    init {
        require(id.isNotBlank() && id.length <= GymScale.MAX_ID) { "A grade needs an identity." }
        require(name.isNotBlank() && name.length <= MAX_NAME) {
            "Name each grade, in up to $MAX_NAME characters."
        }
    }

    companion object {
        const val MAX_NAME = 24
    }
}

/**
 * 0.31: a gym's own grades or circuits, in the climber's own order. They belong to this gym only:
 * they are never converted to V-scale or Fontainebleau, or compared with another gym's.
 */
data class GymScale(
    val id: String,
    val name: String,
    /** Easiest first. */
    val grades: List<GymGrade>,
) {
    init {
        require(id.isNotBlank() && id.length <= MAX_ID) { "A scale needs an identity." }
        require(name.isNotBlank() && name.length <= MAX_NAME) {
            "Name the gym or scale, in up to $MAX_NAME characters."
        }
        require(grades.size in 1..MAX_GRADES) { "Add between 1 and $MAX_GRADES grades." }
        require(grades.map { it.id }.toSet().size == grades.size) { "Repeated grade identity." }
        require(grades.map { it.name.trim().lowercase() }.toSet().size == grades.size) {
            "Give each grade a different name."
        }
    }

    fun grade(id: String): GymGrade? = grades.firstOrNull { it.id == id }

    /** Position in this scale, or null for a grade it no longer has. */
    fun rank(ref: GymGradeRef): Int? =
        if (ref.scaleId != id) null
        else grades.indexOfFirst { it.id == ref.grade.id }.takeIf { it >= 0 }

    fun ref(grade: GymGrade) = GymGradeRef(id, name, grade)

    /** For screen readers: the name, its colour when the name does not say it, and its place. */
    fun spoken(grade: GymGrade): String =
        listOfNotNull(
                grade.name,
                grade.colour?.label?.takeIf { !grade.name.contains(it, ignoreCase = true) },
                grades
                    .indexOfFirst { it.id == grade.id }
                    .takeIf { it >= 0 }
                    ?.let { "grade ${it + 1} of ${grades.size}, easiest first" },
            )
            .joinToString(", ")

    companion object {
        const val MAX_ID = 64
        const val MAX_NAME = 40
        const val MAX_GRADES = 24
    }
}

/**
 * A gym grade as it was recorded. The names are kept with the climb, so it stays readable after its
 * scale is changed or deleted.
 */
data class GymGradeRef(val scaleId: String, val scaleName: String, val grade: GymGrade) {
    init {
        require(scaleId.isNotBlank() && scaleId.length <= GymScale.MAX_ID) {
            "A scale needs an identity."
        }
        require(scaleName.isNotBlank() && scaleName.length <= GymScale.MAX_NAME) {
            "A gym grade needs its scale's name."
        }
    }
}

/** Every gym scale the climber has made, and the one used first, if any. */
data class GymScales(val scales: List<GymScale> = emptyList(), val preferredId: String? = null) {
    init {
        require(scales.size <= MAX_SCALES) { "You can keep up to $MAX_SCALES gym scales." }
        require(scales.map { it.id }.toSet().size == scales.size) { "Repeated scale identity." }
        require(preferredId == null || scales.any { it.id == preferredId }) {
            "The chosen scale is not saved."
        }
    }

    val preferred: GymScale?
        get() = scale(preferredId)

    fun scale(id: String?): GymScale? = scales.firstOrNull { it.id == id }

    /** The recorded grade with its present names, or as recorded once the scale has let it go. */
    fun current(ref: GymGradeRef): GymGradeRef {
        val scale = scale(ref.scaleId) ?: return ref
        return scale.grade(ref.grade.id)?.let(scale::ref) ?: ref
    }

    fun with(scale: GymScale) =
        copy(
            scales =
                if (scale(scale.id) == null) scales + scale
                else scales.map { if (it.id == scale.id) scale else it }
        )

    fun without(id: String) =
        GymScales(scales.filter { it.id != id }, preferredId.takeIf { it != id })

    companion object {
        const val MAX_SCALES = 12
    }
}
