package org.racedaydreams.domain

import kotlin.test.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.time.*

/** 0.24 Part 7B.1: catalogue corrections, aliases, conventions and legacy duplicates. */
class CatalogueCorrectionsContractTest {
    private val at = Instants.ofEpochSecond(1794218400)
    private val monday = CalendarDates.of(2026, 11, 9)
    private val legacy = setOf("lunge", "forward-lunge", "dumbbell-lunge", "row", "calf-raise")

    private val added7b2 = setOf("bodyweight-bulgarian-split-squat", "bodyweight-walking-lunge")

    /** Every identity published in 0.23.0-test1. None may ever be removed. */
    private val publishedIds =
        listOf(
            "back-squat",
            "front-squat",
            "high-bar-squat",
            "low-bar-squat",
            "pause-squat",
            "box-squat",
            "goblet-squat",
            "hack-squat",
            "pendulum-squat",
            "belt-squat",
            "zercher-squat",
            "smith-machine-squat",
            "leg-press",
            "single-leg-press",
            "leg-extension",
            "sissy-squat",
            "deadlift",
            "sumo-deadlift",
            "trap-bar-deadlift",
            "romanian-deadlift",
            "stiff-leg-deadlift",
            "deficit-deadlift",
            "rack-pull",
            "block-pull",
            "snatch-grip-deadlift",
            "single-leg-rdl",
            "good-morning",
            "cable-pull-through",
            "hip-thrust",
            "barbell-glute-bridge",
            "forward-lunge",
            "reverse-lunge",
            "walking-lunge",
            "barbell-lunge",
            "dumbbell-lunge",
            "lateral-lunge",
            "curtsy-lunge",
            "deficit-reverse-lunge",
            "split-squat",
            "front-foot-elevated-split-squat",
            "step-up",
            "high-step-up",
            "box-step-up",
            "cossack-squat",
            "pistol-squat",
            "lunge",
            "lying-leg-curl",
            "seated-leg-curl",
            "standing-leg-curl",
            "nordic-hamstring-curl",
            "glute-ham-raise",
            "swiss-ball-leg-curl",
            "sliding-leg-curl",
            "calf-raise",
            "standing-calf-raise",
            "seated-calf-raise",
            "leg-press-calf-raise",
            "single-leg-calf-raise",
            "donkey-calf-raise",
            "tibialis-raise",
            "bench-press",
            "close-grip-bench-press",
            "wide-grip-bench-press",
            "incline-bench-press",
            "decline-bench-press",
            "dumbbell-bench-press",
            "incline-dumbbell-press",
            "decline-dumbbell-press",
            "machine-chest-press",
            "smith-machine-bench-press",
            "push-up",
            "weighted-push-up",
            "dip",
            "weighted-dip",
            "cable-fly",
            "pec-deck",
            "dumbbell-fly",
            "row",
            "barbell-row",
            "pendlay-row",
            "dumbbell-row",
            "chest-supported-row",
            "t-bar-row",
            "machine-row",
            "seated-cable-row",
            "meadows-row",
            "inverted-row",
            "pull-up",
            "weighted-pull-up",
            "chin-up",
            "weighted-chin-up",
            "neutral-grip-pull-up",
            "lat-pulldown",
            "close-grip-pulldown",
            "straight-arm-pulldown",
            "face-pull",
            "overhead-press",
            "push-press",
            "seated-barbell-press",
            "dumbbell-shoulder-press",
            "arnold-press",
            "machine-shoulder-press",
            "landmine-press",
            "lateral-raise",
            "cable-lateral-raise",
            "front-raise",
            "rear-delt-fly",
            "reverse-pec-deck",
            "upright-row",
            "barbell-curl",
            "ez-bar-curl",
            "dumbbell-curl",
            "hammer-curl",
            "incline-dumbbell-curl",
            "preacher-curl",
            "cable-curl",
            "concentration-curl",
            "spider-curl",
            "triceps-pressdown",
            "rope-pressdown",
            "overhead-cable-extension",
            "skull-crusher",
            "dumbbell-overhead-extension",
            "bench-dip",
            "jm-press",
            "power-clean",
            "clean",
            "hang-clean",
            "clean-jerk",
            "power-snatch",
            "snatch",
            "hang-snatch",
            "high-pull",
            "push-jerk",
            "split-jerk",
            "kettlebell-swing",
            "american-kettlebell-swing",
            "kettlebell-clean",
            "kettlebell-snatch",
            "kettlebell-goblet-squat",
            "thruster",
            "wall-ball",
            "devil-press",
            "dumbbell-snatch",
            "dumbbell-clean-jerk",
            "farmers-carry",
            "suitcase-carry",
            "front-rack-carry",
            "sled-push",
            "sled-pull",
            "sandbag-carry",
            "sandbag-clean",
            "plank",
            "weighted-plank",
            "side-plank",
            "weighted-side-plank",
            "dead-bug",
            "bird-dog",
            "hanging-knee-raise",
            "hanging-leg-raise",
            "toes-to-bar",
            "ab-wheel",
            "cable-crunch",
            "pallof-press",
            "russian-twist",
            "weighted-sit-up",
            "ghd-sit-up",
            "dead-hang",
            "wall-sit",
            "weighted-wall-sit",
            "bodyweight-squat",
            "reverse-lunge-bodyweight",
            "glute-bridge",
            "single-leg-calf-raise-bodyweight",
            "hip-abductor-machine",
            "hip-adductor-machine",
            "wall-push-up",
            "knee-push-up",
            "side-lying-hip-abduction",
            "chair-sit-to-stand",
            "cable-hip-abduction",
            "cable-hip-adduction",
            "cable-glute-kickback",
            "seated-dumbbell-calf-raise",
            "bear-plank",
            "scapular-push-up",
            "copenhagen-plank-short-lever",
            "copenhagen-plank-long-lever",
            "dead-bug-heel-tap",
            "single-leg-glute-bridge",
            "standing-pallof-hold",
            "overhead-dumbbell-carry",
            "side-lying-hip-adduction",
            "scapular-pull-up",
            "prone-y-raise",
            "cable-external-rotation",
            "smith-romanian-deadlift",
            "smith-split-squat",
            "smith-incline-bench-press",
            "smith-standing-calf-raise",
            "dumbbell-floor-press",
            "kettlebell-floor-press",
            "single-leg-hip-thrust",
            "lateral-step-down",
            "plank-shoulder-tap",
            "side-plank-hip-lift",
            "single-arm-overhead-carry",
            "single-leg-seated-leg-curl",
            "single-leg-leg-extension",
            "reverse-hyperextension",
            "supported-single-leg-squat",
            "supported-hip-airplane",
            "reverse-nordic",
            "bear-crawl",
            "glute-kickback-machine",
            "back-extension-forty-five-degree",
            "incline-push-up",
            "cable-y-raise",
            "side-lying-dumbbell-external-rotation",
            "cable-internal-rotation",
            "squat-pulse",
            "static-squat-hold",
            "banded-row",
            "banded-curl",
            "band-pull-apart",
            "lateral-band-walk",
            "banded-glute-bridge",
            "banded-pallof-press",
            "pop-squat",
            "squat-jump",
            "box-jump",
            "reverse-crunch",
            "bicycle-crunch",
            "heel-touch-crunch",
            "medicine-ball-slam",
            "high-knees",
            "air-bike",
            "spiderman-crunch",
            "plank-hip-dip",
            "floor-crunch",
            "oblique-crunch",
            "diamond-push-up",
            "decline-push-up",
            "wide-grip-push-up",
            "ski-erg",
            "forward-step-down",
        )

