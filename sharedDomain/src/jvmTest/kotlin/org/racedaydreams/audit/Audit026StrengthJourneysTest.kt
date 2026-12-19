package org.racedaydreams.audit

import java.io.File
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.test.Test
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.presentation.DashboardAnalytics
import org.racedaydreams.domain.presentation.StrengthReport
import org.racedaydreams.domain.presentation.StrengthTodaySummary
import org.racedaydreams.domain.strength.*

/**
 * Post-0.26 audit journeys S1–S3 (development only, never packaged). A deterministic athlete logs
 * every generated session for 12–16 weeks through the production programme generator (regenerated
 * with recorded history whenever a block ends), the production progression advisor, production
 * strength preparation, Gym Now and substitution, and the production analytics paths. Records
 * outcomes to build/audit026/journeys-strength.txt and asserts nothing.
 */
class Audit026StrengthJourneysTest {
    private val utc = ZoneOffset.UTC
    private val start = LocalDate.parse("2027-01-04") // Monday
    private val out = StringBuilder()

    private data class Athlete(
        val name: String,
        val settings: GymProgramme.Settings,
        val weeks: Int,
        /** Starting working load as a share of the athlete's capacity. */
        val startKg: (String) -> Double,
        /** Weekly capacity growth. */
        val growth: Double,
        val skippedWeeks: Set<Int> = emptySet(),
        val history: List<StrengthSession> = emptyList(),
    )

    private class Result {
        val sessions = mutableListOf<StrengthSession>()
        val lines = mutableListOf<String>()
        val advice = mutableMapOf<StrengthProgressionAdvisor.Action, Int>()
        var increases = 0
        var programmes = 0
        val prep = mutableListOf<String>()
        val firstLast = mutableMapOf<String, Pair<Double, Double>>()
        var estimatedShort = 0
        var sessionsPlanned = 0
    }

