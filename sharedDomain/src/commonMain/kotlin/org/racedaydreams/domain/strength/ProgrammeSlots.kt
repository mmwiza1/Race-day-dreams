package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.ExerciseMetadata.Role

/**
 * Catalogue-driven movement-role slots for generated gym sessions (0.25 Part 8D, F25-09/10/11/12).
 *
 * A session template is an ordered list of [Slot]s, most important first. Each slot names a short
 * curated preference list (the established choices, heaviest equipment first, so existing
 * programmes keep their intent) followed by every catalogue exercise whose primary role matches.
 * Candidates pass the same gates everywhere: not excluded, not a legacy duplicate, reviewed for
 * automatic generation, equipment available and, when possible, suitable for the selected
 * experience ([ExerciseMetadata.Suitability.appropriateFor], the rule Gym Now already reported).
 * The time model ([ProgrammeTime]) then decides how many slots a session can hold, so a 20-minute
 * session keeps its most important slots and a 75-minute session gains accessories instead of
 * stopping at a fixed list.
 */
internal object ProgrammeSlots {
    enum class Kind {
        MAIN,
        SECONDARY,
        ACCESSORY,
    }

    class Slot(
        val name: String,
        val kind: Kind,
        val preferred: List<String>,
        val roles: Set<Role>,
        /** Accessory slots rotate through their first few candidates across sessions. */
        val rotate: Boolean = kind == Kind.ACCESSORY,
        /** Balances sessions of an hour or more, after the session's own movements. */
        val extra: Boolean = false,
    )

    private val squat =
        listOf(
            "back-squat",
            "goblet-squat",
            "kettlebell-goblet-squat",
            "leg-press",
            "banded-pause-squat",
            "bodyweight-squat",
        )
    private val hinge =
        listOf(
            "romanian-deadlift",
            "trap-bar-deadlift",
            "single-leg-rdl",
            "cable-pull-through",
            "hip-thrust",
            "banded-glute-bridge",
            "glute-bridge",
        )
    private val hingeAccessory =
        listOf(
            "single-leg-rdl",
            "back-extension-forty-five-degree",
            "cable-pull-through",
            "seated-leg-curl",
            "lying-leg-curl",
            "hip-thrust",
            "single-leg-glute-bridge",
            "banded-glute-bridge",
            "glute-bridge",
        )
    private val squatAccessory =
        listOf("goblet-squat", "leg-press", "box-step-up", "step-up", "bodyweight-squat")
    private val unilateral =
        listOf(
            "split-squat",
            "reverse-lunge",
            "stationary-split-squat",
            "step-up",
            "reverse-lunge-bodyweight",
            "bodyweight-split-squat",
        )
    private val hipExtension =
        listOf(
            "hip-thrust",
            "barbell-glute-bridge",
            "single-leg-glute-bridge",
            "banded-glute-bridge",
            "glute-bridge",
        )
    private val pushHorizontal =
        listOf(
            "bench-press",
            "dumbbell-bench-press",
            "machine-chest-press",
            "dumbbell-floor-press",
            "push-up",
            "knee-push-up",
        )
    private val pushVertical =
        listOf(
            "overhead-press",
            "dumbbell-shoulder-press",
            "machine-shoulder-press",
            "landmine-press",
            "tall-kneeling-overhead-press",
            "half-kneeling-single-arm-press",
        )
    private val pullHorizontal =
        listOf(
            "seated-cable-row",
            "dumbbell-row",
            "chest-supported-row",
            "barbell-row",
            "machine-row",
            "inverted-row",
            "banded-row",
        )
    private val pullVertical =
        listOf(
            "lat-pulldown",
            "pull-up",
            "chin-up",
            "neutral-grip-pull-up",
            "close-grip-pulldown",
            "straight-arm-pulldown",
        )
    private val core =
        listOf(
            "plank",
            "dead-bug",
            "side-plank",
            "pallof-press",
            "banded-pallof-press",
            "bird-dog",
            "high-plank",
        )
    private val calf =
        listOf(
            "standing-calf-raise",
            "single-leg-calf-raise-bodyweight",
            "seated-calf-raise",
            "bodyweight-tibialis-raise",
        )
    private val hipStability =
        listOf(
            "lateral-band-walk",
            "banded-clamshell",
            "clamshell",
            "side-lying-hip-abduction",
            "lateral-squat-walk",
        )
    private val biceps = 
        listOf("dumbbell-curl", "hammer-curl", "cable-curl", "barbell-curl", "banded-curl")
    private val triceps =
        listOf("triceps-pressdown", "rope-pressdown", "dumbbell-overhead-extension")
    private val shoulderAccessory =
        listOf("lateral-raise", "face-pull", "rear-delt-fly", "band-pull-apart")
    private val power =
        listOf("box-jump", "kettlebell-swing", "squat-jump", "pop-squat", "push-press")

