package org.racedaydreams.coach

import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.zip.GZIPInputStream
import kotlin.test.*
import org.racedaydreams.coach.widgets.WidgetSnapshot
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.recovery.TrainingRecovery
import org.racedaydreams.domain.strength.*
import org.racedaydreams.storage.*

/**
 * Audit only, for campaign 001: one change, and every answer the app gives from it, on a real
 * history in a real file that is closed and opened again. Without CAMPAIGN_OUT it does nothing.
 */
class Campaign001LinkedTest {
    private val now = Instant.parse("2026-12-29T09:00:00Z")
    private val today = LocalDate.of(2026, 12, 29)

    private inner class App(file: File) {
        val db =
            JdbcDatabase("jdbc:sqlite:$file").also {
                ApplicationSchema.open(it) {
                    ApplicationSchema.NewInstallation(now.toString(), "audit")
                }
            }
        val runs = SqliteActivities(db) { now }
        val coaching =
            SqliteCoachingRepository(db, { now }, { "new" }, PortableLegacyStrengthFingerprint)
        val results = SqliteResults(db)

        fun answers(): Map<String, String> {
            val strength = coaching.strength()
            val runs = runs.activitySummaries()
            val state =
                CoachUiState(
                    loading = false,
                    activities = runs,
                    results = results.results(),
                    strengthSessions = strength,
                )
            return mapOf(
                "history" to (strength.map { it.id() } + runs.map { it.id() }).sorted().toString(),
                "gym bests" to
                    StrengthRecords.progression(strength, now)
                        .groupBy { it.key().toString() }
                        .map { (k, v) -> k + v.last().value() }
                        .toString(),
                "gym volume" to
                    StrengthVolume.weekly(strength, LocalDate.of(2026, 6, 29), 27, now)
                        .map { w -> listOf(w.workingSets(), w.exercises().map { it.toString() }) }
                        .toString(),
                "next weight" to
                    StrengthProgressionAdvisor.review(
                            GymProgramme.Prescription(
                                "back-squat",
                                3,
                                8,
                                10,
                                null,
                                null,
                                6,
                                8,
                                120,
                                "audit",
                            ),
                            strength,
                            now,
                            null,
                        )
                        .toString(),
                "running bests" to
                    PersonalBestCalculator.current(results.results())
                        .map { it.result().distance().code() + it.result().duration() }
                        .toString(),
                "running baseline" to
                    org.racedaydreams.domain.baseline.BaselineEngine.derive(
                            runs,
                            now.minusSeconds(84L * 86400),
                            now,
                        )
                        .toString(),
                "recovery" to
                    TrainingRecovery.review(strength, runs, emptyList(), now, ZoneOffset.UTC)
                        .toString(),
                "widgets" to WidgetSnapshot.build(state, today.toEpochDay(), "UTC").encode(),
            )
        }
    }

    @Test
    fun oneChangeReachesEveryAnswer() {
        val out = File(System.getenv("CAMPAIGN_OUT") ?: return)
        val lines =
            mutableListOf(
                "change\tanswers that changed\tsame after reopening\tback to the start when undone"
            )
        fun app(name: String): Pair<File, App> {
            val file = File(out, "linked-$name.db")
            file.delete()
            GZIPInputStream(File("../scripts/audit/seeds/hybrid.sqlite.gz").inputStream()).use {
                from ->
                file.outputStream().use { from.copyTo(it) }
            }
            return file to App(file)
        }
        fun case(name: String, undo: (App.() -> Unit)? = null, change: App.() -> Unit) {
            val (file, app) = app(name.filter { it.isLetter() })
            val before = app.answers()
            app.change()
            val after = app.answers()
            val again = App(file).answers()
            val back =
                undo?.let {
                    app.it()
                    val b = App(file).answers()
                    b.filter { (k, v) -> v != before[k] }.keys.ifEmpty { "yes" }
                } ?: ""
            lines +=
                "$name\t${after.filter { (k, v) -> v != before[k] }.keys}\t${after == again}\t$back"
            file.delete()
        }
        fun last(app: App) = app.coaching.strength().maxBy { it.startedAt().toEpochMilli() }
        fun heavier(s: StrengthSession, add: Double) =
            StrengthSession(
                s.id(),
                s.startedAt(),
                s.offset(),
                s.duration(),
                s.rpe(),
                s.notes(),
                s.exercises().map { e ->
                    StrengthSession.ExerciseSets(
                        e.exercise(),
                        e.sets().map { x ->
                            if (x.kilograms() > 0)
                                StrengthSession.SetEntry(
                                    x.id(),
                                    x.reps(),
                                    x.kilograms() + add,
                                    x.rpe(),
                                    x.warmUp(),
                                    x.durationSeconds(),
                                    x.distanceMetres(),
                                    x.repetitionsInReserve(),
                                )
                            else x
                        },
                    )
                },
            )
        case("nothing") {}
        var kept: StrengthSession? = null
        case("gym workout deleted, then put back", { coaching.saveStrength(kept!!) }) {
            kept = last(this)
            coaching.deleteStrength(kept!!.id())
        }
        case("gym workout 40 kg heavier, then corrected", { coaching.saveStrength(kept!!) }) {
            kept = last(this)
            coaching.saveStrength(heavier(kept!!, 40.0))
        }
        val newest = { a: App -> a.runs.activitySummaries().maxBy { it.start().toEpochMilli() } }
        case("newest run deleted") { runs.deleteRun(newest(this).id()) }
        case("run that holds a best deleted") {
            runs.deleteRun(
                PersonalBestCalculator.current(results.results())
                    .first { it.result().activityId() != null }
                    .result()
                    .activityId()!!
            )
        }
        case("run corrected to half the distance") {
            val r =
                runs
                    .activitySummaries()
                    .filter {
                        it.source().provider() == "race-day-dreams" ||
                            it.source().provider() == "rdd"
                    }
                    .maxByOrNull { it.start().toEpochMilli() } ?: newest(this)
            runs.correctRun(r.id(), r.distanceMetres()!! / 2, null)
        }
        case("restored into an empty app") {
            var bytes = ByteArray(0)
            val ids = { "restore" }
            SqliteDataLifecycle(db, out.path, ids, ids).withApplicationBackup(now) { bytes = it }
            val (file2, _) = app("target")
            file2.delete()
            val fresh = App(file2)
            SqliteDataLifecycle(fresh.db, out.path, ids, ids).restoreApplication(bytes)
            val a = answers()
            val b = fresh.answers()
            lines +=
                "restored: answers that differ from the original\t${a.filter { (k, v) -> v != b[k] }.keys}\t\t"
            for ((k, v) in a) if (v != b[k])
                File(out, "restored-$k.txt").writeText(v + "\n----\n" + b[k])
        }
        File(out, "linked.tsv").writeText(lines.joinToString("\n") + "\n")
    }
}
