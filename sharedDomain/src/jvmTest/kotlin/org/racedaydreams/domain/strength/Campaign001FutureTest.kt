package org.racedaydreams.domain.strength

import java.io.File
import kotlin.test.*
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.time.*

/**
 * Assurance campaign 001 only, for the owner's supplementary brief: what today's workout and
 * programme makers do with every five-minute length, the kit people take to a park or keep at home,
 * and chosen muscles. CAMPAIGN_OUT writes the results.
 */
class Campaign001FutureTest {
    private val at = LocalDate.of(2027, 1, 4).atTime(6, 0).toInstant(ZoneOffset.UTC)
    private val levels = GymProgramme.Experience.entries
    private val kits =
        mapOf(
            "nothing" to setOf("bodyweight"),
            "bands" to setOf("resistance bands"),
            "bands and anchor" to setOf("resistance bands", "band anchor"),
            "park: bands and bar" to setOf("resistance bands", "pull-up bar"),
            "park: kettlebells" to setOf("kettlebells"),
            "home: dumbbells" to setOf("dumbbells"),
            "full gym" to setOf("full gym"),
        )

    private fun amount(s: GymWorkoutDefinition.Slot): String {
        val t = s.target() ?: return "open"
        return "${t.sets()} x " +
            (t.seconds()?.let { "$it s" }
                ?: t.metres()?.let { "${it.toInt()} m" }
                ?: "${t.minimumReps()}-${t.maximumReps()}")
    }

    private fun shown(d: GymWorkoutDefinition): String {
        val p =
            d.structure()
                ?: return d.slots().joinToString("; ") { "${it.exercise().name()} ${amount(it)}" }
        return p.blocks.joinToString(" | ") { b ->
            "[${b.kind.label} ${SessionPlan.plannedSeconds(b, d.slots().filter { it.id() in b.slotIds }) / 60} min] " +
                d.slots()
                    .filter { it.id() in b.slotIds }
                    .joinToString("; ") { "${it.exercise().name()} ${amount(it)}" }
        }
    }

    private fun primary(d: GymWorkoutDefinition) =
        d.slots()
            .groupBy {
                ExerciseMetadataCatalog.find(it.exercise().id())
                    ?.primaryAreas()
                    ?.map { a -> a.label() }
                    .orEmpty()
                    .joinToString("+")
            }
            .entries
            .joinToString(", ") { "${it.key} ${it.value.sumOf { s -> s.target()?.sets() ?: 0 }}" }

    /** Exercises whose equipment the athlete does not have. Must always be empty. */
    private fun impossible(d: GymWorkoutDefinition, have: Set<Equipment>) =
        d.slots()
            .filter {
                ExerciseMetadataCatalog.find(it.exercise().id())
                    ?.equipment()
                    ?.availableWith(have) == false
            }
            .map { it.exercise().name() }