    private fun slot(name: String, kind: Kind, preferred: List<String>, vararg roles: Role) =
        Slot(name, kind, preferred, roles.toSet())

    fun lowerMain(squatEmphasis: Boolean) =
        if (squatEmphasis) slot("squat", Kind.MAIN, squat, Role.SQUAT)
        else slot("hinge", Kind.MAIN, hinge, Role.HINGE, Role.HIP_EXTENSION)

    /** The ordered slots of one session; exposed for the eligibility report and tests. */
    fun template(
        template: String,
        settings: StrengthProgramme.Settings,
        sessionOrdinal: Int,
        lowerOrdinal: Int,
        singleLeg: Boolean = false,
    ): List<Slot> {
        val goal = settings.goal()
        val running = goal == GymProgramme.Goal.SUPPORT_RUNNING
        val squatEmphasis = lowerOrdinal % 2 == 0
        val lowerMain = lowerMain(squatEmphasis)
        val lowerSecondary =
            if (running || !squatEmphasis)
                slot("single leg", Kind.SECONDARY, unilateral, Role.UNILATERAL)
            // 0.37: beside a squat, one leg at a time from the hip rather than a second squat.
            else if (singleLeg)
                slot(
                    "single leg",
                    Kind.SECONDARY,
                    listOf("single-leg-rdl") + unilateral,
                    Role.UNILATERAL,
                )
            else slot("hip extension", Kind.SECONDARY, hipExtension, Role.HIP_EXTENSION)
        val otherPattern =
            if (squatEmphasis)
                slot("hinge accessory", Kind.ACCESSORY, hingeAccessory, Role.HINGE, Role.HAMSTRING)
            else slot("squat accessory", Kind.ACCESSORY, squatAccessory, Role.SQUAT)
        val pushH = slot("horizontal push", Kind.MAIN, pushHorizontal, Role.HORIZONTAL_PUSH)
        val pushV = slot("vertical push", Kind.SECONDARY, pushVertical, Role.VERTICAL_PUSH)
        val pullH = slot("horizontal pull", Kind.MAIN, pullHorizontal, Role.HORIZONTAL_PULL)
        val pullV = slot("vertical pull", Kind.MAIN, pullVertical, Role.VERTICAL_PULL)
        val coreSlot = slot("core", Kind.ACCESSORY, core, Role.CORE)
        val calfSlot = slot("calf", Kind.ACCESSORY, calf, Role.CALF)
        val hipSlot = slot("hip stability", Kind.ACCESSORY, hipStability, Role.HIP_STABILITY)
        val bicepsSlot = slot("biceps", Kind.ACCESSORY, biceps, Role.ISOLATION)
        val tricepsSlot = slot("triceps", Kind.ACCESSORY, triceps, Role.ISOLATION)
        val shoulderSlot =
            slot(
                "shoulder accessory",
                Kind.ACCESSORY,
                shoulderAccessory,
                Role.SCAPULAR_CONTROL,
                Role.ISOLATION,
            )
        val powerSlot =
            if (
                goal == GymProgramme.Goal.POWER &&
                    settings.experience() != GymProgramme.Experience.BEGINNER
            )
                slot("power", Kind.MAIN, power, Role.POWER)
            else null
        // Alternating the first pull and push plane covers both planes across the week even when a
        // short session holds only one of each (F25-09).
        val firstPull = if (sessionOrdinal % 2 == 0) pullH else pullV
        val secondPull = if (sessionOrdinal % 2 == 0) pullV else pullH
        val firstPush = if (sessionOrdinal % 2 == 0) pushH else pushV.copyAs(Kind.MAIN)
        val secondPush = if (sessionOrdinal % 2 == 0) pushV else pushH.copyAs(Kind.SECONDARY)
        TrainingAims.slots(
                goal,
                template,
                sessionOrdinal,
                lowerMain,
                firstPush,
                firstPull,
                calfSlot,
                coreSlot,
                hipSlot,
            )
            ?.let {
                return it
            }
        val slots =
            when (template) {
                "Lower" ->
                    listOfNotNull(
                        powerSlot,
                        lowerMain,
                        lowerSecondary,
                        otherPattern,
                        if (running) calfSlot else coreSlot,
                        if (running) hipSlot else calfSlot,
                        if (running) coreSlot else hipSlot,
                    )
                "Upper" ->
                    listOf(
                        firstPush,
                        firstPull,
                        secondPull.copyAs(Kind.SECONDARY),
                        secondPush,
                        shoulderSlot,
                        bicepsSlot,
                        tricepsSlot,
                    )
                "Push" ->
                    listOf(
                        firstPush,
                        secondPush,
                        slot(
                            "chest accessory",
                            Kind.ACCESSORY,
                            listOf(
                                "incline-dumbbell-press",
                                "cable-fly",
                                "dumbbell-fly",
                                "incline-push-up",
                            ),
                            Role.HORIZONTAL_PUSH,
                        ),
                        tricepsSlot,
                        // Rear shoulders and upper back belong to the week's pulling session.
                        slot(
                            "side shoulder",
                            Kind.ACCESSORY,
                            listOf("lateral-raise"),
                            Role.ISOLATION,
                        ),
                        coreSlot,
                    )
                "Pull" ->
                    listOf(
                        firstPull,
                        secondPull.copyAs(Kind.SECONDARY),
                        slot(
                            "rear shoulder",
                            Kind.ACCESSORY,
                            listOf(
                                "face-pull",
                                "rear-delt-fly",
                                "cable-rear-delt-fly",
                                "reverse-pec-deck",
                                "band-pull-apart",
                            ),
                            Role.SCAPULAR_CONTROL,
                        ),
                        bicepsSlot,
                        coreSlot,
                        slot("carry", Kind.ACCESSORY, listOf("farmers-carry"), Role.CARRY),
                    )
                else ->
                    if (short(settings)) {
                        // 0.25 Part 8G (§9): a 20–30 minute session holds three main patterns.
                        // Every fourth lower day uses a single-leg squat as the lower main, and
                        // trunk work is tried straight after the pull, so both appear across the
                        // week when they fit. Runners keep single-leg work ahead of trunk work: it
                        // is the more running-specific, and keeps the lower-body load visible to
                        // the running-conflict check.
                        val shortLower =
                            if (singleLegDay(settings, lowerOrdinal, squatEmphasis))
                                slot("single leg", Kind.MAIN, unilateral, Role.UNILATERAL)
                            else if (
                                running &&
                                    settings.frequency() == 2 &&
                                    settings.sessionMinutes() > 20 &&
                                    !squatEmphasis
                            )
                            // 0.36: two short runner's sessions have no room for a separate
                            // single-leg exercise, so the hip hinge is done one leg at a time.
                            slot(
                                    "hinge",
                                    Kind.MAIN,
                                    listOf("single-leg-rdl") + hinge,
                                    Role.HINGE,
                                    Role.HIP_EXTENSION,
                                )
                            else lowerMain
                        val lowerFollow =
                            if (shortLower.name == lowerMain.name) lowerSecondary else otherPattern
                        // 20 minutes may hold only one upper-body lift, after power work or when
                        // the row is done one arm at a time: pull and push take turns.
                        val pullFirst =
                            settings.sessionMinutes() <= 20 &&
                                sessionOrdinal % 2 == if (powerSlot != null) 0 else 1
                        val jumpsOnly =
                            powerSlot != null &&
                                settings.sessionMinutes() <= ProgrammeTime.SHORT
                        listOfNotNull(
                            powerSlot,
                            // Ten or fifteen minutes hold jumps and one lift: then the upper body goes first.
                            shortLower.takeIf { !jumpsOnly },
                            if (pullFirst) firstPull else firstPush,
                            shortLower.takeIf { jumpsOnly },
                            if (pullFirst) firstPush else firstPull,
                            if (running) lowerFollow else coreSlot,
                            if (running) coreSlot else lowerFollow,
                            secondPull.copyAs(Kind.SECONDARY),
                            secondPush,
                        )
                    } else {
                        listOfNotNull(
                            powerSlot,
                            lowerMain,
                            firstPush,
                            firstPull,
                            lowerSecondary,
                            if (running) calfSlot else secondPull.copyAs(Kind.SECONDARY),
                            coreSlot,
                            // One session a week has no other day for the missing leg pattern.
                            if (settings.frequency() == 1) otherPattern else null,
                            if (running) secondPull.copyAs(Kind.SECONDARY) else secondPush,
                            if (running) hipSlot
                            else if (settings.frequency() == 1) null else otherPattern,
                            if (goal == GymProgramme.Goal.MUSCLE) bicepsSlot else null,
                        )
                    }
            }
        val withQuads =
            if (goal == GymProgramme.Goal.MUSCLE && template == "Lower")
                slots + slot("quadriceps", Kind.ACCESSORY, listOf("leg-extension"), Role.ISOLATION)
            else slots
        // 0.36: single-joint leg work once the glutes, which every bigger leg exercise trains, have
        // had enough. It is the last thing tried.
        val hamstrings =
            slot(
                "hamstrings",
                Kind.ACCESSORY,
                listOf("seated-leg-curl", "lying-leg-curl"),
                Role.HAMSTRING,
            )
        val thighs = slot("quadriceps", Kind.ACCESSORY, listOf("leg-extension"), Role.ISOLATION)
        // 0.28 PA26-002: sessions of 60 minutes or more may add accessory slots that balance the
        // template (upper-back work after pressing, a second row after vertical pulling, the
        // missing hip-extension pattern, arms after a full-body session). They are tried last, so
        // they only appear when time remains; they never add conditioning or repeat a movement.
        // Calves have no slot of their own on a full-body day, so they are offered last of all.
        val calves =
            if (short(settings) || withQuads.any { it.name == calfSlot.name }) emptyList()
            else if (template in setOf("Upper", "Push", "Pull")) emptyList()
            else listOf(Slot(calfSlot.name, calfSlot.kind, calf, calfSlot.roles, extra = true))
        if (settings.sessionMinutes() < 60 || running && template == "Lower")
            return withQuads + calves
        val extra =
            when (template) {
                "Push" ->
                    listOf(
                        slot(
                            "upper back balance",
                            Kind.ACCESSORY,
                            listOf("face-pull", "band-pull-apart", "prone-y-raise"),
                            Role.SCAPULAR_CONTROL,
                        )
                    )
                "Pull" ->
                    listOf(slot("second row", Kind.ACCESSORY, pullHorizontal, Role.HORIZONTAL_PULL))
                "Lower" ->
                    listOf(
                        if (lowerSecondary.name == "single leg")
                            slot("hip extension", Kind.ACCESSORY, hipExtension, Role.HIP_EXTENSION)
                        else slot("single leg", Kind.ACCESSORY, unilateral, Role.UNILATERAL),
                        hamstrings,
                        thighs,
                    )
                "Upper" -> listOf(coreSlot)
                else ->
                    if (short(settings)) emptyList()
                    else
                        listOfNotNull(
                            if (goal == GymProgramme.Goal.MUSCLE) null else bicepsSlot,
                            tricepsSlot,
                            shoulderSlot,
                            if (running) null else hamstrings,
                            if (running) null else thighs,
                        )
            }
        return withQuads +
            extra
                .filter { e -> withQuads.none { it.name == e.name } }
                .map { Slot(it.name, it.kind, it.preferred, it.roles, it.rotate, true) } +
            calves
    }

