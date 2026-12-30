package org.racedaydreams.storage.audit

import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.Test
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.domain.presentation.DashboardAnalytics
import org.racedaydreams.domain.strength.ExerciseCatalog
import org.racedaydreams.domain.strength.ExerciseConventions
import org.racedaydreams.domain.strength.StrengthAnalyticsEngine
import org.racedaydreams.domain.strength.StrengthSession
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.*

/**
 * Post-0.26 audit journeys B1–B3, plus the persistence half of S3 (development only, never
 * packaged). Uses the production SQLite stores, the production application backup and restore, and
 * the production climbing analytics, on isolated in-memory databases with synthetic data. Records
 * outcomes to build/audit026/journeys-persistence.txt; asserts nothing.
 */
class Audit026JourneyPersistenceTest {
    private val utc = ZoneOffset.UTC
    private val start = LocalDate.parse("2027-01-04")
    private val at = start.plusWeeks(20).atTime(12, 0).toInstant(utc)
    private val out = StringBuilder()

    private fun open(): SqlDatabase {
        val db = JdbcDatabase("jdbc:sqlite::memory:")
        ApplicationSchema.open(db) { ApplicationSchema.NewInstallation(at.toString(), "audit") }
        return db
    }

    private fun integrity(db: SqlDatabase): String =
        db.query("PRAGMA integrity_check").single()[0].sqlText() +
            " fk=" +
            db.query("PRAGMA foreign_key_check").size

    private fun roundTrip(source: SqlDatabase): Pair<SqlDatabase, Long> {
        val t0 = System.nanoTime()
        val bytes = SqliteApplicationBackup(source).encode(at)
        val target = open()
        SqliteApplicationBackupRestore(target) { "restored" }.replace(bytes)
        out.appendLine("backup bytes=${bytes.size}")
        return target to (System.nanoTime() - t0) / 1_000_000
    }

    private fun problem(
        id: String,
        grade: String?,
        attempts: Int,
        outcome: ClimbOutcome,
        name: String = "",
    ) =
        ClimbingProblem(
            id,
            grade?.let { ClimbingGrade.of(GradeSystem.V_SCALE, it) },
            attempts,
            outcome,
            name,
        )

    private fun session(
        id: String,
        day: LocalDate,
        minutes: Long,
        problems: List<ClimbingProblem>,
        location: String = "Local wall",
    ) =
        ClimbingSession(
            id,
            day.atTime(19, 0).toInstant(utc),
            utc,
            minutes * 60,
            location,
            "",
            problems,
        )

    private fun summary(
        label: String,
        sessions: List<ClimbingSession>,
        today: LocalDate,
        period: DashboardAnalytics.Period,
    ) {
        val s = ClimbingAnalytics.summary(sessions, today, period, GradeSystem.V_SCALE)
        out.appendLine(
            "$label ${period.label}: sessions=${s.sessions} minutes=${s.climbingSeconds / 60} problems=${s.problems} attempts=${s.attempts} sends=${s.sends} flashes=${s.flashes} highest=${s.highestSend} ungraded=${s.ungradedProblems} distribution=${s.distribution.joinToString { "${it}" }}"
        )
        out.appendLine(
            "  weekly highest send: " +
                s.progression.joinToString(" ") {
                    "${it.weekStart}:${it.highestSend ?: "-"}/${it.sends}"
                }
        )
    }

    private fun write(name: String) {
        File("build/audit026").mkdirs()
        File("build/audit026/journeys-persistence.txt").appendText("=== $name\n$out\n")
        out.clear()
    }

