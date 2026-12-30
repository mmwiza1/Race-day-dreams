package org.racedaydreams.domain.strength

import org.racedaydreams.domain.coaching.Immutable
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.StrengthProgramme.*
import org.racedaydreams.domain.time.*

/**
 * The one programme generator (0.36). It decides the weeks: phases, days, races, breaks and lighter
 * weeks. [SessionComposer] puts each session together. No load is invented and no programme is
 * applied here.
 */
class StrengthProgrammeGenerator {
    data class Request
    @kotlin.jvm.JvmOverloads
    constructor(
        private val id: String?,
        private val at: Instant?,
        private val name: String?,
        private val settings: Settings?,
        private val start: LocalDate?,
        private val weeks: Int,
        private val templateId: String?,
        private val focus: PrimaryFocus?,
        private var demandingRuns: Set<LocalDate>?,
        private val raceDate: LocalDate?,
        private var exclusions: Set<String>?,
        private var favourites: Set<String>?,
        private val recoveryAssessment: Boolean,
        /** 0.30: further races, each with the days before it that use fewer working sets. */
        val otherRaces: Map<LocalDate, Long> = emptyMap(),
        /** 0.30: days still inside a race's easy-only window. */
        val recoveryDays: Set<LocalDate> = emptySet(),
        /** 0.33: active goals; none keeps the usual programme. */
        val goals: StrengthGoalPolicy = StrengthGoalPolicy.NONE,
        /** 0.36: recorded workouts, for returning after a break and for lighter weeks. */
        val history: List<StrengthSession> = emptyList(),
    ) {
        init {
            GymWorkoutDefinition.requireId(id, "programme")
            if (at == null) throw NullPointerException()
            StrengthProgramme.text(name, 120, false, "programme name")
            if (settings == null || start == null || focus == null) throw NullPointerException()
            require(weeks in 1..26) { "Generate 1–26 weeks." }
            demandingRuns = Immutable.copySet(demandingRuns ?: throw NullPointerException())
            exclusions = Immutable.copySet(exclusions ?: throw NullPointerException())
            favourites = Immutable.copySet(favourites ?: throw NullPointerException())
            require(
                templateId == null ||
                    StrengthProgrammeTemplates.require(templateId).frequency() ==
                        settings.frequency()
            ) {
                "Review the template frequency before generating."
            }
        }

        fun id(): String = id!!

        fun at(): Instant = at!!

        fun name(): String = name!!

        fun settings(): Settings = settings!!

        fun start(): LocalDate = start!!

        fun weeks(): Int = weeks

        fun templateId(): String? = templateId

        fun focus(): PrimaryFocus = focus!!

        fun demandingRuns(): Set<LocalDate> = demandingRuns!!

        fun raceDate(): LocalDate? = raceDate

        fun exclusions(): Set<String> = exclusions!!

        fun favourites(): Set<String> = favourites!!

        fun recoveryAssessment(): Boolean = recoveryAssessment

        override fun toString(): String =
            "Request[id=$id, at=$at, name=$name, settings=$settings, start=$start, weeks=$weeks, templateId=$templateId, focus=$focus, demandingRuns=$demandingRuns, raceDate=$raceDate, exclusions=$exclusions, favourites=$favourites, recoveryAssessment=$recoveryAssessment]"
    }

    fun generate(request: Request): StrengthProgramme = Generation(request, phases(request)).run()

    internal data class PhaseLength(
        val phase: Phase,
        val weeks: Int,
        /** 0.41: which development block this is, and whether another one follows it. */
        val part: Int = 0,
        val more: Boolean = false,
    )

    /**
     * 0.41: long development is worked in blocks of four to six weeks. Coaching judgement: long
     * enough to progress in the same exercises, short enough not to repeat them for months.
     */
    private fun development(weeks: Int): List<PhaseLength> {
        var count = (weeks + LONGEST_BLOCK - 1) / LONGEST_BLOCK
        if (count > 1 && weeks / count < SHORTEST_BLOCK) count--
        return List(count) { i ->
            PhaseLength(
                Phase.DEVELOPMENT,
                weeks * (i + 1) / count - weeks * i / count,
                i,
                i < count - 1,
            )
        }
    }

    private fun phases(request: Request): List<PhaseLength> {
        val weeks = request.weeks()
        val settings = request.settings()
        val result = mutableListOf<PhaseLength>()
        var remaining = weeks
        val recoveryWeeks = if (request.recoveryAssessment() && weeks >= 4) 1 else 0
        val foundation =
            if (weeks >= 8)
                when (settings.experience()) {
                    GymProgramme.Experience.BEGINNER -> 3
                    GymProgramme.Experience.EXPERIENCED -> 1
                    else -> 2
                }
            else 1
        result.add(PhaseLength(Phase.FOUNDATION, foundation))
        remaining -= foundation + recoveryWeeks
        val appropriate =
            settings.frequency() >= 2 &&
                settings.goal() !in TrainingAims.steady &&
                (settings.experience() != GymProgramme.Experience.BEGINNER ||
                    settings.goal() == GymProgramme.Goal.STRENGTH && weeks >= 10) &&
                !(settings.goal() == GymProgramme.Goal.SUPPORT_RUNNING &&
                    settings.priority() == GymProgramme.Priority.RUNNING_FIRST)
        val intensify = if (weeks >= 8 && appropriate) 2 else 0
        if (remaining > intensify) result += development(remaining - intensify)
        if (intensify > 0) result.add(PhaseLength(Phase.INTENSIFICATION, intensify))
        if (recoveryWeeks > 0) result.add(PhaseLength(Phase.RECOVERY_ASSESSMENT, 1))
        return result
    }

    internal companion object {
        const val LONGEST_BLOCK = 6
        const val SHORTEST_BLOCK = 4

        fun title(p: PhaseLength): String =
            p.phase.name.lowercase().replace('_', ' ') +
                if (p.part > 0 || p.more) " ${p.part + 1}" else ""

        fun phaseExplanation(p: Phase): String =
            when (p) {
                Phase.FOUNDATION ->
                    "Practise stable movements, establish manageable working loads and keep effort in reserve."
                Phase.DEVELOPMENT ->
                    "Repeat key movements with goal-specific working volume; load progression requires actual evidence."
                Phase.INTENSIFICATION ->
                    "Use more specific primary work with controlled volume; accessories remain supportive."
                else ->
                    "Optional lower-volume practice and reflection; no maximal assessment is required."
            }
    }
}