    /** Sessions of 30 minutes or less, which fit the main patterns plus at most one or two more. */
    fun short(settings: StrengthProgramme.Settings): Boolean = settings.sessionMinutes() <= 30

    /**
     * Every fourth lower day of a 30-minute programme uses a single-leg squat as its lower main. A
     * 20-minute session cannot fit a one-side-at-a-time main lift with a push and a pull, so it
     * keeps the bilateral lift (a single-leg hinge can still be chosen as the hinge main).
     */
    private fun singleLegDay(
        settings: StrengthProgramme.Settings,
        lowerOrdinal: Int,
        squatEmphasis: Boolean,
    ): Boolean = settings.sessionMinutes() in 21..30 && squatEmphasis && lowerOrdinal % 4 == 2

    private fun Slot.copyAs(kind: Kind) = Slot(name, kind, preferred, roles)

    private val pullRoles = setOf(Role.HORIZONTAL_PULL, Role.VERTICAL_PULL)

    /** Equipment-free or band-only upper-back work; scapular control, not a pulling pattern. */
    internal val upperBack =
        Slot(
            "upper back",
            Kind.ACCESSORY,
            listOf("prone-y-raise", "band-pull-apart"),
            setOf(Role.SCAPULAR_CONTROL),
            rotate = false,
        )