    private fun exercise(id: String) = requireNotNull(ExerciseCatalog.definition(id)).exercise()

    private fun session(
        id: String,
        exercise: StrengthExercise,
        vararg sets: StrengthSession.SetEntry,
    ) =
        StrengthSession(
            id,
            at,
            Offsets.ofTotalSeconds(0),
            Durations.ofMinutes(30),
            null,
            null,
            listOf(StrengthSession.ExerciseSets(exercise, sets.toList())),
        )

    private fun search(query: String, inUse: Set<String> = emptySet()) =
        ExerciseSearch.search(
            ExerciseCatalog.selectable(ExerciseCatalog.exercises(), inUse),
            query,
            emptySet(),
            emptyList(),
            emptySet(),
        )

    @Test
    fun noPublishedIdentityIsRemovedAndEveryEntryKeepsMetadataGuideAndArtwork() {
        val ids = ExerciseCatalog.definitions().map { it.exercise().id() }
        assertEquals(publishedIds.size, publishedIds.toSet().size)
        assertEquals(522, ids.size)
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.containsAll(publishedIds))
        // 0.24 Part 7B.2 appends new identities only; it never renames or removes one.
        assertEquals(
            added7b2 +
                CatalogueAdditions024.ids() +
                MobilityCatalogue024.ids() +
                org.racedaydreams.domain.strength.CatalogueAdditions025.ids() +
                org.racedaydreams.domain.strength.MobilityCatalogue025.ids() +
                org.racedaydreams.domain.strength.PreparationCatalogue026.ids() +
                org.racedaydreams.domain.strength.CatalogueAdditions0311.ids() +
                org.racedaydreams.domain.strength.CatalogueAdditions043.ids(),
            ids.toSet() - publishedIds.toSet(),
        )
        assertEquals(publishedIds, ids.take(publishedIds.size))
        for (id in ids) {
            assertNotNull(ExerciseMetadataCatalog.find(id), id)
            assertNotNull(TechniqueGuide.forExercise(id), id)
            assertNotNull(TechniqueIllustrations.forExercise(id), id)
        }
    }

    @Test
    fun aliasesAreDistinctAndNeverCollideWithAnotherEntry() {
        val names =
            ExerciseCatalog.definitions().associate {
                it.exercise().name().lowercase() to it.exercise().id()
            }
        assertEquals(522, names.size, "Display names stay unique.")
        val owner = mutableMapOf<String, String>()
        for (definition in ExerciseCatalog.definitions()) {
            val id = definition.exercise().id()
            val aliases = definition.aliases().map { it.lowercase() }
            assertEquals(aliases.size, aliases.toSet().size, "Duplicate alias on $id")
            for (alias in aliases) {
                assertNotEquals(definition.exercise().name().lowercase(), alias, id)
                assertTrue(names[alias] == null, "Alias $alias on $id names another entry")
                val previous = owner.put(alias, id)
                assertTrue(previous == null, "Alias $alias is on $previous and $id")
            }
        }
        assertEquals(
            listOf("Air Squat", "Free Squat", "Unweighted Squat"),
            ExerciseCatalog.definition("bodyweight-squat")!!.aliases(),
        )
    }

    @Test
    fun requestedAliasesFindTheirExistingEntryFirst() {
        mapOf(
                "Reverse Fly" to "rear-delt-fly",
                "Bent-Over Rear Delt Fly" to "rear-delt-fly",
                "Seated Rear Delt Fly" to "rear-delt-fly",
                "Rear Delt Raise" to "rear-delt-fly",
                "Band Reverse Fly" to "band-pull-apart",
                "Band Rear Delt Fly" to "band-pull-apart",
                "Rear Delt Machine Fly" to "reverse-pec-deck",
                "Reverse Fly Machine" to "reverse-pec-deck",
                "DB Thruster" to "thruster",
                "Kettlebell Bulgarian Split Squat" to "split-squat",
                "Banded Crab Walk" to "lateral-band-walk",
                "Banded Lateral Squat Walk" to "lateral-band-walk",
                "Barbell Forward Lunge" to "barbell-lunge",
                "Dumbbell Reverse Lunge" to "reverse-lunge",
                "Kettlebell Reverse Lunge" to "reverse-lunge",
                "Goblet Reverse Lunge" to "reverse-lunge",
                "Kettlebell Lateral Lunge" to "lateral-lunge",
                "Goblet Lateral Lunge" to "lateral-lunge",
                "Dumbbell Curtsy Lunge" to "curtsy-lunge",
                "Assisted Pistol Squat" to "supported-single-leg-squat",
                "TRX Pistol Squat" to "supported-single-leg-squat",
                "Weighted Vest Plank" to "weighted-plank",
                "Weighted Vest Wall Sit" to "weighted-wall-sit",
                "Incline DB Press" to "incline-dumbbell-press",
            )
            .forEach { (query, expected) ->
                assertEquals(expected, search(query).first().id(), query)
            }
        assertEquals("thruster", search("Dumbbell Thruster").first().id())
        // Stage I-3 adds barbell and kettlebell thrusters. "Thruster" now lists the three genuine
        // variants together (0.31.1 adds the band version), alphabetically, and the earlier
        // identity stays among them.
        assertEquals(
            listOf("band-thruster", "barbell-thruster", "thruster", "kettlebell-thruster"),
            search("Thruster").take(4).map { it.id() },
        )
    }

    @Test
    fun thrusterRenameKeepsTheIdentityAndRecognisesEarlierRecords() {
        val current = exercise("thruster")
        assertEquals("Dumbbell Thruster", current.name())
        val earlier =
            StrengthExercise(
                "thruster",
                "Thruster",
                StrengthExercise.Region.FULL,
                StrengthExercise.Mode.WEIGHTED,
                false,
                StrengthExercise.MeasurementProfile.LOAD_REPS,
            )
        assertTrue(ExerciseCatalog.recognises(current))
        assertTrue(ExerciseCatalog.recognises(earlier))
        assertTrue(ExerciseCatalog.sameDefinition(earlier, current))
        assertFalse(ExerciseCatalog.recognises(earlier.copy(name = "Kettlebell Thruster")))
        val changedMeasurement =
            earlier.copy(measurement = StrengthExercise.MeasurementProfile.REPS_ONLY)
        assertFalse(ExerciseCatalog.recognises(changedMeasurement))
        assertFalse(ExerciseCatalog.sameDefinition(changedMeasurement, current))
        // A custom exercise is still compared exactly, as before.
        val custom =
            StrengthExercise(
                "my-thruster",
                "My Thruster",
                StrengthExercise.Region.FULL,
                StrengthExercise.Mode.WEIGHTED,
                false,
                StrengthExercise.MeasurementProfile.LOAD_REPS,
            )
        assertFalse(ExerciseCatalog.sameDefinition(custom, custom.copy(name = "Renamed")))
        assertTrue(ExerciseCatalog.sameDefinition(custom, custom))

        // Volume still classifies a workout recorded under the earlier name.
        val old = session("old", earlier, StrengthSession.SetEntry("a", 8, 12.5, null, false))
        val week = StrengthVolume.weekly(listOf(old), monday, 1, at).single()
        assertEquals(0, week.unclassifiedSets())
        assertEquals(1, week.workingSets())
        assertEquals("Thruster", week.exercises().single().exercise()!!.name())
    }

    @Test
    fun legacyDuplicatesStayResolvableButAreNotOfferedForNewWork() {
        val canonical = mutableMapOf<String, String>()
        for (id in legacy) {
            val replacement = requireNotNull(ExerciseCatalog.legacyDuplicateOf(id))
            canonical[id] = replacement
            assertNull(ExerciseCatalog.legacyDuplicateOf(replacement))
            val old = exercise(id)
            val twin = exercise(replacement)
            assertEquals(old.mode(), twin.mode(), id)
            assertEquals(old.measurement(), twin.measurement(), id)
            assertEquals(old.region(), twin.region(), id)
            assertEquals(
                ExerciseMetadataCatalog.find(id)!!.primaryRole(),
                ExerciseMetadataCatalog.find(replacement)!!.primaryRole(),
            )
            assertEquals(
                TechniqueIllustrations.forExercise(id)!!.asset(),
                TechniqueIllustrations.forExercise(replacement)!!.asset(),
                id,
            )
            assertTrue(ExerciseCatalog.recognises(old))
            assertNotNull(TechniqueGuide.forExercise(id))
        }
        assertEquals(
            mapOf(
                "lunge" to "barbell-lunge",
                "forward-lunge" to "barbell-lunge",
                "dumbbell-lunge" to "reverse-lunge",
                "row" to "barbell-row",
                "calf-raise" to "standing-calf-raise",
            ),
            canonical,
        )
        val offered = ExerciseCatalog.selectable(ExerciseCatalog.exercises()).map { it.id() }
        assertEquals(517, offered.size)
        assertTrue(offered.none { it in legacy })
        assertTrue(search("lunge").none { it.id() in legacy })
        assertTrue(search("row").none { it.id() in legacy })
        assertTrue(search("calf raise").none { it.id() in legacy })
        // Someone who already uses a hidden identity keeps seeing it.
        assertTrue(search("lunge", setOf("lunge")).any { it.id() == "lunge" })
        assertEquals(
            offered.size + 1,
            ExerciseCatalog.selectable(ExerciseCatalog.exercises(), setOf("row")).size,
        )
        // History search is unfiltered: it must still find old workouts.
        assertTrue(
            ExerciseSearch.search(
                    ExerciseCatalog.exercises(),
                    "row",
                    emptySet(),
                    emptyList(),
                    emptySet(),
                )
                .any { it.id() == "row" }
        )
    }

    @Test
    fun legacyRecordsKeepTheirIdentityAndValues() {
        val row = exercise("row")
        val sessions =
            listOf(
                session("a", row, StrengthSession.SetEntry("a1", 5, 80.0, null, false)),
                session(
                    "b",
                    exercise("barbell-row"),
                    StrengthSession.SetEntry("b1", 5, 70.0, null, false),
                ),
            )
        val best = StrengthRecords.best(StrengthRecords.progression(sessions, at))
        val rowBest = best.filter { it.key()!!.exerciseId() == "row" }
        val twinBest = best.filter { it.key()!!.exerciseId() == "barbell-row" }
        assertTrue(rowBest.isNotEmpty())
        assertTrue(twinBest.isNotEmpty())
        fun heaviest(points: List<StrengthRecords.Point>) =
            points.single { it.key()!!.kind() == StrengthRecords.Kind.HEAVIEST_LOAD }.value()
        assertEquals(80.0, heaviest(rowBest))
        assertEquals(70.0, heaviest(twinBest))
        // "row" estimated 1RM before 0.24 and still does; stored records are never merged or moved.
        // 0.27 PA26-006: the visible twin now estimates too (it is the same lift), and the
        // exercise analytics view reads both identities together (LegacyTwinAnalytics027Test).
        assertTrue(rowBest.any { it.estimated() })
        assertTrue(twinBest.any { it.estimated() })
    }

    @Test
    fun generatorsAndSubstitutionsNeverChooseHiddenDuplicates() {
        val gym = SixWeeks()
        for (goal in GymProgramme.Goal.entries) for (experience in
            GymProgramme.Experience.entries) for (frequency in 1..4) for (minutes in
            listOf(30, 45, 60, 75)) {
            val settings =
                GymProgramme.Settings(
                    goal,
                    GymProgramme.Priority.BALANCED,
                    experience,
                    DayOfWeek.entries.take(6).toSet(),
                    frequency,
                    setOf("full gym"),
                    minutes,
                    GymProgramme.Effort.RPE,
                )
            val programme =
                gym.generate("p", 1, at, "test", settings, monday, emptyList(), emptyList())
            val chosen = programme.sessions().flatMap { s -> s.exercises().map { it.exerciseId() } }
            assertTrue(chosen.none { it in legacy }, "$goal $experience $frequency $minutes")
        }
        val supportRunning =
            gym.generate(
                "p",
                1,
                at,
                "test",
                GymProgramme.Settings(
                    GymProgramme.Goal.SUPPORT_RUNNING,
                    GymProgramme.Priority.BALANCED,
                    GymProgramme.Experience.INTERMEDIATE,
                    DayOfWeek.entries.take(6).toSet(),
                    2,
                    setOf("full gym"),
                    60,
                    GymProgramme.Effort.RPE,
                ),
                monday,
                emptyList(),
                emptyList(),
            )
        assertTrue(
            supportRunning.sessions().any { s ->
                s.exercises().any { it.exerciseId() == "standing-calf-raise" }
            }
        )

        for (focus in GymNowWorkouts.Focus.entries) {
            val suggestion =
                GymNowWorkouts.generate(
                    "one-off",
                    at,
                    GymNowWorkouts.Request(
                        60,
                        setOf("full gym"),
                        focus,
                        GymProgramme.Goal.GENERAL,
                        GymProgramme.Experience.EXPERIENCED,
                        GymProgramme.Priority.BALANCED,
                        GymProgramme.Effort.RPE,
                    ),
                    emptySet(),
                    emptySet(),
                )
            assertTrue(suggestion.definition().slots().none { it.exercise().id() in legacy })
        }

        val strength = StrengthProgrammeGenerator()
        val everything = Equipment.entries.toSet()
        for (goal in GymProgramme.Goal.entries) for (experience in
            GymProgramme.Experience.entries) for (frequency in 1..6) {
            val programme =
                strength.generate(
                    StrengthProgrammeGenerator.Request(
                        "programme",
                        at,
                        "Mine",
                        StrengthProgramme.Settings(
                            goal,
                            GymProgramme.Priority.BALANCED,
                            experience,
                            DayOfWeek.entries.toSet(),
                            frequency,
                            60,
                            everything,
                        ),
                        monday,
                        6,
                        null,
                        org.racedaydreams.domain.settings.PrimaryFocus.STRENGTH,
                        emptySet(),
                        null,
                        emptySet(),
                        emptySet(),
                        false,
                    )
                )
            val chosen =
                programme.workouts().flatMap { w ->
                    w.definition().slots().map { it.exercise().id() }
                }
            assertTrue(chosen.none { it in legacy }, "$goal $experience $frequency")
        }

        for (definition in ExerciseCatalog.definitions()) for (reason in
            ExerciseSubstitutionEngine.Reason.entries) {
            val ranked =
                ExerciseSubstitutionEngine.rank(
                    ExerciseSubstitutionEngine.Context(
                        definition.exercise(),
                        GymProgramme.Goal.GENERAL,
                        GymProgramme.Experience.EXPERIENCED,
                        everything,
                        emptySet(),
                        emptySet(),
                        emptySet(),
                        reason,
                    ),
                    50,
                )
            assertTrue(ranked.none { it.exercise().id() in legacy })
        }
        // A hidden identity can still be substituted, towards its offered twin.
        val fromRow =
            ExerciseSubstitutionEngine.rank(
                ExerciseSubstitutionEngine.Context(
                    exercise("row"),
                    GymProgramme.Goal.GENERAL,
                    GymProgramme.Experience.EXPERIENCED,
                    everything,
                    emptySet(),
                    emptySet(),
                    emptySet(),
                    ExerciseSubstitutionEngine.Reason.ALTERNATIVES,
                ),
                50,
            )
        assertTrue(fromRow.any { it.exercise().id() == "barbell-row" })
    }

    @Test
    fun correctedEquipmentAlternativesAreAvailableWithTheirOwnKit() {
        fun available(id: String, vararg kit: Equipment) =
            ExerciseMetadataCatalog.find(id)!!.equipment().availableWith(kit.toSet())
        assertTrue(available("weighted-plank", Equipment.WEIGHTED_VEST))
        assertTrue(available("weighted-plank", Equipment.WEIGHT_PLATE))
        assertFalse(available("weighted-side-plank", Equipment.WEIGHTED_VEST))
        assertTrue(available("weighted-wall-sit", Equipment.WALL, Equipment.WEIGHTED_VEST))
        assertTrue(available("weighted-wall-sit", Equipment.WALL, Equipment.DUMBBELLS))
        assertTrue(available("weighted-wall-sit", Equipment.WALL, Equipment.WEIGHT_PLATE))
        assertFalse(available("weighted-wall-sit", Equipment.WEIGHTED_VEST))
        assertTrue(available("split-squat", Equipment.KETTLEBELLS, Equipment.BENCH))
        assertTrue(available("reverse-lunge", Equipment.KETTLEBELLS))
        assertTrue(available("lateral-lunge", Equipment.KETTLEBELLS))
        assertFalse(available("curtsy-lunge", Equipment.KETTLEBELLS))
        assertTrue(available("supported-single-leg-squat", Equipment.SUSPENSION_TRAINER))
        assertTrue(available("supported-single-leg-squat", Equipment.SQUAT_RACK))
        // Classifications for later entries are known but used by no 0.24 Part 7B.1 entry.
        assertEquals(
            ExerciseMetadata.EquipmentGroup.MACHINES,
            Equipment.ENDLESS_ROPE_MACHINE.group(),
        )
        assertEquals(
            ExerciseMetadata.EquipmentGroup.MACHINES,
            Equipment.INCLINE_CHEST_PRESS_MACHINE.group(),
        )
        assertEquals(ExerciseMetadata.EquipmentGroup.OTHER, Equipment.SUSPENSION_TRAINER.group())
        // Appended, so the stored names and positions of every earlier value are unchanged.
        assertEquals(
            listOf("SUSPENSION_TRAINER", "ENDLESS_ROPE_MACHINE", "INCLINE_CHEST_PRESS_MACHINE"),
            Equipment.entries.dropLast(19).takeLast(3).map { it.name },
        )
        assertEquals("SKI_ERG", Equipment.entries[Equipment.entries.size - 23].name)
    }

    @Test
    fun everyEntryHasCountAndLoadConventions() {
        for (definition in ExerciseCatalog.definitions()) {
            val id = definition.exercise().id()
            val count = assertNotNull(ExerciseConventions.count(id), id)
            val load = assertNotNull(ExerciseConventions.load(id), id)
            assertEquals(
                !definition.exercise().measurement().usesLoad(),
                load == ExerciseConventions.Load.NONE,
                id,
            )
            if (ExerciseMetadata.Role.UNILATERAL in ExerciseMetadataCatalog.find(id)!!.roles())
                assertNotEquals(ExerciseConventions.Count.STANDARD, count, id)
        }
        assertNull(ExerciseConventions.count("my-custom-exercise"))
        assertNull(ExerciseConventions.load(null))
        // The two identities that already showed "per hand" keep that meaning.
        assertEquals(
            ExerciseConventions.Load.EACH_IMPLEMENT,
            ExerciseConventions.load("farmers-carry"),
        )
        assertEquals(
            ExerciseConventions.Load.EACH_IMPLEMENT,
            ExerciseConventions.load("suitcase-carry"),
        )
        assertEquals(ExerciseConventions.Load.TOTAL, ExerciseConventions.load("bench-press"))
        assertEquals(
            ExerciseConventions.Load.EACH_IMPLEMENT,
            ExerciseConventions.load("incline-dumbbell-press"),
        )
        assertEquals(ExerciseConventions.Load.TOTAL, ExerciseConventions.load("weighted-plank"))
        assertEquals(ExerciseConventions.Load.NONE, ExerciseConventions.load("plank"))
        assertEquals(ExerciseConventions.Count.EACH_SIDE, ExerciseConventions.count("split-squat"))
        assertEquals(ExerciseConventions.Count.EACH_SIDE, ExerciseConventions.count("side-plank"))
        assertEquals(ExerciseConventions.Count.STANDARD, ExerciseConventions.count("bench-press"))
        assertEquals(
            ExerciseConventions.Count.EACH_DIRECTION,
            ExerciseConventions.count("lateral-band-walk"),
        )
    }

    @Test
    fun conventionsNeverChangeRecordedValuesRecordsOrVolume() {
        // A pair of 20 kg dumbbells and 8 reps a leg, as recorded before 0.24.
        val pair =
            session(
                "pair",
                exercise("incline-dumbbell-press"),
                StrengthSession.SetEntry("p1", 8, 20.0, null, false),
            )
        val unilateral =
            session(
                "split",
                exercise("split-squat"),
                StrengthSession.SetEntry("s1", 8, 16.0, null, false),
            )
        val hold =
            session(
                "hold",
                exercise("side-plank"),
                StrengthSession.SetEntry("h1", 0, 0.0, null, false, 45, null),
            )
        val all = listOf(pair, unilateral, hold)
        val records = StrengthRecords.best(StrengthRecords.progression(all, at))
        assertEquals(
            20.0,
            records
                .filter {
                    it.key()!!.exerciseId() == "incline-dumbbell-press" &&
                        it.key()!!.kind() == StrengthRecords.Kind.HEAVIEST_LOAD
                }
                .maxOf { it.value() },
        )
        assertEquals(
            16.0,
            records
                .filter {
                    it.key()!!.exerciseId() == "split-squat" &&
                        it.key()!!.kind() == StrengthRecords.Kind.HEAVIEST_LOAD
                }
                .maxOf { it.value() },
        )
        assertEquals(
            45.0,
            records.filter { it.key()!!.exerciseId() == "side-plank" }.maxOf { it.value() },
        )
        val week = StrengthVolume.weekly(all, monday, 1, at).single()
        val byId = week.exercises().associateBy { it.exercise()!!.id() }
        assertEquals(8L, byId.getValue("incline-dumbbell-press").repetitions())
        assertEquals(160.0, byId.getValue("incline-dumbbell-press").loadRepetitions())
        assertEquals(8L, byId.getValue("split-squat").repetitions())
        assertEquals(128.0, byId.getValue("split-squat").loadRepetitions())
        assertEquals(45L, byId.getValue("side-plank").seconds())
    }
}
