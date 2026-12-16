package org.racedaydreams.widgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.AtomicFile
import android.view.View
import android.widget.RemoteViews
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import org.racedaydreams.R
import org.racedaydreams.coach.CoachActivity
import org.racedaydreams.coach.CoachUiState
import org.racedaydreams.coach.widgets.TrainingWidget
import org.racedaydreams.coach.widgets.TrainingWidget.Card
import org.racedaydreams.coach.widgets.TrainingWidget.Day
import org.racedaydreams.coach.widgets.TrainingWidget.Destination
import org.racedaydreams.coach.widgets.TrainingWidget.Discipline
import org.racedaydreams.coach.widgets.TrainingWidget.Status
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics

class SmallTrainingWidget : TrainingWidgetProvider()

class MediumTrainingWidget : TrainingWidgetProvider()

abstract class TrainingWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        // Widget callbacks may arrive after process death. This worker reads the tiny cache only.
        val pending = goAsync()
        TrainingWidgets.worker.execute {
            try {
                TrainingWidgets.refresh(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }
}

object TrainingWidgets {
    internal val worker = Executors.newSingleThreadExecutor { Thread(it, "training-widget") }
    private const val OPEN_ACTION = "org.racedaydreams.widget.OPEN"
    const val ROLLOVER_ACTION = "org.racedaydreams.widget.ROLLOVER"
    private val fileLock = Any()
    private val sources = arrayOf(SmallTrainingWidget::class.java, MediumTrainingWidget::class.java)

    /** Called from the Activity's ViewModel scope. UI-only state changes need no projection. */
    suspend fun observe(context: Context, states: Flow<CoachUiState>) {
        var previous: CoachUiState? = null
        var previousDay: Long? = null
        var previousZone: String? = null
        states.collect { current ->
            if (current.loading) return@collect
            val zone = TimeZone.currentSystemDefault()
            val day = TrainingWidget.today(zone)
            if (
                previousDay == day &&
                    previousZone == zone.id &&
                    previous?.let { TrainingWidget.sameEvidence(it, current) } == true
            )
                return@collect
            val written =
                withContext(Dispatchers.IO) {
                    try {
                        val snapshot = TrainingWidget.build(current, day, zone.id)
                        val bytes = snapshot.encode().encodeToByteArray()
                        require(bytes.size <= TrainingWidget.MAX_BYTES)
                        val changed =
                            synchronized(fileLock) {
                                val file = cache(context)
                                if (
                                    runCatching { readBytes(file) }
                                        .getOrNull()
                                        ?.contentEquals(bytes) == true
                                )
                                    false
                                else {
                                    val stream = file.startWrite()
                                    try {
                                        stream.write(bytes)
                                        file.finishWrite(stream)
                                    } catch (failure: Exception) {
                                        file.failWrite(stream)
                                        throw failure
                                    }
                                    true
                                }
                            }
                        if (changed) {
                            Diagnostics.record(
                                DiagnosticSubsystem.WIDGETS,
                                "snapshot_publish",
                                DiagnosticOutcome.COMPLETED,
                            )
                            refresh(context)
                        }
                        true
                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        failure("snapshot_publish", "project_or_write")
                        runCatching { synchronized(fileLock) { cache(context).delete() } }
                        refresh(context)
                        false
                    }
                }
            if (written) {
                previous = current
                previousDay = day
                previousZone = zone.id
            }
        }
    }

    private fun cache(context: Context) =
        AtomicFile(File(context.noBackupFilesDir, TrainingWidget.FILE_NAME))

    private fun readBytes(file: AtomicFile): ByteArray? =
        try {
            file.openRead().use { input ->
                val buffer = ByteArray(TrainingWidget.MAX_BYTES + 1)
                var length = 0
                while (length < buffer.size) {
                    val count = input.read(buffer, length, buffer.size - length)
                    if (count < 0) break
                    length += count
                }
                require(length <= TrainingWidget.MAX_BYTES)
                buffer.copyOf(length)
            }
        } catch (_: java.io.FileNotFoundException) {
            null
        }

    internal fun refresh(context: Context) =
        synchronized(fileLock) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val instances = sources.map { manager.getAppWidgetIds(ComponentName(context, it)) }
                val hasWidgets = instances.any { it.isNotEmpty() }
                val zone = TimeZone.currentSystemDefault()
                val today = TrainingWidget.today(zone)
                val day =
                    if (hasWidgets) {
                        try {
                            val snapshot = readBytes(cache(context))
                            snapshot
                                ?.decodeToString()
                                ?.let(TrainingWidget::decode)
                                ?.day(today, zone.id)
                        } catch (_: Exception) {
                            failure("snapshot_read", "parse")
                            null
                        } ?: Day(today, Status.UNAVAILABLE)
                    } else Day(today, Status.UNAVAILABLE)
                instances.forEachIndexed { index, ids ->
                    ids.forEach { id ->
                        val options = manager.getAppWidgetOptions(id)
                        val medium = index == 1 && isWide(options)
                        manager.updateAppWidget(id, render(context, day, medium))
                    }
                }
                scheduleRollover(context, day.status != Status.UNAVAILABLE && hasWidgets)
            } catch (_: Exception) {
                failure("widget_refresh", "launcher")
            }
        }

    private fun isWide(options: Bundle): Boolean =
        options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250) >= 244

    private fun scheduleRollover(context: Context, enabled: Boolean) {
        val intent = Intent(context, SmallTrainingWidget::class.java).setAction(ROLLOVER_ACTION)
        val pending = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        val alarm = context.getSystemService(AlarmManager::class.java)
        if (!enabled) {
            alarm.cancel(pending)
            return
        }
        val zone = ZoneId.systemDefault()
        val midnight = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        alarm.set(AlarmManager.RTC, midnight, pending)
    }

    internal fun render(context: Context, day: Day, medium: Boolean): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.training_widget)
        val cards = day.cards.take(if (medium) 2 else 1)
        val contextLine =
            when {
                day.status == Status.REST -> "Rest day"
                day.status == Status.COMPLETE -> "Done today"
                else -> ""
            }
        views.setTextViewText(R.id.widget_context, contextLine)
        views.setViewVisibility(
            R.id.widget_context,
            if (contextLine.isEmpty()) View.GONE else View.VISIBLE,
        )
        views.removeAllViews(R.id.widget_cards)
        if (cards.isEmpty()) {
            val empty = RemoteViews(context.packageName, R.layout.training_widget_empty)
            empty.setTextViewText(R.id.widget_title, day.status.title)
            empty.setTextViewText(R.id.widget_detail, day.status.detail)
            empty.setOnClickPendingIntent(R.id.widget_entry, open(context, Destination(null)))
            views.addView(R.id.widget_cards, empty)
        } else {
            cards.forEach { card ->
                views.addView(R.id.widget_cards, cardView(context, card, single = cards.size == 1))
            }
        }
        views.setOnClickPendingIntent(R.id.widget_brand, open(context, Destination(null)))
        return views
    }

    private fun cardView(context: Context, card: Card, single: Boolean): RemoteViews =
        RemoteViews(context.packageName, R.layout.training_widget_card).apply {
            val label = "${card.discipline.title} · ${card.day}"
            textOrHide(
                R.id.widget_running_label,
                label.takeIf { card.discipline == Discipline.RUNNING }.orEmpty(),
            )
            textOrHide(
                R.id.widget_strength_label,
                label.takeIf { card.discipline == Discipline.STRENGTH }.orEmpty(),
            )
            textOrHide(
                R.id.widget_other_label,
                label.takeIf { card.discipline == Discipline.BOULDERING }.orEmpty(),
            )
            setTextViewText(R.id.widget_title, card.title)
            textOrHide(
                R.id.widget_signature_label,
                if (card.signature != null) "Signature exercise" else "",
            )
            textOrHide(R.id.widget_signature, card.signature.orEmpty())
            textOrHide(R.id.widget_principal, card.principal)
            textOrHide(R.id.widget_detail, card.detail.takeIf { single }.orEmpty())
            setContentDescription(
                R.id.widget_entry,
                listOfNotNull(
                        card.discipline.title,
                        card.day,
                        card.title,
                        card.signature?.let { "Signature exercise, $it" },
                        card.principal.takeIf(String::isNotBlank),
                        card.detail.takeIf { single && it.isNotBlank() },
                    )
                    .joinToString(". "),
            )
            setOnClickPendingIntent(R.id.widget_entry, open(context, card.destination()))
        }

    private fun RemoteViews.textOrHide(id: Int, text: String) {
        setTextViewText(id, text)
        setViewVisibility(id, if (text.isBlank()) View.GONE else View.VISIBLE)
    }

    private fun open(context: Context, target: Destination): PendingIntent {
        val data =
            Uri.Builder()
                .scheme("rdd")
                .authority("training-widget")
                .apply {
                    target.discipline?.let { appendQueryParameter("discipline", it.name) }
                    target.id?.let { appendQueryParameter("activity", it) }
                }
                .build()
        val intent =
            Intent(context, CoachActivity::class.java)
                .setAction(OPEN_ACTION)
                .setData(data)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    fun consume(intent: Intent): Destination? {
        val data = intent.data ?: return null
        if (
            intent.action != OPEN_ACTION ||
                data.scheme != "rdd" ||
                data.authority != "training-widget" ||
                !data.isHierarchical ||
                data.path.orEmpty().isNotEmpty()
        )
            return null
        val discipline =
            data.getQueryParameter("discipline")?.let { value ->
                Discipline.entries.firstOrNull { it.name == value }
            }
        val id =
            data.getQueryParameter("activity")?.takeIf {
                discipline != null && it.isNotBlank() && it.length <= 256
            }
        return Destination(discipline, id)
    }

    private fun failure(operation: String, stage: String) =
        Diagnostics.record(
            DiagnosticSubsystem.WIDGETS,
            operation,
            DiagnosticOutcome.FAILED,
            stage = stage,
        )
}