    /** Selected exercise IDs and any suitability fallback notes for one planned session. */
    class Selection(
        val slots: List<Pair<Slot, String>>,
        val notes: List<String>,
        /** Main movements nothing suitable was found for. */
        val missing: List<String>,
    )

    fun select(
        template: String,
        settings: StrengthProgramme.Settings,
        sessionOrdinal: Int,
        lowerOrdinal: Int,
        favourites: Set<String>,
        excluded: Set<String>,
        singleLeg: Boolean = false,
        /** 0.41: the development block; a later one may use other smaller exercises. */
        block: Int = 0,
    ): Selection {
        val chosen = mutableListOf<Pair<Slot, String>>()
        val used = mutableSetOf<String>()
        val notes = mutableListOf<String>()
        val missing = mutableListOf<String>()
        // Only when no row or pull-up of either plane is available; a missing plane alone (no bar
        // for vertical pulls) is covered by the other plane, not by the upper-back fallback.
        val noPulling =
            pullRoles.none { role ->
                catalogueByRole[role].orEmpty().any { eligible(it, settings, excluded) }
            }
        var upperBackUsed = !noPulling
        val planned =
            template(template, settings, sessionOrdinal, lowerOrdinal, singleLeg).toMutableList()
        var index = 0
        while (index < planned.size) {
            val next = planned[index++]
            fun choose(slot: Slot) =
                pick(
                    slot,
                    settings,
                    sessionOrdinal,
                    favourites,
                    excluded,
                    used,
                    chosen.map { it.second },
                    notes,
                    block,
                )
            var slot = next
            var id = choose(slot)
            // 0.25 Part 8G (§9): when the main pull's plane has no equipment (no bar for vertical
            // pulls), the session's other-plane pull moves up into its place, so a short session
            // keeps a pull rather than filling the time with trunk work first.
            if (id == null && slot.kind == Kind.MAIN && slot.roles.any { it in pullRoles }) {
                val other =
                    (index until planned.size).firstOrNull { i ->
                        planned[i].roles.any { it in pullRoles }
                    }
                if (other != null) {
                    slot = planned.removeAt(other).copyAs(Kind.MAIN)
                    id = choose(slot)
                }
            }
            // 0.25 Part 8G (F25-27): without pulling equipment the first unfilled pull slot takes
            // a legitimate upper-back exercise (prone Y raise, band pull-apart) instead of being
            // dropped. It is an accessory, never counted as a row or pull-up, and the programme
            // note says so.
            if (id == null && !upperBackUsed && next.roles.any { it in pullRoles }) {
                upperBackUsed = true
                slot = upperBack
                id = choose(slot)
            }
            if (id == null) {
                if (next.kind != Kind.ACCESSORY) missing += next.name
                continue
            }
            if (slot === upperBack) missing += next.name
            used += id
            chosen += slot to id
        }
        return Selection(chosen, notes, missing.distinct())
    }

