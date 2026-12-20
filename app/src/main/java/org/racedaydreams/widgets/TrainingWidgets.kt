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
import android.text.SpannableString
import android.text.Spanned
import android.text.style.TypefaceSpan
import android.util.AtomicFile
import android.util.TypedValue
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
    @Volatile private var needsPublication = false
    private val sources = arrayOf(SmallTrainingWidget::class.java, MediumTrainingWidget::class.java)

    @JvmStatic
    fun refreshAppearance(context: Context) {
        worker.execute { refresh(context.applicationContext) }
    }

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
                !needsPublication &&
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
                                val unchanged =
                                    runCatching { readBytes(file) }
                                        .getOrNull()
                                        ?.contentEquals(bytes) == true
                                if (!unchanged) {
                                    val stream = file.startWrite()
                                    try {
                                        stream.write(bytes)
                                        file.finishWrite(stream)
                                    } catch (failure: Exception) {
                                        file.failWrite(stream)
                                        throw failure
                                    }
                                }
                                needsPublication = false
                                !unchanged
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
                if (hasWidgets) needsPublication = day.status == Status.UNAVAILABLE
                instances.forEachIndexed { index, ids ->
                    ids.forEach { id ->
                        val options = manager.getAppWidgetOptions(id)
                        val medium = index == 1 && isWide(options)
                        val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
                        manager.updateAppWidget(id, render(context, day, medium, heightDp))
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

    internal fun render(context: Context, day: Day, medium: Boolean, heightDp: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.training_widget)
        val cards = day.cards.take(if (medium) 2 else 1)
        val largeText = context.resources.configuration.fontScale >= 1.5f
        val restricted = heightDp in 1..149
        views.setViewVisibility(
            R.id.widget_footer,
            if (largeText || restricted) View.GONE else View.VISIBLE,
        )
        views.capTextSize(context, R.id.widget_brand, 10f, 11f)
        val contextLine =
            when (day.status) {
                Status.REST -> "Rest day"
                Status.COMPLETE -> "Done today"
                Status.PARTIAL -> "Partly done today"
                else -> ""
            }
        views.textOrHide(R.id.widget_status, if (cards.isEmpty()) "" else contextLine)
        views.capTextSize(context, R.id.widget_status, 22f, 24f)
        views.removeAllViews(R.id.widget_cards)
        if (cards.isEmpty()) {
            val empty = RemoteViews(context.packageName, R.layout.training_widget_empty)
            val title =
                if (medium) day.status.title
                else
                    when (day.status) {
                        Status.COMPLETE -> "Training done"
                        Status.PARTIAL -> "Partly done"
                        Status.NO_PLAN -> "No programme"
                        Status.NO_UPCOMING -> "No sessions scheduled"
                        Status.ONBOARDING -> "Set up training"
                        Status.UNAVAILABLE -> "Open to refresh"
                        else -> day.status.title
                    }
            val detail =
                if (medium) day.status.detail
                else
                    when (day.status) {
                        Status.NO_UPCOMING -> "Open your training plan."
                        Status.NO_PLAN -> "Set up a plan in the app."
                        Status.ONBOARDING -> "Open the app to get started."
                        Status.UNAVAILABLE -> day.status.title
                        else -> day.status.detail
                    }
            empty.setTextViewText(R.id.widget_title, title)
            empty.textOrHide(R.id.widget_detail, if (restricted || largeText) "" else detail)
            empty.capTextSize(
                context,
                R.id.widget_title,
                if (medium) 20f else 18f,
                if (medium) 22f else 20f,
            )
            empty.capTextSize(context, R.id.widget_detail, 12f, 16f)
            empty.setOnClickPendingIntent(R.id.widget_entry, open(context, Destination(null)))
            views.addView(R.id.widget_cards, empty)
        } else {
            cards.forEach { card ->
                views.addView(
                    R.id.widget_cards,
                    cardView(
                        context,
                        card,
                        wide = medium && cards.size == 1,
                        largeText = largeText,
                        restricted = restricted,
                        showContext = medium && (heightDp == 0 || heightDp >= 174),
                        status = contextLine,
                    ),
                )
            }
        }
        return views
    }

    private fun cardView(
        context: Context,
        card: Card,
        wide: Boolean,
        largeText: Boolean,
        restricted: Boolean,
        showContext: Boolean,
        status: String,
    ): RemoteViews {
        val surface =
            when (card.discipline) {
                Discipline.RUNNING -> Palette.RUN
                Discipline.STRENGTH -> Palette.GYM
                Discipline.BOULDERING -> Palette.IDLE
            }
        val layout = if (wide) R.layout.training_widget_wide else R.layout.training_widget_card
        return RemoteViews(context.packageName, layout).apply {
            setInt(R.id.widget_entry, "setBackgroundResource", surface.background)
            setImageViewResource(R.id.widget_mark, surface.mark)
            setImageViewResource(R.id.widget_trace, surface.trace)
            val accent = context.getColor(surface.accent)
            val text = context.getColor(surface.text)
            listOf(R.id.widget_day, R.id.widget_signature_label, R.id.widget_principal).forEach {
                setTextColor(it, accent)
            }
            listOf(R.id.widget_title, R.id.widget_workout_context, R.id.widget_detail).forEach {
                setTextColor(it, text)
            }
            if (restricted) {
                val density = context.resources.displayMetrics.density
                val horizontal = (6 * density).toInt()
                val vertical = (4 * density).toInt()
                setViewPadding(R.id.widget_inner, horizontal, vertical, horizontal, vertical)
                setViewVisibility(R.id.widget_trace, View.GONE)
                setViewVisibility(R.id.widget_mark, View.GONE)
            }
            val followUp = status.isNotBlank()
            val separator = if (wide || restricted || showContext) " · " else "\n"
            val heading =
                if (followUp) "${card.day}$separator${card.discipline.title}"
                else "${card.discipline.title}$separator${card.day}"
            val signature = card.signature?.takeIf(String::isNotBlank)
            val title =
                if (signature != null && restricted) {
                    SpannableString(signature).apply {
                        setSpan(
                            TypefaceSpan("sans-serif-condensed"),
                            0,
                            length,
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                        )
                    }
                } else signature ?: card.title
            setTextViewText(R.id.widget_day, heading)
            setTextViewText(R.id.widget_title, title)
            val showSignatureContext = signature != null && !restricted && !largeText
            val combinedContext = !wide && showContext
            textOrHide(
                R.id.widget_signature_label,
                when {
                    !showSignatureContext -> ""
                    combinedContext -> "Signature · ${card.title}"
                    else -> "Signature exercise"
                },
            )
            textOrHide(
                R.id.widget_workout_context,
                if (showSignatureContext && !combinedContext) card.title else "",
            )
            textOrHide(R.id.widget_principal, card.principal)
            textOrHide(
                R.id.widget_detail,
                when {
                    restricted || largeText -> ""
                    wide || (signature != null && showContext) -> card.detail
                    signature == null && !followUp -> card.detail
                    else -> ""
                },
            )
            capTextSize(
                context,
                R.id.widget_day,
                if (restricted) 9f else if (wide) 11f else 10f,
                if (restricted) 10f else 13f,
            )
            if (signature != null) {
                val nameSize = if (restricted) 15f else if (wide) 21f else 19f
                val nameLimit = if (restricted) 16f else if (wide) 23f else 21f
                capTextSize(context, R.id.widget_title, nameSize, nameLimit)
                capTextSize(
                    context,
                    R.id.widget_principal,
                    if (restricted) 13f else 15f,
                    if (restricted) 14f else 17f,
                )
            } else {
                capTextSize(context, R.id.widget_title, if (wide && !followUp) 20f else 16f, 21f)
                when {
                    followUp -> capTextSize(context, R.id.widget_principal, 16f, 19f)
                    wide -> capTextSize(context, R.id.widget_principal, 26f, 29f)
                    else -> capTextSize(context, R.id.widget_principal, 25f, 27f)
                }
            }
            capTextSize(context, R.id.widget_signature_label, 10f, 12f)
            capTextSize(context, R.id.widget_workout_context, 11f, 13f)
            capTextSize(context, R.id.widget_detail, 11f, 14f)
            setContentDescription(
                R.id.widget_entry,
                listOfNotNull(
                        status.takeIf(String::isNotBlank),
                        card.discipline.title,
                        card.day,
                        signature?.let { "Signature exercise, $it" },
                        card.principal.takeIf(String::isNotBlank),
                        card.title,
                        card.detail.takeIf(String::isNotBlank),
                    )
                    .joinToString(". "),
            )
            setOnClickPendingIntent(R.id.widget_entry, open(context, card.destination()))
        }
    }

    private fun RemoteViews.capTextSize(context: Context, id: Int, sizeSp: Float, maxDp: Float) {
        val metrics = context.resources.displayMetrics
        val scaled = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sizeSp, metrics)
        val limit = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, maxDp, metrics)
        setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_PX, scaled.coerceAtMost(limit))
    }

    private enum class Palette(
        val background: Int,
        val mark: Int,
        val trace: Int,
        val accent: Int,
        val text: Int,
    ) {
        RUN(
            R.drawable.training_widget_run,
            R.drawable.training_widget_run_mark,
            R.drawable.training_widget_run_trace,
            R.color.widget_run_accent,
            R.color.widget_run_type,
        ),
        GYM(
            R.drawable.training_widget_gym,
            R.drawable.training_widget_gym_mark,
            R.drawable.training_widget_gym_trace,
            R.color.widget_gym_accent,
            R.color.widget_gym_type,
        ),
        IDLE(
            R.drawable.training_widget_idle,
            R.drawable.training_widget_idle_mark,
            R.drawable.training_widget_idle_trace,
            R.color.widget_idle_accent,
            R.color.widget_idle_type,
        ),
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
