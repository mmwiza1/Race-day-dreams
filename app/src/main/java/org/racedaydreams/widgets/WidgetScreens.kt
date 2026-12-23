package org.racedaydreams.widgets

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import org.racedaydreams.coach.*
import org.racedaydreams.coach.widgets.*

/** Settings → Widgets. The placed widgets are read again each time the screen comes back. */
@Composable
internal fun WidgetSettingsScreen(
    state: CoachUiState,
    editStandard: () -> Unit,
    edit: (Int) -> Unit,
    restoreStandard: () -> Unit,
) {
    val context = LocalContext.current
    var visits by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        visits++
        onPauseOrDispose {}
    }
    val placed by
        produceState(emptyList<Pair<PlacedWidget, WidgetSetup>>(), visits, state.widgetSetups) {
            value =
                withContext(TrainingWidgets.worker.asCoroutineDispatcher()) {
                    TrainingWidgets.placedSetups(context.applicationContext)
                }
        }
    var confirm by rememberSaveable { mutableStateOf(false) }
    val today = TrainingWidget.today()
    val snapshot = remember(state) { snapshot(state, today) }
    CoachPage {
        CoachHeading("Widgets")
        WidgetPreviewFrame {
            AndroidWidgetPreview(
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
                onClick = editStandard,
            )
        }
        ActionGroup("On your home screen") {
            if (placed.isEmpty())
                Text("No widgets yet.", Modifier.padding(CoachSpace.Inset))
            placed.forEach { (widget, setup) ->
                ActionRow(
                    stringResource(widget.kind.title),
                    "${WidgetSize.of(widget.width, widget.height).label} · ${setup.summary()}",
                ) {
                    edit(widget.id)
                }
            }
        }
        if (AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported)
            ActionGroup("Add a widget") {
                WidgetKind.entries
                    .filter { it != WidgetKind.SMALL }
                    .forEach { kind ->
                        ActionRow(stringResource(kind.title), kind.about()) {
                            AppWidgetManager.getInstance(context)
                                .requestPinAppWidget(
                                    ComponentName(context, kind.provider),
                                    null,
                                    null,
                                )
                        }
                    }
            }
        else
            Text("To add a widget, hold an empty part of your home screen and choose Widgets.")
        TextButton({ confirm = true }, Modifier.heightIn(min = 48.dp)) {
            Text("Restore standard settings")
        }
    }
    if (confirm)
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Restore standard settings?") },
            text = {
                Text(
                    "The standard setup goes back to Smart and Stride. Widgets you have changed yourself stay as they are."
                )
            },
            confirmButton = {
                TextButton({
                    confirm = false
                    restoreStandard()
                }) {
                    Text("Restore")
                }
            },
            dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } },
        )
}

@Composable
private fun WidgetKind.about(): String {
    val info =
        when (this) {
            WidgetKind.DYNAMIC -> org.racedaydreams.R.string.widget_dynamic_description
            WidgetKind.RACE -> org.racedaydreams.R.string.widget_race_description
            WidgetKind.WEEK -> org.racedaydreams.R.string.widget_week_description
            WidgetKind.PLAN -> org.racedaydreams.R.string.widget_plan_description
            WidgetKind.CLIMB -> org.racedaydreams.R.string.widget_climb_description
            else -> org.racedaydreams.R.string.widget_description
        }
    return stringResource(info)
}

internal fun snapshot(state: CoachUiState, today: Long): WidgetSnapshot =
    WidgetSnapshot.build(state, today, TimeZone.currentSystemDefault().id)

@Composable
internal fun StandardWidgetScreen(
    state: CoachUiState,
    save: (WidgetSetup) -> Unit,
    back: () -> Unit,
) {
    val today = TrainingWidget.today()
    val snapshot = remember(state) { snapshot(state, today) }
    CoachPage {
        CoachHeading("Standard setup")
        WidgetSetupEditor(
            WidgetEdit(state.widgetSetups.standard),
            snapshot,
            today,
            WidgetSize.MEDIUM,
            { AndroidWidgetPreview(it) },
            { save(it.setup) },
            back,
        )
    }
}

/** One widget on this phone, from Settings or from the launcher's own edit control. */
@Composable
internal fun PlacedWidgetScreen(id: Int, close: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val loaded by
        produceState<TrainingWidgets.Editable?>(null, id) {
            value =
                withContext(TrainingWidgets.worker.asCoroutineDispatcher()) {
                    TrainingWidgets.editable(context, id)
                }
            if (value == null) close()
        }
    val current = loaded ?: return
    CoachPage {
        CoachHeading(stringResource(current.widget.kind.title))
        WidgetSetupEditor(
            WidgetEdit(current.setup, keep = current.keep),
            current.snapshot,
            current.day.date,
            WidgetSize.of(current.widget.width, current.widget.height),
            { AndroidWidgetPreview(it) },
            {
                TrainingWidgets.saveWidget(context, id, it.setup, it.keep, current.base)
                close()
            },
            close,
            placed = true,
            onUseStandard =
                if (current.changed) {
                    {
                        TrainingWidgets.saveWidget(context, id, current.base, null, current.base)
                        close()
                    }
                } else null,
        )
    }
}

/** The launcher's own views, drawn by the same code as the home screen. */
@Composable
internal fun AndroidWidgetPreview(preview: WidgetPreview) {
    val context = LocalContext.current
    BoxWithConstraints(contentAlignment = androidx.compose.ui.Alignment.Center) {
        val width = minOf(preview.size.width, maxWidth.value.toInt())
        val drawn =
            remember(preview, width, LocalConfiguration.current) {
                TrainingWidgets.preview(
                    context,
                    preview.snapshot,
                    preview.day,
                    preview.setup,
                    width,
                    preview.size.height,
                    preview.page,
                )
            }
        val spoken = "Preview. " + drawn.second.scene.spoken(preview.day.date)
        key(drawn.first) {
            AndroidView(
                { host ->
                    FrameLayout(host).also { frame ->
                        frame.addView(drawn.first.apply(host, frame))
                        frame.importantForAccessibility =
                            android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    }
                },
                Modifier.size(width.dp, preview.size.height.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .semantics { contentDescription = spoken },
            )
        }
    }
}

/**
 * Opened by the launcher: "Reconfigure" on a placed widget. Before Android 12 launchers also open it
 * while placing one; a new widget is ready as it is, so that is confirmed at once.
 */
class WidgetConfigureActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id =
            intent.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID,
            )
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        setResult(Activity.RESULT_CANCELED, result)
        val provider = AppWidgetManager.getInstance(this).getAppWidgetInfo(id)?.provider
        if (provider?.packageName != packageName) {
            finish()
            return
        }
        setResult(Activity.RESULT_OK, result)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && !WidgetStore(this).isKnown(id)) {
            TrainingWidgets.refreshAppearance(this)
            finish()
            return
        }
        enableEdgeToEdge()
        setContent {
            org.racedaydreams.coach.theme.RaceDayTheme {
                Surface(Modifier.fillMaxSize()) {
                    Box(Modifier.safeDrawingPadding()) { PlacedWidgetScreen(id, ::finish) }
                }
            }
        }
    }
}
