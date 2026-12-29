package org.racedaydreams.domain.strength

import java.io.File
import kotlin.test.*
import org.racedaydreams.domain.time.*

/**
 * Assurance campaign 001 only: single sessions of every length from both makers, to compare with
 * the six real sessions, and the same request repeated over six weeks. CAMPAIGN_OUT writes them.
 */
class Campaign001SessionsTest {
    private val at = LocalDate.of(2027, 1, 4).atTime(6, 0).toInstant(ZoneOffset.UTC)
    private val kits =
        mapOf(
            "full gym" to setOf("full gym"),
            "dumbbells and bench" to setOf("dumbbells", "bench"),
            "bodyweight" to setOf("bodyweight"),
        )

    private fun amount(s: GymWorkoutDefinition.Slot): String {
        val t = s.target() ?: return "open"
        return "${t.sets()}x" +
            (if (t.ladder().isNotEmpty()) t.ladder().joinToString("/") { "${it.repetitions}" }
            else
                t.seconds()?.let { "${it}s" }
                    ?: t.metres()?.let { "${it.toInt()}m" }
                    ?: "${t.minimumReps()}-${t.maximumReps()}")
    }

    private fun shown(d: GymWorkoutDefinition): String {
        val p =
            d.structure()
                ?: return d.slots().joinToString("; ") { "${it.exercise().name()} ${amount(it)}" }
        return p.blocks.joinToString(" | ") { b ->
            "[${b.title}, ${b.kind.label}${if (b.optional) ", optional" else ""}, ${SessionPlan.plannedSeconds(b, d.slots().filter { it.id() in b.slotIds }) / 60} min] " +
                d.slots()
                    .filter { it.id() in b.slotIds }
                    .joinToString("; ") { "${it.exercise().name()} ${amount(it)}" }
        }
    }

