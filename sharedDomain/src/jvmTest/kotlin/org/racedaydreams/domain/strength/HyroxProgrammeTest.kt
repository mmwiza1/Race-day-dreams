package org.racedaydreams.domain.strength

import java.io.File
import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.recovery.HybridCoordination
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.time.*

class HyroxProgrammeTest {
    private val monday = CalendarDates.of(2027, 1, 4)
    private val now = Instants.ofEpochSecond(monday.toEpochDay() * 86400 + 30000)
    private val gym = GymNowWorkouts.capabilities(setOf("full gym"))

    private fun race(weeks: Long, change: HyroxRace.() -> HyroxRace = { this }) =
        SeasonRace(
            "race",
            RaceGoal(
                RaceDistance.HYROX,
                "City",
                monday.plusWeeks(weeks).plusDays(5),
                GoalMode.FINISH,
                null,
            ),
            RacePriority.A,
            hyrox = HyroxRace.starting(HyroxDivision.MEN).change(),
        )

    private fun programme(
        days: Int,
        weeks: Int,
        minutes: Int = 60,
        race: SeasonRace,
        equipment: Set<ExerciseMetadata.Equipment> = gym,
    ) =
        StrengthProgrammeGenerator()
            .generate(
                StrengthProgrammeGenerator.Request(
                    "programme",
                    now,
                    "Gym",
                    StrengthProgramme.Settings(
                        GymProgramme.Goal.GENERAL,
                        GymProgramme.Priority.BALANCED,
                        GymProgramme.Experience.INTERMEDIATE,
                        listOf(
                                DayOfWeek.MONDAY,
                                DayOfWeek.WEDNESDAY,
                                DayOfWeek.FRIDAY,
                                DayOfWeek.SATURDAY,
                                DayOfWeek.TUESDAY,
                            )
                            .take(days)
                            .toSet(),
                        days,
                        minutes,
                        equipment,
                    ),
                    monday,
                    weeks,
                    null,
                    PrimaryFocus.HYBRID,
                    emptySet(),
                    race.date,
                    emptySet(),
                    emptySet(),
                    false,
                )
            )

    private fun inputs(history: List<StrengthSession> = emptyList()) =
        HyroxProgramme.Inputs(now, monday, history)

    private fun text(p: StrengthProgramme) = buildString {
        for (w in p.workouts()) {
            append("${w.date()} ${w.definition().title()} (${w.estimatedMinutes()} min)\n")
            if (w.definition().isHyrox) {
                val b = w.definition().structure()!!.blocks.last()
                append("    ${b.kind} x${b.rounds}: ")
                append(
                    w.definition().slots().joinToString(" · ") { s ->
                        val t = s.target()!!
                        s.exercise().name() +
                            " " +
                            (t.metres()?.let { "${it.toInt()} m" }
                                ?: t.seconds()?.let { "$it s" }
                                ?: "${t.minimumReps()}") +
                            (t.referenceLoadKg()?.let { " @$it" } ?: "")
                    }
                )
                append("\n    ${w.notes()}\n")
            }
        }
    }

    private fun checks(
        p: StrengthProgramme,
        base: StrengthProgramme,
        race: SeasonRace,
        minutes: Int,
    ) {
        val old = base.workouts().associateBy { it.id() }
        for (w in p.workouts()) {
            assertEquals(old.getValue(w.id()).date(), w.date())
            if (!w.definition().isHyrox) {
                val before = race.date.toEpochDay() - w.date().toEpochDay()
                // Close to the race the exercises and weights stay, with at most two sets each.
                if (before in -5L..14L && old.getValue(w.id()) != w) {
                    val was = old.getValue(w.id()).definition().slots()
                    val slots = w.definition().slots()
                    assertEquals(was.map { it.exercise() }, slots.map { it.exercise() })
                    assertTrue(slots.all { it.target()!!.sets() <= 2 })
                    assertTrue(w.estimatedMinutes() < old.getValue(w.id()).estimatedMinutes())
                } else assertEquals(old.getValue(w.id()), w)
            } else {
                val full =
                    w.definition().structure()!!.blocks.any {
                        it.purpose == WorkoutBlock.Purpose.FULL_SIMULATION
                    }
                assertTrue(
                    full || w.estimatedMinutes() <= minutes,
                    "${w.date()} ${w.estimatedMinutes()}",
                )
                assertTrue(HyroxSessions.untouched(w.definition()))
                assertTrue(w.date().toEpochDay() < race.date.toEpochDay())
            }
        }
    }

