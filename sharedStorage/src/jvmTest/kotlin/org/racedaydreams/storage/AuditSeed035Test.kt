package org.racedaydreams.storage

import java.io.File
import kotlin.random.Random
import kotlin.test.*
import org.racedaydreams.domain.*
import org.racedaydreams.domain.activity.*
import org.racedaydreams.domain.body.BodyWeight
import org.racedaydreams.domain.climbing.*
import org.racedaydreams.domain.hyrox.*
import org.racedaydreams.domain.race.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*

/**
 * Audit only (post-0.35 product audit). Invented athletes, written through the app's own
 * repositories and exported by its own backup writer, so the published app can restore them in
 * Settings. Set AUDIT_SEED_DIR to a folder to run it; otherwise it does nothing.
 */
class AuditSeed035Test {
    private val now = StoredInstant.parse("2026-12-26T06:00:00Z")
    private val today = CalendarDates.of(2026, 12, 26)
    private val utc = ZoneOffset.UTC

    private fun at(day: LocalDate, hour: Double) =
        Instants.ofEpochSecond(day.toEpochDay() * 86400 + (hour * 3600).toLong())

    private fun exercise(id: String) = ExerciseCatalog.definition(id)!!.exercise()

    private fun half(day: Int, priority: RacePriority) =
        SeasonRace(
            "half-$day",
            RaceGoal(
                RaceDistance.HALF_MARATHON,
                "Example half $day May",
                CalendarDates.of(2027, 5, day),
                GoalMode.FINISH,
                null,
            ),
            priority,
        )