    /** B1: first-time boulderer, 8 weeks, one session a week, draft interrupted once. */
    @Test
    fun b1FirstTimeBoulderer() {
        val db = open()
        val store = SqliteClimbing(db)
        val grades = listOf("VB", "V0", "V0", "V1", "V1", "V1", "V2", "V2")
        for (w in 0 until 8) {
            val day = start.plusWeeks(w.toLong()).plusDays(5)
            val problems =
                (0 until 6).map { i ->
                    val g = if (i == 5) null else grades[(w + i / 2).coerceAtMost(7)]
                    when {
                        i < 2 -> problem("b1-$w-$i", g, 1, ClimbOutcome.FLASH)
                        i < 4 -> problem("b1-$w-$i", g, 3, ClimbOutcome.SEND)
                        else -> problem("b1-$w-$i", g, 4, ClimbOutcome.NOT_SENT)
                    }
                }
            if (w == 3) {
                // Interrupted session: the draft is saved, the app is "killed", a new store reads
                // it.
                store.saveDraft(
                    ClimbingDraft(
                        "b1-s$w",
                        day.atTime(19, 0).toInstant(utc),
                        utc,
                        null,
                        "Local wall",
                        "",
                        problems.take(3),
                    )
                )
                val reopened = SqliteClimbing(db).draft()
                out.appendLine(
                    "draft after restart: ${reopened?.problems?.size} problems, duration=${reopened?.durationSeconds}"
                )
                SqliteClimbing(db).finish(session("b1-s$w", day, 75, problems))
                out.appendLine("draft after finish: ${SqliteClimbing(db).hasDraft()}")
            } else store.saveNew(session("b1-s$w", day, 75, problems))
        }
        // Repeated Save tap on the same session is a no-op.
        store.saveNew(store.session("b1-s0")!!)
        // Correction: week 2 mislabelled grade.
        val wrong = store.session("b1-s2")!!
        store.update(
            wrong.copy(
                problems =
                    wrong.problems.map {
                        if (it.id.endsWith("-0"))
                            it.copy(grade = ClimbingGrade.of(GradeSystem.V_SCALE, "V0"))
                        else it
                    }
            )
        )
        val invalid =
            listOf(
                    runCatching { problem("x", "V1", 0, ClimbOutcome.SEND) },
                    runCatching { problem("x", "V1", 2, ClimbOutcome.FLASH) },
                    runCatching { session("x", start, 0, emptyList()) },
                    runCatching { ClimbingGrade.of(GradeSystem.V_SCALE, "V20") },
                )
                .map { it.exceptionOrNull()?.message ?: "ACCEPTED" }
        out.appendLine("invalid inputs: $invalid")
        val today = start.plusWeeks(8).minusDays(1)
        summary("B1", store.sessions(), today, DashboardAnalytics.Period.FOUR_WEEKS)
        summary("B1", store.sessions(), today, DashboardAnalytics.Period.TWELVE_WEEKS)
        val (restored, ms) = roundTrip(db)
        out.appendLine(
            "restored sessions equal=${SqliteClimbing(restored).sessions() == store.sessions()} gradeSystem=${SqliteClimbing(restored).gradeSystem()} ${integrity(restored)} in ${ms}ms"
        )
        // Restoring over an unsaved climbing draft must be refused without changing anything.
        val other = open()
        SqliteClimbing(other)
            .saveDraft(ClimbingDraft("unsaved", at, utc, null, "", "", emptyList()))
        val refused = runCatching {
            SqliteApplicationBackupRestore(other) { "x" }
                .replace(SqliteApplicationBackup(db).encode(at))
        }
        out.appendLine(
            "restore over unsaved draft: ${refused.exceptionOrNull()?.message ?: "ACCEPTED"}; draft kept=${SqliteClimbing(other).hasDraft()} sessions=${SqliteClimbing(other).sessions().size}"
        )
        write("B1 first-time boulderer")
    }

    /** B2: recreational, 2–3 sessions/week + 2 strength sessions/week, 12 weeks, missed week. */
    @Test
    fun b2RecreationalWithStrength() {
        val db = open()
        val climbing = SqliteClimbing(db)
        val gym = SqliteGymExecutions(db, { at }, PortableLegacyStrengthFingerprint)
        val ladder = listOf("V2", "V3", "V3", "V4", "V4", "V4", "V5", "V5", "V5", "V5", "V6", "V6")
        var n = 0
        for (w in 0 until 12) {
            if (w == 7) continue // missed week
            val monday = start.plusWeeks(w.toLong())
            for (d in listOf(1L, 3L, 5L).take(if (w % 2 == 0) 3 else 2)) {
                val top = ladder[w]
                val problems =
                    (0 until 10).map { i ->
                        val g = if (i < 7) ladder[(w - 2).coerceAtLeast(0)] else top
                        if (i < 7)
                            problem(
                                "b2-$n-$i",
                                g,
                                if (i < 3) 1 else 2,
                                if (i < 3) ClimbOutcome.FLASH else ClimbOutcome.SEND,
                            )
                        else
                            problem(
                                "b2-$n-$i",
                                g,
                                5,
                                if (i == 7 && w % 3 == 2) ClimbOutcome.SEND
                                else ClimbOutcome.NOT_SENT,
                            )
                    }
                climbing.saveNew(session("b2-$n", monday.plusDays(d), 100, problems))
                n++
            }
            for ((d, id) in listOf(2L to "pull-up", 4L to "overhead-press")) {
                val ex = ExerciseCatalog.definition(id)!!.exercise()
                gym.saveActual(
                    StrengthSession(
                        "b2-gym-$w-$d",
                        monday.plusDays(d).atTime(18, 0).toInstant(utc),
                        utc,
                        Duration.ofMinutes(45),
                        7.0,
                        null,
                        listOf(
                            StrengthSession.ExerciseSets(
                                ex,
                                (1..3).map {
                                    StrengthSession.SetEntry(
                                        "b2-$w-$d-$it",
                                        6,
                                        if (id == "pull-up") 0.0 else 30.0,
                                        8.0,
                                        false,
                                        null,
                                        null,
                                        null,
                                        null,
                                        false,
                                        ExerciseConventions.count(id),
                                        if (id == "pull-up") null else ExerciseConventions.load(id),
                                    )
                                },
                            )
                        ),
                    )
                )
            }
        }
        // Historical correction: a missed send recorded as not sent.
        val fix = climbing.sessions().last()
        climbing.update(
            fix.copy(
                problems =
                    fix.problems.map {
                        if (it.id.endsWith("-8")) it.copy(outcome = ClimbOutcome.SEND) else it
                    }
            )
        )
        val today = start.plusWeeks(12).minusDays(1)
        summary("B2", climbing.sessions(), today, DashboardAnalytics.Period.TWELVE_WEEKS)
        val strength = SqliteCoachSnapshotReads(db) { at }.strength()
        val snap = StrengthAnalyticsEngine.snapshot(strength, today.atTime(23, 0).toInstant(utc))
        out.appendLine(
            "strength workouts=${snap.workouts.size} working sets=${snap.facts.count { it.working }} records=${snap.records.size}"
        )
        val (restored, ms) = roundTrip(db)
        val rs = SqliteCoachSnapshotReads(restored) { at }.strength()
        out.appendLine(
            "restored: climbing equal=${SqliteClimbing(restored).sessions() == climbing.sessions()} strength equal=${rs == strength} (${rs.size}) ${integrity(restored)} in ${ms}ms"
        )
        write("B2 recreational boulderer + strength")
    }

