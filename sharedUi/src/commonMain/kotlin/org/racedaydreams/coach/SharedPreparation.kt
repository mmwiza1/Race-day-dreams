@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.preparation.*

/**
 * Optional workout preparation (0.26 Part 9E), shared by Android and iOS.
 *
 * The "preparation sheet" of the 9A design is an in-place expandable panel rather than a modal: the
 * workout's own Start action stays visible and first in reading order, nothing traps focus, and the
 * panel can be ignored entirely. It is collapsed by default (D-1). Ticks are lightweight progress
 * (D-4); a warm-up set item counts as done only from an actually recorded warm-up set, so a tick
 * never fabricates a set.
 */
@Composable
fun PreparationSection(
    options: PreparationOptions?,
    preference: PreparationPreference,
    progress: PreparationProgress,
    onProgress: (PreparationProgress) -> Unit,
    tile: Tile,
    modifier: Modifier = Modifier,
    recordedWarmUpExercises: Set<String> = emptySet(),
    massUnit: MassUnit = MassUnit.KG,
    enabled: Boolean = true,
    onGuide: ((String) -> Unit)? = null,
    onUseWarmUpStep: ((WarmUpSets, WarmUpStep) -> Unit)? = null,
    /** 0.34.1: one plain line while training, so the work in hand stands out. */
    quiet: Boolean = false,
    extra: @Composable ColumnScope.() -> Unit = {},
) {
    var open by rememberSaveable(progress.workoutKey) { mutableStateOf(false) }
    val choice =
        options?.let { PreparationPreferences.resolve(preference, progress.override, it.levels) }
    Column(modifier.fillMaxWidth().testTag("preparation-section")) {
        if (options == null || choice == null)
            Text(
                "Optional preparation · preparing suggestions…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        else if (!choice.visible)
            TextButton(
                onClick = {
                    onProgress(progress.choose(PreparationLevel.STANDARD))
                    open = true
                },
                enabled = enabled,
                modifier = Modifier.heightIn(min = CoachSpace.Touch),
            ) {
                Text("Preparation suggestions are hidden · Show for this workout")
            }
        else if (quiet && !open)
            TextButton(
                onClick = { open = true },
                modifier =
                    Modifier.heightIn(min = CoachSpace.Touch).semantics {
                        stateDescription = "Collapsed"
                    },
                contentPadding = PaddingValues(horizontal = 12.dp),
            ) {
                Text("Show optional preparation")
            }
        else {
            val plan = options.plan(choice.level)
            SemanticCard(tile) {
                TextButton(
                    onClick = { open = !open },
                    // A pill's round ends would cut the first letters of a wrapped header.
                    shape = MaterialTheme.shapes.medium,
                    modifier =
                        Modifier.fillMaxWidth().heightIn(min = CoachSpace.Touch).semantics {
                            stateDescription = if (open) "Expanded" else "Collapsed"
                            role = Role.Button
                        },
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    Text(
                        PreparationText.summary(
                            plan,
                            progress,
                            recordedWarmUpExercises,
                            options.sameForEveryLevel(),
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                    )
                    Text(if (open) "▴" else "▾", modifier = Modifier.clearAndSetSemantics {})
                }
                if (open)
                    PreparationDetails(
                        options,
                        plan,
                        progress,
                        onProgress,
                        recordedWarmUpExercises,
                        massUnit,
                        enabled,
                        onGuide,
                        onUseWarmUpStep,
                        extra,
                    )
            }
        }
    }
}

@Composable
private fun ColumnScope.PreparationDetails(
    options: PreparationOptions,
    plan: PreparationPlan,
    progress: PreparationProgress,
    onProgress: (PreparationProgress) -> Unit,
    recorded: Set<String>,
    unit: MassUnit,
    enabled: Boolean,
    onGuide: ((String) -> Unit)?,
    onUseWarmUpStep: ((WarmUpSets, WarmUpStep) -> Unit)?,
    extra: @Composable ColumnScope.() -> Unit,
) {
    val skipped = progress.skipped || plan.level == PreparationLevel.SKIP
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Related),
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Tiny),
        modifier = Modifier.semantics { contentDescription = "Preparation level" },
    ) {
        val gentle = options.sameForEveryLevel()
        // UX26-016: levels that would do the same thing are one choice.
        for ((level, stands) in options.choices()) {
            // A warm-up with nothing in it is not a choice (UX-09: "Short warm-up, 0 min").
            if (options.plan(level).items.isEmpty()) continue
            CoachFilterChip(
                selected = !skipped && plan.level in stands,
                onClick = { onProgress(progress.choose(level).resume()) },
                enabled = enabled,
                label = {
                    Text(
                        if (gentle) PreparationText.gentleChip(options.plan(level))
                        else PreparationText.levelChip(options.plan(level))
                    )
                },
            )
        }
        CoachFilterChip(
            selected = skipped,
            onClick = { onProgress(progress.skip()) },
            enabled = enabled,
            label = { Text("Skip") },
        )
    }
    if (options.sameForEveryLevel() && !skipped)
        Text(PreparationText.GENTLE, style = MaterialTheme.typography.bodyMedium)
    extra()
    if (skipped) {
        Text(
            "Preparation skipped. Your workout is unaffected, and you can still log a warm-up set.",
            style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(
            onClick = { onProgress(progress.resume()) },
            enabled = enabled,
            modifier = Modifier.heightIn(min = CoachSpace.Touch),
        ) {
            Text("Show preparation again")
        }
        return
    }
    Text(plan.purpose, style = MaterialTheme.typography.bodyMedium)
    if (plan.additionalSeconds > 0)
        Text(
            "Extended takes about ${PreparationText.minutes(plan.additionalSeconds)} more than the time this workout sets aside.",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
    for (item in plan.items) {
        HorizontalDivider()
        val sets = item.warmUpSets
        if (sets != null) WarmUpItem(item, sets, recorded, unit, enabled, onGuide, onUseWarmUpStep)
        else ChecklistItem(item, progress, onProgress, enabled, onGuide)
    }
    if (plan.items.isEmpty())
        Text(
            "Nothing extra is suggested for this workout.",
            style = MaterialTheme.typography.bodyMedium,
        )
    // Shared warm-up notes appear once, not under every exercise.
    plan.items
        .firstNotNullOfOrNull { it.warmUpSets?.let(PreparationText::assumedIncrements) }
        ?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    if (onUseWarmUpStep != null && plan.items.any { it.warmUpSets?.steps?.isNotEmpty() == true })
        Text(
            "Use fills the set form as a warm-up set; it is recorded only when you save it.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    for (note in plan.notes) Text(
        note,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    TextButton(
        onClick = { onProgress(progress.skip()) },
        enabled = enabled,
        modifier = Modifier.heightIn(min = CoachSpace.Touch),
    ) {
        Text("Skip preparation")
    }
}

@Composable
private fun ChecklistItem(
    item: PreparationItem,
    progress: PreparationProgress,
    onProgress: (PreparationProgress) -> Unit,
    enabled: Boolean,
    onGuide: ((String) -> Unit)?,
) {
    val done = item.id in progress.completedItems
    val adjusted = progress.adjustments[item.id]
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = CoachSpace.Touch)
            .toggleable(
                value = done,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = {
                    onProgress(if (it) progress.complete(item.id) else progress.undo(item.id))
                },
            )
            .semantics(mergeDescendants = true) {
                contentDescription = PreparationText.itemDescription(item, progress, emptySet())
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Checkbox(checked = done, onCheckedChange = null, enabled = enabled)
        Column(Modifier.weight(1f)) {
            Text(PreparationText.title(item, progress), style = MaterialTheme.typography.titleSmall)
            Text(
                PreparationText.dose(item.dose, adjusted) + if (done) " · Done" else "",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                item.purpose,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PreparationText.association(item.association)?.let {
                Text(it, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Tiny),
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Tiny),
    ) {
        if (PreparationText.adjustable(item.dose)) {
            val value = PreparationText.doseValue(item.dose, adjusted) ?: 0
            val step = PreparationText.adjustStep(item.dose)
            TextButton(
                onClick = { onProgress(progress.adjust(item.id, value - step)) },
                enabled = enabled && value - step >= 1,
                modifier =
                    Modifier.heightIn(min = CoachSpace.Touch).semantics {
                        contentDescription = "Less for ${item.title}"
                    },
            ) {
                Text("−")
            }
            TextButton(
                onClick = { onProgress(progress.adjust(item.id, value + step)) },
                enabled = enabled && value + step <= 600,
                modifier =
                    Modifier.heightIn(min = CoachSpace.Touch).semantics {
                        contentDescription = "More for ${item.title}"
                    },
            ) {
                Text("+")
            }
        }
        val guide = PreparationText.guideId(item, progress)
        if (guide != null && onGuide != null)
            TextButton(
                onClick = { onGuide(guide) },
                modifier = Modifier.heightIn(min = CoachSpace.Touch),
            ) {
                Text("Guide")
            }
        PreparationText.nextAlternative(item, progress)?.let { next ->
            TextButton(
                onClick = { onProgress(progress.replace(item.id, next)) },
                enabled = enabled,
                modifier =
                    Modifier.heightIn(min = CoachSpace.Touch).semantics {
                        contentDescription = "Swap ${PreparationText.title(item, progress)}"
                    },
            ) {
                Text("Swap")
            }
        }
    }
}

@Composable
private fun WarmUpItem(
    item: PreparationItem,
    sets: WarmUpSets,
    recorded: Set<String>,
    unit: MassUnit,
    enabled: Boolean,
    onGuide: ((String) -> Unit)?,
    onUseWarmUpStep: ((WarmUpSets, WarmUpStep) -> Unit)?,
) {
    val logged = sets.exerciseId in recorded
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(CoachSpace.Tiny)) {
        Text(
            "Warm-up sets · ${item.title}",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            if (logged) "Warm-up set recorded" else "No warm-up set recorded yet",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            PreparationText.basis(sets),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        sets.steps.forEachIndexed { index, step ->
            val text = PreparationText.step(sets, step, unit)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(text, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        PreparationText.rest(sets.rest[index]),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (onUseWarmUpStep != null)
                    TextButton(
                        onClick = { onUseWarmUpStep(sets, step) },
                        enabled = enabled,
                        modifier =
                            Modifier.heightIn(min = CoachSpace.Touch).semantics {
                                contentDescription =
                                    "Fill the set form with warm-up step ${index + 1}: $text"
                            },
                    ) {
                        Text("Use")
                    }
            }
        }
        if (onGuide != null)
            TextButton(
                onClick = { onGuide(sets.exerciseId) },
                modifier = Modifier.heightIn(min = CoachSpace.Touch),
            ) {
                Text("Guide")
            }
    }
}

/** Optional running preparation for one planned run, keyed by the workout ID. */
@Composable
fun RunningPreparationPanel(
    coordinator: org.racedaydreams.coach.application.PreparationSettingsCoordinator,
    workout: org.racedaydreams.domain.PlannedWorkout,
    raceDistanceKm: Double?,
    activities: List<org.racedaydreams.domain.activity.ActivityRecord>,
    strengthSessions: List<org.racedaydreams.domain.strength.StrengthSession>,
    modifier: Modifier = Modifier,
    onGuide: ((String) -> Unit)? = null,
) =
    RunningPreparationPanel(
        coordinator,
        workout.id(),
        RunningPreparationContext.of(workout, raceDistanceKm),
        activities,
        strengthSessions,
        modifier,
        onGuide,
        excludeWorkoutId = workout.id(),
    )

/**
 * Optional running preparation (0.26 Part 9E). The context comes from recorded history
 * ([RunningPreparationSignals]); the only choice offered is indoor or treadmill, which removes
 * travelling drills. Progress is kept for [workoutKey] only and never records mileage, completes a
 * run or links anything to it.
 */
@Composable
fun RunningPreparationPanel(
    coordinator: org.racedaydreams.coach.application.PreparationSettingsCoordinator,
    workoutKey: String,
    base: RunningPreparationContext,
    activities: List<org.racedaydreams.domain.activity.ActivityRecord>,
    strengthSessions: List<org.racedaydreams.domain.strength.StrengthSession>,
    modifier: Modifier = Modifier,
    onGuide: ((String) -> Unit)? = null,
    excludeWorkoutId: String? = null,
) {
    val key = workoutKey
    var indoor by
        rememberSaveable(key) {
            mutableStateOf(RunningPreparationSignals.lastRunIndoor(activities))
        }
    var loaded by
        remember(key) { mutableStateOf<Pair<PreparationPreference, PreparationProgress>?>(null) }
    LaunchedEffect(key) { loaded = coordinator.load(key) }
    val options by
        produceState<PreparationOptions?>(null, key, base, indoor, activities, strengthSessions) {
            value =
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                    RunningPreparation.options(
                        RunningPreparationSignals.context(
                            base,
                            activities,
                            strengthSessions,
                            coordinator.now(),
                            indoor,
                            excludeWorkoutId,
                        )
                    )
                }
        }
    val current = loaded ?: return
    PreparationSection(
        options = options,
        preference = current.first,
        progress = current.second,
        onProgress = {
            loaded = current.first to it
            coordinator.save(it)
        },
        tile = Tile.Planned,
        modifier = modifier,
        onGuide = onGuide,
    ) {
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(
                    value = indoor,
                    role = androidx.compose.ui.semantics.Role.Switch,
                    onValueChange = { indoor = it },
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Indoor or treadmill run",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Switch(checked = indoor, onCheckedChange = null)
        }
    }
}