    internal fun fill(db: SqlDatabase, weeks: Int) {
        ApplicationSchema.open(db) { ApplicationSchema.NewInstallation(now.toString(), "audit") }
        val r = Random(35)
        val activities = SqliteActivities(db) { now }
        var n = 0
        val coaching =
            SqliteCoachingRepository(db, { now }, { "a-${n++}" }, PortableLegacyStrengthFingerprint)
        db.transaction {
            val climbing = SqliteClimbing(db)
            val body = SqliteBodyMeasurements(db, { now }, { "b-${n++}" })
            for (w in weeks downTo 1) {
                val monday = CalendarDates.of(2026, 12, 21).minusDays(7L * (w - 1))
                val progress = 1.0 - w.toDouble() / weeks
                listOf(1 to 7.0, 3 to 8.0, 5 to 5.0, 6 to 12.0 + 3 * progress).forEachIndexed {
                    i,
                    (d, km) ->
                    val day = monday.plusDays(d.toLong())
                    if (day.toEpochDay() >= today.toEpochDay()) return@forEachIndexed
                    val metres = km * 1000 * (.95 + r.nextDouble() * .1)
                    val pace = (if (i == 1) 315 else 360) - 15 * progress + r.nextDouble() * 10
                    val seconds = (metres / 1000 * pace).toLong()
                    val step = 30
                    val samples =
                        (0..seconds step step.toLong()).map {
                            DistanceSample(
                                Durations.ofSeconds(it),
                                metres * it / seconds,
                                138.0 + (if (i == 1) 18 else 0) + 8.0 * it / seconds,
                                168.0,
                                30.0 + (it % 600) / 60.0,
                                false,
                            )
                        }
                    activities.upsertManualActivity(
                        ActivityRecord(
                            "run-$w-$i",
                            SourceIdentity("manual", "run-$w-$i", null),
                            at(day, 7.0),
                            at(day, 7.0).plusSeconds(seconds),
                            utc,
                            utc,
                            metres,
                            Durations.ofSeconds(seconds),
                            142.0,
                            171.0,
                            60.0,
                            168.0,
                            if (i == 1) 7.0 else 4.0,
                            null,
                            if (w <= 26) samples else emptyList(),
                            emptyList(),
                            null,
                            null,
                        )
                    )
                }
                val squat = 60.0 + 27.0 * progress
                val plans =
                    listOf(
                        0 to
                            listOf(
                                "back-squat" to squat,
                                "bench-press" to 50 + 12 * progress,
                                "seated-cable-row" to 45.0,
                            ),
                        2 to
                            listOf(
                                "romanian-deadlift" to 60 + 20 * progress,
                                "overhead-press" to 30 + 6 * progress,
                                "lat-pulldown" to 45 + 8 * progress,
                            ),
                        4 to
                            listOf(
                                "back-squat" to squat * .9,
                                "dumbbell-row" to 22.0,
                                "push-up" to 0.0,
                            ),
                    )
                for ((d, moves) in plans) {
                    val day = monday.plusDays(d.toLong())
                    coaching.saveStrength(
                        StrengthSession(
                            "gym-$w-$d",
                            at(day, 18.0),
                            utc,
                            Durations.ofMinutes(55),
                            7.0,
                            null,
                            moves.map { (id, kg) ->
                                val load = Math.round(kg / 2.5) * 2.5
                                StrengthSession.ExerciseSets(
                                    exercise(id),
                                    (1..3).map {
                                        StrengthSession.SetEntry(
                                            "s-$w-$d-$id-$it",
                                            10,
                                            load,
                                            null,
                                            false,
                                            null,
                                            null,
                                            2.0,
                                        )
                                    },
                                )
                            },
                        )
                    )
                }
                if (w % 2 == 0)
                    climbing.saveNew(
                        ClimbingSession(
                            "climb-$w",
                            at(monday.plusDays(4), 12.0),
                            utc,
                            5400,
                            "Example wall",
                            "",
                            (1..8).map {
                                val sent = it % 3 != 0
                                ClimbingProblem(
                                    "p-$w-$it",
                                    ClimbingGrade(GradeSystem.V_SCALE, "V${(it % 5) + 1}"),
                                    if (it == 1) 1 else 1 + it % 4 + 1,
                                    if (it == 1) ClimbOutcome.FLASH
                                    else if (sent) ClimbOutcome.SEND else ClimbOutcome.NOT_SENT,
                                )
                            },
                        )
                    )
                body.saveWeight(
                    BodyWeight(
                        "w-$w",
                        82 - 2 * progress,
                        at(monday, 7.0),
                        utc,
                        "manual",
                        "w-$w",
                        null,
                    )
                )
            }
            SqliteAthleteProfile(db)
                .save(
                    UserProfile(
                        half(9, RacePriority.B).goal,
                        TrainingPreferences(
                            TrainingStrategy.BALANCED,
                            setOf(
                                DayOfWeek.TUESDAY,
                                DayOfWeek.THURSDAY,
                                DayOfWeek.SATURDAY,
                                DayOfWeek.SUNDAY,
                            ),
                            4,
                            DayOfWeek.SUNDAY,
                            setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                            ScheduleType.FLEXIBLE,
                            UnitSystem.METRIC,
                        ),
                        false,
                    )
                )
        }
        val season = SqliteSeason(db)
        // Dates and priorities are invented for the audit.
        // The profile's own race is already in the season; only its priority changes.
        season.season().races.single().let {
            season.saveRace(it.copy(priority = RacePriority.B), today)
        }
        listOf(half(16, RacePriority.A), half(30, RacePriority.B)).forEach {
            season.saveRace(it, today)
        }
        season.saveRace(
            SeasonRace(
                "hyrox",
                RaceGoal(
                    RaceDistance.HYROX,
                    "Example HYROX",
                    CalendarDates.of(2027, 6, 26),
                    GoalMode.FINISH,
                    null,
                ),
                RacePriority.B,
                hyrox =
                    HyroxRace.starting(HyroxDivision.MEN)
                        .copy(experience = HyroxExperience.FIRST, gymDays = 3),
            ),
            today,
        )
        SqliteStrengthGoals(db)
            .save(
                StrengthGoal(
                    "goal",
                    StrengthGoalKind.LOAD_AND_REPETITIONS,
                    StrengthGoalTarget.Performance(
                        "back-squat",
                        100.0,
                        ExerciseConventions.Load.TOTAL,
                        10,
                    ),
                    StrengthGoal.Priority.PRIMARY,
                    now,
                    utc,
                ),
                now,
            )
        SqliteSettings(db).putSetting("primary.focus", PrimaryFocus.HYBRID.storageValue())
    }

    @Test
    fun writeBackups() {
        val dir = System.getenv("AUDIT_SEED_DIR") ?: return
        for ((name, weeks) in listOf("hybrid-26-weeks" to 26, "hybrid-5-years" to 260)) {
            val db = JdbcDatabase("jdbc:sqlite::memory:")
            try {
                fill(db, weeks)
                val file = SqliteCompleteBackup(db).export(dir, now)
                try {
                    val source = file.seal()
                    File(dir, "$name.zip").outputStream().use { out ->
                        var from = 0L
                        while (from < source.size) {
                            val size = minOf(8192L, source.size - from).toInt()
                            out.write(source.read(from, size))
                            from += size
                        }
                    }
                } finally {
                    file.close()
                }
            } finally {
                db.close()
            }
        }
    }
}
