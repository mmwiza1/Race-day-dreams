package org.racedaydreams.domain.preparation026

import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.racedaydreams.domain.WorkoutCategory
import org.racedaydreams.domain.WorkoutSegment
import org.racedaydreams.domain.activity.ActivityRecord
import org.racedaydreams.domain.activity.PhysicalRunSessions
import org.racedaydreams.domain.activity.RecordedWeekAggregation
import org.racedaydreams.domain.activity.SourceIdentity
import org.racedaydreams.domain.coaching025.Fixtures025
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.settings.SettingsRepository
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.support.RunningRoutines
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.Offsets

/** 0.26 Parts 9B–9D: shared preparation engine, running and strength preparation. */
class PreparationEngine026Test {
    private val now: Instant = Instant.parse("2027-02-01T18:00:00Z")
    private val day: LocalDate = LocalDate.of(2027, 1, 30)

    private class MemorySettings : SettingsRepository {
        val values = HashMap<String, String>()

        override fun getSetting(key: String): String? = values[key]

        override fun putSetting(key: String, value: String) {
            values[key] = value
        }

        override fun removeSetting(key: String) {
            values.remove(key)
        }
    }

    private fun slot(
        id: String,
        sets: Int = 3,
        min: Int = 5,
        max: Int = 8,
        load: Double? = null,
        rest: Int = 120,
        slotId: String = id,
    ) =
        GymWorkoutDefinition.Slot(
            slotId,
            Fixtures025.exercise(id),
            GymWorkoutDefinition.Target(sets, min, max, null, null, null, rest, load),
            null,
        )

    private fun context(
        vararg slots: GymWorkoutDefinition.Slot,
        minutes: Int? = 45,
        experience: GymProgramme.Experience = GymProgramme.Experience.INTERMEDIATE,
        equipment: Set<String>? = setOf("full gym"),
        history: List<StrengthSession> = emptyList(),
        increments: LoadIncrements = LoadIncrements.UNKNOWN,
    ) =
        StrengthPreparationContext(
            slots.toList(),
            minutes,
            experience,
            history,
            now,
            equipment?.let { GymNowWorkouts.capabilities(it) },
            increments = increments,
        )

    // ----- 9B: shared engine -----

    @Test
    fun suitabilityInventoryUsesOnlyLiveCatalogueEntries() {
        val all = PreparationSuitability.all()
        assertEquals(88, all.size)
        val byUse = all.groupingBy { it.use }.eachCount()
        assertEquals(6, byUse[PreparationSuitability.Use.GENERAL_RAISE])
        assertEquals(6, byUse[PreparationSuitability.Use.REHEARSAL])
        assertEquals(21, byUse[PreparationSuitability.Use.ACTIVATION])
        assertEquals(29, byUse[PreparationSuitability.Use.DYNAMIC_MOBILITY])
        assertEquals(26, byUse[PreparationSuitability.Use.POST_SESSION_STRETCH])
        for (entry in all) {
            assertNotNull(ExerciseCatalog.definition(entry.id), entry.id)
            assertNull(ExerciseCatalog.legacyDuplicateOf(entry.id), entry.id)
        }
        // Post-session stretches are never offered as pre-session preparation.
        assertTrue(
            PreparationSuitability.candidates(
                    PreparationSuitability.Use.DYNAMIC_MOBILITY,
                    emptySet(),
                    GymProgramme.Experience.BEGINNER,
                    emptySet(),
                )
                .none { it.use == PreparationSuitability.Use.POST_SESSION_STRETCH }
        )
    }

