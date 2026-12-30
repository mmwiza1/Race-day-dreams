package org.racedaydreams.domain.strength

import kotlin.math.abs
import org.racedaydreams.domain.settings.PrimaryFocus
import org.racedaydreams.domain.strength.ExerciseMetadata.BodyArea
import org.racedaydreams.domain.strength.StrengthProgramme.*
import org.racedaydreams.domain.strength.StrengthProgrammeGenerator.PhaseLength
import org.racedaydreams.domain.strength.StrengthProgrammeTemplates.Split
import org.racedaydreams.domain.time.*

/** One run of [StrengthProgrammeGenerator]: the weeks of a programme, built around [Session]s. */
internal class Generation(
    private val request: StrengthProgrammeGenerator.Request,
    private val phases: List<PhaseLength>,
) {
    private val settings = request.settings()
    private val goals = request.goals
    private val athlete =
        SessionComposer.Athlete(
            settings,
            request.favourites(),
            request.exclusions(),
            goals,
            LoadedBodyweight.earned(request.history, request.start()),
        )
    private val strengthOnly = request.focus() == PrimaryFocus.STRENGTH
    private val runs = if (strengthOnly) emptySet() else request.demandingRuns()
    private val races: Map<LocalDate, Long> =
        if (strengthOnly) emptyMap()
        // A main race eases the week before it; a smaller one only the last few days.
        else request.otherRaces + listOfNotNull(request.raceDate()?.let { it to 7L })
    private val hardActual = StrengthAnalytics.hardLowerBodyDates(request.history)
    private val notes = linkedSetOf<String>()

    /** A session of the usual week. */
    private class Planned(
        val shape: SessionComposer.Shape,
        val title: String,
        val placements: List<StrengthGoalPolicy.Placement>,
        val lower: Boolean,
    ) {
        /** Practises a lower-body goal, so it never loses that lift. */
        val legGoal = placements.any { StrengthGoalPolicy.lowerBody(it.exerciseId) }
    }

    private val split: Split? =
        request.templateId()?.let { requireNotNull(StrengthProgrammeTemplates.require(it).split()) }
            ?: when {
                // From four days a week, leg work moves to two of them so that runs stay fresh.
                settings.goal() == GymProgramme.Goal.SUPPORT_RUNNING && settings.frequency() < 4 ->
                    Split.FULL_BODY
                settings.goal() in TrainingAims.wholeBody -> Split.FULL_BODY
                settings.frequency() == 6 -> Split.PUSH_PULL_LEGS
                // Five days keep two lower-body days, which push, pull and legs alone would not.
                settings.frequency() == 5 -> null
                settings.frequency() == 4 -> Split.UPPER_LOWER
                else -> Split.FULL_BODY
            }

    private val week: List<Planned> = usualWeek()

    /** Composing is repeated for the same week shape only when something about it changes. */
    private val composed =
        mutableMapOf<
            Triple<PhaseLength, List<SessionComposer.Shape>, List<Settings>>,
            List<SessionComposer.Session>,
        >()

    /** 0.41: where each usual session happens in an ordinary week, once the first is placed. */
    private var usualDays: List<DayOfWeek>? = null

    private fun settingsOn(days: List<DayOfWeek>?): List<Settings> =
        List(week.size) { i -> days?.get(i)?.let(settings::on) ?: settings }

    /** 0.41: the muscles chosen for one weekday; empty when the coach decides. */
    private fun focus(day: DayOfWeek): Set<BodyArea> {
        val chosen = settings.week()?.days?.get(day)?.favour.orEmpty()
        val template = MuscleWishes.template(chosen)
        // A leg day without any leg muscle left would be empty, so the coach decides again.
        return if (MuscleWishes.without(template, settings.on(day).spare()) == template) chosen
        else emptySet()
    }

    /** The session of the usual week as [day] wants it. */
    private fun shapeOn(index: Int, day: DayOfWeek?): SessionComposer.Shape {
        val shape = week[index].shape
        if (day == null) return shape
        val chosen = focus(day)
        val template =
            if (chosen.isNotEmpty()) MuscleWishes.template(chosen)
            else MuscleWishes.without(shape.template, settings.on(day).spare())
        return if (template == shape.template) shape
        else
            shape.copy(
                template = template,
                lowerOrdinal =
                    if (SessionComposer.lower(shape.template) == false) index
                    else shape.lowerOrdinal,
            )
    }

    private fun usualShapes() = week.indices.map { shapeOn(it, usualDays?.get(it)) }

    private val lowerDates = linkedSetOf<LocalDate>()
    private val besideRuns = linkedMapOf<Pair<DayOfWeek, String>, MutableSet<Int>>()
    private val upperDays = linkedMapOf<Pair<DayOfWeek, String>, MutableSet<Int>>()

    fun run(): StrengthProgramme {
        openingNotes()
        val adjustments =
            ProgrammeAdaptation.weekAdjustments(
                settings,
                ProgrammeAdaptation.history(request.history, request.start()),
                races.keys.sortedBy { it.toEpochDay() },
                request.start(),
                request.weeks(),
                blockEnds(),
            )
        notes += adjustments.notes
        val blocks = mutableListOf<Block>()
        var index = 0
        for ((number, phase) in phases.withIndex()) {
            val start = request.start().plusWeeks(index.toLong())
            val workouts = (0 until phase.weeks).flatMap { week(index + it, phase, adjustments) }
            blocks +=
                Block(
                    "${request.id()}-block-$number",
                    phase.phase,
                    StrengthProgrammeGenerator.title(phase),
                    start,
                    phase.weeks,
                    workouts,
                    StrengthProgrammeGenerator.phaseExplanation(phase.phase),
                )
            index += phase.weeks
        }
        closingNotes(blocks)
        return StrengthProgramme(
            request.id(),
            1,
            0,
            request.at(),
            request.name(),
            if (request.templateId() == null) Origin.GENERATED else Origin.TEMPLATE,
            request.templateId(),
            settings,
            blocks,
            request.start(),
            "Athlete requested a preview; nothing is activated until explicitly accepted.",
            if (notes.size <= 100) notes.toList()
            else notes.take(99) + "${notes.size - 99} more notes are kept with the dated workouts.",
        )
    }

    /** The last week of every development block that another one follows. */
    private fun blockEnds(): List<Int> {
        var week = 0
        return phases.mapNotNull {
            week += it.weeks
            if (it.more) week - 1 else null
        }
    }

    private fun usualWeek(): List<Planned> {
        val templates =
            (0 until settings.frequency()).map { i ->
                when (split) {
                    Split.FULL_BODY -> "Full body"
                    Split.UPPER_LOWER -> if (i % 2 == 0) "Upper" else "Lower"
                    Split.PUSH_PULL_LEGS -> listOf("Push", "Pull", "Lower")[i % 3]
                    null -> listOf("Upper", "Lower", "Push", "Pull", "Lower")[i % 5]
                }.let { MuscleWishes.without(it, settings.spare()) }
            }
        val shapes =
            templates.mapIndexed { i, template ->
                val earlier = templates.take(i)
                val sharing =
                    when (template) {
                        "Push",
                        "Pull" -> setOf(template, "Upper")
                        else -> setOf(template)
                    }
                SessionComposer.Shape(
                    template,
                    earlier.count { it in sharing },
                    earlier.count { it == "Lower" || it == "Full body" },
                )
            }
        val placements =
            if (goals.isEmpty) shapes.map { emptyList() }
            else {
                notes += goals.notes(settings.frequency())
                goals.place(
                    shapes.map { shape ->
                        StrengthGoalPolicy.Shape(
                            ProgrammeSlots.template(
                                    shape.template,
                                    settings,
                                    shape.ordinal,
                                    shape.lowerOrdinal,
                                )
                                .flatMap { it.roles }
                                .toSet(),
                            SessionComposer.lower(shape.template),
                        )
                    },
                    {
                        it !in request.exclusions() &&
                            ExerciseMetadataCatalog.find(it)
                                ?.equipment()
                                ?.availableWith(settings.allEquipment()) == true
                    },
                    notes,
                )
            }
        return shapes.mapIndexed { i, shape ->
            Planned(
                shape,
                title(shape, i),
                placements[i],
                RunConflicts.lowerBodyLifts(
                    SessionComposer.compose(athlete, shape, placements = placements[i]).lifts
                ),
            )
        }
    }

    private fun title(shape: SessionComposer.Shape, index: Int): String {
        val emphasis = if (shape.lowerOrdinal % 2 == 0) "squat emphasis" else "hinge emphasis"
        return when (shape.template) {
            "Full body" ->
                if (settings.goal() == GymProgramme.Goal.SUPPORT_RUNNING)
                    "Running support ${index + 1}"
                else "Full body ${index + 1}"
            "Upper" ->
                if (shape.ordinal % 2 == 0) "Upper · horizontal emphasis"
                else "Upper · vertical emphasis"
            "Lower" ->
                if (split == Split.PUSH_PULL_LEGS) "Legs · $emphasis" else "Lower · $emphasis"
            else ->
                if (split == Split.PUSH_PULL_LEGS)
                    "${shape.template} ${if (shape.ordinal == 0) "A" else "B"}"
                else shape.template
        }
    }

    /** The week's sessions in order, each knowing how much the others leave for every muscle. */
    private fun compose(
        phase: PhaseLength,
        shapes: List<SessionComposer.Shape>,
        kits: List<Settings>,
    ): List<SessionComposer.Session> =
        composed.getOrPut(Triple(phase, shapes, kits)) {
            val position = phases.indexOf(phase)
            val before =
                if (position <= 0) null else compose(phases[position - 1], usualShapes(), kits)
            val done = mutableMapOf<BodyArea, Int>()
            val limit =
                ProgrammeTime.maxWeeklyMuscleSets(
                    settings.experience(),
                    settings.priority() == GymProgramme.Priority.RUNNING_FIRST,
                )
            shapes.mapIndexed { i, shape ->
                val left = shapes.drop(i + 1)
                // Later sessions keep an even share of the week for every muscle they train.
                fun room(area: BodyArea): Int {
                    val sharing = shapes.count { trains(it.template, area) }.coerceAtLeast(1)
                    return limit -
                        (done[area] ?: 0) -
                        limit / sharing * left.count { trains(it.template, area) }
                }
                SessionComposer.compose(
                        athlete.on(kits[i]),
                        shape,
                        phase.phase,
                        placements(i, shape).filter { available(it.exerciseId, kits[i]) },
                        ::room,
                        before
                            ?.get(i)
                            ?.takeIf { shape == shapeOn(i, usualDays?.get(i)) }
                            ?.lifts
                            ?.associate { it.id to it.sets }
                            .orEmpty(),
                        phase.part,
                        phase.more,
                        programme = true,
                    )
                    .also { session ->
                        for ((area, sets) in session.lifts.directSets()) done[area] =
                            (done[area] ?: 0) + sets
                    }
            }
        }

    private fun available(id: String, there: Settings) =
        there == settings && settings.spare().isEmpty() ||
            ExerciseMetadataCatalog.find(id)?.equipment()?.availableWith(there.equipment()) ==
                true && !MuscleWishes.spared(id, there.spare())

    private fun placements(index: Int, shape: SessionComposer.Shape) =
        if (shape.goalLift || shape.template == week[index].shape.template) week[index].placements
        else
            when (SessionComposer.lower(shape.template)) {
                null -> week[index].placements
                true ->
                    week[index].placements.filter { StrengthGoalPolicy.lowerBody(it.exerciseId) }
                false ->
                    week[index].placements.filterNot { StrengthGoalPolicy.lowerBody(it.exerciseId) }
            }

    private fun trains(template: String, area: BodyArea): Boolean =
        when (template) {
            "Full body" -> true
            "Lower" -> area in StrengthGoalPolicy.lowerAreas || area == BodyArea.TRUNK
            "Push" -> area in pushAreas
            "Pull" -> area in pullAreas
            else -> area !in StrengthGoalPolicy.lowerAreas
        }

    private fun week(
        number: Int,
        phase: PhaseLength,
        adjustments: ProgrammeAdaptation.WeekAdjustments,
    ): List<Workout> {
        val first = request.start().plusWeeks(number.toLong())
        val days = days(first)
        val beside = days.indices.filter { besideRace(days[it]) && week[it].shape.template == FULL }
        // Upper body next to a demanding run, but never every lower session of the week (F25-14).
        // A session that practises a lower-body goal keeps that lift and changes the rest (0.37).
        val nextToRun =
            if (settings.priority() == GymProgramme.Priority.STRENGTH_FIRST)
                listOfNotNull(betweenHardLegDays(days, beside))
            else
                days.indices.filter { i ->
                    // A day with chosen muscles stays as chosen; the clash is said, not changed.
                    focus(days[i].getDayOfWeek()).isEmpty() &&
                        week[i].shape.template == FULL &&
                        week[i].lower &&
                        (days[i] in runs || days[i].plusDays(1) in runs)
                }
        val keepsLower = days.indices.any { week[it].lower && it !in nextToRun && it !in beside }
        val upper =
            if (keepsLower) nextToRun.toSet()
            else
                nextToRun.toSet() -
                    setOfNotNull(
                        nextToRun.firstOrNull { week[it].legGoal } ?: nextToRun.firstOrNull()
                    )
        // When that removes a whole pattern, squat and hinge take turns in what is left.
        val kept = days.indices.filter { week[it].lower && it !in upper }
        val oneKind =
            upper.isNotEmpty() &&
                kept.isNotEmpty() &&
                kept.map { week[it].shape.lowerOrdinal % 2 }.toSet().size == 1
        val turned =
            when {
                !oneKind -> emptySet()
                kept.size == 1 -> if (number % 2 == 1) kept.toSet() else emptySet()
                else -> kept.filterIndexed { k, _ -> k % 2 == 1 }.toSet()
            }
        // Someone who runs gets one leg at a time in a session with a goal lift, which no other
        // sport's workout replaces.
        val singleLeg =
            if (runs.isEmpty()) null
            else
                kept.firstOrNull {
                    week[it].shape.template == FULL && week[it].legGoal && it !in turned
                }
        val reshaped =
            days.indices.filter { shapeOn(it, days[it].getDayOfWeek()) != week[it].shape }.toSet()
        val shapes =
            week.mapIndexed { i, planned ->
                val shape = planned.shape
                when (i) {
                    in beside -> SessionComposer.Shape("Upper", shape.ordinal, 0)
                    in upper ->
                        SessionComposer.Shape("Upper", shape.ordinal, 0, goalLift = planned.legGoal)
                    // Chosen muscles or spared legs decide; the rest is as usual.
                    in reshaped -> shapeOn(i, days[i].getDayOfWeek())
                    in turned -> shape.copy(lowerOrdinal = shape.lowerOrdinal + 1)
                    singleLeg -> shape.copy(singleLeg = true)
                    else -> shape
                }
            }
        val weekdays = days.map { it.getDayOfWeek() }
        if (usualDays == null) usualDays = weekdays
        val kits = settingsOn(weekdays)
        val sessions = compose(phase, shapes, kits)
        val result =
            days.indices.map { i ->
                workout(
                    number,
                    phase.phase,
                    adjustments,
                    days[i],
                    week[i],
                    sessions[i],
                    placements(i, shapes[i]).filter { available(it.exerciseId, kits[i]) },
                    upper = i in upper || i in beside,
                )
            }
        for (i in upper) relation(days[i])?.let {
            upperDays.getOrPut(days[i].getDayOfWeek() to it) { linkedSetOf() } += number
        }
        return result.sortedBy { it.date().toEpochDay() }
    }

    /**
     * 0.41: strength first keeps its leg work beside hard runs, but not three demanding leg days in
     * a row when one session without a goal lift can train the upper body instead. Two sessions
     * with leg work always stay.
     */
    private fun betweenHardLegDays(days: List<LocalDate>, beside: List<Int>): Int? {
        val lower = days.indices.filter { week[it].lower && it !in beside }
        if (runs.isEmpty() || lower.size < 3) return null
        fun row(without: Int?): Int {
            val hard =
                (runs + lowerDates + lower.filter { it != without }.map { days[it] })
                    .map { it.toEpochDay() }
                    .toSet()
            val first = days.minOf { it.toEpochDay() } - 3
            var length = 0
            return (first..first + 12).maxOf { day ->
                length = if (day in hard) length + 1 else 0
                length
            }
        }
        val now = row(null)
        if (now < 3) return null
        return lower
            .filter {
                !week[it].legGoal &&
                    week[it].shape.template == FULL &&
                    focus(days[it].getDayOfWeek()).isEmpty()
            }
            .map { it to row(it) }
            .filter { it.second < now }
            .minByOrNull { it.second }
            ?.first
    }

    private fun workout(
        number: Int,
        phase: Phase,
        adjustments: ProgrammeAdaptation.WeekAdjustments,
        date: LocalDate,
        planned: Planned,
        session: SessionComposer.Session,
        placements: List<StrengthGoalPolicy.Placement>,
        upper: Boolean,
    ): Workout {
        val chosen = focus(date.getDayOfWeek())
        val title =
            if (upper) planned.title + " (upper emphasis)"
            else if (chosen.isNotEmpty()) MuscleWishes.title(chosen) else planned.title
        val recovering = !strengthOnly && date in request.recoveryDays
        val easing = races.any { (race, days) -> race.toEpochDay() - date.toEpochDay() in 0L..days }
        val kind = adjustments.byWeek[number]
        var lifts = session.lifts
        var shorter = session.shortfall
        if (besideRace(date) && !upper) lifts = ProgrammeAdaptation.withoutDemandingLower(lifts)
        when {
            recovering || easing -> {
                lifts = ProgrammeAdaptation.oneEasySet(lifts)
                notes +=
                    if (recovering)
                        "Sessions soon after a race use fewer working sets while you recover."
                    else
                        "Race-week previews use fewer working sets; activation is your choice and the running plan stays unchanged."
                shorter =
                    if (recovering)
                        "Kept short while you recover from your race. Normal training returns afterwards."
                    else "Kept short for your race. Normal training returns afterwards."
            }
            phase == Phase.RECOVERY_ASSESSMENT -> {
                lifts = ProgrammeAdaptation.oneEasySet(lifts)
                shorter = "An easy last week, so it is shorter than your usual session."
            }
            kind != null -> {
                lifts = ProgrammeAdaptation.applyWeek(lifts, kind)
                shorter =
                    if (kind == ProgrammeAdaptation.WeekKind.LIGHTER)
                        "A lighter week, so it is shorter than usual. Next week returns to normal."
                    else "Shorter while you build back up after your break."
            }
            besideRace(date) ->
                shorter =
                    "Kept off demanding leg work next to your race. Normal training returns afterwards."
        }
        notes += session.notes
        val slots =
            lifts.mapIndexed { i, lift ->
                GymWorkoutDefinition.Slot("slot-$i", lift.exercise, lift.target, null)
            }
        val asked = settings.on(date.getDayOfWeek()).sessionMinutes()
        val minutes = StrengthWorkoutBudget.workoutMinutes(slots, asked)
        if (minutes * 100 >= asked * SessionLength.TARGET_PERCENT) shorter = null
        val place =
            settings.week()?.days?.get(date.getDayOfWeek())?.placeName?.let { " Planned for: $it." }
        val id = "${request.id()}-$date"
        val lower = RunConflicts.lowerBodyLifts(lifts)
        if (lower) lowerDates += date
        var context = ""
        val relation = relation(date)
        if (lower && relation != null) {
            besideRuns.getOrPut(date.getDayOfWeek() to relation) { linkedSetOf() } += number
            context =
                " Lower-body work is $relation; consider moving it or keeping more effort in reserve."
        }
        return Workout(
            id,
            date,
            minutes,
            GymWorkoutDefinition(id, 1, request.at(), title, slots),
            "Use manageable working loads. ${StrengthProgrammeGenerator.phaseExplanation(phase)}" +
                goalNote(placements, slots, phase) +
                context +
                (place ?: "") +
                (shorter?.let { " $it" } ?: ""),
        )
    }

    /** 0.42 (B4): the compromise in words, and a day that would avoid it when there is one. */
    private fun beforeRunNote(): String {
        val hard = runs.map { it.getDayOfWeek() }.toSet()
        val clear =
            DayOfWeek.entries.filter { day ->
                day !in settings.days() &&
                    day !in hard &&
                    DayOfWeek.entries[(day.ordinal + 1) % 7] !in hard
            }
        val other =
            if (clear.isEmpty()) ""
            else
                " ${clear.take(2).joinToString(" or ") { RunConflicts.dayName(it) }} would avoid it."
        return (if (settings.priority() == GymProgramme.Priority.STRENGTH_FIRST)
            "You chose strength first, so it stays, and that run may feel harder."
        else "Your chosen days leave no better place.") +
            other +
            " You can also separate the sessions, choose upper-body muscles for that day or reduce gym effort; nothing has been removed."
    }

    private fun besideRace(date: LocalDate) = ProgrammeAdaptation.besideRace(date, races.keys)

    private fun relation(date: LocalDate): String? =
        when {
            date in runs -> "on a demanding run day"
            date.plusDays(1) in runs -> "the day before a demanding run"
            date.minusDays(1) in runs -> "the day after a demanding run"
            else -> null
        }

    /** The best days for each session: away from hard runs, then spread through the week. */
    private fun days(first: LocalDate): List<LocalDate> {
        val options =
            (0..6)
                .map { first.plusDays(it.toLong()) }
                .filter { it.getDayOfWeek() in settings.days() }
        val weight =
            when (settings.priority()) {
                GymProgramme.Priority.RUNNING_FIRST -> 100
                GymProgramme.Priority.BALANCED -> 60
                else -> 30
            }
        var best: List<LocalDate>? = null
        var bestCost = Int.MAX_VALUE
        val chosen = mutableListOf<LocalDate>()
        fun cost(index: Int, day: LocalDate): Int {
            var cost = abs((day.toEpochDay() - first.toEpochDay()).toInt() - index * 7 / week.size)
            for (other in chosen.indices) if (
                abs(day.toEpochDay() - chosen[other].toEpochDay()) == 1L
            )
                cost += if (week[index].lower && week[other].lower) 40 else 1
            cost += away(week[index], day)
            focus(day.getDayOfWeek()).let {
                if (it.isNotEmpty() && MuscleWishes.template(it) != week[index].shape.template)
                    cost += 200
            }
            if (!week[index].lower) return cost
            if (day in runs) cost += weight
            if (day.plusDays(1) in runs) cost += weight
            if (day.minusDays(1) in runs) cost += weight / 3
            // A goal lift belongs where the whole session can stay; the others can change (0.37).
            if (
                week[index].legGoal &&
                    settings.priority() != GymProgramme.Priority.STRENGTH_FIRST &&
                    (day in runs || day.plusDays(1) in runs)
            )
                cost += weight / 2
            if (day.minusDays(1) in hardActual) cost += weight
            if (day.minusDays(1) in lowerDates) cost += 40
            return cost
        }
        fun place(index: Int, soFar: Int) {
            if (soFar >= bestCost) return
            if (index == week.size) {
                best = chosen.toList()
                bestCost = soFar
                return
            }
            for (day in options) if (day !in chosen) {
                val more = cost(index, day)
                chosen += day
                place(index + 1, soFar + more)
                chosen.removeAt(chosen.lastIndex)
            }
        }
        place(0, 0)
        return best ?: throw IllegalArgumentException("Choose more available days.")
    }

    /** A session that practises a goal lift belongs where that lift can be done. */
    private fun away(planned: Planned, day: LocalDate): Int {
        val there = settings.on(day.getDayOfWeek())
        return planned.placements.count { !available(it.exerciseId, there) } * 500
    }

    private fun goalNote(
        placements: List<StrengthGoalPolicy.Placement>,
        slots: List<GymWorkoutDefinition.Slot>,
        phase: Phase,
    ): String {
        val planned = placements.filter { p -> slots.any { it.exercise().id() == p.exerciseId } }
        if (planned.isEmpty()) return ""
        val text =
            planned.joinToString("") { p ->
                val name = slots.first { it.exercise().id() == p.exerciseId }.exercise().name()
                " $name: ${goals.reason(p)}"
            }
        return if (phase == Phase.RECOVERY_ASSESSMENT)
            "$text If you feel fresh, one comfortable set shows where you are. Stop with 2 or more repetitions in reserve; no maximum attempt is needed."
        else text
    }

    private fun openingNotes() {
        request.templateId()?.let {
            notes += requireNotNull(StrengthProgrammeTemplates.require(it).tradeoff())
        }
        notes +=
            "Original planning heuristics: adjust effort and volume to your experience; prescriptions are not actual sets."
        if (phases.any { it.more })
            notes +=
                "The main weeks are worked in blocks of four to six weeks. Your main lifts stay the same, so you can see them improve. " +
                    (if (settings.experience() == GymProgramme.Experience.BEGINNER)
                        "The smaller exercises stay too, because practice helps most now."
                    else
                        "Some smaller exercises change with a new block and come back in the one after; favourites stay when they fit.") +
                    " Weights are never planned ahead: they follow what you record."
        if (settings.goal() == GymProgramme.Goal.POWER)
            notes +=
                if (settings.experience() == GymProgramme.Experience.BEGINNER)
                    "Beginner power preparation builds stable strength and movement practice first; technical Olympic lifts are not planned."
                else
                    "Power sets prioritise speed and control. Stop when either deteriorates; no maximal testing is required."
    }

    private fun closingNotes(blocks: List<Block>) {
        val weeks = request.weeks()
        for ((key, found) in upperDays) notes +=
            "The ${RunConflicts.dayName(key.first)} session uses an upper-body emphasis ${RunConflicts.weekPhrase(found, weeks)} because it is ${key.second}. Lower-body work stays in your other sessions."
        for ((key, found) in besideRuns) notes +=
            "Lower-body strength on ${RunConflicts.dayName(key.first)} is ${key.second} ${RunConflicts.weekPhrase(found, weeks)}. " +
                if (key.second.startsWith("the day after"))
                    "Review recovery and reduce gym effort if needed; nothing has been removed."
                else beforeRunNote()
        val consecutive = linkedMapOf<DayOfWeek, MutableSet<Int>>()
        for (day in lowerDates) if (day.minusDays(1) in lowerDates)
            consecutive.getOrPut(day.getDayOfWeek()) { linkedSetOf() } +=
                ((day.toEpochDay() - request.start().toEpochDay()) / 7).toInt()
        for ((day, found) in consecutive) notes +=
            "Planned lower-body strength falls on both ${RunConflicts.dayName(DayOfWeek.entries[(day.ordinal + 6) % 7])} and ${RunConflicts.dayName(day)} ${RunConflicts.weekPhrase(found, weeks)}. Consider moving a session or reducing gym effort; nothing has been removed."
        if (races.isNotEmpty() && blocks.any { b -> b.workouts().any { besideRace(it.date()) } })
            notes +=
                "Demanding lower-body work is left out from two days before to the day after a race."
        if (settings.frequency() > 3 && settings.priority() == GymProgramme.Priority.RUNNING_FIRST)
            notes +=
                "You selected frequent gym training with running first. Working sets are deliberately limited; more days are not inherently better."
        val kits = settingsOn(usualDays)
        val usual = compose(ordinaryPhase(), usualShapes(), kits)
        if (kits.all { it.equipment() == settings.equipment() })
            pullingNote(settings, usual.flatMap { it.lifts })?.let { notes += it }
        else placeNotes(kits, usual)
        weeklyFloor(usual)?.let { notes += it }
        // Once for each usual session; the workouts themselves say it for their own week.
        usual.forEachIndexed { i, session ->
            val chosen = usualDays?.get(i)?.let(::focus).orEmpty()
            val name = if (chosen.isEmpty()) week[i].title else MuscleWishes.title(chosen)
            session.shortfall?.let { notes += "$name: $it" }
        }
        muscleNotes(kits, usual)
        goals.missingMuscles(usual.flatMap { s -> s.lifts.map { it.id } })?.let { notes += it }
    }

    /** 0.41: what training in several places means, once each. */
    private fun placeNotes(kits: List<Settings>, usual: List<SessionComposer.Session>) {
        notes +=
            "Exercises follow the equipment of each day's place. Related exercises, such as a barbell squat and a goblet squat, keep their own weights, history and personal bests."
        for ((there, sessions) in kits.zip(usual).groupBy({ it.first }, { it.second })) {
            val note = pullingNote(there, sessions.flatMap { it.lifts }) ?: continue
            val name =
                usualDays!!
                    .filterIndexed { i, _ -> kits[i] == there }
                    .mapNotNull { settings.week()?.days?.get(it)?.placeName }
                    .firstOrNull()
            notes += (name?.let { "$it: " } ?: "") + note
        }
    }

    /** 0.41: what the chosen and spared muscles mean, and where they clash with something else. */
    private fun muscleNotes(kits: List<Settings>, usual: List<SessionComposer.Session>) {
        TrainingAims.note(settings.goal())?.let { notes += it }
        fun direct(sessions: List<SessionComposer.Session>) =
            sessions.flatMap { s -> s.lifts.flatMap { it.metadata.primaryAreas() } }.toSet()
        val untrained = mutableSetOf<BodyArea>()
        for ((i, kit) in kits.withIndex()) if (
            usualDays?.get(i)?.let(::focus).orEmpty().isNotEmpty()
        )
            untrained += MuscleWishes.emphasis(kit.favour()) - direct(listOf(usual[i]))
        untrained += MuscleWishes.emphasis(settings.favour()) - direct(usual)
        if (untrained.isNotEmpty())
            notes +=
                "No direct work for ${MuscleWishes.words(untrained)} fits the days you chose it for. More time or other equipment may allow it."
        val everywhere = settings.spare()
        if (everywhere.isNotEmpty()) notes += MuscleWishes.spareNote(everywhere)
        for (day in usualDays.orEmpty().distinct()) {
            val own = settings.week()?.days?.get(day)?.spare.orEmpty() - everywhere
            if (own.isNotEmpty())
                notes += "${RunConflicts.dayName(day)}: ${MuscleWishes.spareNote(own)}"
        }
        for (goal in goals.goals) {
            val id = goal.exerciseId ?: continue
            if (kits.isEmpty() || !kits.all { MuscleWishes.spared(id, it.spare()) }) continue
            val name = ExerciseCatalog.definition(id)?.exercise()?.name() ?: continue
            notes +=
                "$name is your goal, but it trains a muscle you want to spare, so it is not planned. Change one of them when you are ready."
        }
        val legs =
            kits
                .flatMap { MuscleWishes.emphasis(it.favour()) }
                .any { it in StrengthGoalPolicy.lowerAreas }
        if (legs && settings.priority() == GymProgramme.Priority.RUNNING_FIRST)
            notes +=
                "You want more leg work and running first. Running wins: leg exercises come earlier in a workout, but their sets stay limited."
    }

    private fun ordinaryPhase() =
        phases.firstOrNull { it.phase == Phase.DEVELOPMENT } ?: phases.first()

    /**
     * Which major muscle group gets less than [WEEKLY_FLOOR] direct sets, when that is avoidable.
     */
    private fun weeklyFloor(usual: List<SessionComposer.Session>): String? {
        if (settings.frequency() < 2 || goals.maintenance || settings.goal() in TrainingAims.steady)
            return null
        val lifts = usual.flatMap { it.lifts }
        val short =
            listOf(
                    GymNowWorkouts.MuscleGroup.CHEST,
                    GymNowWorkouts.MuscleGroup.BACK,
                    GymNowWorkouts.MuscleGroup.SHOULDERS,
                    GymNowWorkouts.MuscleGroup.LEGS,
                )
                .associateWith { group ->
                    lifts.filter { group.matches(it.metadata) }.sumOf { it.sets }
                }
                .filterValues { it < WEEKLY_FLOOR }
        if (short.isEmpty()) return null
        return "This weekly plan gives less than $WEEKLY_FLOOR direct sets to: " +
            short.entries.joinToString(", ") { "${it.key.label.lowercase()} (${it.value})" } +
            ". Other exercises still train them a little. More time, equipment or another session would add some."
    }

    companion object {
        const val WEEKLY_FLOOR = 4
        private const val FULL = "Full body"
        private val pushAreas =
            setOf(BodyArea.CHEST, BodyArea.SHOULDERS, BodyArea.TRICEPS, BodyArea.TRUNK)
        private val pullAreas =
            setOf(
                BodyArea.UPPER_BACK,
                BodyArea.LATS,
                BodyArea.BICEPS,
                BodyArea.FOREARMS,
                BodyArea.SHOULDERS,
                BodyArea.TRUNK,
            )

        /** What to say when no row or pull-up fits: never that something else replaces one. */
        fun pullingNote(settings: Settings, lifts: List<Lift>): String? {
            val beginner = settings.experience() == GymProgramme.Experience.BEGINNER
            val bar = ExerciseMetadata.Equipment.PULL_UP_BAR in settings.equipment()
            if (lifts.any { it.pulling })
                return if (
                    beginner &&
                        bar &&
                        lifts.none {
                            it.metadata.primaryRole() == ExerciseMetadata.Role.VERTICAL_PULL
                        }
                )
                    "Full pull-ups are not planned for beginners, so rows do the pulling. Add pull-ups yourself if you can repeat them with control." +
                        if (ExerciseMetadata.Equipment.LONG_BAND in settings.equipment())
                            " Your long band can also help you: record it as help on each set."
                        else ""
                else null
            val wants = lifts.any { !TrainingExposure.lowerBody(it.exercise) }
            if (!wants) return null
            val prone = lifts.any { it.id in ProgrammeSlots.upperBack.preferred }
            return (if (beginner && bar)
                "No row fits your equipment, and full pull-ups are not planned for beginners. You can add them yourself if you can repeat them with control"
            else "No row or pull-up fits your equipment") +
                (if (prone)
                    ". Prone raises or band pull-aparts train the upper back instead; they are not equivalent to a row."
                else ", so this plan has none.") +
                (if (beginner)
                    " Dumbbells, kettlebells, a low bar, a cable or row machine, or a band with a secure anchor would add a row."
                else
                    " Dumbbells, a cable or row machine, a pull-up bar or a band with a secure anchor would add one.")
        }
    }
}
