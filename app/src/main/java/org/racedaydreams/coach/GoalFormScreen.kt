package org.racedaydreams.coach

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.launch
import org.racedaydreams.ui.OnboardingView

@Composable
internal fun GoalForm(state: CoachUiState, model: CoachViewModel, onCancel: () -> Unit) {
    var form by remember { mutableStateOf<OnboardingView?>(null) }
    BackHandler { if (form?.navigateBack() != true) onCancel() }
    val colours = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.TopCenter) {
        AndroidView(
            modifier = Modifier.fillMaxHeight().widthIn(max = 840.dp).fillMaxWidth().imePadding(),
            factory = { context ->
                OnboardingView(
                        context,
                        state.draft,
                        state.profile,
                        state.performanceEligible,
                        object : OnboardingView.Listener {
                            override fun onSave(profile: org.racedaydreams.domain.UserProfile) {
                                // Only this save disables the form; a failure re-enables it with
                                // the reason in place. Success navigates away from the form.
                                form?.setSaving(true)
                                model.saveProfile(
                                    profile,
                                    // A HYROX programme starts from the race, added next.
                                    createPlan = !profile.needsHyroxRace(),
                                ) { message ->
                                    form?.saveFailed(message)
                                }
                            }

                            override fun onDraftChanged(json: String) {
                                model.saveDraft(json)
                            }

                            override fun onReview(
                                profile: org.racedaydreams.domain.UserProfile,
                                answer:
                                    java.util.function.Consumer<
                                        org.racedaydreams.domain.coaching.PlanFeasibility.Assessment
                                    >,
                            ) {
                                scope.launch {
                                    // A failed check never blocks the form; Plan shows it later.
                                    runCatching { model.runningPlan.previewFeasibility(profile) }
                                        .getOrNull()
                                        ?.let(answer::accept)
                                }
                            }

                            override fun onCancel() {
                                onCancel()
                            }
                        },
                    )
                    .also { form = it }
            },
            update = { view ->
                view.applyPalette(
                    colours.surface.toArgb(),
                    colours.onSurface.toArgb(),
                    colours.primary.toArgb(),
                    colours.onPrimary.toArgb(),
                    colours.surfaceContainerLow.toArgb(),
                    colours.outlineVariant.toArgb(),
                    colours.error.toArgb(),
                )
                // Unrelated app work (resume refreshes, health imports) sets the shared busy
                // flag; it must not disable this form or relabel its buttons as "Saving…".
            },
        )
    }
}