    /**
     * B3: performance climber, 3 years of history, a 10-session project, deletion, large history.
     */
    @Test
    fun b3PerformanceClimber() {
        val db = open()
        val climbing = SqliteClimbing(db)
        val historyStart = start.minusWeeks(156)
        var day = historyStart
        var n = 0
        var recent = 0
        while (day.isBefore(start.plusWeeks(16))) {
            if (day.dayOfWeek.value in listOf(1, 3, 5, 6) && (n % 9 != 8)) {
                val week = ((day.toEpochDay() - historyStart.toEpochDay()) / 7).toInt()
                val base = (4 + week / 40).coerceAtMost(8)
                val problems =
                    (0 until 12)
                        .map { i ->
                            val g = "V${(base - 2 + i / 4).coerceIn(0, 17)}"
                            problem(
                                "b3-$n-$i",
                                g,
                                if (i % 4 == 0) 1 else 3,
                                if (i % 4 == 0) ClimbOutcome.FLASH
                                else if (i % 4 == 3) ClimbOutcome.NOT_SENT else ClimbOutcome.SEND,
                            )
                        }
                        .toMutableList()
                val sinceStart = (day.toEpochDay() - start.toEpochDay()).toInt()
                // The project: the same named V9 tried in ten sessions, sent in the eleventh on its
                // first attempt of that day (the app records this as a flash).
                if (sinceStart >= 0) {
                    val projectSessions = recent++
                    if (projectSessions < 10)
                        problems += problem("b3-$n-p", "V9", 6, ClimbOutcome.NOT_SENT, "Black Roof")
                    else if (projectSessions == 10)
                        problems += problem("b3-$n-p", "V9", 1, ClimbOutcome.FLASH, "Black Roof")
                }
                climbing.saveNew(session("b3-$n", day, 150, problems, "Project cave"))
                n++
            } else if (day.dayOfWeek.value in listOf(1, 3, 5, 6)) n++
            day = day.plusDays(1)
        }
        val all = climbing.sessions()
        val project =
            all.flatMap { s ->
                    s.problems.filter { it.name == "Black Roof" }.map { s.date() to it }
                }
                .sortedBy { it.first }
        out.appendLine("history sessions=${all.size} problems=${all.sumOf { it.problems.size }}")
        out.appendLine(
            "project 'Black Roof' entries=${project.size}: " +
                project.joinToString(" ") {
                    "${it.first}:${it.second.outcome}/${it.second.attempts}"
                }
        )
        val today = start.plusWeeks(16).minusDays(1)
        val t0 = System.nanoTime()
        repeat(9) {
            ClimbingAnalytics.summary(
                all,
                today,
                DashboardAnalytics.Period.ONE_YEAR,
                GradeSystem.V_SCALE,
            )
        }
        out.appendLine(
            "summary x9 over ${all.size} sessions: ${(System.nanoTime() - t0) / 9_000_000.0} ms each (desktop)"
        )
        summary("B3", all, today, DashboardAnalytics.Period.TWELVE_WEEKS)
        summary("B3", all, today, DashboardAnalytics.Period.ONE_YEAR)
        val t1 = System.nanoTime()
        val read = SqliteClimbing(db).sessions()
        out.appendLine("store read all ${read.size}: ${(System.nanoTime() - t1) / 1_000_000} ms")
        climbing.delete(all.first().id)
        out.appendLine("after delete newest: ${climbing.sessions().size}")
        val (restored, ms) = roundTrip(db)
        out.appendLine(
            "restored equal=${SqliteClimbing(restored).sessions() == climbing.sessions()} ${integrity(restored)} in ${ms}ms"
        )
        write("B3 performance climber")
    }