    private fun simulate(a: Athlete): Result {
        val r = Result()
        val history = a.history.toMutableList()
        val capacity = mutableMapOf<String, Double>()
        val current = mutableMapOf<String, Double>()
        var programme: GymProgramme? = null
        var day = start
        val end = start.plusWeeks(a.weeks.toLong())
        while (day.isBefore(end)) {
            val at = day.atTime(7, 0).toInstant(utc)
            if (programme == null || day.isAfter(programme.end())) {
                programme =
                    GymProgrammeGenerator()
                        .generate(
                            "${a.name}-p${r.programmes + 1}",
                            r.programmes + 1,
                            at,
                            "audit journey",
                            a.settings,
                            day,
                            emptyList(),
                            history.toList(),
                        )
                r.programmes++
                r.lines +=
                    "programme ${r.programmes} ${programme.start()}..${programme.end()} sessions=${programme.sessions().size} tradeoffs=${programme.tradeoffs()}"
            }
            val week = ((day.toEpochDay() - start.toEpochDay()) / 7).toInt()
            for (s in programme.sessions().filter { it.date() == day }) {
                r.sessionsPlanned++
                if (week in a.skippedWeeks) continue
                val estimate =
                    ProgrammeTime.sessionSeconds(a.settings.minutes(), s.exercises()) / 60.0
                if (estimate < a.settings.minutes() * .75) r.estimatedShort++
                // Preparation for the session, as the app would show it.
                val prepared = GymWorkoutAdapter.fromProgramme(programme, s.id()).definition()
                val options =
                    StrengthPreparation.options(
                        StrengthPreparationContext(
                            prepared.slots(),
                            a.settings.minutes(),
                            a.settings.experience(),
                            history.toList(),
                            at,
                            availableEquipment = GymNowWorkouts.capabilities(a.settings.equipment()),
                        )
                    )
                if (r.prep.size < 4) {
                    val std = options.plan(PreparationLevel.STANDARD)
                    val ramps =
                        std.items
                            .mapNotNull { it.warmUpSets }
                            .joinToString("; ") { w ->
                                "${w.exerciseId} work=${w.workingKilograms} basis=${w.basis} steps=" +
                                    w.steps.joinToString("/") {
                                        "${it.kilograms ?: "-"}x${it.repetitions}"
                                    }
                            }
                    r.prep +=
                        "${s.date()} '${s.title()}' est=${"%.0f".format(estimate)}min " +
                            PreparationLevel.entries.joinToString(" ") {
                                "${it.name.first()}=${options.plan(it).estimatedSeconds}s"
                            } +
                            " ramps[$ramps]"
                }
                val blocks = mutableListOf<StrengthSession.ExerciseSets>()
                for ((i, p) in s.exercises().withIndex()) {
                    val ex = ExerciseCatalog.definition(p.exerciseId())!!.exercise()
                    val profile = ex.measurement()
                    val advice = StrengthProgressionAdvisor.review(p, history, at)
                    r.advice.merge(advice.action()!!, 1, Int::plus)
                    val cap = capacity.getOrPut(p.exerciseId()) { a.startKg(p.exerciseId()) * 1.15 }
                    var kg =
                        current.getOrPut(p.exerciseId()) {
                            p.referenceLoadKg() ?: a.startKg(p.exerciseId())
                        }
                    if (
                        advice.action() == StrengthProgressionAdvisor.Action.CONSIDER_INCREASE &&
                            advice.suggestedKilograms() != null
                    ) {
                        kg = advice.suggestedKilograms()!!
                        r.increases++
                    } else if (
                        advice.action() == StrengthProgressionAdvisor.Action.REDUCE_OR_SIMPLIFY
                    )
                        kg = (kg * .9 * 2).roundToInt() / 2.0
                    if (!profile.usesLoad()) kg = 0.0
                    current[p.exerciseId()] = kg
                    val strong = kg <= cap
                    val reps = if (strong) p.maximumReps() else max(p.minimumReps() - 1, 1)
                    val rpe = if (strong) p.minimumRpe().toDouble() + 1 else p.maximumRpe() + 1.0
                    val sets =
                        (1..p.sets()).map { n ->
                            StrengthSession.SetEntry(
                                "${s.id()}-$i-$n",
                                if (p.minimumReps() == 0) 0 else reps,
                                kg,
                                rpe,
                                false,
                                p.seconds()?.toLong(),
                                p.metres(),
                                null,
                                null,
                                false,
                                ExerciseConventions.count(p.exerciseId()),
                                if (kg > 0) ExerciseConventions.load(p.exerciseId()) else null,
                            )
                        }
                    blocks += StrengthSession.ExerciseSets(ex, sets)
                    capacity[p.exerciseId()] = cap * (1 + a.growth / a.settings.frequency())
                    val fl = r.firstLast[p.exerciseId()]
                    r.firstLast[p.exerciseId()] = (fl?.first ?: kg) to kg
                }
                val session =
                    StrengthSession(
                        "${a.name}-${s.id()}-${day}",
                        day.atTime(18, 0).toInstant(utc),
                        utc,
                        Duration.ofMinutes(estimate.roundToInt().toLong()),
                        7.0,
                        null,
                        blocks,
                    )
                history += session
                r.sessions += session
            }
            day = day.plusDays(1)
        }
        return r
    }

    private fun report(a: Athlete, r: Result, extra: List<String> = emptyList()) {
        val asOf = start.plusWeeks(a.weeks.toLong()).atTime(23, 0).toInstant(utc)
        val today = start.plusWeeks(a.weeks.toLong()).minusDays(1)
        val all = a.history + r.sessions
        val snap = StrengthAnalyticsEngine.snapshot(all, asOf)
        val dash =
            DashboardAnalytics.strength(all, today, asOf, DashboardAnalytics.Period.TWELVE_WEEKS)
        val rep = StrengthReport.build(snap, today, StrengthReport.Range.ALL)
        val todaySummary = StrengthTodaySummary.from(null, all, emptyList(), today, asOf)
        out.appendLine("=== JOURNEY ${a.name}")
        out.appendLine("settings ${a.settings}")
        r.lines.forEach { out.appendLine(it) }
        out.appendLine(
            "sessions planned=${r.sessionsPlanned} logged=${r.sessions.size} estimated<75%=${r.estimatedShort} increases=${r.increases} advice=${r.advice}"
        )
        out.appendLine("prep samples:")
        r.prep.forEach { out.appendLine("  $it") }
        out.appendLine(
            "load first->last: " +
                r.firstLast.entries.joinToString("; ") {
                    "${it.key} ${it.value.first}->${it.value.second}"
                }
        )
        out.appendLine(
            "analytics: workouts=${snap.workouts.size} workingSets=${snap.facts.count { it.working }} records=${snap.records.size}"
        )
        val lastWeeks = snap.within(today.minusWeeks(12).plusDays(1), today)
        out.appendLine(
            "dashboard 12 weeks: weeks=${dash.weeks.size} workouts=${dash.weeks.sumOf { it.workouts() }} workingSets=${dash.weeks.sumOf { it.workingSets() }} | engine same window: workouts=${lastWeeks.workouts.size} workingSets=${lastWeeks.facts.count { it.working }}"
        )
        out.appendLine("report built: ${rep.javaClass.simpleName}")
        out.appendLine("today: $todaySummary")
        extra.forEach { out.appendLine(it) }
        out.appendLine()
        File("build/audit026").mkdirs()
        File("build/audit026/journeys-strength.txt").appendText(out.toString())
        out.clear()
    }