    /** True when the programme generator may prescribe [id] for these settings. */
    fun eligible(id: String, settings: StrengthProgramme.Settings, excluded: Set<String>): Boolean {
        val metadata = ExerciseMetadataCatalog.find(id) ?: return false
        return id !in excluded &&
            ExerciseCatalog.definition(id) != null &&
            ExerciseCatalog.legacyDuplicateOf(id) == null &&
            (!ExerciseCatalog.excludedFromAutomaticGeneration(id) ||
                TrainingAims.mobility(id, settings.goal())) &&
            !(settings.experience() == GymProgramme.Experience.BEGINNER &&
                id in GenerationReview0311.neverABeginnerFallback) &&
            (ExerciseCatalog.countsTowardsStrengthAnalytics(id) ||
                TrainingAims.mobility(id, settings.goal())) &&
            metadata.equipment().availableWith(settings.equipment()) &&
            metadata.primaryAreas().none { it in settings.spare() }
    }

    private val catalogueByRole: Map<Role, List<String>> by lazy {
        val out = linkedMapOf<Role, MutableList<String>>()
        for (definition in ExerciseCatalog.definitions()) {
            val id = definition.exercise().id()
            val metadata = ExerciseMetadataCatalog.find(id) ?: continue
            out.getOrPut(metadata.primaryRole()) { mutableListOf() } += id
        }
        out
    }