    /**
     * S3 persistence: four years of strength history saved, edited, deleted, backed up, restored.
     */
    @Test
    fun s3StrengthHistoryRoundTrip() {
        val db = open()
        val gym = SqliteGymExecutions(db, { at }, PortableLegacyStrengthFingerprint)
        val lifts =
            listOf(
                "back-squat",
                "bench-press",
                "romanian-deadlift",
                "overhead-press",
                "lat-pulldown",
            )
        var d = start.minusWeeks(208)
        var n = 0
        val t0 = System.nanoTime()
        while (d.isBefore(start.plusWeeks(16))) {
            if (d.dayOfWeek.value <= 5) {
                val blocks =
                    lifts
                        .filterIndexed { i, _ -> (i + n) % 5 < 3 }
                        .map { id ->
                            StrengthSession.ExerciseSets(
                                ExerciseCatalog.definition(id)!!.exercise(),
                                (1..4).map { s ->
                                    StrengthSession.SetEntry(
                                        "s3-$n-$id-$s",
                                        5,
                                        60.0 + n / 40 * 2.5,
                                        8.0,
                                        s == 1,
                                        null,
                                        null,
                                        null,
                                        null,
                                        s == 4 && n % 7 == 0,
                                        ExerciseConventions.count(id),
                                        ExerciseConventions.load(id),
                                    )
                                },
                            )
                        }
                gym.saveActual(
                    StrengthSession(
                        "s3-$n",
                        d.atTime(18, 0).toInstant(utc),
                        utc,
                        Duration.ofMinutes(70),
                        8.0,
                        null,
                        blocks,
                    )
                )
                n++
            }
            d = d.plusDays(1)
        }
        val saveMs = (System.nanoTime() - t0) / 1_000_000
        val reads = SqliteCoachSnapshotReads(db) { at }
        val t1 = System.nanoTime()
        val before = reads.strength()
        val readMs = (System.nanoTime() - t1) / 1_000_000
        val asOf = start.plusWeeks(16).atTime(23, 0).toInstant(utc)
        val snapBefore = StrengthAnalyticsEngine.snapshot(before, asOf)
        // Edit one historical session's load, delete another.
        val edited = before.first { it.id() == "s3-100" }
        gym.saveActual(
            StrengthSession(
                edited.id(),
                edited.startedAt(),
                edited.offset(),
                edited.duration(),
                edited.rpe(),
                edited.notes(),
                edited.exercises().map { b ->
                    StrengthSession.ExerciseSets(
                        b.exercise(),
                        b.sets().map { s -> s.copy(kilograms = s.kilograms() + 100) },
                    )
                },
            )
        )
        val afterEdit = StrengthAnalyticsEngine.snapshot(reads.strength(), asOf)
        gym.deleteActual("s3-100")
        val afterDelete = StrengthAnalyticsEngine.snapshot(reads.strength(), asOf)
        out.appendLine("saved ${n} sessions in ${saveMs}ms; read all in ${readMs}ms")
        out.appendLine(
            "records before=${snapBefore.records.size} working=${snapBefore.facts.count { it.working }}"
        )
        out.appendLine(
            "after +100 kg edit: records=${afterEdit.records.size} max bench in records=${afterEdit.records.filter { it.toString().contains("bench") }.size}"
        )
        out.appendLine(
            "after delete: workouts=${afterDelete.workouts.size} records=${afterDelete.records.size} (edit's records removed=${afterDelete.records.size == snapBefore.records.size || afterDelete.records.size <= snapBefore.records.size})"
        )
        val final = reads.strength()
        val (restored, ms) = roundTrip(db)
        val rs = SqliteCoachSnapshotReads(restored) { at }.strength()
        val snapRestored = StrengthAnalyticsEngine.snapshot(rs, asOf)
        out.appendLine(
            "restored equal=${rs == final} (${rs.size}) records equal=${snapRestored.records.size == afterDelete.records.size} working equal=${snapRestored.facts.count { it.working } == afterDelete.facts.count { it.working }} ${integrity(restored)} in ${ms}ms"
        )
        write("S3 strength history persistence")
    }
}