    @Test
    fun preferencesResolveWithOverridesAndUnknownValues() {
        val all = PreparationLevel.entries
        val noExtended = all - PreparationLevel.EXTENDED
        assertEquals(
            PreparationChoice(PreparationLevel.STANDARD, true),
            PreparationPreferences.resolve(PreparationPreference.SHOW_STANDARD, null, all),
        )
        assertEquals(
            PreparationLevel.QUICK,
            PreparationPreferences.resolve(PreparationPreference.QUICK_BY_DEFAULT, null, all).level,
        )
        val hidden = PreparationPreferences.resolve(PreparationPreference.HIDE, null, all)
        assertEquals(PreparationLevel.SKIP, hidden.level)
        assertFalse(hidden.visible)
        val opened =
            PreparationPreferences.resolve(PreparationPreference.HIDE, PreparationLevel.QUICK, all)
        assertTrue(opened.visible)
        assertEquals(PreparationLevel.QUICK, opened.level)
        assertEquals(
            PreparationLevel.STANDARD,
            PreparationPreferences.resolve(
                    PreparationPreference.SHOW_STANDARD,
                    PreparationLevel.EXTENDED,
                    noExtended,
                )
                .level,
        )
        assertTrue(PreparationChoice(PreparationLevel.STANDARD, true).collapsed)

        val settings = MemorySettings()
        assertEquals(PreparationPreference.SHOW_STANDARD, PreparationPreferences.read(settings))
        PreparationPreferences.write(settings, PreparationPreference.HIDE)
        assertEquals("HIDE", settings.values[PreparationPreferences.PREFERENCE_KEY])
        PreparationPreferences.write(settings, PreparationPreference.SHOW_STANDARD)
        assertTrue(settings.values.isEmpty(), "the default is stored as absence")
        settings.putSetting(PreparationPreferences.PREFERENCE_KEY, "SOMETHING_NEWER")
        assertEquals(PreparationPreference.SHOW_STANDARD, PreparationPreferences.read(settings))
    }

    @Test
    fun progressRoundTripsAndIgnoresUnknownOrMalformedValues() {
        val progress =
            PreparationProgress(PreparationDiscipline.STRENGTH, "gym:2027-02-01;a=b%c ü")
                .choose(PreparationLevel.QUICK)
                .complete("mobilise:cat-cow")
                .complete("raise:march")
                .replace("mobilise:cat-cow", "thread-the-needle")
        val text = PreparationProgressCodec.encode(progress)
        assertEquals(progress, PreparationProgressCodec.decode(text))
        assertNull(PreparationProgressCodec.decode("v9;d=STRENGTH;k=x"))
        assertNull(PreparationProgressCodec.decode("v1;garbage"))
        assertNull(PreparationProgressCodec.decode("v1;d=STRENGTH;k=%E"))
        assertNull(PreparationProgressCodec.decode(null))
        assertNull(PreparationProgressCodec.decode("v1;d=RUNNING;k=x;o=ULTRA;s=0;c=;r=")!!.override)

        val settings = MemorySettings()
        PreparationProgressStore.write(settings, progress)
        assertEquals(
            progress,
            PreparationProgressStore.read(
                settings,
                PreparationDiscipline.STRENGTH,
                progress.workoutKey,
            ),
        )
        // Progress for another workout is never applied.
        val other =
            PreparationProgressStore.read(settings, PreparationDiscipline.STRENGTH, "gym:other")
        assertTrue(other.completedItems.isEmpty())
        assertNull(other.override)
        settings.putSetting(
            PreparationProgressStore.key(PreparationDiscipline.STRENGTH),
            "corrupted",
        )
        assertTrue(
            PreparationProgressStore.read(settings, PreparationDiscipline.STRENGTH, "gym:x")
                .completedItems
                .isEmpty()
        )
    }

    @Test
    fun statusDistinguishesNotStartedPartialCompletedAndSkipped() {
        val plan =
            StrengthPreparation.plan(
                context(slot("back-squat", load = 100.0)),
                PreparationLevel.STANDARD,
            )
        val progress = PreparationProgress(PreparationDiscipline.STRENGTH, "w")
        assertEquals(PreparationStatus.NOT_STARTED, progress.status(plan))
        val general = plan.items.filter { it.warmUpSets == null }
        val ticked = general.fold(progress) { p, item -> p.complete(item.id) }
        assertEquals(PreparationStatus.PARTIALLY_COMPLETED, ticked.status(plan))
        // A tick never completes warm-up sets: only recorded warm-up sets do.
        val ticksOnly = plan.items.fold(progress) { p, item -> p.complete(item.id) }
        assertEquals(PreparationStatus.PARTIALLY_COMPLETED, ticksOnly.status(plan))
        assertEquals(PreparationStatus.COMPLETED, ticked.status(plan, setOf("back-squat")))
        assertEquals(PreparationStatus.SKIPPED, ticked.skip().status(plan))
    }