    @Test
    fun everything() {
        val out = File(System.getenv("CAMPAIGN_OUT") ?: return)
        out.mkdirs()
        val lengths =
            StringBuilder(
                "maker\tkit\tlevel\tasked\tplanned\texercises\tsets\tnot possible with this kit\tsession\tnotes\n"
            )
        for ((kit, labels) in kits) for (level in levels) for (minutes in
            (10..120 step 5) + listOf(17, 33, 52, 180)) {
            fun row(maker: String, made: Result<GymNowWorkouts.Suggestion>) {
                made
                    .onSuccess {
                        val d = it.definition()
                        lengths.append(
                            listOf(
                                    maker,
                                    kit,
                                    level.name.lowercase(),
                                    minutes,
                                    WorkoutDuration.estimatedMinutes(d),
                                    d.slots().size,
                                    d.slots().sumOf { s -> s.target()?.sets() ?: 0 },
                                    impossible(d, GymNowWorkouts.capabilities(labels))
                                        .joinToString(),
                                    shown(d),
                                    it.limitations().joinToString(" / "),
                                )
                                .joinToString("\t")
                                .replace("\n", " ") + "\n"
                        )
                    }
                    .onFailure {
                        lengths.append(
                            "$maker\t$kit\t${level.name.lowercase()}\t$minutes\tREFUSED\t\t\t\t\t${it.message}\n"
                        )
                    }
            }
            row(
                "strength",
                runCatching {
                    GymNowWorkouts.generate(
                        "w",
                        at,
                        GymNowWorkouts.Request(
                            minutes,
                            labels,
                            GymNowWorkouts.Focus.FULL_BODY,
                            GymProgramme.Goal.GENERAL,
                            level,
                            GymProgramme.Priority.STRENGTH_FIRST,
                            GymProgramme.Effort.RPE,
                        ),
                    )
                },
            )
            for (style in
                listOf(
                    ConditioningCoach.Style.RECOMMENDED,
                    ConditioningCoach.Style.AMRAP,
                    ConditioningCoach.Style.EMOM,
                )) row(
                style.name.lowercase(),
                runCatching {
                    ConditioningCoach.suggest(
                        "w",
                        at,
                        ConditioningCoach.Request(minutes, labels, level, style = style),
                    )
                },
            )
        }
        File(out, "future-lengths.tsv").writeText(lengths.toString())

        val muscles =
            StringBuilder(
                "muscles\tkit\tlevel\tasked\tplanned\tsets by main muscle\tnot possible with this kit\tsession\tnotes\n"
            )
        val groups =
            GymNowWorkouts.MuscleGroup.entries.map { setOf(it) } +
                listOf(
                    setOf(GymNowWorkouts.MuscleGroup.CHEST, GymNowWorkouts.MuscleGroup.BACK),
                    setOf(GymNowWorkouts.MuscleGroup.SHOULDERS, GymNowWorkouts.MuscleGroup.ARMS),
                    setOf(GymNowWorkouts.MuscleGroup.LEGS, GymNowWorkouts.MuscleGroup.CORE),
                    GymNowWorkouts.MuscleGroup.entries.toSet(),
                )
        for (chosen in groups) for ((kit, labels) in kits) for (level in levels) for (minutes in
            listOf(20, 45)) {
            val name =
                "${chosen.joinToString("+") { it.label }}\t$kit\t${level.name.lowercase()}\t$minutes"
            runCatching {
                    GymNowWorkouts.generate(
                        "w",
                        at,
                        GymNowWorkouts.Request(
                            minutes,
                            labels,
                            GymNowWorkouts.Focus.FULL_BODY,
                            GymProgramme.Goal.MUSCLE,
                            level,
                            GymProgramme.Priority.STRENGTH_FIRST,
                            GymProgramme.Effort.RPE,
                            chosen,
                        ),
                    )
                }
                .onSuccess {
                    val d = it.definition()
                    muscles.append(
                        "$name\t${WorkoutDuration.estimatedMinutes(d)}\t${primary(d)}\t${impossible(d, GymNowWorkouts.capabilities(labels)).joinToString()}\t${shown(d)}\t${it.limitations().joinToString(" / ")}\n"
                    )
                }
                .onFailure { muscles.append("$name\tREFUSED\t\t\t\t${it.message}\n") }
        }
        File(out, "future-muscles.tsv").writeText(muscles.toString())

        val finds = StringBuilder("search\tresults\n")
        for (q in
            listOf(
                "squat and press",
                "dumbbell squat and press",
                "dumbbell squat press",
                "squat to press",
                "squat press",
                "thruster",
                "press-up",
                "press up",
                "push up",
                "band squat",
                "goblet",
                "assisted pull up",
                "band pull up",
                "weighted dip",
                "weighted pull up",
                "weighted plank",
                "swing",
                "skipping",
                "jump rope",
            )) finds.append(
            q +
                "\t" +
                ExerciseSearch.search(
                        ExerciseCatalog.selectable(
                            ExerciseCatalog.definitions().map { it.exercise() },
                            emptyList<String>(),
                        ),
                        q,
                        emptySet(),
                        emptyList(),
                        emptySet(),
                    )
                    .take(6)
                    .joinToString(", ") { it.name() } +
                "\n"
        )
        File(out, "future-search.tsv").writeText(finds.toString())

        val measures =
            StringBuilder(
                "id\tname\tcategory\tequipment\tusual measurement\tother measurements\talso recordable\tsetting\tmain muscles\tkit options\n"
            )
        for (d in ExerciseCatalog.definitions()) {
            val e = d.exercise()
            val profiles = ExerciseMeasurements.profiles(e.id())
            measures.append(
                listOf(
                        e.id(),
                        e.name(),
                        d.category(),
                        d.equipment(),
                        e.measurement(),
                        profiles.drop(1).joinToString(),
                        ExerciseMeasurements.extras(e).joinToString(),
                        if (SetDetailsPolicy.settingApplies(e.id())) "yes" else "",
                        ExerciseMetadataCatalog.find(e.id())?.primaryAreas()?.joinToString {
                            it.label()
                        },
                        ExerciseMetadataCatalog.find(e.id())
                            ?.equipment()
                            ?.alternatives()
                            ?.joinToString(" or ") { it.joinToString("+") },
                    )
                    .joinToString("\t") + "\n"
            )
        }
        File(out, "future-measurements.tsv").writeText(measures.toString())
        programmes(out)
    }