    @Test
    fun everyFrequencyLengthAndDurationGivesAUsableWeek() {
        val out = StringBuilder()
        for (days in 1..5) for (minutes in listOf(20, 30, 45, 60, 75, 90)) for (weeks in
            listOf(3, 6, 12)) {
            for (beginner in listOf(true, false)) {
                val race =
                    race(weeks.toLong()) {
                        copy(
                            experience =
                                if (beginner) HyroxExperience.FIRST
                                else HyroxExperience.EXPERIENCED,
                            fullSimulation = !beginner,
                        )
                    }
                val base = programme(days, weeks + 1, minutes, race)
                val made = HyroxProgramme.apply(base, race, inputs()).programme
                checks(made, base, race, minutes)
                val ours = made.workouts().filter { it.definition().isHyrox }
                assertTrue(ours.isNotEmpty(), "$days days, $minutes min, $weeks weeks")
                val byWeek =
                    made.workouts().groupBy { (it.date().toEpochDay() - monday.toEpochDay()) / 7 }
                for (week in byWeek.values) if (week.size > 1)
                    assertTrue(week.any { !it.definition().isHyrox }, "strength stays")
                val fulls =
                    ours.filter { w ->
                        w.definition().structure()!!.blocks.any {
                            it.purpose == WorkoutBlock.Purpose.FULL_SIMULATION
                        }
                    }
                if (beginner || weeks < 6) assertEquals(0, fulls.size)
                if (!beginner && weeks == 12) assertEquals(1, fulls.size, "$days $minutes")
                // A whole rehearsal is never among the first four station workouts.
                for (full in fulls) assertTrue(ours.indexOf(full) >= 4, "$days $minutes $weeks")
                for (w in ours) {
                    val before = race.date.toEpochDay() - w.date().toEpochDay()
                    val purpose = w.definition().structure()!!.blocks.last().purpose
                    if (before <= 10) assertNotEquals(WorkoutBlock.Purpose.PART_SIMULATION, purpose)
                    if (before <= 4) assertEquals("Easy station practice", w.definition().title())
                }
                if (days == 3 && minutes == 60 || days == 2 && minutes == 30 && weeks == 6)
                    out.append("\n# $days days, $minutes min, $weeks weeks, beginner $beginner\n")
                        .append(text(made))
            }
        }
        File("build/hyrox035").mkdirs()
        File("build/hyrox035/programmes.txt").writeText(out.toString())
    }

    @Test
    fun allEightStationsAppearWithoutEquipmentClaims() {
        val race = race(12) { copy(equipment = emptySet(), gymDays = 3) }
        val base =
            programme(
                3,
                13,
                race = race,
                equipment = GymNowWorkouts.capabilities(setOf("dumbbells", "bench")),
            )
        val made = HyroxProgramme.apply(base, race, inputs()).programme
        val used =
            made
                .workouts()
                .filter { it.definition().isHyrox }
                .flatMap { it.definition().slots() }
                .map { it.exercise().id() }
        assertTrue(used.none { HyroxStation.of(it) != null })
        val real = race(12) { copy(experience = HyroxExperience.SOME) }
        val all =
            HyroxProgramme.apply(programme(3, 13, race = real), real, inputs())
                .programme
                .workouts()
                .take(12)
                .flatMap { it.definition().slots() }
                .mapNotNull { HyroxStation.of(it.exercise().id()) }
                .toSet()
        assertEquals(HyroxStation.entries.toSet(), all)
    }

    @Test
    fun stationsTakeTurnsAndNoSessionHoldsTooMuch() {
        for (beginner in listOf(true, false)) {
            val race =
                race(16) {
                    copy(experience = if (beginner) HyroxExperience.FIRST else HyroxExperience.SOME)
                }
            val ours =
                HyroxProgramme.apply(programme(4, 17, 75, race), race, inputs())
                    .programme
                    .workouts()
                    .map { it.definition() }
                    .filter { it.isHyrox }
            val seen =
                ours
                    .flatMap { it.slots() }
                    .mapNotNull { HyroxStation.of(it.exercise().id()) }
                    .groupingBy { it }
                    .eachCount()
            assertEquals(8, seen.size)
            assertTrue(seen.values.max() <= seen.values.min() * 2 + 1, "$seen")
            for (d in ours) for (slot in d.slots()) {
                val station = HyroxStation.of(slot.exercise().id()) ?: continue
                val t = slot.target()!!
                val amount = (t.metres() ?: t.minimumReps()!!.toDouble()) * t.sets()
                assertTrue(
                    amount <=
                        HyroxDose.ladder(station).last() * HyroxDose.most(station, beginner) + .01,
                    "$station $amount",
                )
                assertNull(t.referenceLoadKg(), "no weight is suggested before one is recorded")
            }
            val halves =
                ours
                    .filter { it.title() == "HYROX part simulation" }
                    .map { d -> HyroxStation.of(d.slots()[1].exercise().id())!!.ordinal < 4 }
            halves.zipWithNext { a, b -> assertNotEquals(a, b) }
        }
    }

