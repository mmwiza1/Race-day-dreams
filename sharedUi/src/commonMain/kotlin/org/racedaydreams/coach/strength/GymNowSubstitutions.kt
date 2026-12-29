package org.racedaydreams.coach.strength

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.racedaydreams.domain.preparation.*
import org.racedaydreams.domain.strength.*
import org.racedaydreams.domain.strength.ExerciseMetadata.Equipment
import org.racedaydreams.domain.time.*
import org.racedaydreams.storage.*

/** Changing the selected exercise for today only. The programme is never rewritten. */
class GymNowSubstitutions
internal constructor(
    private val core: GymNowCore,
    /** Workouts started before 0.36 still name the older block they came from. */
    private val olderProgramme: (String, Int) -> GymProgramme?,
) {
    fun openSubstitutions(reason: ExerciseSubstitutionEngine.Reason) =
        core.command {
            val execution =
                core.coordinator.view().accepted()?.execution()
                    ?: error("Open your active workout before choosing a replacement.")
            require(execution.status() == GymExecution.Status.ACTIVE) {
                "Resume the workout before choosing a replacement."
            }
            val slot = execution.slots().first { it.id() == execution.selectedSlotId() }
            val source = execution.source()
            val authored =
                if (source?.kind() == GymExecution.SourceKind.PROGRAMME)
                    core.programming.programme(source.id(), source.revision())?.settings()
                else null
            val preserved =
                if (source?.kind() == GymExecution.SourceKind.PROGRAMME && authored == null)
                    olderProgramme(source.id(), source.revision())?.settings()
                else null
            val available =
                authored?.equipment() ?: initialSwapEquipment(preserved?.equipment() ?: emptySet())
            val prepared =
                GymSwapState(
                    execution.id(),
                    slot.id(),
                    slot.exercise(),
                    authored?.goal() ?: preserved?.goal() ?: GymProgramme.Goal.GENERAL,
                    authored?.experience()
                        ?: preserved?.experience()
                        ?: GymProgramme.Experience.BEGINNER,
                    available,
                    if (authored != null || preserved != null)
                        "Based on your programme's settings. Check which equipment is available for this swap."
                    else
                        "This workout has no programme settings. General-fitness and beginner-compatible alternatives are shown; choose the equipment available for this swap.",
                    reason,
                    emptyList(),
                )
            val suggestions = rankSubstitutions(prepared)
            core.mutable.update { it.copy(substitution = prepared.copy(suggestions = suggestions)) }
        }

    fun changeSubstitutionReason(reason: ExerciseSubstitutionEngine.Reason) =
        core.command {
            val current =
                core.mutable.value.substitution ?: error("Open the replacement choices first.")
            val next = current.copy(reason = reason, visibleLimit = 4)
            val suggestions = rankSubstitutions(next)
            core.mutable.update { it.copy(substitution = next.copy(suggestions = suggestions)) }
        }

    fun changeSubstitutionEquipment(equipment: Set<ExerciseMetadata.Equipment>) =
        core.command {
            val current =
                core.mutable.value.substitution ?: error("Open the replacement choices first.")
            val next = current.copy(equipment = equipment.toSet(), visibleLimit = 4)
            val suggestions = rankSubstitutions(next)
            core.mutable.update { it.copy(substitution = next.copy(suggestions = suggestions)) }
        }

    fun showMoreSubstitutions() {
        if (core.mutable.value.busy || core.mutable.value.view?.pending() != null) return
        core.mutable.update { state ->
            state.copy(
                substitution =
                    state.substitution?.let {
                        it.copy(visibleLimit = (it.visibleLimit + 6).coerceAtMost(50))
                    }
            )
        }
    }

    fun closeSubstitutions() {
        if (core.mutable.value.busy) return
        core.mutable.update { it.copy(substitution = null) }
    }

    /** The athlete confirms this command. No programme or saved favourite is rewritten. */
    fun replaceForToday(replacement: StrengthExercise) {
        if (core.mutable.value.busy || core.mutable.value.view?.pending() != null) return
        val choice = core.mutable.value.substitution ?: return
        val key = core.formKey(choice.slotId)
        core.afterAcknowledgement = {
            val clean = core.drafts.newForm()
            core.drafts.saveForm(key, clean)
            core.mutable.update {
                it.copy(
                    form = clean,
                    notice =
                        "Changed to ${replacement.name()} for today only. Earlier sets and the planned workout are kept. Choose a fresh load or task.",
                )
            }
        }
        // A failed write must expose the normal exact-retry controls, not leave a dialog over them.
        core.mutable.update { it.copy(substitution = null) }
        core.command(
            onSuccess = {
                core.afterAcknowledgement?.invoke()
                core.afterAcknowledgement = null
            }
        ) {
            val execution =
                core.coordinator.view().accepted()?.execution()
                    ?: error("The workout is no longer active.")
            require(
                execution.id() == choice.executionId &&
                    execution.status() == GymExecution.Status.ACTIVE &&
                    execution.selectedSlotId() == choice.slotId &&
                    execution.slots().any {
                        it.id() == choice.slotId && it.exercise() == choice.original
                    }
            ) {
                "The selected exercise changed. Review replacement choices again."
            }
            require(rankSubstitutions(choice).any { it.exercise() == replacement }) {
                "That alternative no longer matches these choices. Review the options again."
            }
            core.coordinator.replaceExercise(choice.slotId, replacement)
        }
    }

    private fun rankSubstitutions(
        choice: GymSwapState
    ): List<ExerciseSubstitutionEngine.Suggestion> {
        val choices = core.userChoices.choices()
        return ExerciseSubstitutionEngine.rank(
            ExerciseSubstitutionEngine.Context(
                choice.original,
                choice.goal,
                choice.experience,
                choice.equipment,
                choices.filter { it.archived() }.map { it.exerciseId() }.toSet() +
                    core.exclusions.exclusions().map { it.exerciseId() },
                choices.filter { it.favourite() }.map { it.exerciseId() }.toSet(),
                core.mutable.value.recent
                    .flatMap { session -> session.exercises().map { it.exercise().id() } }
                    .toSet(),
                choice.reason,
            ),
            50,
        )
    }

    private fun initialSwapEquipment(labels: Set<String>) = GymNowWorkouts.capabilities(labels)
}
