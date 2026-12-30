package org.racedaydreams.domain.strength

import org.racedaydreams.domain.strength.ExerciseMetadata.Role
import org.racedaydreams.domain.strength.GymProgramme.Goal

/** 0.41: what the aims beyond strength, size and running support change, in one place. */
internal object TrainingAims {
    /** Aims with a whole-body session each time, because short and frequent suits them best. */
    val wholeBody = setOf(Goal.MOBILITY, Goal.BALANCE, Goal.SUPPORT_CLIMBING, Goal.SUPPORT_HYROX)

    /** Aims that never get a heavier phase. */
    val steady = setOf(Goal.MOBILITY, Goal.BALANCE, Goal.MAINTAIN)

    /** Controlled movement through a range; the coach picks these only for the mobility aim. */
    private val hips =
        listOf("worlds-greatest-stretch", "ninety-ninety-hip-switch", "adductor-rockback")
    private val back = listOf("quadruped-thoracic-rotation", "open-book-rotation", "cat-cow")
    private val shoulders = listOf("shoulder-cars", "wall-slide", "shoulder-pass-through")
    private val ankles = listOf("half-kneeling-ankle-rock", "ankle-circles")
    private val hamstrings = listOf("hamstring-sweep", "bodyweight-good-morning", "inchworm")
    private val mobility = (hips + back + shoulders + ankles + hamstrings).toSet()

    fun mobility(id: String?, goal: Goal): Boolean = goal == Goal.MOBILITY && id in mobility

    /** An own list of slots for an aim, or null when the usual ones suit it. */
    fun slots(
        goal: Goal,
        template: String,
        ordinal: Int,
        legs: ProgrammeSlots.Slot,
        push: ProgrammeSlots.Slot,
        pull: ProgrammeSlots.Slot,
        calf: ProgrammeSlots.Slot,
        core: ProgrammeSlots.Slot,
        hip: ProgrammeSlots.Slot,
    ): List<ProgrammeSlots.Slot>? {
        fun slot(name: String, main: Boolean, ids: List<String>, vararg roles: Role) =
            ProgrammeSlots.Slot(
                name,
                if (main) ProgrammeSlots.Kind.MAIN else ProgrammeSlots.Kind.ACCESSORY,
                ids,
                roles.toSet(),
            )
        val lunge =
            slot(
                "single leg",
                true,
                listOf("split-squat", "reverse-lunge", "step-up", "bodyweight-split-squat"),
                Role.UNILATERAL,
            )
        val hinge =
            slot(
                "single-leg hinge",
                true,
                listOf("single-leg-rdl", "romanian-deadlift", "single-leg-glute-bridge"),
                Role.HINGE,
                Role.HIP_EXTENSION,
            )
        fun extra(ids: List<String>, role: Role) =
            ProgrammeSlots.Slot(
                "press",
                ProgrammeSlots.Kind.ACCESSORY,
                ids,
                setOf(role),
                extra = true,
            )
        val press = extra(listOf("dumbbell-shoulder-press", "overhead-press"), Role.VERTICAL_PUSH)
        val flat = extra(listOf("dumbbell-bench-press", "push-up"), Role.HORIZONTAL_PUSH)
        // True for legs, false for the upper body, null for both.
        val all: List<Pair<Boolean?, ProgrammeSlots.Slot>> =
            when (goal) {
                Goal.MOBILITY ->
                    listOf(
                        true to slot("hip mobility", false, hips),
                        null to slot("back rotation", false, back),
                        false to slot("shoulder mobility", false, shoulders),
                        true to if (ordinal % 2 == 0) lunge else hinge,
                        false to if (ordinal % 2 == 0) pull else push,
                        true to slot("ankle mobility", false, ankles),
                        true to slot("hamstring mobility", false, hamstrings),
                        false to if (ordinal % 2 == 0) push else pull,
                    )
                Goal.BALANCE ->
                    listOf(
                        true to if (ordinal % 2 == 0) lunge else hinge,
                        null to core,
                        true to hip,
                        false to pull,
                        false to push,
                        true to
                            slot(
                                "calf",
                                false,
                                listOf("single-leg-calf-raise-bodyweight", "standing-calf-raise"),
                                Role.CALF,
                            ),
                        true to if (ordinal % 2 == 0) hinge else lunge,
                    )
                Goal.SUPPORT_HYROX ->
                    listOf(
                        true to if (ordinal % 2 == 0) lunge else hinge,
                        false to pull,
                        false to push,
                        // Before a second leg exercise, which would leave no sets for it.
                        null to
                            slot(
                                "carry",
                                false,
                                listOf("farmers-carry", "front-rack-carry", "sandbag-carry"),
                                Role.CARRY,
                            ),
                        null to core,
                        true to if (ordinal % 2 == 0) hinge else lunge,
                        true to calf,
                    )
                Goal.SUPPORT_CLIMBING ->
                    listOf(
                        false to push,
                        false to pull,
                        true to legs,
                        null to core,
                        false to
                            slot(
                                "shoulder control",
                                false,
                                listOf(
                                    "side-lying-dumbbell-external-rotation",
                                    "band-pull-apart",
                                    "prone-y-raise",
                                ),
                                Role.SCAPULAR_CONTROL,
                                Role.EXTERNAL_ROTATION,
                            ),
                        // Only when there is an hour or more, so shoulder control always fits.
                        false to if (ordinal % 2 == 0) press else flat,
                        true to calf,
                    )
                else -> return null
            }
        val lower = SessionComposer.lower(template)
        return all.filter { (legs, _) -> lower == null || legs == null || legs == lower }
            .map { it.second }
    }

    /** One sentence for the programme notes, or null for the aims that were always there. */
    fun note(goal: Goal): String? =
        when (goal) {
            Goal.ENDURANCE ->
                "Muscular endurance uses lighter weights, 12 or more repetitions and short rests. It builds less top strength than heavy sets."
            Goal.MOBILITY ->
                "Mobility mixes controlled movement with strength work through a range you can control. Short and regular beats long and rare. It is not treatment for pain."
            Goal.BALANCE ->
                "Balance work uses one leg at a time and steady trunk exercises. Keep something firm within reach, and stop a set when you start to wobble."
            Goal.MAINTAIN ->
                "Keeping what you have needs less work than building it: two sets an exercise at your usual effort. Keep the weights you use now."
            Goal.SUPPORT_CLIMBING ->
                "Climbing already trains pulling and grip, so each workout has one pull and no grip or biceps extras. Pressing, trunk and shoulder control get the room."
            Goal.SUPPORT_HYROX ->
                "General strength for HYROX: legs one at a time, rows, presses and carries. To prepare for the event itself, add a HYROX goal and use its own plan."
            else -> null
        }
}