    @Test
    fun everyLength() {
        val out = File(System.getenv("CAMPAIGN_OUT") ?: return)
        val t =
            StringBuilder(
                "maker\tkit\tlevel\tasked min\tplanned min\texercises\tsets\tblocks\tladders\toptional parts\tequipment kinds\tmovements\tsession\tnotes\n"
            )
        fun row(
            maker: String,
            kit: String,
            level: String,
            asked: Int,
            d: GymWorkoutDefinition,
            notes: List<String>,
        ) {
            val roles =
                d.slots()
                    .mapNotNull {
                        ExerciseMetadataCatalog.find(it.exercise().id())?.primaryRole()?.name
                    }
                    .distinct()
            val gear =
                d.slots()
                    .mapNotNull { ExerciseCatalog.definition(it.exercise().id())?.equipment() }
                    .distinct()
            t.append(
                listOf(
                        maker,
                        kit,
                        level,
                        asked,
                        WorkoutDuration.estimatedMinutes(d),
                        d.slots().size,
                        d.slots().sumOf { it.target()?.sets() ?: 0 },
                        d.structure()?.blocks?.size ?: 0,
                        d.slots().count { it.target()?.ladder()?.isNotEmpty() == true },
                        d.structure()?.blocks?.count { it.optional } ?: 0,
                        gear.size,
                        roles.joinToString("+"),
                        shown(d),
                        notes.joinToString(" / "),
                    )
                    .joinToString("\t")
                    .replace("\n", " ") + "\n"
            )
        }
        for ((kit, labels) in kits) for (level in GymProgramme.Experience.entries) for (minutes in
            listOf(20, 30, 45, 60, 75, 90)) {
            for (goal in
                listOf(
                    GymProgramme.Goal.GENERAL,
                    GymProgramme.Goal.STRENGTH,
                    GymProgramme.Goal.MUSCLE,
                )) {
                val g = runCatching {
                    GymNowWorkouts.generate(
                        "w",
                        at,
                        GymNowWorkouts.Request(
                            minutes,
                            labels,
                            GymNowWorkouts.Focus.FULL_BODY,
                            goal,
                            level,
                            GymProgramme.Priority.BALANCED,
                            GymProgramme.Effort.RPE,
                        ),
                    )
                }
                g.onSuccess {
                        row(
                            "Gym Now strength, ${goal.name.lowercase()}",
                            kit,
                            level.name.lowercase(),
                            minutes,
                            it.definition(),
                            it.limitations(),
                        )
                    }
                    .onFailure {
                        t.append(
                            "Gym Now strength, ${goal.name.lowercase()}\t$kit\t${level.name.lowercase()}\t$minutes\tREFUSED ${it.message}\n"
                        )
                    }
            }
            val asks =
                listOf(
                    "coach's choice" to ConditioningCoach.Request(minutes, labels, level),
                    "with finisher" to
                        ConditioningCoach.Request(minutes, labels, level, finisher = true),
                    "strength and fitness" to
                        ConditioningCoach.Request(
                            minutes,
                            labels,
                            level,
                            ConditioningCoach.Objective.STRENGTH_AND_FITNESS,
                            finisher = true,
                        ),
                    "timed blocks" to
                        ConditioningCoach.Request(
                            minutes,
                            labels,
                            level,
                            style = ConditioningCoach.Style.TIMED,
                        ),
                ) +
                    SessionPlan.Preset.entries
                        .filter { it.minutes.isNotEmpty() }
                        .map {
                            it.name.lowercase() to
                                ConditioningCoach.Request(minutes, labels, level, pattern = it)
                        }
            for ((name, ask) in asks) runCatching { ConditioningCoach.suggest("w", at, ask) }
                .onSuccess {
                    row(
                        "Conditioning, $name",
                        kit,
                        level.name.lowercase(),
                        minutes,
                        it.definition(),
                        it.limitations(),
                    )
                }
                .onFailure {
                    t.append(
                        "Conditioning, $name\t$kit\t${level.name.lowercase()}\t$minutes\tREFUSED ${it.message}\n"
                    )
                }
        }
        // The same request twice a week for six weeks: what returns, and does anything advance?
        for (name in listOf("coach", "blocks")) {
            val history = mutableListOf<StrengthSession>()
            for (n in 0 until 12) {
                val time = at.plus(Durations.ofHours(n * 84L))
                val s =
                    ConditioningCoach.suggest(
                        "w$n",
                        time,
                        ConditioningCoach.Request(
                            45,
                            setOf("full gym"),
                            GymProgramme.Experience.INTERMEDIATE,
                            pattern =
                                if (name == "coach") null
                                else SessionPlan.Preset.entries.first { it.minutes.size == 3 },
                        ),
                        ConditioningCoach.Context(history.toList(), time),
                    )
                val d = s.definition()
                row(
                    "Six weeks, $name, session ${n + 1}",
                    "full gym",
                    "intermediate",
                    45,
                    d,
                    s.limitations(),
                )
                history +=
                    StrengthSession(
                        "w$n",
                        time,
                        ZoneOffset.UTC,
                        Durations.ofMinutes(45),
                        6.0,
                        null,
                        d.slots().map { slot ->
                            val g = slot.target()!!
                            StrengthSession.ExerciseSets(
                                slot.exercise(),
                                (0 until maxOf(3, g.sets())).map { k ->
                                    StrengthSession.SetEntry(
                                        "w$n-${slot.id()}-$k",
                                        if (g.seconds() != null || g.metres() != null) 0
                                        else g.maximumReps() ?: 0,
                                        if (slot.exercise().measurement().usesLoad()) 20.0 else 0.0,
                                        null,
                                        false,
                                        g.seconds(),
                                        g.metres(),
                                        null,
                                    )
                                },
                            )
                        },
                        d.structure()!!.blocks.map { b ->
                            BlockRecord(
                                b,
                                d.slots().filter { it.id() in b.slotIds },
                                BlockOutcome.COMPLETED,
                                (b.plannedSeconds() ?: 600).toDouble(),
                                if (
                                    b.kind == WorkoutBlock.Kind.SETS ||
                                        b.kind == WorkoutBlock.Kind.INTERVALS ||
                                        b.kind == WorkoutBlock.Kind.EMOM
                                )
                                    null
                                else b.rounds ?: 4,
                            )
                        },
                    )
            }
        }
        out.mkdirs()
        File(out, "generated-sessions.tsv").writeText(t.toString())
    }
}