    @Test
    fun generationIsDeterministicAndSkipIsAlwaysOffered() {
        val strength =
            context(slot("back-squat", load = 100.0), slot("romanian-deadlift", load = 80.0))
        assertEquals(StrengthPreparation.options(strength), StrengthPreparation.options(strength))
        assertTrue(StrengthPreparation.plan(strength, PreparationLevel.SKIP).items.isEmpty())
        val running = RunningPreparationContext(WorkoutCategory.INTERVALS)
        assertEquals(RunningPreparation.options(running), RunningPreparation.options(running))
        for (options in
            listOf(
                StrengthPreparation.options(strength),
                RunningPreparation.options(running),
            )) assertTrue(PreparationLevel.SKIP in options.levels)
    }

    // ----- 9C: running -----

    private fun warmUpSegment() =
        WorkoutSegment(
            WorkoutSegment.Kind.WARM_UP,
            null,
            org.racedaydreams.domain.time.Durations.ofMinutes(10),
            null,
            null,
            null,
            null,
            null,
        )

    @Test
    fun everyRunningCategoryFitsTheExistingRoutineTime() {
        for (category in WorkoutCategory.entries) for (runner in RunnerStatus.entries) {
            val context =
                RunningPreparationContext(
                    category,
                    raceDistanceKm = if (category == WorkoutCategory.RACE) 10.0 else null,
                    runner = runner,
                )
            assertEquals(
                RunningRoutines.warmup(
                    category,
                    if (category == WorkoutCategory.RACE) 10.0 else 0.0,
                ),
                RunningPreparation.routineId(context),
            )
            val quick = RunningPreparation.plan(context, PreparationLevel.QUICK)
            val standard = RunningPreparation.plan(context, PreparationLevel.STANDARD)
            assertTrue(standard.estimatedSeconds <= standard.reservedSeconds, "$category $runner")
            assertTrue(quick.estimatedSeconds <= standard.estimatedSeconds, "$category $runner")
            assertEquals(0, standard.additionalSeconds)
            if (runner == RunnerStatus.RETURNING)
                assertEquals(
                    RunningPreparation.plan(
                            context.copy(runner = RunnerStatus.ESTABLISHED),
                            PreparationLevel.QUICK,
                        )
                        .items,
                    standard.items,
                    "R2: returning STANDARD is an established runner's QUICK: $category",
                )
            for (plan in
                listOf(
                    quick,
                    standard,
                    RunningPreparation.plan(context, PreparationLevel.EXTENDED),
                )) assertTrue(
                plan.routineId in RunningRoutines.all().map { it.id() },
                "A11: no new routine IDs",
            )
            if (category == WorkoutCategory.RECOVERY_RUN || category == WorkoutCategory.EASY_RUN)
                assertTrue(quick.estimatedSeconds <= 120, "R3: quick ${quick.estimatedSeconds}")
            if (runner != RunnerStatus.ESTABLISHED)
                assertTrue(
                    standard.items.none { it.phase == PreparationPhase.STRIDES },
                    "no strides while building up: $category",
                )
        }
    }

    @Test
    fun warmUpSegmentReplacesTheJogAndHostsTheStrides() {
        val context =
            RunningPreparationContext(WorkoutCategory.INTERVALS, segments = listOf(warmUpSegment()))
        val plan = RunningPreparation.plan(context, PreparationLevel.STANDARD)
        assertTrue(plan.items.none { it.movementId == "jog" }, "no duplicate warm-up running")
        val strides = plan.items.single { it.phase == PreparationPhase.STRIDES }
        assertEquals(SegmentAssociation.END_OF_WARM_UP_SEGMENT, strides.association)
        // Skipping preparation never touches the planned segments.
        val skip = RunningPreparation.plan(context, PreparationLevel.SKIP)
        assertTrue(skip.items.isEmpty())
        assertTrue(skip.notes.any { it.contains("warm-up segment is unchanged") })
        assertEquals(1, context.segments.size)
    }

