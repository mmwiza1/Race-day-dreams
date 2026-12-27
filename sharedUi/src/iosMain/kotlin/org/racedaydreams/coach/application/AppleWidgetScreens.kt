package org.racedaydreams.coach.application

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitInteropInteractionMode
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.datetime.TimeZone
import org.racedaydreams.coach.*
import org.racedaydreams.coach.widgets.*
import platform.Foundation.NSUUID
import platform.UIKit.UIView

/** Draws a widget with the extension's own SwiftUI views, for Settings. */
interface AppleWidgetPreview {
    /** [setup] uses the snapshot's format; [page] is null when the setup decides. */
    fun view(snapshot: String, setup: String, today: Int, wide: Boolean, page: String?): UIView
}

private var previews: AppleWidgetPreview? = null

fun installAppleWidgetPreview(bridge: AppleWidgetPreview) {
    previews = bridge
}

/** Settings → Widgets. iOS shows no list of placed widgets, so setups are named instead. */
@Composable
internal fun AppleWidgetSettings(
    state: CoachUiState,
    edit: (String?) -> Unit,
    restore: () -> Unit,
) = CoachPage {
    val today = TrainingWidget.today()
    val snapshot =
        remember(state) { WidgetSnapshot.build(state, today, TimeZone.currentSystemDefault().id) }
    var confirm by remember { mutableStateOf(false) }
    if (!appleWidgetInstalled())
        Panel {
            Text("This installation has no widgets", style = MaterialTheme.typography.titleMedium)
            Text(
                "They are in the separate widget version of the app. What you save here is kept and is in your backups."
            )
        }
    WidgetPreviewFrame {
        NativeWidgetPreview(
            WidgetPreview(
                snapshot,
                snapshot.days.first(),
                state.widgetSetups.standard,
                WidgetSize.MEDIUM,
                null,
            )
        )
    }
    ActionGroup("Standard setup") {
        ActionRow(
            state.widgetSetups.standard.summary(),
            "New widgets start like this",
            tag = "widget-standard",
        ) {
            edit(null)
        }
    }
    ActionGroup("Your setups") {
        state.widgetSetups.named.forEach { named ->
            ActionRow(named.name, named.setup.summary()) { edit(named.id) }
        }
        if (state.widgetSetups.named.size < WidgetSetups.MAX_NAMED)
            ActionRow(
                "Add a setup",
                "For a second Training widget, or one race",
                tag = "widget-add",
            ) {
                edit("")
            }
        else Text("You have ${WidgetSetups.MAX_NAMED} setups, the most you can keep.")
    }
    Panel {
        Text("Put it on your Home Screen", style = MaterialTheme.typography.titleMedium)
        Text(
            "1. Hold an empty part of the Home Screen and add a Race Day Dreams widget.\n" +
                "2. For Training, hold the widget, choose Edit Widget and pick a setup. This needs iOS 17 or later."
        )
    }
    TextButton({ confirm = true }, Modifier.heightIn(min = 48.dp)) {
        Text("Restore standard settings")
    }
    if (confirm)
        DestructiveConfirmation(
            title = "Restore standard settings?",
            message = "The standard setup goes back to Smart and Stride. Your named setups stay.",
            confirm = "Restore",
            cancel = "Cancel",
            onConfirm = {
                confirm = false
                restore()
            },
            onCancel = { confirm = false },
        ) {}
}

/** [id] is null for the standard setup and empty for a new one. */
@Composable
internal fun AppleWidgetEditor(
    state: CoachUiState,
    id: String?,
    save: (WidgetSetups, () -> Unit) -> Unit,
    back: () -> Unit,
) = CoachPage {
    val today = TrainingWidget.today()
    val snapshot =
        remember(state) { WidgetSnapshot.build(state, today, TimeZone.currentSystemDefault().id) }
    val setups = state.widgetSetups
    val existing = setups.named.firstOrNull { it.id == id }
    var confirm by remember { mutableStateOf(false) }
    WidgetSetupEditor(
        WidgetEdit(existing?.setup ?: setups.standard, existing?.name.orEmpty()),
        snapshot,
        today,
        WidgetSize.MEDIUM,
        { NativeWidgetPreview(it) },
        onSave = { edit ->
            val next =
                if (id == null) setups.copy(standard = edit.setup)
                else if (existing == null)
                    setups.copy(
                        named =
                            setups.named +
                                WidgetSetups.Named(NSUUID().UUIDString, edit.name, edit.setup)
                    )
                else
                    setups.copy(
                        named =
                            setups.named.map {
                                if (it.id == id) it.copy(name = edit.name, setup = edit.setup)
                                else it
                            }
                    )
            save(next, back)
        },
        onCancel = back,
        named = id != null,
        arrows =
            platform.UIKit.UIDevice.currentDevice.systemVersion.substringBefore('.').toInt() >= 17,
        onDelete = if (existing == null) null else ({ confirm = true }),
    )
    if (confirm)
        DestructiveConfirmation(
            title = "Delete ${existing?.name}?",
            message = "Widgets that use it go back to the standard setup.",
            confirm = "Delete",
            cancel = "Keep",
            onConfirm = {
                confirm = false
                save(setups.copy(named = setups.named.filter { it.id != id }), back)
            },
            onCancel = { confirm = false },
        ) {}
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun NativeWidgetPreview(preview: WidgetPreview) {
    val bridge = previews
    val spoken =
        remember(preview) {
            val shown =
                WidgetRules.show(
                    preview.snapshot,
                    preview.day,
                    preview.setup,
                    preview.size != WidgetSize.SMALL,
                    0,
                    12 * 60,
                    pinned = preview.page,
                )
            "Preview. " + shown.scene.spoken(preview.day.date)
        }
    if (bridge == null) {
        Text(spoken)
        return
    }
    // Apple's own sizes: small 158 x 158, medium 338 x 158 and large 338 x 354 points.
    BoxWithConstraints(contentAlignment = androidx.compose.ui.Alignment.Center) {
        val small = preview.size == WidgetSize.SMALL
        val width = minOf(if (small) 158f else 338f, maxWidth.value)
        val height = if (preview.size == WidgetSize.LARGE) 354 else 158
        key(preview, width) {
            val view = remember {
                bridge.view(
                    preview.snapshot
                        .copy(
                            days =
                                preview.snapshot.days.map {
                                    if (it.date == preview.day.date) preview.day else it
                                }
                        )
                        .encode(),
                    preview.setup.encode().toString(),
                    preview.day.date.toInt(),
                    !small,
                    preview.page?.name,
                )
            }
            UIKitView(
                factory = { view },
                modifier =
                    Modifier.size(width.dp, height.dp).semantics { contentDescription = spoken },
                properties =
                    UIKitInteropProperties(
                        interactionMode = null as UIKitInteropInteractionMode?,
                        isNativeAccessibilityEnabled = false,
                    ),
            )
        }
    }
}