    private fun gymNow(
        minutes: Int,
        eq: Set<String>,
        focus: GymNowWorkouts.Focus,
        exp: GymProgramme.Experience,
    ): String {
        val req =
            GymNowWorkouts.Request(
                minutes,
                eq,
                focus,
                GymProgramme.Goal.GENERAL,
                exp,
                GymProgramme.Priority.BALANCED,
                GymProgramme.Effort.RPE,
                emptySet(),
            )
        val def =
            GymNowWorkouts.generate("now", Instant.parse("2027-02-01T07:00:00Z"), req).definition()
        val slot = def.slots().first()
        val alts = GymNowWorkouts.alternatives(req, def, slot, emptySet(), emptySet())
        return "Gym Now $minutes min $focus: ${def.slots().size} exercises [" +
            def.slots().joinToString(", ") { it.exercise().id() } +
            "]; replace '${slot.exercise().id()}' -> ${alts.size} options e.g. " +
            alts.take(3).joinToString(", ") { it.exercise().id() }
    }

    /** S1: home beginner, adjustable dumbbells + bands, 3 x 30 min, 12 weeks, one missed week. */
    @Test
    fun s1HomeBeginner() {
        val eq = setOf("dumbbells", "resistance bands", "band anchor")
        val a =
            Athlete(
                "S1 home beginner",
                GymProgramme.Settings(
                    GymProgramme.Goal.GENERAL,
                    GymProgramme.Priority.BALANCED,
                    GymProgramme.Experience.BEGINNER,
                    setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                    3,
                    eq,
                    30, // the app offers 20/30/45/60/75; the athlete has 20–30 minutes
                    GymProgramme.Effort.RPE,
                ),
                12,
                { 8.0 },
                .03,
                skippedWeeks = setOf(6),
            )
        val r = simulate(a)
        report(
            a,
            r,
            listOf(
                gymNow(20, eq, GymNowWorkouts.Focus.FULL_BODY, GymProgramme.Experience.BEGINNER),
                gymNow(20, eq, GymNowWorkouts.Focus.UPPER, GymProgramme.Experience.BEGINNER),
            ),
        )
    }

    /** S2: intermediate commercial gym, 3 x 60 min, 16 weeks. */
    @Test
    fun s2IntermediateGym() {
        val eq = setOf("full gym")
        val a =
            Athlete(
                "S2 intermediate gym",
                GymProgramme.Settings(
                    GymProgramme.Goal.STRENGTH,
                    GymProgramme.Priority.BALANCED,
                    GymProgramme.Experience.INTERMEDIATE,
                    setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                    3,
                    eq,
                    60,
                    GymProgramme.Effort.RPE,
                ),
                16,
                { id ->
                    if (id.contains("barbell") || id.contains("squat") || id.contains("deadlift"))
                        60.0
                    else 20.0
                },
                .015,
            )
        val r = simulate(a)
        report(
            a,
            r,
            listOf(
                gymNow(45, eq, GymNowWorkouts.Focus.LOWER, GymProgramme.Experience.INTERMEDIATE),
                gymNow(
                    30,
                    setOf("q-rope", "bodyweight"),
                    GymNowWorkouts.Focus.UPPER,
                    GymProgramme.Experience.INTERMEDIATE,
                ),
            ),
        )
    }