    @Test
    fun raceDistancesShapePreparation() {
        val fiveK = RunningPreparationContext(WorkoutCategory.RACE, raceDistanceKm = 5.0)
        val short = RunningPreparation.plan(fiveK, PreparationLevel.STANDARD)
        assertTrue(short.items.any { it.phase == PreparationPhase.STRIDES })
        assertTrue(short.items.all { it.association == SegmentAssociation.BEFORE_RACE_SEPARATE })
        val half =
            RunningPreparation.plan(
                RunningPreparationContext(WorkoutCategory.RACE, raceDistanceKm = 21.1),
                PreparationLevel.STANDARD,
            )
        assertTrue(half.items.none { it.phase == PreparationPhase.STRIDES })
        assertTrue(
            RunningPreparation.plan(
                    RunningPreparationContext(WorkoutCategory.RACE, raceDistanceKm = 21.1),
                    PreparationLevel.EXTENDED,
                )
                .items
                .none { it.phase == PreparationPhase.STRIDES },
            "R9: no half-marathon strides by default",
        )
        assertEquals("warm-race-half", half.routineId)
        val marathon = RunningPreparationContext(WorkoutCategory.RACE, raceDistanceKm = 42.2)
        assertFalse(PreparationLevel.EXTENDED in RunningPreparation.offeredLevels(marathon))
        val m = RunningPreparation.plan(marathon, PreparationLevel.EXTENDED)
        assertEquals(PreparationLevel.STANDARD, m.level)
        assertTrue(m.items.none { it.movementId == "jog" || it.phase == PreparationPhase.STRIDES })
        assertTrue(m.estimatedSeconds <= 180 + 60)
    }

    @Test
    fun indoorAndRecentLegTrainingAdjustThePlan() {
        val indoor =
            RunningPreparation.plan(
                RunningPreparationContext(WorkoutCategory.TEMPO_THRESHOLD_RUN, indoor = true),
                PreparationLevel.EXTENDED,
            )
        assertTrue(indoor.items.none { it.movementId == "lunge" }, "no travelling drills on a belt")
        assertTrue(indoor.items.any { it.title == "Treadmill pick-ups" })
        val legs =
            RunningPreparation.plan(
                RunningPreparationContext(
                    WorkoutCategory.EASY_RUN,
                    recentDemandingLowerBody = true,
                ),
                PreparationLevel.STANDARD,
            )
        assertTrue(legs.items.any { it.movementId == "ankle" })
        assertTrue(legs.notes.any { it.contains("trained legs hard") })
        val hills = RunningPreparationContext(WorkoutCategory.EASY_RUN, hills = true)
        assertEquals("warm-quality", RunningPreparation.routineId(hills))
    }

    @Test
    fun separateRaceWarmUpCountsAsRunningButNeverAsTheRace() {
        val start = Instant.parse("2027-01-31T08:30:00Z").epochSecond
        fun record(id: String, from: Long, minutes: Long, metres: Double, planned: String?) =
            ActivityRecord(
                id,
                SourceIdentity("native", id, null),
                Instant.ofEpochSecond(from),
                Instant.ofEpochSecond(from + minutes * 60),
                null,
                null,
                metres,
                null,
                null,
                null,
                null,
                null,
                null,
                "",
                emptyList(),
                emptyList(),
                planned,
                null,
            )
        val warmUp = record("warm", start, 15, 2_000.0, null)
        val race = record("race", start + 30 * 60, 120, 21_100.0, "race-plan")
        val sessions = PhysicalRunSessions.sessions(listOf(warmUp, race))
        assertEquals(2, sessions.size, "two separate runs, neither a duplicate")
        val week =
            RecordedWeekAggregation.weekly(listOf(warmUp, race), CalendarDates.of(2027, 1, 31), 1) {
                    CalendarDates.atOffset(it, Offsets.ofTotalSeconds(0))
                }
                .single()
        assertEquals(23_100.0, week.distanceMetres(), "real mileage counted once each")
        assertEquals(
            listOf("race"),
            listOf(warmUp, race).filter { it.plannedWorkoutId() == "race-plan" }.map { it.id() },
        )
        assertEquals(21_100.0, race.distanceMetres())
    }

    // ----- 9D: strength -----

