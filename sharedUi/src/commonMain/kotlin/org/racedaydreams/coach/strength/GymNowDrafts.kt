package org.racedaydreams.coach.strength

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.*

/**
 * What was typed but not saved: the set form and the workout builder, kept while the app is away.
 */
internal class GymNowDrafts(
    private val retained: GymNowRetainedState,
    private val newId: () -> String,
    private val now: () -> Instant,
) {
    fun newForm() = GymSetDraft(newId())

    fun readForm(slotId: String): GymSetDraft {
        val values = retained.strings("gym.form.$slotId") ?: return newForm()
        // Keep both prior draft shapes readable. The twelfth value is optional on older drafts.
        return if (values.size in setOf(8, 11, 12, 17, 18, 19, 20, 21))
            GymSetDraft(
                values[0],
                values[1],
                values[2],
                values[3],
                values[4],
                values[5],
                values[6].toBooleanStrictOrNull() ?: false,
                values[7].toBooleanStrictOrNull() ?: false,
                values.getOrNull(8).orEmpty(),
                values.getOrNull(9)?.toBooleanStrictOrNull() ?: false,
                values.getOrNull(10).orEmpty(),
                values.getOrNull(11)?.takeIf(String::isNotBlank),
                MeasureDraft.of(values.drop(12)),
            )
        else newForm()
    }

    fun saveForm(slotId: String, form: GymSetDraft) {
        retained["gym.form.$slotId"] =
            listOf(
                form.id,
                form.kilograms,
                form.repetitions,
                form.seconds,
                form.metres,
                form.effort,
                form.rir.toString(),
                form.warmUp.toString(),
                form.setting,
                form.dropSet.toString(),
                form.loadBasis,
                form.configuration.orEmpty(),
            ) + form.measures.strings()
    }

    fun newBuilderDraft() = GymBuilderDraft(newId(), createdAt = now())

    fun readBuilder(): GymBuilderDraft {
        val draft =
            readBuilderExercises().copy(unfinished = retained["gym.builder.unfinished"] == 1)
        val stored = retained["gym.builder.structure"] as? String ?: return draft
        return try {
            draft.copy(structure = WorkoutStructureJson.readStructure(stored)).also { it.layout() }
        } catch (_: IllegalArgumentException) {
            draft
        }
    }

    fun readBuilderExercises(): GymBuilderDraft =
        try {
            (retained["gym.builder.payload"] as? String)?.let { payload ->
                val definition = FrozenGymWorkoutJson.decode(payload)
                GymBuilderDraft(
                    definition.id(),
                    definition.revision(),
                    definition.createdAt(),
                    (retained["gym.builder.title"] as? String) ?: definition.title(),
                    definition.slots(),
                    retained["gym.builder.saved"] as? Int,
                )
            } ?: newBuilderDraft().copy(title = retained["gym.builder.title"] as? String ?: "")
        } catch (_: IllegalArgumentException) {
            newBuilderDraft()
        }
}