    /** S3: advanced, 5 x 75 min, 4 years of synthetic history, 16 weeks. */
    @Test
    fun s3AdvancedLifter() {
        val eq = setOf("full gym")
        val lifts = listOf("back-squat", "bench-press", "deadlift", "overhead-press", "barbell-row")
        val past = mutableListOf<StrengthSession>()
        var d = start.minusWeeks(208)
        var n = 0
        while (d.isBefore(start)) {
            if (d.dayOfWeek.value <= 5) {
                val id = lifts[n % lifts.size]
                if (ExerciseCatalog.definition(id) != null) {
                    val kg = 60.0 + (n / 20) * 0.5
                    past +=
                        StrengthSession(
                            "hist-$n",
                            d.atTime(18, 0).toInstant(utc),
                            utc,
                            Duration.ofMinutes(70),
                            7.0,
                            null,
                            listOf(
                                StrengthSession.ExerciseSets(
                                    ExerciseCatalog.definition(id)!!.exercise(),
                                    (1..5).map {
                                        StrengthSession.SetEntry(
                                            "h$n-$it",
                                            5,
                                            kg,
                                            8.0,
                                            false,
                                            null,
                                            null,
                                            null,
                                            null,
                                            false,
                                            ExerciseConventions.count(id),
                                            ExerciseConventions.load(id),
                                        )
                                    },
                                )
                            ),
                        )
                }
                n++
            }
            d = d.plusDays(1)
        }
        val a =
            Athlete(
                "S3 advanced lifter",
                GymProgramme.Settings(
                    GymProgramme.Goal.STRENGTH,
                    GymProgramme.Priority.BALANCED,
                    GymProgramme.Experience.EXPERIENCED,
                    setOf(
                        DayOfWeek.MONDAY,
                        DayOfWeek.TUESDAY,
                        DayOfWeek.WEDNESDAY,
                        DayOfWeek.FRIDAY,
                        DayOfWeek.SATURDAY,
                    ),
                    5,
                    eq,
                    75,
                    GymProgramme.Effort.RPE,
                ),
                16,
                { id -> if (id in lifts) 100.0 else 25.0 },
                .005,
                history = past,
            )
        val t0 = System.nanoTime()
        val r = simulate(a)
        val ms = (System.nanoTime() - t0) / 1_000_000
        report(
            a,
            r,
            listOf("history sessions=${past.size}; whole 16-week simulation took $ms ms (desktop)"),
        )
    }

    /** Why a home user's replace list can be empty: each substitution filter stage, counted. */
    @Test
    fun s1ReplacementDiagnostics() {
        val eq = GymNowWorkouts.capabilities(setOf("dumbbells", "resistance bands", "band anchor"))
        val lines = mutableListOf<String>()
        for (id in listOf("goblet-squat", "dumbbell-floor-press", "banded-row")) {
            val original = ExerciseMetadataCatalog.require(id)
            val ex = ExerciseCatalog.definition(id)!!.exercise()
            val all =
                ExerciseCatalog.selectable(ExerciseCatalog.exercises()).filter { it.id() != id }
            val role =
                all.filter {
                    ExerciseMetadataCatalog.require(it.id()).primaryRole() == original.primaryRole()
                }
            val area =
                role.filter {
                    ExerciseMetadataCatalog.require(it.id()).primaryAreas().any { a ->
                        a in original.primaryAreas()
                    }
                }
            val task =
                area.filter {
                    ExerciseSubstitutionEngine.compatibleTask(ex.measurement(), it.measurement())
                }
            val level =
                task.filter {
                    ExerciseMetadataCatalog.require(it.id())
                        .suitability()
                        .appropriateFor(GymProgramme.Experience.BEGINNER)
                }
            val kit =
                level.filter {
                    ExerciseMetadataCatalog.require(it.id()).equipment().availableWith(eq)
                }
            val same = kit.filter { it.measurement() == ex.measurement() }
            lines +=
                "replace $id (${ex.measurement()}, role ${original.primaryRole()}): role=${role.size} area=${area.size} task=${task.size} beginner=${level.size} equipment=${kit.size} sameMeasurement=${same.size} " +
                    "kit=${kit.map { it.id() + ":" + it.measurement() }}"
        }
        File("build/audit026").mkdirs()
        File("build/audit026/journeys-strength.txt")
            .appendText("=== S1 replacement diagnostics\n" + lines.joinToString("\n") + "\n\n")
    }
}