    @Test
    fun barbellRampsComeFromPlannedLoadAndNeverReachTheWorkingLoad() {
        val sets =
            WarmUpSetPlanner.plan(
                slot("back-squat", load = 100.0, max = 5),
                emptyList(),
                now,
                PreparationLevel.STANDARD,
                GymProgramme.Experience.INTERMEDIATE,
            )
        assertEquals(WarmUpBasis.PLANNED_WORKING_LOAD, sets.basis)
        assertEquals(LoadLabel.TOTAL, sets.loadLabel)
        assertTrue(sets.incrementsAssumed)
        val kg = sets.steps.map { it.kilograms!! }
        assertEquals(kg.sorted(), kg)
        assertTrue(kg.all { it > 0 && it < 100.0 })
        assertTrue(kg.all { (it / 2.5) % 1.0 == 0.0 }, "$kg on 2.5 kg steps")
        assertEquals(sets.steps.size, sets.rest.size)
        assertTrue(sets.rest.last().minimumSeconds >= 60)
        // A known 15 kg bar: no step is lighter than the bar.
        val light =
            WarmUpSetPlanner.plan(
                slot("back-squat", load = 30.0),
                emptyList(),
                now,
                PreparationLevel.STANDARD,
                GymProgramme.Experience.BEGINNER,
                increments = LoadIncrements(barbellKg = 15.0, barbellStepKg = 1.25),
            )
        assertTrue(light.steps.all { (it.kilograms ?: 15.0) >= 15.0 })
        assertFalse(light.incrementsAssumed)
        // An unknown bar is never assumed to weigh 20 kg.
        val unknownBar =
            WarmUpSetPlanner.plan(
                slot("back-squat", load = 30.0),
                emptyList(),
                now,
                PreparationLevel.STANDARD,
                GymProgramme.Experience.BEGINNER,
            )
        assertTrue(unknownBar.steps.none { it.kilograms == 20.0 && !it.emptyBar })
    }

    @Test
    fun recentWorkingSetsWithoutEffortSupportRampsButNeverWarmUps() {
        val history =
            listOf(
                Fixtures025.session(
                    "s",
                    day,
                    null,
                    Fixtures025.sets(
                        "dumbbell-bench-press",
                        3,
                        8,
                        30.0,
                        load = ExerciseConventions.Load.EACH_IMPLEMENT,
                    ),
                )
            )
        // Older records without a stated load convention stay ambiguous: no weights from them.
        val ambiguous =
            listOf(
                Fixtures025.session(
                    "old",
                    day,
                    null,
                    Fixtures025.sets("dumbbell-bench-press", 3, 8, 30.0),
                )
            )
        assertEquals(
            WarmUpBasis.QUALITATIVE,
            WarmUpSetPlanner.plan(
                    slot("dumbbell-bench-press"),
                    ambiguous,
                    now,
                    PreparationLevel.STANDARD,
                    GymProgramme.Experience.INTERMEDIATE,
                )
                .basis,
        )
        val sets =
            WarmUpSetPlanner.plan(
                slot("dumbbell-bench-press"),
                history,
                now,
                PreparationLevel.STANDARD,
                GymProgramme.Experience.INTERMEDIATE,
            )
        assertEquals(WarmUpBasis.RECENT_COMPARABLE_SETS, sets.basis)
        assertEquals(LoadLabel.PER_DUMBBELL, sets.loadLabel)
        assertTrue(sets.steps.all { it.kilograms!! < 30.0 })
        val warmOnly =
            listOf(
                Fixtures025.session(
                    "w",
                    day,
                    null,
                    Fixtures025.exercise("dumbbell-bench-press") to
                        (1..3).map { Fixtures025.set("w$it", 8, 30.0, warm = true) },
                )
            )
        val none =
            WarmUpSetPlanner.plan(
                slot("dumbbell-bench-press"),
                warmOnly,
                now,
                PreparationLevel.STANDARD,
                GymProgramme.Experience.INTERMEDIATE,
            )
        assertEquals(WarmUpBasis.QUALITATIVE, none.basis)
        assertTrue(none.steps.all { it.kilograms == null })
    }

