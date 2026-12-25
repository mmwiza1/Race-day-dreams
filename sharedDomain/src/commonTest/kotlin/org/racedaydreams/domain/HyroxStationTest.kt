package org.racedaydreams.domain

import kotlin.test.*
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

class HyroxStationTest {
    private val women = HyroxRace.starting(HyroxDivision.WOMEN)
    private val men = HyroxRace.starting(HyroxDivision.MEN)
    private val now = Instants.ofEpochSecond(1_790_000_000)

    private fun session(day: Int, exercise: String, set: StrengthSession.SetEntry) =
        StrengthSession(
            "s$day",
            Instants.ofEpochSecond(now.getEpochSecond() - (100 - day) * 86400L),
            Offsets.ofTotalSeconds(0),
            Durations.ofMinutes(30),
            null,
            null,
            listOf(
                StrengthSession.ExerciseSets(
                    ExerciseMeasurements.recordedBy(
                        ExerciseCatalog.definition(exercise)!!.exercise(),
                        if (set.distanceMetres() != null)
                            StrengthExercise.MeasurementProfile.DISTANCE.takeIf {
                                ExerciseMeasurements.isMachine(exercise)
                            } ?: ExerciseCatalog.definition(exercise)!!.exercise().measurement()
                        else ExerciseCatalog.definition(exercise)!!.exercise().measurement(),
                    ),
                    listOf(set),
                )
            ),
        )

    private fun set(
        id: String,
        reps: Int = 0,
        kg: Double = 0.0,
        metres: Double? = null,
        also: SetMeasures,
    ) = StrengthSession.SetEntry(id, reps, kg, null, false, null, metres, null, measures = also)

    private fun found(station: HyroxStation, race: HyroxRace, vararg rows: StrengthSession) =
        HyroxBenchmarks.of(station, race, rows.toList(), now)

    @Test
    fun wallBallsCompareOnlyWithTheSameBallNumberAndTarget() {
        fun balls(day: Int, reps: Int, kg: Double, seconds: Long, target: Double?) =
            session(
                day,
                "wall-ball",
                set("w$day", reps, kg, also = SetMeasures(seconds = seconds, targetMetres = target)),
            )
        val rows =
            arrayOf(
                balls(1, 100, 4.0, 400, 2.7),
                balls(2, 100, 4.0, 360, 2.7),
                balls(3, 100, 4.0, 300, 3.0),
                balls(4, 100, 4.0, 290, null),
                balls(5, 80, 4.0, 200, 2.7),
            )
        val times =
            found(HyroxStation.WALL_BALL, women, *rows).filter {
                it.best.key()!!.kind() == StrengthRecords.Kind.FASTEST_REPETITIONS
            }
        val official = times.single { it.raceStandard }
        assertEquals(360.0, official.best.value())
        assertEquals(HyroxBenchmarks.Label.STANDARD, official.label)
        assertTrue(official.improved)
        // Stopping at 80 is its own result. It never beats, or becomes, a hundred.
        assertEquals(4, times.size)
        assertTrue(
            times.filter { !it.raceStandard }.all { it.label == HyroxBenchmarks.Label.FIRST }
        )
    }

    @Test
    fun aSledWithAnotherMeaningOrLoadIsNeverRaceStandard() {
        fun push(day: Int, kg: Double, metres: Double, sled: Boolean?) =
            session(
                day,
                "sled-push",
                set(
                    "p$day",
                    kg = kg,
                    metres = metres,
                    also = SetMeasures(seconds = 100L + day, sledIncluded = sled),
                ),
            )
        fun standard(vararg rows: StrengthSession) =
            found(HyroxStation.SLED_PUSH, men, *rows).any { it.raceStandard }
        assertTrue(standard(push(1, 152.0, 50.0, true)))
        assertFalse(standard(push(1, 152.0, 50.0, false)))
        assertFalse(standard(push(1, 152.0, 50.0, null)))
        assertFalse(standard(push(1, 152.0, 25.0, true)))
        assertFalse(standard(push(1, 202.0, 50.0, true)))
    }

    @Test
    fun aDragIsNotAPullAndARowerIsNotASki() {
        val drag =
            session(
                1,
                "sled-pull",
                set(
                    "a",
                    kg = 103.0,
                    metres = 50.0,
                    also = SetMeasures(seconds = 90, sledIncluded = true),
                ),
            )
        assertTrue(found(HyroxStation.SLED_PULL, men, drag).isEmpty())
        val row =
            session(
                2,
                "rowing-machine",
                set("b", metres = 1000.0, also = SetMeasures(seconds = 240)),
            )
        assertTrue(found(HyroxStation.SKI, men, row).isEmpty())
        assertTrue(
            found(HyroxStation.ROW, men, row).single { it.raceStandard }.first ==
                found(HyroxStation.ROW, men, row).first { it.raceStandard }.best
        )
        assertEquals(120.0, HyroxBenchmarks.paceFor500(1000.0, 240))
        assertNull(HyroxBenchmarks.paceFor500(1000.0, null))
    }

    @Test
    fun jumpsWithoutADistanceAreNeverADistance() {
        val jumps =
            session(
                1,
                "burpee-broad-jump",
                set("a", metres = 80.0, also = SetMeasures(seconds = 300, repetitions = 50)),
            )
        val best = found(HyroxStation.BURPEE_BROAD_JUMP, women, jumps).single { it.raceStandard }
        assertEquals(300.0, best.best.value())
        assertEquals(50, best.best.actual()!!.measures()!!.repetitions)
    }

    @Test
    fun officialSplitsStandApartFromTraining() {
        val done =
            SeasonRace(
                "r",
                RaceGoal(
                    RaceDistance.HYROX,
                    "Done",
                    CalendarDates.of(2026, 6, 1),
                    GoalMode.FINISH,
                    null,
                ),
                RacePriority.A,
                RaceState.COMPLETED,
                hyrox =
                    women.copy(
                        result = HyroxResult(5400, stationSeconds = mapOf(HyroxStation.ROW to 280))
                    ),
            )
        val split = HyroxBenchmarks.splits(HyroxStation.ROW, women, emptyList(), listOf(done))
        assertTrue(split.single().race && split.single().standard)
        assertTrue(
            HyroxBenchmarks.splits(HyroxStation.SKI, women, emptyList(), listOf(done)).isEmpty()
        )
        assertTrue(found(HyroxStation.ROW, women).isEmpty())
    }

    @Test
    fun everyStationIsExplainedWithoutARaceAmountToStartFrom() {
        assertEquals(HyroxStation.entries, HyroxStationCoaching.all.map { it.station })
        for (row in HyroxStationCoaching.all) {
            assertTrue(row.technique.size >= 3)
            val all = listOf(row.starting, row.developing, row.recovery, row.cannotReplace)
            assertTrue(all.all { it.length > 20 })
            assertFalse(Regex("\\d+ ?kg").containsMatchIn(row.toString()))
        }
    }
}
