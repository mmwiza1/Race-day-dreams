package org.racedaydreams.coach.strength

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.racedaydreams.coach.application.applicationIoDispatcher
import org.racedaydreams.domain.baseline.BaselineEngine
import org.racedaydreams.domain.coaching.CoachingRepository
import org.racedaydreams.domain.coaching.PostRaceRecovery
import org.racedaydreams.domain.coaching.RaceSeasonPlanner
import org.racedaydreams.domain.hyrox.HyroxProgramme
import org.racedaydreams.domain.race.RacePriority
import org.racedaydreams.domain.race.RaceSeason
import org.racedaydreams.domain.race.RaceState
import org.racedaydreams.domain.race.SeasonRace
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.*

/** 0.35: the HYROX race gym training prepares for. */
internal fun hyroxRace(season: RaceSeason, today: LocalDate): SeasonRace? =
    // The most important one ahead; the nearest when two matter the same.
    season
        .ahead(today)
        .filter { it.hyrox != null }
        .minWithOrNull(
            compareBy<SeasonRace> { it.priority.ordinal }.thenBy { it.date.toEpochDay() }
        )

/**
 * Original concrete-preview, revision, substitution and optional progression application
 * operations.
 */
class SharedStrengthGenerationCoordinator(
    database: SqlDatabase,
    private val repository: ConcreteStrengthProgrammeDraftRepository,
    private val programmes: StrengthProgrammingRepository,
    private val coaching: CoachingRepository,
    private val gym: GymExecutionRepository,
    private val recentActual: (Int) -> List<StrengthSession>,
    private val scope: CoroutineScope,
    private val retainedDraft: () -> String?,
    private val retainDraft: (String?) -> Unit,
    private val now: () -> Instant,
    private val today: () -> LocalDate,
    private val newId: () -> String,
    private val ioDispatcher: CoroutineDispatcher = applicationIoDispatcher(),
) {
    val places = TrainingPlaces(database, scope, newId, ioDispatcher)
    private val user = SqliteStrengthChoices(database)
    private val activities = SqliteActivities(database, now)
    private val baselines = SqliteBaselines(database, now)
    private val exclusions = SqliteExerciseExclusions(database)
    private val profiles = SqliteAthleteProfile(database)
    private val season = SqliteSeason(database)
    private val climbing = SqliteClimbing(database)
    private val settings = SqliteSettings(database)
    private val focus = SqlitePrimaryFocus(settings)
    private val goals = GoalInputs(database, recentActual, now, today)
    private val mutable = MutableStateFlow(StrengthGenerationState())
    val state: StateFlow<StrengthGenerationState> = mutable.asStateFlow()

    private fun id() = newId()

    private fun latestDate(a: LocalDate, b: LocalDate, c: LocalDate): LocalDate =
        listOf(a, b, c).maxBy { it.toEpochDay() }

    private fun nextRevision(value: Int): Int {
        if (value == Int.MAX_VALUE) throw ArithmeticException("integer overflow")
        return value + 1
    }

    private fun refresh(value: StrengthGenerationState): StrengthGenerationState {
        val rows = repository.list(21, value.page * 20)
        val choices = user.choices()
        val customNames =
            programmes.customExercises().associate { it.exercise().id() to it.exercise().name() }
        val custom = customNames.keys
        val turnedOff =
            exclusions.exclusions().map { it.exerciseId() }.toSet() +
                choices.filter { it.archived() }.map { it.exerciseId() }
        val preserved =
            value.draft?.programme()?.let { programmes.programme(it.id(), it.revision()) }
        val baseReview =
            value.draft
                ?.takeIf { it.programme().parentRevision() > 0 }
                ?.before()
                ?.let { programmes.reviewRevision(it) }
        val history =
            if (value.historyOpen) programmes.versions(21, value.historyPage * 20) else emptyList()
        val race = hyroxRace(season.season(), today())
        return value.copy(
            missingGoals =
                value.draft
                    ?.programme()
                    ?.let { programme ->
                        MissingGoal.of(
                            goals.goals().active,
                            programme.workouts().flatMap { workout ->
                                workout.definition().slots().map { it.exercise().id() }
                            },
                            programme.settings().allEquipment(),
                            turnedOff,
                            { customNames[it] },
                            { MuscleWishes.sparedAlways(it, programme.settings()) },
                        )
                    }
                    .orEmpty(),
            hyroxRace = race,
            hyroxReasons =
                value.draft
                    ?.programme()
                    ?.takeIf { race != null && it.parentRevision() > 0 && preserved == null }
                    ?.let {
                        HyroxProgramme.reasons(
                            it,
                            race!!,
                            hyroxInputs(
                                baseReview
                                    ?.let { review -> programmeProtectedIds(review) }
                                    .orEmpty(),
                                emptySet(),
                            ),
                        )
                    }
                    .orEmpty(),
            history = history.take(20),
            historyMore = history.size > 20,
            saved = rows.take(20),
            more = rows.size > 20,
            current = programmes.currentReference(),
            temporaryUndo =
                programmes
                    .currentReference()
                    ?.takeIf { it.owner() == StrengthProgrammingRepository.Owner.AUTHORED }
                    ?.let { temporaryUndo(programmes.reviewRevision(it)) != null } == true,
            currentSessions =
                programmes
                    .currentReference()
                    ?.takeIf { it.owner() == StrengthProgrammingRepository.Owner.AUTHORED }
                    ?.let { programmes.programme(it.id(), it.revision()) }
                    ?.settings()
                    ?.frequency(),
            protectedWorkoutIds = baseReview?.let { programmeProtectedIds(it) } ?: emptySet(),
            baseProgramme = baseReview?.programme(),
            accepted = preserved != null && preserved == value.draft?.programme(),
            superseded = preserved != null && preserved != value.draft?.programme(),
            exercises =
                coaching.exercises().filter {
                    ExerciseCatalog.definition(it.id()) != null || it.id() in custom
                },
            overview =
                value.draft?.programme()?.let { ProgrammeOverview.of(it, goals.goals().active) },
            suggested = suggested(),
            chosenDays = profiles.load()?.preferences()?.gymDays().orEmpty(),
            favourites =
                choices.filter { it.favourite() && !it.archived() }.map { it.exerciseId() }.toSet(),
            archived = choices.filter { it.archived() }.map { it.exerciseId() }.toSet(),
            ownNames = user.names(),
            excluded = exclusions.exclusions().map { it.exerciseId() }.toSet(),
        )
    }

    private var suggestedFrom: Pair<Any, SuggestedSetup>? = null

    /** The current programme's settings, or what recent workouts show. Never saved. */
    private fun suggested(): SuggestedSetup {
        val key = programmes.currentReference() to recentActual(1).firstOrNull()?.id()
        suggestedFrom
            ?.takeIf { it.first == key }
            ?.let {
                return it.second
            }
        val current =
            programmes
                .currentReference()
                ?.takeIf { it.owner() == StrengthProgrammingRepository.Owner.AUTHORED }
                ?.let { programmes.programme(it.id(), it.revision()) }
        return SuggestedSetup.of(
                current?.settings(),
                if (current == null) recentActual(60) else emptyList(),
                now(),
            )
            .also { suggestedFrom = key to it }
    }

    private fun command(
        done: () -> Unit = {},
        work: (StrengthGenerationState) -> StrengthGenerationState,
    ) {
        if (mutable.value.busy) return
        val before = mutable.value
        mutable.value = before.copy(busy = true, error = null, notice = null)
        scope.launch {
            try {
                val next = withContext(ioDispatcher) { refresh(work(before)) }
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
                                ?: "Could not save this preview. Your previous programme remains.",
                    )
            }
        }
    }

    fun reload() = command { before ->
        val selected = before.draft?.id() ?: retainedDraft()
        before.copy(
            draft = selected?.let { repository.get(it) },
            swapReview = null,
            progressionReview = null,
        )
    }

    fun page(delta: Int) = command { it.copy(page = (it.page + delta).coerceAtLeast(0)) }

    fun open(draftId: String, done: () -> Unit) =
        command(done) {
            it.copy(
                draft = repository.get(draftId) ?: error("Saved preview is no longer available.")
            )
        }

    fun close() = command { it.copy(draft = null, swapReview = null, progressionReview = null) }

    fun delete(draftId: String, revision: Int) = command {
        repository.delete(draftId, revision)
        it.copy(draft = if (it.draft?.id() == draftId) null else it.draft)
    }

    fun clearMessage() {
        mutable.update { it.copy(error = null, notice = null) }
    }

    /** Started prescriptions are frozen too; these IDs are protection, not completion claims. */
    private fun programmeProtectedIds(
        review: StrengthProgrammingRepository.RevisionReview
    ): Set<String> {
        val ids = review.completedWorkoutIds().toMutableSet()
        val known = review.programme().workouts().map { it.id() }.toSet()
        gym.unfinished().forEach { row ->
            val stored =
                gym.load(requireNotNull(row.id()))
                    ?: error("The unfinished gym workout is missing.")
            val source = stored.execution().source()
            if (
                source?.kind() == GymExecution.SourceKind.PROGRAMME &&
                    // A workout started before 0.36 still names the older block.
                    (source.id() == review.programme().id() ||
                        source.id() == OlderProgrammes.olderId(review.programme().id())) &&
                    source.sessionId() in known
            )
                ids.add(requireNotNull(source.sessionId()))
        }
        return ids.toSet()
    }

    /** A copy for review only. No accepted prescription changes until activate. */
    fun prepareFuture(done: () -> Unit) =
        command(done) { before ->
            val expected = before.current ?: error("Start a programme first.")
            val review = programmes.reviewRevision(expected)
            require(programmes.currentReference() == expected) {
                "Current programming changed. Reload before reviewing."
            }
            val old = review.programme()
            val effective = latestDate(today(), old.effectiveFrom(), old.start())
            require(effective.toEpochDay() <= old.end().toEpochDay()) {
                "This programme has ended. Create a new programme; its history is kept."
            }
            val now = now()
            require(!now.isBefore(old.createdAt())) {
                "Check your device's date and time before changing the programme."
            }
            val proposed =
                StrengthProgramme(
                    old.id(),
                    nextRevision(old.revision()),
                    old.revision(),
                    now,
                    old.name(),
                    old.origin(),
                    old.templateId(),
                    old.settings(),
                    old.blocks(),
                    effective,
                    "Athlete chose to review future strength programming; earlier and completed prescriptions remain.",
                    old.tradeoffs(),
                )
            StrengthProgrammeEditor.Proposal(
                old,
                proposed,
                review.completedWorkoutIds(),
                emptyList(),
            )
            val draft = ConcreteStrengthProgrammeDraft(id(), 1, expected, proposed, emptyList())
            repository.save(draft, 0)
            before.copy(
                draft = draft,
                notice = "Changes to future workouts saved for you to review.",
            )
        }

    private fun temporaryInputs(review: StrengthProgrammingRepository.RevisionReview) =
        TemporaryChange.Inputs(
            today(),
            now(),
            programmeProtectedIds(review),
            exclusions.exclusions().map { it.exerciseId() }.toSet() +
                user.choices().filter { it.archived() }.map { it.exerciseId() },
            user
                .choices()
                .filter { it.favourite() && !it.archived() }
                .map { it.exerciseId() }
                .toSet(),
            programmes.customExercises().associate { it.exercise().id()!! to it.equipment() },
            goals.goals().active.mapNotNull { it.exerciseId }.toSet(),
            if (focus.load() != PrimaryFocus.STRENGTH)
                coaching
                    .current()
                    ?.plan()
                    ?.workouts()
                    .orEmpty()
                    .filter { RunConflicts.demanding(it.category()) }
                    .map { it.date() }
                    .toSet()
            else emptySet(),
        )

    /** 0.41: a preview of a few different weeks. Nothing changes until it is started. */
    fun prepareTemporary(wish: TemporaryChange.Wish, done: () -> Unit) =
        command(done) { before ->
            val expected = before.current ?: error("Start a programme first.")
            val review = programmes.reviewRevision(expected)
            val made = TemporaryChange.propose(review.programme(), wish, temporaryInputs(review))
            saveTemporary(before, expected, made.proposal, made.summary.joinToString(" "))
        }

    /** A preview with the original workouts of the last temporary change put back. */
    fun prepareTemporaryUndo(done: () -> Unit) =
        command(done) { before ->
            val expected = before.current ?: error("Start a programme first.")
            val review = programmes.reviewRevision(expected)
            val proposal = temporaryUndo(review) ?: error("There is nothing left to put back.")
            saveTemporary(
                before,
                expected,
                proposal,
                "The original workouts are back in this preview. Finished workouts stay as they are.",
            )
        }

    private fun saveTemporary(
        before: StrengthGenerationState,
        expected: StrengthProgrammingRepository.Reference,
        proposal: StrengthProgrammeEditor.Proposal,
        notice: String,
    ): StrengthGenerationState {
        val draft =
            ConcreteStrengthProgrammeDraft(id(), 1, expected, proposal.proposed(), emptyList())
        repository.save(draft, 0)
        return before.copy(draft = draft, notice = notice)
    }

    private fun temporaryUndo(
        review: StrengthProgrammingRepository.RevisionReview
    ): StrengthProgrammeEditor.Proposal? {
        val current = review.programme()
        var version = current
        repeat(TemporaryChange.REVISIONS_BACK) {
            if (version.parentRevision() == 0) return null
            val parent = programmes.programme(version.id(), version.parentRevision()) ?: return null
            if (TemporaryChange.isTemporary(version))
                return TemporaryChange.undo(current, version, parent, temporaryInputs(review))
            version = parent
        }
        return null
    }

    fun generate(
        name: String,
        start: LocalDate,
        weeks: Int,
        settings: StrengthProgramme.Settings,
        templateId: String?,
        recovery: Boolean,
        done: () -> Unit,
    ) =
        command(done) { before ->
            val focus = focus.load() ?: PrimaryFocus.STRENGTH
            val running =
                if (focus == PrimaryFocus.STRENGTH) emptyList()
                else coaching.current()?.plan()?.workouts().orEmpty()
            val demanding =
                running.filter { RunConflicts.demanding(it.category()) }.map { it.date() }.toSet()
            // 0.30: every race ahead eases the lifting before it, by its priority.
            val season =
                if (focus == PrimaryFocus.STRENGTH) RaceSeason(emptyList()) else season.season()
            val race =
                if (focus == PrimaryFocus.STRENGTH) null
                else profiles.load()?.raceGoal()?.raceDate()
            val otherRaces =
                season
                    .ahead(today())
                    .filter { it.date != race }
                    .associate {
                        it.date to
                            when (it.priority) {
                                RacePriority.A -> 7L
                                RacePriority.B -> RaceSeasonPlanner.easingDays(it)
                                RacePriority.C -> 2L
                            }
                    }
            val recoveryDays =
                season.races
                    .filter { it.isAhead(today()) || it.state == RaceState.COMPLETED }
                    .flatMap { finished ->
                        val days =
                            PostRaceRecovery.window(
                                    PostRaceRecovery.CompletedRace(
                                        finished.date,
                                        finished.distance,
                                        finished.effort,
                                    )
                                )
                                ?.easyOnlyDays ?: 0
                        (1..days).map { finished.date.plusDays(it.toLong()) }
                    }
                    .toSet()
            val excluded =
                exclusions.exclusions().map { it.exerciseId() }.toSet() +
                    user.choices().filter { it.archived() }.map { it.exerciseId() }
            val favourites =
                user
                    .choices()
                    .filter { it.favourite() && !it.archived() }
                    .map { it.exerciseId() }
                    .toSet()
            val base =
                before.draft
                    ?.takeIf { it.programme().parentRevision() > 0 }
                    ?.let {
                        val reference =
                            it.before() ?: error("The preserved programme base is missing.")
                        require(programmes.currentReference() == reference) {
                            "Your programme changed. Start the changes again from the current one."
                        }
                        programmes.reviewRevision(reference)
                    }
            if (base != null)
                require(start == base.programme().start()) {
                    "The programme keeps its original start date."
                }
            val composed =
                org.racedaydreams.domain.diagnostics.Diagnostics.measure(
                    org.racedaydreams.domain.diagnostics.DiagnosticSubsystem.STRENGTH,
                    "strength_programme_generation",
                    trigger = if (base != null) "regenerate" else "create",
                    context =
                        mapOf(
                            "weeks" to weeks,
                            "focus" to focus.name,
                            "template" to (templateId != null),
                            "recovery" to recovery,
                            "excludedExercises" to excluded.size,
                            "demandingRunDays" to demanding.size,
                            "raceScheduled" to (race != null),
                        ),
                ) {
                    StrengthProgrammeGenerator()
                        .generate(
                            StrengthProgrammeGenerator.Request(
                                base?.programme()?.id() ?: id(),
                                now(),
                                name,
                                settings,
                                start,
                                weeks,
                                templateId,
                                focus,
                                demanding,
                                race,
                                excluded,
                                favourites,
                                recovery,
                                otherRaces,
                                recoveryDays,
                                goals.policy(),
                                // Only the weeks just before the start shape a programme, so a
                                // long history is not read in full.
                                recentActual(RECENT_LIMIT),
                            )
                        )
                }
            // 0.41: the ways of training chosen for the week or for single days.
            val candidate =
                if (settings.week() == null) composed
                else
                    ConditioningProgramme.formats(
                            composed,
                            conditioningInputs(
                                base?.let(::programmeProtectedIds).orEmpty(),
                                favourites,
                            ),
                        )
                        .programme
            val proposal =
                base?.let {
                    StrengthProgrammeEditor.replaceFuture(
                        it.programme(),
                        candidate,
                        latestDate(today(), it.programme().effectiveFrom(), it.programme().start()),
                        now(),
                        programmeProtectedIds(it),
                        "Athlete reviewed regenerated future programming; completed and earlier workouts retain their exact prescriptions.",
                    )
                }
            val draft =
                ConcreteStrengthProgrammeDraft(
                    id(),
                    1,
                    base?.reference() ?: before.current,
                    proposal?.proposed() ?: candidate,
                    emptyList(),
                )
            repository.save(draft, 0)
            before.copy(
                draft = draft,
                notice = "Preview saved. Nothing starts until you choose Start.",
            )
        }

    private fun edit(
        workoutId: String,
        done: () -> Unit = {},
        decisionReason: String? = null,
        change: (StrengthProgramme.Workout) -> StrengthProgramme.Workout,
    ) =
        command(done) { before ->
            check(!before.accepted && !before.superseded) {
                "A programme you started cannot be edited directly. Change future workouts instead."
            }
            val old = before.draft ?: error("Open a preview first.")
            val workout = old.programme().workouts().first { it.id() == workoutId }
            if (old.programme().parentRevision() > 0) {
                val review = programmes.reviewRevision(old.before()!!)
                require(
                    workout.date().toEpochDay() >= old.programme().effectiveFrom().toEpochDay() &&
                        workout.id() !in programmeProtectedIds(review)
                ) {
                    "Earlier, completed and active workouts cannot be changed. Choose a future one."
                }
            }
            val edited = ConcreteStrengthProgrammeEditor.replaceWorkout(old, change(workout))
            val next =
                if (decisionReason == null) edited
                else {
                    val p = edited.programme()
                    ConcreteStrengthProgrammeDraft(
                        edited.id(),
                        edited.revision(),
                        edited.before(),
                        StrengthProgramme(
                            p.id(),
                            p.revision(),
                            p.parentRevision(),
                            p.createdAt(),
                            p.name(),
                            p.origin(),
                            p.templateId(),
                            p.settings(),
                            p.blocks(),
                            p.effectiveFrom(),
                            decisionReason,
                            p.tradeoffs(),
                        ),
                        edited.substitutions(),
                    )
                }
            repository.save(next, old.revision())
            before.copy(
                draft = next,
                progressionReview = null,
                notice = "Saved this dated workout.",
            )
        }

    private fun sessionMinutes(day: DayOfWeek): Int =
        mutable.value.draft?.programme()?.settings()?.on(day)?.sessionMinutes() ?: 45

    private fun withSlots(
        workout: StrengthProgramme.Workout,
        slots: List<GymWorkoutDefinition.Slot>,
    ): StrengthProgramme.Workout = withLayout(workout, WorkoutLayout(slots, null))

    /** 0.34: a dated workout with blocks keeps them, and their time, through every edit. */
    private fun withLayout(
        workout: StrengthProgramme.Workout,
        layout: WorkoutLayout,
    ): StrengthProgramme.Workout {
        val old = workout.definition()
        val ready = layout.structure?.let { layout.ready() } ?: layout
        val next =
            GymWorkoutDefinition(
                old.id(),
                nextRevision(old.revision()),
                now(),
                old.title(),
                ready.slots,
                ready.structure,
            )
        return StrengthProgramme.Workout(
            workout.id(),
            workout.date(),
            if (ready.structure == null)
                StrengthWorkoutBudget.workoutMinutes(
                    ready.slots,
                    sessionMinutes(workout.date().getDayOfWeek()),
                )
            else WorkoutDuration.estimatedMinutes(next),
            next,
            workout.notes(),
        )
    }

    private fun layout(workout: StrengthProgramme.Workout): WorkoutLayout? =
        workout.definition().structure()?.let { WorkoutLayout(workout.definition().slots(), it) }

    fun putSlot(
        workoutId: String,
        slotId: String?,
        exercise: StrengthExercise,
        input: GymSlotInput,
        done: () -> Unit,
    ) =
        edit(workoutId, done) { workout ->
            val freshExcluded = exclusions.exclusions().map { it.exerciseId() }.toSet()
            require(
                exercise.id() !in freshExcluded &&
                    user.choices().none { it.exerciseId() == exercise.id() && it.archived() }
            ) {
                "Restore this exercise before programming it."
            }
            require(!input.open) { "Review a target for every programme exercise." }
            val rows = workout.definition().slots().toMutableList()
            if (slotId != null && state.value.draft!!.programme().parentRevision() > 0) {
                val preserved =
                    programmes.reviewRevision(state.value.draft!!.before()!!).programme()
                require(
                    rows.first { it.id() == slotId }.exercise().id() == exercise.id() ||
                        !ConcreteStrengthProgrammeEditor.retainedIntent(
                            state.value.draft!!,
                            preserved,
                            workoutId,
                            slotId,
                        )
                ) {
                    "Use a reviewed programme substitution to change this exercise."
                }
            }
            val slot = gymSlotFromInput(slotId, exercise, input, newId = newId)
            val index = rows.indexOfFirst { it.id() == slot.id() }
            if (slotId != null) require(index >= 0) { "Reload the changed workout." }
            layout(workout)?.let { plan ->
                val block = plan.structure!!.blockOf(slot.id()) ?: plan.structure!!.blocks.last()
                return@edit withLayout(workout, plan.put(slot, block.id))
            }
            if (index < 0) rows.add(slot) else rows[index] = slot
            withSlots(workout, rows)
        }

    fun removeSlot(workoutId: String, slotId: String) =
        edit(workoutId) { workout ->
            require(workout.definition().slots().any { it.id() == slotId }) {
                "Reload the changed workout."
            }
            layout(workout)?.let {
                return@edit withLayout(workout, it.remove(slotId))
            }
            withSlots(workout, workout.definition().slots().filterNot { it.id() == slotId })
        }

    fun reorder(workoutId: String, slotId: String, delta: Int) =
        edit(workoutId) { workout ->
            val rows = workout.definition().slots().toMutableList()
            val index = rows.indexOfFirst { it.id() == slotId }
            require(index >= 0 && index + delta in rows.indices) {
                "Choose an adjacent exercise position."
            }
            layout(workout)?.let {
                return@edit withLayout(workout, it.move(slotId, delta))
            }
            val slot = rows.removeAt(index)
            rows.add(index + delta, slot)
            withSlots(workout, rows)
        }

    /** 0.34: makes one workout a week of the open preview conditioning, when asked. */
    fun addConditioning(objective: ConditioningCoach.Objective) = command { before ->
        check(!before.accepted && !before.superseded) {
            "A programme you started cannot be edited directly. Change future workouts instead."
        }
        val old = before.draft ?: error("Open a preview first.")
        val programme = old.programme()
        val protected =
            if (programme.parentRevision() > 0)
                programmeProtectedIds(programmes.reviewRevision(old.before()!!))
            else emptySet()
        val result =
            ConditioningProgramme.weekly(
                programme,
                objective,
                conditioningInputs(protected, before.favourites),
            )
        val next = old.withProgramme(result.programme, old.substitutions())
        repository.save(next, old.revision())
        before.copy(
            draft = next,
            notice =
                "${result.changed} ${if (result.changed == 1) "workout is" else "workouts are"} now conditioning. Every other workout is unchanged.",
        )
    }

    /** What a programme's conditioning days need to know, gathered once. */
    private fun conditioningInputs(
        protected: Set<String>,
        favourites: Set<String>,
    ): ConditioningProgramme.Inputs {
        val planned = climbing.sessions().map { HybridCoordination.climb(it).date }
        val climbs =
            season
                .climbs()
                .filter { it.state == org.racedaydreams.domain.climbing.PlannedClimb.State.PLANNED }
                .map { HybridCoordination.climb(it).date }
        val runs =
            coaching
                .current()
                ?.plan()
                ?.workouts()
                .orEmpty()
                .map(HybridCoordination::run)
                .filter { HybridCoordination.Demand.LOWER_BODY in it.demands }
                .map { it.date }
        return ConditioningProgramme.Inputs(
            now(),
            today(),
            goals.conditioning(emptyList()),
            runs.toSet(),
            (planned + climbs).toSet(),
            season.season().races.map { it.date }.toSet(),
            protected,
            exclusions.exclusions().map { it.exerciseId() }.toSet() +
                user.choices().filter { it.archived() }.map { it.exerciseId() },
            favourites,
        )
    }

    /** 0.35: what HYROX planning reads, gathered once. */
    private fun hyroxInputs(protected: Set<String>, goalLifts: Set<String>): HyroxProgramme.Inputs {
        val day = today()
        val runs =
            coaching
                .current()
                ?.plan()
                ?.workouts()
                .orEmpty()
                .map(HybridCoordination::run)
                .filter { HybridCoordination.Demand.LOWER_BODY in it.demands }
                .map { it.date }
        val climbs =
            season
                .climbs()
                .filter { it.state == org.racedaydreams.domain.climbing.PlannedClimb.State.PLANNED }
                .map { HybridCoordination.climb(it).date }
        val feeling = goals.conditioning(emptyList()).feeling
        return HyroxProgramme.Inputs(
            now(),
            day,
            recentActual(RECENT_LIMIT),
            weeklyKm(),
            goalLifts,
            runs.toSet(),
            climbs.toSet(),
            season
                .season()
                .races
                .filter { it.hyrox == null || !it.isAhead(day) }
                .map { it.date }
                .toSet(),
            protected,
            exclusions.exclusions().map { it.exerciseId() }.toSet() +
                user.choices().filter { it.archived() }.map { it.exerciseId() },
            // Only what the athlete says eases the plan; readings from a watch never do.
            feeling != null && feeling != org.racedaydreams.domain.wellbeing.Feeling.GOOD,
            season
                .season()
                .races
                .filter {
                    it.state == RaceState.COMPLETED && it.date.toEpochDay() <= day.toEpochDay()
                }
                .mapNotNull { race ->
                    PostRaceRecovery.window(
                            PostRaceRecovery.CompletedRace(race.date, race.distance, race.effort)
                        )
                        ?.let { race.date.plusDays(it.easyOnlyDays.toLong()) }
                }
                .maxByOrNull { it.toEpochDay() },
        )
    }

    /** The runner's own usual week, as every other screen reads it. */
    private fun weeklyKm(): Double? {
        val until = now()
        val derived =
            BaselineEngine.derive(
                activities.activitySummaries(),
                Instants.ofEpochSecond(until.getEpochSecond() - 84 * 86400L),
                until,
            )
        val usual =
            BaselineEngine.applyManualOverlay(
                    derived,
                    baselines.savedManualBaseline(),
                    baselines.manualBaselineRecordedAt(),
                )
                .weeklyDistanceKm()
        // 0.35: runs inside recent workouts are running too, unless a recorded run holds them.
        val month = until.getEpochSecond() - 28 * 86400L
        val inside =
            BlockParts.extraKilometres(
                recentActual(RECENT_LIMIT).filter { it.startedAt().getEpochSecond() >= month },
                activities.activitySummaries(),
            ) / 4
        return if (inside > 0) (usual ?: 0.0) + inside else usual
    }

    /** 0.35: gives chosen gym days of the open preview station work, or fits them to new facts. */
    fun addHyrox() = command { before ->
        check(!before.accepted && !before.superseded) {
            "A programme you started cannot be edited directly. Change future workouts instead."
        }
        val old = before.draft ?: error("Open a preview first.")
        val programme = old.programme()
        val race =
            requireNotNull(hyroxRace(season.season(), today())) {
                "Add a HYROX race in Your races first."
            }
        val result =
            HyroxProgramme.apply(
                programme,
                race,
                hyroxInputs(
                    if (programme.parentRevision() > 0)
                        programmeProtectedIds(programmes.reviewRevision(old.before()!!))
                    else emptySet(),
                    goals.policy().goals.mapNotNull { it.exerciseId }.toSet(),
                ),
            )
        val next =
            if (result.added + result.updated + result.eased == 0) old
            else
                old.withProgramme(result.programme, old.substitutions()).also {
                    repository.save(it, old.revision())
                }
        val counted =
            listOfNotNull(
                result.added
                    .takeIf { it > 0 }
                    ?.let {
                        "$it ${if (it == 1) "workout now trains" else "workouts now train"} for ${race.title}."
                    },
                result.updated
                    .takeIf { it > 0 }
                    ?.let { "$it ${if (it == 1) "workout was" else "workouts were"} updated." },
            )
        before.copy(
            draft = next,
            notice =
                (counted.ifEmpty { listOf("Your station workouts already fit.") } + result.notes)
                    .joinToString(" "),
        )
    }

    private fun programmeSwapContext(
        current: StrengthGenerationState,
        review: ProgrammeSwapReview,
    ): ExerciseSubstitutionEngine.Context {
        val draft = current.draft ?: error("Open your saved changes first.")
        require(
            !current.accepted &&
                !current.superseded &&
                draft.id() == review.draftId &&
                draft.revision() == review.draftRevision
        ) {
            "This preview changed. Reopen its replacement choices."
        }
        require(programmes.currentReference() == draft.before()) {
            "Your programme changed. Start the changes again."
        }
        val settings = draft.programme().settings()
        val choices = user.choices()
        val recent =
            recentActual(10)
                .flatMap { it.exercises().map { block -> block.exercise().id() } }
                .toSet()
        return ExerciseSubstitutionEngine.Context(
            review.original,
            settings.goal(),
            settings.experience(),
            settings
                .on(
                    draft
                        .programme()
                        .workouts()
                        .first { it.id() == review.workoutId }
                        .date()
                        .getDayOfWeek()
                )
                .equipment(),
            exclusions.exclusions().map { it.exerciseId() }.toSet() +
                choices.filter { it.archived() }.map { it.exerciseId() },
            choices.filter { it.favourite() && !it.archived() }.map { it.exerciseId() }.toSet(),
            recent,
            review.reason,
        )
    }

    fun openProgrammeSwap(workoutId: String, slotId: String) = command { before ->
        val draft = before.draft ?: error("Open your saved changes first.")
        require(draft.programme().parentRevision() > 0) {
            "Edit unaccepted template exercises in the target editor."
        }
        val preserved = programmes.reviewRevision(draft.before()!!)
        val workout = draft.programme().workouts().first { it.id() == workoutId }
        require(
            workout.date().toEpochDay() >= draft.programme().effectiveFrom().toEpochDay() &&
                workoutId !in programmeProtectedIds(preserved)
        ) {
            "Earlier and completed workouts are read only."
        }
        require(
            ConcreteStrengthProgrammeEditor.retainedIntent(
                draft,
                preserved.programme(),
                workoutId,
                slotId,
            )
        ) {
            "This newly drafted intent can be edited before activation."
        }
        val slot = workout.definition().slots().first { it.id() == slotId }
        val review =
            ProgrammeSwapReview(
                draft.id(),
                draft.revision(),
                workoutId,
                slotId,
                slot.exercise(),
                ExerciseSubstitutionEngine.Reason.EQUIPMENT_BUSY,
            )
        val context = programmeSwapContext(before, review)
        before.copy(
            swapReview = review.copy(suggestions = ExerciseSubstitutionEngine.rank(context, 50))
        )
    }

    fun programmeSwapReason(reason: ExerciseSubstitutionEngine.Reason) = command { before ->
        val review =
            (before.swapReview ?: error("Open replacement choices first.")).copy(reason = reason)
        before.copy(
            swapReview =
                review.copy(
                    suggestions =
                        ExerciseSubstitutionEngine.rank(programmeSwapContext(before, review), 50)
                )
        )
    }

    fun closeProgrammeSwap() {
        if (!mutable.value.busy) mutable.update { it.copy(swapReview = null, error = null) }
    }

    fun useProgrammeSwap(replacementId: String, target: GymSlotInput?, allFuture: Boolean) =
        command { before ->
            val review = before.swapReview ?: error("Review replacement choices first.")
            val context = programmeSwapContext(before, review)
            val suggestion =
                ExerciseSubstitutionEngine.rank(context, 50).firstOrNull {
                    it.exercise().id() == replacementId
                } ?: error("This replacement is unavailable or excluded. Review the choices again.")
            val draft = before.draft!!
            val preserved = programmes.reviewRevision(draft.before()!!)
            val changedTarget =
                target?.let {
                    gymSlotFromInput(review.slotId, suggestion.exercise(), it, newId = newId)
                        .target()
                }
            val next =
                ConcreteStrengthProgrammeEditor.substitute(
                    draft,
                    preserved.programme(),
                    review.workoutId,
                    review.slotId,
                    context,
                    replacementId,
                    changedTarget,
                    programmeProtectedIds(preserved),
                    allFuture,
                    now(),
                )
            repository.save(next, draft.revision())
            before.copy(
                draft = next,
                swapReview = null,
                notice = "Replacement saved. Review it and start it when you are ready.",
            )
        }

    private fun progressionAdvice(slot: GymWorkoutDefinition.Slot) =
        StrengthTargetProgression.review(
            slot,
            recentActual(40),
            now(),
            goals.guide(slot.exercise().id()),
            goals.levelNotes(null),
        )

    fun reviewProgression(workoutId: String, slotId: String) = command { before ->
        require(!before.accepted && !before.superseded) { "Start changing future workouts first." }
        val draft = before.draft ?: error("Open a saved preview first.")
        val workout = draft.programme().workouts().first { it.id() == workoutId }
        require(
            workout.date().toEpochDay() >= draft.programme().effectiveFrom().toEpochDay() &&
                workoutId !in before.protectedWorkoutIds
        ) {
            "Earlier, completed and active workouts cannot be changed."
        }
        val slot = workout.definition().slots().first { it.id() == slotId }
        val history = recentActual(40)
        val advice =
            StrengthTargetProgression.review(
                slot,
                history,
                now(),
                goals.guide(slot.exercise().id()),
                goals.levelNotes(draft.programme()),
            )
        before.copy(
            progressionReview =
                ProgrammeProgressionReview(
                    draft.id(),
                    draft.revision(),
                    workoutId,
                    slot,
                    advice,
                    history.filter { it.id() in advice.supportingSessionIds() },
                    runCatching {
                            org.racedaydreams.domain.body.MassUnit.valueOf(
                                settings.getSetting("mass.unit") ?: "KG"
                            )
                        }
                        .getOrDefault(org.racedaydreams.domain.body.MassUnit.KG),
                )
        )
    }

    fun closeProgression() {
        if (!mutable.value.busy) mutable.update { it.copy(progressionReview = null, error = null) }
    }

    /** A reviewed optional reference/task is written only to this unaccepted dated proposal. */
    fun saveProgressionProposal() {
        val reviewed = mutable.value.progressionReview ?: return
        edit(
            reviewed.workoutId,
            decisionReason =
                "Athlete saved an optional target proposal for ${reviewed.slot.exercise().name()}. ${reviewed.advice.reason()} Supporting logged sessions: ${reviewed.advice.supportingSessionIds().joinToString(", ")}. Other dates and entered sets remain unchanged.",
        ) { workout ->
            val current = mutable.value.draft ?: error("Open this preview again.")
            require(
                current.id() == reviewed.draftId && current.revision() == reviewed.draftRevision
            ) {
                "The preview changed. Review progression again."
            }
            val slot = workout.definition().slots().first { it.id() == reviewed.slot.id() }
            require(slot == reviewed.slot) { "The target changed. Review progression again." }
            val fresh = progressionAdvice(slot)
            require(fresh == reviewed.advice && fresh.proposedTarget() != null) {
                "Your recent sets changed or are too few. Review progression again."
            }
            withSlots(
                workout,
                workout.definition().slots().map {
                    if (it.id() == slot.id()) it.copy(target = fresh.proposedTarget()) else it
                },
            )
        }
    }

    fun openHistory() = command {
        it.copy(historyOpen = true, historyPage = 0, historicalProgramme = null)
    }

    fun historyPage(delta: Int) = command {
        it.copy(historyPage = (it.historyPage + delta).coerceAtLeast(0), historicalProgramme = null)
    }

    fun reviewHistorical(id: String, revision: Int) = command {
        it.copy(
            historicalProgramme =
                programmes.programme(id, revision) ?: error("This earlier version is unavailable.")
        )
    }

    fun historicalList() {
        if (!mutable.value.busy)
            mutable.update { it.copy(historicalProgramme = null, error = null) }
    }

    fun closeHistory() {
        if (!mutable.value.busy)
            mutable.update {
                it.copy(historyOpen = false, historicalProgramme = null, error = null)
            }
    }

    fun activate(reviewed: ConcreteStrengthProgrammeDraft, decisionId: String, done: () -> Unit) =
        command(done) { before ->
            repository.activate(reviewed, decisionId)
            before.copy(
                draft = null,
                notice = "Programme started. Earlier versions and all your sets are kept.",
            )
        }
}