    @Test
    fun settingsBodyweightTimedAndUnknownConfigurationsStayQualitative() {
        for (id in listOf("q-rope-seated-horizontal-row", "push-up", "plank", "overhead-march")) {
            val sets =
                WarmUpSetPlanner.plan(
                    GymWorkoutDefinition.Slot(id, Fixtures025.exercise(id), null, null),
                    emptyList(),
                    now,
                    PreparationLevel.STANDARD,
                    GymProgramme.Experience.INTERMEDIATE,
                )
            assertEquals(WarmUpBasis.QUALITATIVE, sets.basis, id)
            assertTrue(sets.steps.all { it.kilograms == null }, id)
            assertNull(sets.workingKilograms, id)
        }
    }

    @Test
    fun laterExercisesOfAPreparedPatternGetBriefOrNoRamps() {
        val plan =
            StrengthPreparation.plan(
                context(
                    slot("back-squat", load = 100.0),
                    slot("front-squat", load = 70.0),
                    slot("goblet-squat", load = 24.0),
                    minutes = 75,
                ),
                PreparationLevel.STANDARD,
            )
        val ramps = plan.items.mapNotNull { it.warmUpSets }
        assertEquals("back-squat", ramps.first().exerciseId)
        assertFalse(ramps.first().brief)
        assertTrue(ramps.drop(1).all { it.brief }, ramps.toString())
    }

    @Test
    fun preparationNeverLengthensShortSessionsOrDropsWorkingExercises() {
        for (minutes in listOf(20, 30, 45, 75)) for (focus in GymNowWorkouts.Focus.entries) {
            val generated =
                GymNowWorkouts.generate(
                    "now",
                    now,
                    GymNowWorkouts.Request(
                        minutes,
                        setOf("full gym"),
                        focus,
                        GymProgramme.Goal.STRENGTH,
                        GymProgramme.Experience.INTERMEDIATE,
                        GymProgramme.Priority.BALANCED,
                        GymProgramme.Effort.RPE,
                    ),
                )
            val slots = generated.definition().slots()
            val ctx =
                StrengthPreparationContext(
                    slots,
                    minutes,
                    GymProgramme.Experience.INTERMEDIATE,
                    emptyList(),
                    now,
                    GymNowWorkouts.capabilities(setOf("full gym")),
                )
            for (level in listOf(PreparationLevel.QUICK, PreparationLevel.STANDARD)) {
                val plan = StrengthPreparation.plan(ctx, level)
                assertTrue(
                    plan.estimatedSeconds <= plan.reservedSeconds,
                    "$minutes min $focus $level: ${plan.estimatedSeconds} > ${plan.reservedSeconds}",
                )
                assertEquals(0, plan.additionalSeconds)
            }
            assertEquals(slots, generated.definition().slots(), "working exercises untouched")
            if (minutes == 20)
                assertTrue(
                    StrengthPreparation.reservedSeconds(slots, minutes) <= 180 + 90 * slots.size
                )
        }
    }

    @Test
    fun relatedPatternsInAWarmRegionGetABriefRehearsal() {
        // S3/S4: squat ramps fully; the hinge that follows is brief. Bench ramps; the row is brief.
        val lower =
            StrengthPreparation.plan(
                    context(
                        slot("back-squat", load = 120.0),
                        slot("romanian-deadlift", load = 100.0),
                    ),
                    PreparationLevel.STANDARD,
                )
                .items
                .mapNotNull { it.warmUpSets }
        assertEquals(listOf(false, true), lower.map { it.brief })
        assertTrue(lower.last().steps.size == 1)
        val upper =
            StrengthPreparation.plan(
                    context(slot("bench-press", load = 80.0), slot("lat-pulldown", load = 55.0)),
                    PreparationLevel.STANDARD,
                )
                .items
                .mapNotNull { it.warmUpSets }
        assertEquals(listOf(false, true), upper.map { it.brief })
    }

    @Test
    fun armsSessionsGetOnlyAShortGeneralBlock() {
        val plan =
            StrengthPreparation.plan(
                context(slot("dumbbell-curl"), slot("hammer-curl"), slot("cable-curl")),
                PreparationLevel.STANDARD,
            )
        assertEquals(
            StrengthPreparation.Focus.LIGHT,
            StrengthPreparation.focus(listOf(slot("dumbbell-curl"), slot("hammer-curl"))),
        )
        assertTrue(plan.estimatedSeconds <= 180, "${plan.estimatedSeconds}")
        assertTrue(plan.items.none { it.warmUpSets?.basis == WarmUpBasis.PLANNED_WORKING_LOAD })
    }

