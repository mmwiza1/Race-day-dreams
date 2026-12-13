package org.racedaydreams.domain.coaching025

import java.time.DayOfWeek
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.racedaydreams.domain.coaching025.Fixtures025.start
import org.racedaydreams.domain.coaching025.Fixtures025.utc
import org.racedaydreams.domain.strength.ExerciseMetadata.Role
import org.racedaydreams.domain.strength.ExerciseMetadataCatalog
import org.racedaydreams.domain.strength.GymProgramme
import org.racedaydreams.domain.strength.GymProgrammeGenerator
import org.racedaydreams.domain.strength.ProgrammeTime

/** 0.25 Part 8G.1: generation hardening (F25-27, F25-28, short sessions). */
class Generation8GTest {
    private val mwf = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)

    private fun settings(
        equipment: Set<String>,
        minutes: Int = 45,
        experience: GymProgramme.Experience = GymProgramme.Experience.INTERMEDIATE,
        goal: GymProgramme.Goal = GymProgramme.Goal.GENERAL,
    ) =
        GymProgramme.Settings(
            goal,
            GymProgramme.Priority.BALANCED,
            experience,
            mwf,
            3,
            equipment,
            minutes,
            GymProgramme.Effort.RPE,
        )

    private fun generate(settings: GymProgramme.Settings) =
        GymProgrammeGenerator()
            .generate(
                "p",
                1,
                start.atStartOfDay().toInstant(utc),
                "test",
                settings,
                start,
                emptyList(),
                emptyList(),
            )

    private fun ids(programme: GymProgramme) =
        programme.sessions().flatMap { s -> s.exercises().map { it.exerciseId() } }

    private fun roles(ids: List<String>) =
        ids.flatMap { ExerciseMetadataCatalog.require(it).roles() }.toSet()

    /** F25-28: a home dumbbell profile gets a real vertical press, not a bench dip. */
    @Test
    fun homeDumbbellsGetAVerticalPress() {
        val selected = ids(generate(settings(setOf("dumbbells", "bench"))))
        assertTrue("tall-kneeling-overhead-press" in selected, selected.toString())
        assertFalse("bench-dip" in selected, selected.toString())
        // The seated dumbbell shoulder press needs an adjustable bench, which was not selected.
        assertFalse("dumbbell-shoulder-press" in selected)
    }

    /** F25-27: bodyweight-only blocks get upper-back work and say it is not a row or pull-up. */
    @Test
    fun bodyweightBlocksGetHonestUpperBackWork() {
        val programme = generate(settings(setOf("bodyweight")))
        val selected = ids(programme)
        assertTrue("prone-y-raise" in selected, selected.toString())
        assertFalse(Role.HORIZONTAL_PULL in roles(selected))
        assertFalse(Role.VERTICAL_PULL in roles(selected))
        val note = programme.tradeoffs().single { "pulling equipment" in it }
        assertTrue("not equivalent to rows or pull-ups" in note, note)
        // Never in a session more than once, and never when a row is possible.
        for (s in programme.sessions()) assertTrue(
            s.exercises().count { it.exerciseId() == "prone-y-raise" } <= 1
        )
        val dumbbells = ids(generate(settings(setOf("dumbbells", "bench"))))
        assertFalse("prone-y-raise" in dumbbells, dumbbells.toString())
        assertTrue(Role.HORIZONTAL_PULL in roles(dumbbells))
    }

    /** §9: 30-minute weeks cover trunk and single-leg work; every session keeps a pull. */
    @Test
    fun shortSessionsKeepThePullAndCoverCoreAndSingleLegWork() {
        for (equipment in listOf(setOf("full gym"), setOf("dumbbells", "bench"))) {
            for (minutes in listOf(20, 30)) {
                val s = settings(equipment, minutes)
                val programme = generate(s)
                for (session in programme.sessions()) {
                    val r = roles(session.exercises().map { it.exerciseId() })
                    val label = "$equipment $minutes ${session.title()}"
                    assertTrue(Role.HORIZONTAL_PULL in r || Role.VERTICAL_PULL in r, "pull $label")
                    assertTrue(Role.HORIZONTAL_PUSH in r || Role.VERTICAL_PUSH in r, "push $label")
                    assertTrue(
                        ProgrammeTime.sessionSeconds(minutes, session.exercises()) <= minutes * 60,
                        "time $label",
                    )
                }
                if (minutes == 30) {
                    val week = roles(ids(programme))
                    assertTrue(Role.CORE in week, "core $equipment")
                    assertTrue(Role.UNILATERAL in week, "single leg $equipment")
                }
            }
        }
    }

    /** Thirty-minute sessions alternate three-set and two-set days, never fewer than two. */
    @Test
    fun thirtyMinuteSessionsAlternateSetCounts() {
        val programme = generate(settings(setOf("full gym"), 30))
        val week = programme.sessions().take(3)
        assertEquals(3, week.first().exercises().first().sets())
        assertEquals(2, week[1].exercises().first().sets())
        assertTrue(programme.sessions().all { s -> s.exercises().all { it.sets() >= 2 } })
    }
}