    private class Who(
        val name: String,
        val kit: Set<Equipment>,
        val level: GymProgramme.Experience,
        val goal: GymProgramme.Goal,
        val days: Int,
        val minutes: Int,
        val priority: GymProgramme.Priority = GymProgramme.Priority.STRENGTH_FIRST,
        val conditioning: ConditioningCoach.Objective? = null,
        val note: String = "",
    )

    private fun programmes(out: File) {
        val gym = GymNowWorkouts.capabilities(setOf("full gym"))
        val beginner = GymProgramme.Experience.BEGINNER
        val middle = GymProgramme.Experience.INTERMEDIATE
        val old = GymProgramme.Experience.EXPERIENCED
        val general = GymProgramme.Goal.GENERAL
        val strength = GymProgramme.Goal.STRENGTH
        val muscle = GymProgramme.Goal.MUSCLE
        val bars = setOf(Equipment.PULL_UP_BAR, Equipment.PARALLEL_BARS)
        val people =
            listOf(
                Who("01 beginner outdoors, no equipment", emptySet(), beginner, general, 3, 30),
                Who(
                    "02 beginner at home, bands",
                    setOf(Equipment.RESISTANCE_BAND),
                    beginner,
                    general,
                    3,
                    30,
                ),
                Who(
                    "03 intermediate outdoors, bands and bar",
                    setOf(Equipment.RESISTANCE_BAND, Equipment.PULL_UP_BAR),
                    middle,
                    general,
                    3,
                    45,
                ),
                Who(
                    "04 experienced, weighted calisthenics",
                    bars +
                        setOf(Equipment.DIP_BELT, Equipment.WEIGHTED_VEST, Equipment.WEIGHT_PLATE),
                    old,
                    strength,
                    4,
                    60,
                ),
                Who("05 gym, strength", gym, middle, strength, 4, 60),
                Who(
                    "06 gym, muscle",
                    gym,
                    middle,
                    muscle,
                    4,
                    60,
                    note = "A programme cannot be asked for chosen muscles",
                ),
                Who(
                    "07 short AMRAP and EMOM",
                    setOf(Equipment.KETTLEBELLS),
                    middle,
                    general,
                    3,
                    20,
                    conditioning = ConditioningCoach.Objective.GENERAL,
                    note =
                        "One conditioning day a week is the most a programme gives; its style cannot be chosen",
                ),
                Who(
                    "08 different times each day",
                    gym,
                    middle,
                    general,
                    3,
                    20,
                    note = "Made at 20 minutes, the shortest day; a programme has one length",
                ),
                Who(
                    "09 gym and outdoors in turn",
                    setOf(Equipment.RESISTANCE_BAND, Equipment.PULL_UP_BAR),
                    middle,
                    general,
                    3,
                    45,
                    note = "Made for the outdoor kit; a programme has one set of equipment",
                ),
                Who(
                    "10 strength and running",
                    gym,
                    middle,
                    GymProgramme.Goal.SUPPORT_RUNNING,
                    3,
                    45,
                    GymProgramme.Priority.BALANCED,
                ),
                Who("11 boulderer", gym, middle, strength, 2, 45),
                Who(
                    "12 HYROX, strength and conditioning",
                    gym,
                    middle,
                    general,
                    4,
                    60,
                    conditioning = ConditioningCoach.Objective.STRENGTH_AND_FITNESS,
                    note = "The HYROX planner itself is tested in 25E",
                ),
                Who(
                    "13 back after a break",
                    gym,
                    middle,
                    strength,
                    3,
                    45,
                    note = "Two months of training, then ten weeks of nothing",
                ),
                Who(
                    "14 less time and equipment for a while",
                    setOf(Equipment.DUMBBELLS),
                    middle,
                    general,
                    3,
                    20,
                ),
            )
        val totals =
            StringBuilder(
                "athlete\tweeks\tsessions\tasked min\tshortest\tlongest\tsets a week, first/middle/last\tdifferent exercises\texercises that never change\tweeks that differ from the week before\tmuscles never a main target\tnot possible with this kit\tsame muscle hard on neighbouring days\tnotes\n"
            )
        for (who in people) for (weeks in listOf(4, 8, 12, 24)) {
            val start = LocalDate.of(2027, 1, 4)
            val days =
                when (who.days) {
                    2 -> setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)
                    3 -> setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY)
                    else ->
                        setOf(
                            DayOfWeek.MONDAY,
                            DayOfWeek.TUESDAY,
                            DayOfWeek.THURSDAY,
                            DayOfWeek.SATURDAY,
                        )
                }
            val squat = ExerciseCatalog.definition("back-squat")!!.exercise()
            val history =
                if (who.name.startsWith("13"))
                    (0 until 8).map { n ->
                        val t = at.minus(Durations.ofHours((126L - n * 7) * 24))
                        StrengthSession(
                            "h$n",
                            t,
                            ZoneOffset.UTC,
                            Durations.ofMinutes(45),
                            7.0,
                            null,
                            listOf(
                                StrengthSession.ExerciseSets(
                                    squat,
                                    (0..2).map { k ->
                                        StrengthSession.SetEntry(
                                            "h$n-$k",
                                            8,
                                            80.0,
                                            7.0,
                                            false,
                                            null,
                                            null,
                                            null,
                                        )
                                    },
                                )
                            ),
                        )
                    }
                else emptyList()
            val made = runCatching {
                val p =
                    StrengthProgrammeGenerator()
                        .generate(
                            StrengthProgrammeGenerator.Request(
                                "p",
                                at,
                                "P",
                                StrengthProgramme.Settings(
                                    who.goal,
                                    who.priority,
                                    who.level,
                                    days,
                                    who.days,
                                    who.minutes,
                                    who.kit,
                                ),
                                start,
                                weeks,
                                null,
                                PrimaryFocus.STRENGTH,
                                emptySet(),
                                null,
                                emptySet(),
                                emptySet(),
                                true,
                                history = history,
                            )
                        )
                if (who.conditioning == null) p
                else
                    ConditioningProgramme.weekly(
                            p,
                            who.conditioning,
                            ConditioningProgramme.Inputs(at, start),
                        )
                        .programme
            }
            made.onFailure { totals.append("${who.name}\t$weeks\tREFUSED ${it.message}\n") }
            val p = made.getOrNull() ?: continue
            val perWeek =
                p.workouts()
                    .groupBy { ((it.date().toEpochDay() - start.toEpochDay()) / 7).toInt() }
                    .toSortedMap()
            fun sets(w: List<StrengthProgramme.Workout>?) =
                w.orEmpty().sumOf { x -> x.definition().slots().sumOf { it.target()?.sets() ?: 0 } }
            val texts = perWeek.values.map { w -> w.joinToString("|") { shown(it.definition()) } }
            val ids =
                p.workouts().flatMap { it.definition().slots().map { s -> s.exercise().id() } }
            val always =
                ids.distinct().filter { id ->
                    perWeek.values.all { w ->
                        w.any { x -> x.definition().slots().any { it.exercise().id() == id } }
                    }
                }
            val hit =
                ids.distinct()
                    .flatMap { ExerciseMetadataCatalog.find(it)?.primaryAreas().orEmpty() }
                    .toSet()
            val expected =
                ExerciseMetadata.BodyArea.entries.filter {
                    it.name in
                        setOf(
                            "CHEST",
                            "UPPER_BACK",
                            "LATS",
                            "SHOULDERS",
                            "BICEPS",
                            "TRICEPS",
                            "TRUNK",
                            "GLUTES",
                            "QUADS",
                            "HAMSTRINGS",
                            "CALVES",
                        )
                }
            fun hard(w: StrengthProgramme.Workout) =
                w.definition()
                    .slots()
                    .filter {
                        (it.target()?.sets() ?: 0) >= 3 &&
                            TrainingClassification.find(it.exercise().id())?.demand() ==
                                RecoveryDemand.HIGH
                    }
                    .flatMap {
                        ExerciseMetadataCatalog.find(it.exercise().id())?.primaryAreas().orEmpty()
                    }
                    .toSet()
            val clash =
                p.workouts()
                    .sortedBy { it.date().toEpochDay() }
                    .zipWithNext()
                    .count { (a, b) ->
                        b.date().toEpochDay() - a.date().toEpochDay() == 1L &&
                            (hard(a) intersect hard(b)).isNotEmpty()
                    }
            val mins = p.workouts().map { it.estimatedMinutes() }
            totals.append(
                listOf(
                        who.name,
                        weeks,
                        p.workouts().size,
                        who.minutes,
                        mins.min(),
                        mins.max(),
                        "${sets(perWeek[0])}/${sets(perWeek[weeks / 2])}/${sets(perWeek[weeks - 1])}",
                        ids.distinct().size,
                        always.size,
                        texts.zipWithNext().count { (a, b) -> a != b },
                        expected.filter { it !in hit }.joinToString { it.label() },
                        p.workouts()
                            .flatMap { impossible(it.definition(), who.kit) }
                            .distinct()
                            .joinToString(),
                        clash,
                        (listOf(who.note) + p.tradeoffs())
                            .filter { it.isNotBlank() }
                            .joinToString(" / "),
                    )
                    .joinToString("\t")
                    .replace("\n", " ") + "\n"
            )
            if (weeks == 12) {
                val md =
                    StringBuilder(
                        "# ${who.name.drop(3).replaceFirstChar { it.uppercase() }}\n\nMade by the app's own planner for an invented athlete. ${who.level.name.lowercase().replaceFirstChar { it.uppercase() }}, ${who.days} days a week, ${who.minutes} minutes, 12 weeks. ${who.note}\n\n"
                    )
                p.tradeoffs().forEach { md.append("> $it\n") }
                var last = ""
                for ((n, w) in perWeek) {
                    val text =
                        w.joinToString("\n") {
                            "- **${it.date().getDayOfWeek().name.take(3)}** ${it.definition().title()}, ${it.estimatedMinutes()} min: ${shown(it.definition())}"
                        }
                    md.append(
                        "\n**Week ${n + 1}**, ${sets(w)} sets" +
                            if (text == last) ": the same as the week before\n" else "\n\n$text\n"
                    )
                    last = text
                }
                File(out, "future").mkdirs()
                File(out, "future/${who.name.lowercase().replace(Regex("[^a-z0-9]+"), "-")}.md")
                    .writeText(md.toString())
            }
        }
        File(out, "future-programmes.tsv").writeText(totals.toString())
    }
}
