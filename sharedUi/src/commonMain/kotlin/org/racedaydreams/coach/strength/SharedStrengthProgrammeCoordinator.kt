package org.racedaydreams.coach.strength

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.racedaydreams.coach.application.applicationIoDispatcher
import org.racedaydreams.domain.coaching.CoachingRepository
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.*

/** A review token binds the frozen candidate to the draft and current pointer actually reviewed. */
data class ProgrammePreview(
    val programme: StrengthProgramme,
    val before: StrengthProgrammingRepository.Reference?,
    val draftRevision: Int,
    val decisionId: String,
)

data class ProgrammeAuthoringState(
    val loading: Boolean = true,
    val busy: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val draft: StrengthProgrammeDraft? = null,
    val preview: ProgrammePreview? = null,
    val drafts: List<StrengthProgrammingRepository.DraftSummary> = emptyList(),
    val page: Int = 0,
    val moreDrafts: Boolean = false,
    val current: StrengthProgrammingRepository.Reference? = null,
    val exercises: List<StrengthExercise> = emptyList(),
    val customExercises: Map<String, CustomStrengthExercise> = emptyMap(),
    val favourites: Set<String> = emptySet(),
    val recent: List<String> = emptyList(),
    val archived: Set<String> = emptySet(),
    val excluded: Set<String> = emptySet(),
)

/**
 * Original authoring operations. Host owns lifecycle, retained draft ID and real clock/identities.
 */