    @Test
    fun goalLiftsHardRunsAndTheAthletesOwnChangesStay() {
        val race = race(12)
        val base = programme(3, 13, race = race)
        val lift = base.workouts()[2].definition().slots()[0].exercise().id()
        val runs = (0L..12).map { monday.plusWeeks(it).plusDays(3) }.toSet()
        val given = inputs().copy(goalLifts = setOf(lift), demandingRuns = runs)
        val first = HyroxProgramme.apply(base, race, given)
        for (w in first.programme.workouts().filter { it.definition().isHyrox }) {
            assertTrue(w.date().plusDays(1) !in runs)
            // A goal lift is never taken away: its sets stay exactly as they were.
            val before = base.workouts().first { it.id() == w.id() }.definition().slots()
            for (slot in before.filter { it.exercise().id() == lift }) assertTrue(
                slot in w.definition().slots()
            )
        }
        // Again with the same facts: nothing moves.
        val again = HyroxProgramme.apply(first.programme, race, given)
        assertEquals(0, again.added + again.updated)
        assertEquals(first.programme, again.programme)
        // The athlete makes one workout shorter; a later update leaves it alone.
        val target = first.programme.workouts().first { it.definition().isHyrox }
        val d = target.definition()
        val structure = d.structure()!!
        val edited =
            d.copy(
                revision = d.revision() + 1,
                structure =
                    structure.copy(blocks = structure.blocks.map { b -> b.copy(restSeconds = 200) }),
            )
        val changed =
            first.programme.copy(
                blocks =
                    first.programme.blocks().map { b ->
                        b.copy(
                            workouts =
                                b.workouts().map {
                                    if (it.id() == target.id()) it.copy(definition = edited) else it
                                }
                        )
                    }
            )
        val moved = race.copy(goal = race.goal.copy(raceDate = race.date.minusWeeks(4)))
        val update = HyroxProgramme.apply(changed, moved, given)
        assertEquals(1, update.kept)
        assertTrue(update.updated > 0)
        assertEquals(
            edited,
            update.programme.workouts().first { it.id() == target.id() }.definition(),
        )
        assertTrue(
            update.programme
                .workouts()
                .filter { it.date().toEpochDay() > moved.date.toEpochDay() + 5 }
                .all { w -> w == first.programme.workouts().first { it.id() == w.id() } }
        )
    }

    @Test
    fun taperAndRecoveryFollowThePriority() {
        val base = race(12) { copy(experience = HyroxExperience.EXPERIENCED) }
        val eased =
            RacePriority.entries.associateWith { priority ->
                val race = base.copy(priority = priority)
                val before = programme(4, 14, race = race)
                val made = HyroxProgramme.apply(before, race, inputs())
                // Applying it again changes nothing more.
                assertEquals(
                    made.programme,
                    HyroxProgramme.apply(made.programme, race, inputs()).programme,
                )
                val fulls =
                    made.programme.workouts().count { w ->
                        w.definition().structure()?.blocks.orEmpty().any {
                            it.purpose == WorkoutBlock.Purpose.FULL_SIMULATION
                        }
                    }
                assertEquals(0, fulls)
                HyroxTaper.days(12, false, priority)
            }
        assertEquals(listOf(14L, 4L, 2L), eased.values.toList())
        val race = base.copy(priority = RacePriority.B)
        // Coming back from another race: nothing but easy practice until its easy days are over.
        val until = monday.plusDays(8)
        val back =
            HyroxProgramme.apply(
                    programme(3, 13, race = race),
                    race,
                    inputs().copy(recoverUntil = until),
                )
                .programme
        assertTrue(
            back
                .workouts()
                .filter { it.definition().isHyrox && it.date().toEpochDay() <= until.toEpochDay() }
                .all { it.definition().title() == "Easy station practice" }
        )
    }

    @Test
    fun aRunAndStationWorkoutIsOneHardSession() {
        val race = race(6)
        val made = HyroxProgramme.apply(programme(3, 7, race = race), race, inputs()).programme
        val mixed = made.workouts().first { it.definition().title() == "HYROX runs and stations" }
        val session = HybridCoordination.strength(mixed)
        assertTrue(HybridCoordination.Demand.LOWER_BODY in session.demands)
        assertTrue(HybridCoordination.Demand.HIGH_INTENSITY in session.demands)
        assertFalse(ExerciseCatalog.countsTowardsStrengthAnalytics(RunSegment.ID))
    }
}