    private fun pick(
        slot: Slot,
        settings: StrengthProgramme.Settings,
        sessionOrdinal: Int,
        favourites: Set<String>,
        excluded: Set<String>,
        used: Set<String>,
        session: List<String>,
        notes: MutableList<String>,
        block: Int,
    ): String? {
        val ordered = LinkedHashSet<String>(slot.preferred)
        for (role in slot.roles) ordered += catalogueByRole[role].orEmpty()
        val eligible =
            ordered.filter {
                it !in used &&
                    eligible(it, settings, excluded) &&
                    // Isolation slots keep to their named muscle: a biceps slot never takes a
                    // leg extension just because both share the isolation role.
                    (Role.ISOLATION !in slot.roles ||
                        slot.preferred.isEmpty() ||
                        sameIsolationTarget(it, slot.preferred)) &&
                    // An accessory never repeats a movement already in the session, such as a
                    // second bridge after a hip-extension slot.
                    (slot.kind != Kind.ACCESSORY ||
                        session.none { other -> samePattern(it, other) })
            }
        if (eligible.isEmpty()) return null
        val suitable =
            eligible.filter {
                ExerciseMetadataCatalog.require(it)
                    .suitability()
                    .appropriateFor(settings.experience())
            }
        // 0.33: an optional extra above the athlete's level is left out, and a beginner whose
        // equipment has no suitable overhead press gets a suitable horizontal press instead.
        if (suitable.isEmpty() && slot.kind == Kind.ACCESSORY && slot !== upperBack) return null
        if (
            suitable.isEmpty() &&
                Role.VERTICAL_PUSH in slot.roles &&
                settings.experience() == GymProgramme.Experience.BEGINNER
        ) {
            val press =
                Slot(slot.name, slot.kind, pushHorizontal, setOf(Role.HORIZONTAL_PUSH), slot.rotate)
            val options =
                (press.preferred + catalogueByRole[Role.HORIZONTAL_PUSH].orEmpty()).distinct()
            options
                .firstOrNull {
                    it !in used &&
                        eligible(it, settings, excluded) &&
                        ExerciseMetadataCatalog.require(it)
                            .suitability()
                            .appropriateFor(settings.experience())
                }
                ?.let {
                    notes +=
                        "No overhead press suited to beginner experience fits this equipment, so a suitable horizontal press is used."
                    return it
                }
        }
        val ranked =
            suitable.ifEmpty {
                if (slot.kind != Kind.ACCESSORY)
                    notes +=
                        "No ${slot.name} exercise suited to ${settings.experience().name.lowercase()} experience fits this equipment, so a more complex variation is used. Review its technique guide." +
                            supportedRow(slot, settings)
                eligible
            }
        // A 20-minute session prefers variations without barbell set-up, so it can still hold a
        // lower-body, a push and a pull exercise (decision 3.2).
        // 0.25 Part 8G (§9): outside single-leg slots it also prefers bilateral variations, because
        // a one-side-at-a-time row or press doubles the working time and would push the pull out.
        val pool =
            if (settings.sessionMinutes() <= 20)
                ranked.sortedWith(
                    // 0.41: in ten minutes only one exercise, done with both legs,
                    // has time for lighter sets.
                    compareBy<String> {
                            settings.sessionMinutes() <= ProgrammeTime.SHORTEST &&
                                (session.isNotEmpty() || Role.UNILATERAL in slot.roles) &&
                                ProgrammeTime.rampUp(it)
                        }
                        .thenBy { ProgrammeTime.barbell(it) }
                        .thenBy {
                            Role.UNILATERAL !in slot.roles &&
                                ExerciseConventions.count(it) == ExerciseConventions.Count.EACH_SIDE
                        }
                )
            else ranked
        val anchor = pool[0]
        for (id in pool) {
            if (id !in favourites) continue
            if (samePattern(id, anchor)) return id
        }
        if (!slot.rotate) return anchor
        // Every second block takes the next one along, also among the slot's other named exercises.
        // The block after it returns to the first, so results stay comparable over the months.
        val other = block % 2
        val named = pool.count { it in slot.preferred }
        val window = maxOf(minOf(pool.size, 3), minOf(named, 3 + other))
        return pool[(sessionOrdinal + other) % window]
    }