class SharedStrengthProgrammeCoordinator(
    database: SqlDatabase,
    private val repository: StrengthProgrammingRepository,
    private val coaching: CoachingRepository,
    private val recentActual: (Int) -> List<StrengthSession>,
    private val scope: CoroutineScope,
    private val retainedDraft: () -> String?,
    private val retainDraft: (String?) -> Unit,
    private val now: () -> Instant,
    private val today: () -> LocalDate,
    private val newId: () -> String,
    private val ioDispatcher: CoroutineDispatcher = applicationIoDispatcher(),
) {
    private val choices = SqliteStrengthChoices(database)
    private val exclusions = SqliteExerciseExclusions(database)
    private val mutable = MutableStateFlow(ProgrammeAuthoringState())
    val state: StateFlow<ProgrammeAuthoringState> = mutable.asStateFlow()

    private fun id() = newId()

    private fun enrich(value: ProgrammeAuthoringState): ProgrammeAuthoringState {
        val rows = repository.drafts(21, value.page * 20)
        val user = choices.choices()
        val custom = repository.customExercises().associateBy { it.exercise().id() }
        return value.copy(
            drafts = rows.take(20),
            moreDrafts = rows.size > 20,
            current = repository.currentReference(),
            exercises =
                coaching.exercises().filter {
                    ExerciseCatalog.definition(it.id()) != null || it.id() in custom
                },
            customExercises = custom,
            favourites =
                user.filter { it.favourite() && !it.archived() }.map { it.exerciseId() }.toSet(),
            archived = user.filter { it.archived() }.map { it.exerciseId() }.toSet(),
            excluded = exclusions.exclusions().map { it.exerciseId() }.toSet(),
            recent =
                recentActual(10)
                    .flatMap { it.exercises().map { block -> block.exercise().id() } }
                    .distinct(),
        )
    }

    private fun command(
        done: () -> Unit = {},
        operation: (ProgrammeAuthoringState) -> ProgrammeAuthoringState,
    ) {
        if (mutable.value.busy) return
        val before = mutable.value
        mutable.value = before.copy(busy = true, error = null, notice = null)
        scope.launch {
            try {
                val next = withContext(ioDispatcher) { enrich(operation(before)) }
                mutable.value = next.copy(loading = false, busy = false, error = null)
                retainDraft(next.draft?.id())
                done()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutable.value =
                    before.copy(
                        loading = false,
                        busy = false,
                        error =
                            failure.message
                                ?: "The programme could not be saved. Your preserved history is unchanged.",
                    )
            }
        }
    }

    fun clearMessage() {
        if (!state.value.busy) mutable.update { it.copy(error = null, notice = null) }
    }

    fun reload() = command { current ->
        val savedId = retainedDraft()
        current.copy(draft = savedId?.let { repository.draft(it) }, preview = null)
    }

    fun page(delta: Int) = command { it.copy(page = (it.page + delta).coerceAtLeast(0)) }

    fun openDraft(draftId: String, done: () -> Unit = {}) =
        command(done) { current ->
            current.copy(
                draft = repository.draft(draftId) ?: error("This saved draft no longer exists."),
                preview = null,
            )
        }

    fun closeEditor() = command { it.copy(draft = null, preview = null) }

    fun newDraft(done: () -> Unit = {}) =
        command(done) { current ->
            val today = today()
            val weekdays = listOf(today.getDayOfWeek(), today.plusDays(3).getDayOfWeek())
            val settings =
                StrengthProgramme.Settings(
                    GymProgramme.Goal.GENERAL,
                    GymProgramme.Priority.STRENGTH_FIRST,
                    GymProgramme.Experience.BEGINNER,
                    weekdays.toSet(),
                    2,
                    45,
                    emptySet(),
                )
            val days =
                weekdays.mapIndexed { index, day ->
                    StrengthProgrammeDraft.Day(id(), day, "Workout ${index + 1}", emptyList(), null)
                }
            val draft =
                StrengthProgrammeDraft(
                    id(),
                    1,
                    id(),
                    0,
                    "",
                    settings,
                    today,
                    listOf(
                        StrengthProgrammeDraft.WeekBlock(
                            id(),
                            StrengthProgramme.Phase.FOUNDATION,
                            "Foundation",
                            4,
                            days,
                        )
                    ),
                    StrengthProgramme.Origin.CUSTOM,
                    null,
                )
            repository.saveDraft(draft, 0)
            current.copy(
                draft = draft,
                preview = null,
                notice = "Draft saved locally. Nothing has been activated.",
            )
        }

    fun duplicateDraft(done: () -> Unit = {}) =
        command(done) { current ->
            val old = current.draft ?: error("Open a draft first.")
            val draft =
                StrengthProgrammeDraft(
                    id(),
                    1,
                    id(),
                    0,
                    old.name().take(110) + " copy",
                    old.settings(),
                    old.start(),
                    old.blocks(),
                    StrengthProgramme.Origin.CUSTOM,
                    null,
                )
            repository.saveDraft(draft, 0)
            current.copy(
                draft = draft,
                preview = null,
                notice = "Independent copy saved. The original programme and history remain.",
            )
        }

    fun deleteDraft(draftId: String, revision: Int) = command { current ->
        repository.deleteDraft(draftId, revision)
        if (current.draft?.id() == draftId) current.copy(draft = null, preview = null) else current
    }

    private fun edit(
        done: () -> Unit = {},
        change: (StrengthProgrammeDraft) -> StrengthProgrammeDraft,
    ) =
        command(done) { current ->
            val previous = current.draft ?: error("Open a saved draft first.")
            val next = change(previous)
            repository.saveDraft(next, previous.revision())
            current.copy(
                draft = next,
                preview = null,
                notice = "Draft saved locally. Active programming is unchanged.",
            )
        }

    fun header(
        name: String,
        start: LocalDate,
        settings: StrengthProgramme.Settings,
        done: () -> Unit = {},
    ) =
        edit(done) { old ->
            StrengthProgrammeDraft(
                old.id(),
                old.revision() + 1,
                old.programmeId(),
                old.baseRevision(),
                name.trim(),
                settings,
                start,
                old.blocks(),
                old.origin(),
                old.templateId(),
            )
        }

    fun block(
        blockId: String?,
        name: String,
        phase: StrengthProgramme.Phase,
        weeks: Int,
        done: () -> Unit = {},
    ) =
        edit(done) {
            val days = it.blocks().firstOrNull { b -> b.id() == blockId }?.days() ?: emptyList()
            it.replaceBlock(
                StrengthProgrammeDraft.WeekBlock(blockId ?: id(), phase, name.trim(), weeks, days)
            )
        }

    fun duplicateBlock(blockId: String) = edit { it.duplicateBlock(blockId, id()) }

    fun deleteBlock(blockId: String) = edit { it.deleteBlock(blockId) }

    fun moveBlock(blockId: String, position: Int) = edit { it.reorderBlock(blockId, position) }

    fun day(
        blockId: String,
        dayId: String?,
        title: String,
        weekday: DayOfWeek,
        notes: String?,
        done: () -> Unit = {},
    ) =
        edit(done) {
            val slots =
                it.blocks()
                    .first { b -> b.id() == blockId }
                    .days()
                    .firstOrNull { d -> d.id() == dayId }
                    ?.slots() ?: emptyList()
            it.replaceDay(
                blockId,
                StrengthProgrammeDraft.Day(
                    dayId ?: id(),
                    weekday,
                    title.trim(),
                    slots,
                    notes?.trim()?.ifEmpty { null },
                ),
            )
        }

    fun duplicateDay(blockId: String, dayId: String, weekday: DayOfWeek) = edit {
        it.duplicateDay(blockId, dayId, id(), weekday)
    }

    fun deleteDay(blockId: String, dayId: String) = edit { it.deleteDay(blockId, dayId) }

    fun putSlot(
        blockId: String,
        dayId: String,
        slotId: String?,
        exercise: StrengthExercise,
        input: GymSlotInput,
        done: () -> Unit,
    ) =
        edit(done) {
            require(!input.open) { "A programme exercise needs a reviewed target." }
            require(
                exercise.id() !in state.value.excluded && exercise.id() !in state.value.archived
            ) {
                "Restore this exercise before programming it."
            }
            val day =
                it.blocks().first { b -> b.id() == blockId }.days().first { d -> d.id() == dayId }
            val slot = gymSlotFromInput(slotId, exercise, input, newId = newId)
            val rows = day.slots().toMutableList()
            val index = rows.indexOfFirst { old -> old.id() == slot.id() }
            if (index < 0) rows.add(slot)
            else
                rows[index] =
                    GymWorkoutDefinition.Slot(
                        slot.id(),
                        slot.exercise(),
                        slot.target(),
                        rows[index].supersetGroup(),
                    )
            it.replaceDay(
                blockId,
                StrengthProgrammeDraft.Day(day.id(), day.weekday(), day.title(), rows, day.notes()),
            )
        }

    fun superset(blockId: String, dayId: String, slotId: String, breakGroup: Boolean = false) =
        edit {
            val day =
                it.blocks().first { b -> b.id() == blockId }.days().first { d -> d.id() == dayId }
            val index = day.slots().indexOfFirst { s -> s.id() == slotId }
            require(index >= 0) { "This exercise is no longer in the draft." }
            val group = day.slots()[index].supersetGroup()
            val rows =
                when {
                    breakGroup -> {
                        require(group != null) { "This exercise is not grouped." }
                        GymSupersets.ungroup(day.slots(), group)
                    }
                    group == null -> GymSupersets.group(day.slots(), index, 2, id())
                    else -> {
                        val first = day.slots().indexOfFirst { s -> s.supersetGroup() == group }
                        val count = day.slots().count { s -> s.supersetGroup() == group }
                        GymSupersets.group(
                            GymSupersets.ungroup(day.slots(), group),
                            first,
                            count + 1,
                            group,
                        )
                    }
                }
            it.replaceDay(
                blockId,
                StrengthProgrammeDraft.Day(day.id(), day.weekday(), day.title(), rows, day.notes()),
            )
        }

    fun removeSlot(blockId: String, dayId: String, slotId: String) = edit {
        val day = it.blocks().first { b -> b.id() == blockId }.days().first { d -> d.id() == dayId }
        require(day.slots().any { s -> s.id() == slotId }) {
            "This exercise is no longer in the draft."
        }
        it.replaceDay(
            blockId,
            StrengthProgrammeDraft.Day(
                day.id(),
                day.weekday(),
                day.title(),
                day.slots()
                    .first { s -> s.id() == slotId }
                    .supersetGroup()
                    .let { group ->
                        (if (group == null) day.slots()
                            else GymSupersets.ungroup(day.slots(), group))
                            .filterNot { s -> s.id() == slotId }
                    },
                day.notes(),
            ),
        )
    }

    fun moveSlot(
        fromBlock: String,
        fromDay: String,
        toBlock: String,
        toDay: String,
        slotId: String,
        position: Int,
    ) = edit { it.moveExercise(fromBlock, fromDay, toBlock, toDay, slotId, position) }

    fun preview(done: () -> Unit = {}) =
        command(done) { current ->
            val draft = current.draft ?: error("Open a saved draft first.")
            require(repository.draft(draft.id()) == draft) {
                "This draft changed elsewhere. Reload it before previewing."
            }
            require(draft.start().toEpochDay() >= today().toEpochDay()) {
                "Choose today or a future start date before activating a new programme."
            }
            require(repository.programme(draft.programmeId(), draft.baseRevision() + 1) == null) {
                "This draft was already activated. Duplicate it for a new programme; preserved revisions cannot be overwritten."
            }
            val custom = repository.customExercises().associateBy { it.exercise().id() }
            val excluded =
                exclusions.exclusions().map { it.exerciseId() }.toSet() +
                    choices.choices().filter { it.archived() }.map { it.exerciseId() }
            val candidate = draft.preview(now(), excluded, custom)
            current.copy(
                preview =
                    ProgrammePreview(
                        candidate,
                        repository.currentReference(),
                        draft.revision(),
                        id(),
                    )
            )
        }

    fun dismissPreview() {
        if (!state.value.busy) mutable.update { it.copy(preview = null) }
    }

    /**
     * Only an explicit confirmation invokes this command; the repository checks draft and
     * current-pointer expectations together in one transaction.
     */
    fun activate(reviewed: ProgrammePreview? = state.value.preview, done: () -> Unit = {}) =
        command(done) { current ->
            require(current.preview == reviewed) {
                "The preview changed. Review it again before activation."
            }
            val review =
                current.preview ?: error("Review a complete programme before activating it.")
            val draft = current.draft ?: error("The reviewed draft is missing.")
            require(
                draft.revision() == review.draftRevision && repository.draft(draft.id()) == draft
            ) {
                "The draft changed after review. Reload and preview again; nothing was activated."
            }
            repository.activateDraft(review.programme, review.before, review.decisionId, draft)
            current.copy(
                preview = null,
                draft = null,
                notice =
                    "Programme activated by your choice. Previous versions and actual sets are preserved.",
            )
        }

    /**
     * A distinct user-owned identity, mirrored atomically for the existing logging/history paths.
     */
    fun createCustom(
        name: String,
        area: ExerciseMetadata.BodyArea,
        role: ExerciseMetadata.Role,
        measurement: StrengthExercise.MeasurementProfile,
        weightedBodyweight: Boolean,
        equipment: Set<ExerciseMetadata.Equipment>,
        notes: String?,
        done: (String) -> Unit,
    ) {
        val exerciseId = "custom-${id()}"
        command({ done(exerciseId) }) { current ->
            require(
                !weightedBodyweight || measurement == StrengthExercise.MeasurementProfile.LOAD_REPS
            ) {
                "Weighted bodyweight uses added load and repetitions."
            }
            val region =
                when (area) {
                    ExerciseMetadata.BodyArea.QUADS,
                    ExerciseMetadata.BodyArea.HAMSTRINGS,
                    ExerciseMetadata.BodyArea.GLUTES,
                    ExerciseMetadata.BodyArea.CALVES,
                    ExerciseMetadata.BodyArea.LOWER_LEG,
                    ExerciseMetadata.BodyArea.HIP_ADDUCTORS,
                    ExerciseMetadata.BodyArea.HIP_FLEXORS -> StrengthExercise.Region.LOWER
                    ExerciseMetadata.BodyArea.TRUNK -> StrengthExercise.Region.FULL
                    else -> StrengthExercise.Region.UPPER
                }
            val mode =
                when {
                    weightedBodyweight -> StrengthExercise.Mode.WEIGHTED_BODYWEIGHT
                    measurement.usesLoad() -> StrengthExercise.Mode.WEIGHTED
                    else -> StrengthExercise.Mode.BODYWEIGHT
                }
            val exercise =
                StrengthExercise(exerciseId, name.trim(), region, mode, false, measurement)
            repository.saveCustom(
                CustomStrengthExercise(
                    exercise,
                    area,
                    role,
                    ExerciseMetadata.EquipmentRequirement(listOf(equipment)),
                    notes?.trim()?.ifEmpty { null },
                ),
                null,
            )
            current.copy(
                notice =
                    "Custom exercise saved for your logging and manual programming. No technique or automatic load recommendation is inferred."
            )
        }
    }

    fun stopCurrent(reviewed: StrengthProgrammingRepository.Reference?, done: () -> Unit = {}) =
        command(done) { current ->
            require(reviewed != null && reviewed == current.current) {
                "The active programme changed. Review it again before stopping."
            }
            repository.stop(reviewed, id())
            current.copy(
                notice = "Programming stopped. Historical prescriptions and actual workouts remain."
            )
        }
}
