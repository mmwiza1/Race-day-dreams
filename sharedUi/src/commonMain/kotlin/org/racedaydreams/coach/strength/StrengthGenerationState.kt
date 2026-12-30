package org.racedaydreams.coach.strength

import org.racedaydreams.domain.strength.*

data class ProgrammeSwapReview(
    val draftId: String,
    val draftRevision: Int,
    val workoutId: String,
    val slotId: String,
    val original: StrengthExercise,
    val reason: ExerciseSubstitutionEngine.Reason,
    val suggestions: List<ExerciseSubstitutionEngine.Suggestion> = emptyList(),
)

/** Exact concrete generation/preview ownership; durable drafts contain dates, not UI timers. */
data class StrengthGenerationState(
    val busy: Boolean = false,
    val loading: Boolean = true,
    val error: String? = null,
    val notice: String? = null,
    val draft: ConcreteStrengthProgrammeDraft? = null,
    val accepted: Boolean = false,
    val superseded: Boolean = false,
    val baseProgramme: StrengthProgramme? = null,
    val swapReview: ProgrammeSwapReview? = null,
    val progressionReview: ProgrammeProgressionReview? = null,
    val protectedWorkoutIds: Set<String> = emptySet(),
    val saved: List<ConcreteStrengthProgrammeDraftRepository.Summary> = emptyList(),
    val page: Int = 0,
    val more: Boolean = false,
    val current: StrengthProgrammingRepository.Reference? = null,
    /** 0.41: sessions a week in the current programme. */
    val currentSessions: Int? = null,
    /** 0.41: a temporary change can still be put back. */
    val temporaryUndo: Boolean = false,
    val historyOpen: Boolean = false,
    val historyPage: Int = 0,
    val history: List<StrengthProgrammingRepository.Summary> = emptyList(),
    val historyMore: Boolean = false,
    val historicalProgramme: StrengthProgramme? = null,
    val exercises: List<StrengthExercise> = emptyList(),
    val favourites: Set<String> = emptySet(),
    val ownNames: Map<String, List<String>> = emptyMap(),
    val excluded: Set<String> = emptySet(),
    val archived: Set<String> = emptySet(),
    /** UX26-004: strength days chosen during setup; a new programme starts from them. */
    val chosenDays: Set<org.racedaydreams.domain.time.DayOfWeek> = emptySet(),
    /** 0.36 (UX-11): what a new programme can start from, and where that came from. */
    val suggested: SuggestedSetup = SuggestedSetup(),
    /** 0.36: what the open preview holds, in plain words. */
    val overview: ProgrammeOverview? = null,
    /** 0.35: the HYROX race ahead, and why an earlier plan for it no longer fits. */
    val hyroxRace: org.racedaydreams.domain.race.SeasonRace? = null,
    val hyroxReasons: List<String> = emptyList(),
    /** 0.36: goal exercises the open preview does not train, and why. */
    val missingGoals: List<MissingGoal> = emptyList(),
)