    /** A free-standing row is harder to hold still than one with a hand on a bench or chair. */
    private fun supportedRow(slot: Slot, settings: StrengthProgramme.Settings): String =
        if (
            Role.HORIZONTAL_PULL in slot.roles &&
                settings.equipment().any {
                    it == ExerciseMetadata.Equipment.DUMBBELLS ||
                        it == ExerciseMetadata.Equipment.KETTLEBELLS
                }
        )
            " If you have a bench or a sturdy chair, add it to your equipment for a supported row."
        else ""

    private fun sameIsolationTarget(id: String, preferred: List<String>): Boolean {
        val areas = ExerciseMetadataCatalog.require(id).primaryAreas()
        return preferred.any { p ->
            val other = ExerciseMetadataCatalog.find(p) ?: return@any false
            other.primaryAreas().any { it in areas }
        }
    }

    /**
     * A favourite may replace a slot's first choice only with the same movement and measurement.
     */
    private fun samePattern(id: String, anchor: String): Boolean {
        if (id == anchor) return true
        val guide = TechniqueGuide.forExercise(id)
        val first = TechniqueGuide.forExercise(anchor)
        return guide != null &&
            first != null &&
            guide.pattern() == first.pattern() &&
            ExerciseCatalog.definition(id)!!.exercise().measurement() ==
                ExerciseCatalog.definition(anchor)!!.exercise().measurement()
    }
}