    @Test
    fun noRampsAreSuggestedAgainAfterWorkingSets() {
        val squat = slot("back-squat", load = 100.0)
        val ctx =
            context(squat)
                .copy(
                    todaySets =
                        listOf(
                            GymExecutionSet(
                                squat.id(),
                                squat.exercise(),
                                Fixtures025.set("done", 5, 100.0),
                            )
                        )
                )
        assertTrue(
            StrengthPreparation.plan(ctx, PreparationLevel.STANDARD).items.none {
                it.warmUpSets != null
            }
        )
    }

    @Test
    fun fittingToTimeKeepsTheLightFirstStep() {
        val ctx =
            context(
                slot("back-squat", load = 120.0, max = 5),
                slot("romanian-deadlift", load = 100.0),
                slot("walking-lunge"),
                minutes = 60,
            )
        for (level in PreparationLevel.entries) for (item in
            StrengthPreparation.plan(ctx, level).items) {
            val sets = item.warmUpSets?.takeIf { !it.brief } ?: continue
            val first = sets.steps.first().percentOfWorking ?: continue
            assertTrue(first <= 60, "${sets.exerciseId} $level starts at $first%")
        }
    }

    @Test
    fun equipmentAndExperienceAreRespected() {
        val bodyweight =
            context(
                slot("bodyweight-squat"),
                slot("push-up"),
                equipment = emptySet(),
                experience = GymProgramme.Experience.BEGINNER,
            )
        for (level in PreparationLevel.entries) for (item in
            StrengthPreparation.plan(bodyweight, level).items) {
            val id = item.catalogueId ?: continue
            assertTrue(
                ExerciseMetadataCatalog.require(id).equipment().availableWith(emptySet()),
                "$id needs equipment",
            )
            assertFalse(id in PreparationSuitability.advancedIds(), "$id is advanced")
        }
        val home = context(slot("goblet-squat", load = 20.0), equipment = setOf("dumbbells"))
        for (item in StrengthPreparation.plan(home, PreparationLevel.EXTENDED).items) {
            val id = item.catalogueId ?: continue
            assertTrue(
                ExerciseMetadataCatalog.require(id)
                    .equipment()
                    .availableWith(GymNowWorkouts.capabilities(setOf("dumbbells"))),
                id,
            )
        }
    }

    @Test
    fun warmUpSetsStayOutOfWorkingAnalytics() {
        val session =
            Fixtures025.session(
                "s",
                day,
                null,
                Fixtures025.exercise("back-squat") to
                    listOf(
                        Fixtures025.set("w1", 5, 40.0, warm = true),
                        Fixtures025.set("w2", 3, 60.0, warm = true),
                    ),
            )
        assertTrue(StrengthSetFacts.facts(session).none { it.working })
    }

    @Test
    fun generationIsFastOnTheDesktopJvm() {
        val history =
            (0 until 400).map { i ->
                Fixtures025.session(
                    "h$i",
                    day.minusDays(i.toLong() % 120),
                    null,
                    Fixtures025.sets("back-squat", 4, 5, 100.0),
                    Fixtures025.sets("dumbbell-bench-press", 4, 8, 30.0),
                )
            }
        val ctx =
            context(
                slot("back-squat"),
                slot("dumbbell-bench-press"),
                slot("lat-pulldown"),
                slot("romanian-deadlift"),
                history = history,
            )
        val first = System.nanoTime()
        StrengthPreparation.options(ctx)
        val initial = (System.nanoTime() - first) / 1e6
        val repeats = 50
        val again = System.nanoTime()
        repeat(repeats) { StrengthPreparation.options(ctx) }
        val repeated = (System.nanoTime() - again) / 1e6 / repeats
        val run = System.nanoTime()
        repeat(repeats) {
            RunningPreparation.options(RunningPreparationContext(WorkoutCategory.INTERVALS))
        }
        val running = (System.nanoTime() - run) / 1e6 / repeats
        println(
            "PREP_BENCH strength initial=%.2fms repeated=%.3fms running=%.3fms history=%d sessions"
                .format(initial, repeated, running, history.size)
        )
        assertTrue(repeated < 250, "desktop budget only; not a mobile measurement")
    }
}
