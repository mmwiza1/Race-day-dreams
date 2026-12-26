package org.racedaydreams.widgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.AtomicFile
import android.util.SizeF
import android.widget.RemoteViews
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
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
import org.racedaydreams.coach.widgets.TrainingWidget.Destination
import org.racedaydreams.coach.widgets.TrainingWidget.Discipline
import org.racedaydreams.coach.widgets.WidgetItem
import org.racedaydreams.coach.widgets.WidgetMode
import org.racedaydreams.coach.widgets.WidgetPage
import org.racedaydreams.coach.widgets.WidgetRules
import org.racedaydreams.coach.widgets.WidgetScene
import org.racedaydreams.coach.widgets.WidgetSetup
import org.racedaydreams.coach.widgets.WidgetSnapshot
import org.racedaydreams.coach.widgets.WidgetSport
import org.racedaydreams.domain.diagnostics.DiagnosticOutcome
import org.racedaydreams.domain.diagnostics.DiagnosticSubsystem
import org.racedaydreams.domain.diagnostics.Diagnostics

/** The first two keep their names: widgets placed before 0.31 stay and show Today. */
class SmallTrainingWidget : TrainingWidgetProvider()

class MediumTrainingWidget : TrainingWidgetProvider()

class RaceWidget : TrainingWidgetProvider()

class WeekWidget : TrainingWidgetProvider()

class WeekPlanWidget : TrainingWidgetProvider()

class BoulderingWidget : TrainingWidgetProvider()

class DynamicWidget : TrainingWidgetProvider()

/** The widgets in the phone's list. Each is the same widget with a different starting setup. */
enum class WidgetKind(
    val provider: Class<out TrainingWidgetProvider>,
    val title: Int,
    private val page: WidgetPage?,
) {
    DYNAMIC(DynamicWidget::class.java, R.string.widget_dynamic_name, null),
    SMALL(SmallTrainingWidget::class.java, R.string.widget_small_name, WidgetPage.DAY),
    MEDIUM(MediumTrainingWidget::class.java, R.string.widget_medium_name, WidgetPage.DAY),
    RACE(RaceWidget::class.java, R.string.widget_race_name, WidgetPage.RACE),
    WEEK(WeekWidget::class.java, R.string.widget_week_name, WidgetPage.RUN_WEEK),
    PLAN(WeekPlanWidget::class.java, R.string.widget_plan_name, WidgetPage.WEEK_PLAN),
    CLIMB(BoulderingWidget::class.java, R.string.widget_climb_name, WidgetPage.CLIMB_PROGRESS);

    /** What a new widget of this kind shows until it is changed. */
    internal fun base(snapshot: WidgetSnapshot?, day: WidgetSnapshot.Day?): WidgetSetup {
        val standard = snapshot?.setups?.standard ?: WidgetSetup.STANDARD
        val strengthOnly =
            this == WEEK &&
                day != null &&
                WidgetPage.RUN_WEEK !in day.pages &&
                WidgetPage.STRENGTH_WEEK in day.pages
        val shown = if (strengthOnly) WidgetPage.STRENGTH_WEEK else page ?: return standard
        return WidgetSetup.fixed(shown, standard)
    }
}

abstract class TrainingWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        // Widget callbacks may arrive after process death. This worker reads the small cache only.
        val pending = goAsync()
        val app = context.applicationContext
        TrainingWidgets.worker.execute {
            try {
                when (intent.action) {
                    TrainingWidgets.STEP_ACTION -> TrainingWidgets.step(app, intent.data)
                    AppWidgetManager.ACTION_APPWIDGET_RESTORED -> {
                        val old = intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_OLD_IDS)
                        val new = intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS)
                        if (old != null && new != null) WidgetStore(app).renumber(old, new)
                        TrainingWidgets.refresh(app)
                    }
                    else -> TrainingWidgets.refresh(app)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

/** A widget on this phone's home screen. */
data class PlacedWidget(val id: Int, val kind: WidgetKind, val width: Int, val height: Int)

object TrainingWidgets {
    internal val worker = Executors.newSingleThreadExecutor { Thread(it, "training-widget") }
    private const val OPEN_ACTION = "org.racedaydreams.widget.OPEN"
    const val ROLLOVER_ACTION = "org.racedaydreams.widget.ROLLOVER"
    /** Phones report two or four sizes; foldables more. Each one is a full drawing to send. */
    private const val MAX_SIZES = 6
    internal const val STEP_ACTION = "org.racedaydreams.widget.STEP"
    private val fileLock = Any()
    @Volatile private var needsPublication = false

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
                    previous?.let { WidgetSnapshot.sameEvidence(it, current) } == true
            )
                return@collect
            val written =
                withContext(Dispatchers.IO) {
                    try {
                        val snapshot = WidgetSnapshot.build(current, day, zone.id)
                        val bytes = snapshot.encode().encodeToByteArray()
                        require(bytes.size <= WidgetSnapshot.MAX_BYTES)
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

    /** All app data was deleted: widgets on the home screen say so at once. */
    fun forget(context: Context) {
        cache(context).delete()
        refreshAppearance(context)
    }

    private fun cache(context: Context) =
        AtomicFile(File(context.noBackupFilesDir, TrainingWidget.FILE_NAME))

    private fun readBytes(file: AtomicFile): ByteArray? =
        try {
            file.openRead().use { input ->
                val buffer = ByteArray(WidgetSnapshot.MAX_BYTES + 1)
                var length = 0
                while (length < buffer.size) {
                    val count = input.read(buffer, length, buffer.size - length)
                    if (count < 0) break
                    length += count
                }
                require(length <= WidgetSnapshot.MAX_BYTES)
                buffer.copyOf(length)
            }
        } catch (_: java.io.FileNotFoundException) {
            null
        }

    private fun read(context: Context, today: Long, zone: String): WidgetSnapshot =
        try {
            readBytes(cache(context))?.decodeToString()?.let(WidgetSnapshot::decode)
        } catch (_: Exception) {
            failure("snapshot_read", "parse")
            null
        } ?: WidgetSnapshot.unavailable(today, zone)

    fun placed(context: Context): List<PlacedWidget> {
        val manager = AppWidgetManager.getInstance(context)
        return WidgetKind.entries.flatMap { kind ->
            manager.getAppWidgetIds(ComponentName(context, kind.provider)).map { id ->
                val options = manager.getAppWidgetOptions(id)
                val size = sizes(options, kind).first()
                PlacedWidget(id, kind, size.width.toInt(), size.height.toInt())
            }
        }
    }

    internal fun placedSetups(context: Context): List<Pair<PlacedWidget, WidgetSetup>> {
        val now = Moment.now()
        val snapshot = read(context, now.day, now.zone)
        val day = snapshot.day(now.day, now.zone)
        val store = WidgetStore(context)
        return placed(context).map { it to store.setup(it.id, it.kind.base(snapshot, day)) }
    }

    internal class Editable(
        val widget: PlacedWidget,
        val snapshot: WidgetSnapshot,
        val day: WidgetSnapshot.Day,
        val base: WidgetSetup,
        val setup: WidgetSetup,
        val keep: WidgetPage?,
        val changed: Boolean,
    )

    internal fun editable(context: Context, id: Int): Editable? {
        val widget = placed(context).firstOrNull { it.id == id } ?: return null
        val now = Moment.now()
        val snapshot = read(context, now.day, now.zone)
        val day = snapshot.day(now.day, now.zone)
        val store = WidgetStore(context)
        val base = widget.kind.base(snapshot, day)
        return Editable(
            widget,
            snapshot,
            day,
            base,
            store.setup(id, base),
            store.pinned(id),
            store.isChanged(id) || store.pinned(id) != null,
        )
    }

    internal fun saveWidget(
        context: Context,
        id: Int,
        setup: WidgetSetup,
        keep: WidgetPage?,
        base: WidgetSetup,
    ) =
        worker.execute {
            val store = WidgetStore(context)
            store.save(id, setup, base)
            store.pin(id, keep)
            refresh(context, only = id)
        }

    internal fun refresh(context: Context, only: Int? = null) =
        synchronized(fileLock) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val placed =
                    WidgetKind.entries.flatMap { kind ->
                        manager.getAppWidgetIds(ComponentName(context, kind.provider)).map {
                            it to kind
                        }
                    }
                val store = WidgetStore(context)
                store.keepOnly(placed.mapTo(mutableSetOf()) { it.first })
                if (placed.isEmpty()) {
                    needsPublication = false
                    schedule(context, null)
                    return@synchronized
                }
                val now = Moment.now()
                val snapshot = read(context, now.day, now.zone)
                val day = snapshot.day(now.day, now.zone)
                val available = day.pages.isNotEmpty()
                needsPublication = !available || snapshot.days.size < WidgetSnapshot.DAYS
                var minutes = now.minutesToMidnight
                for ((id, kind) in placed) {
                    val setup = store.setup(id, kind.base(snapshot, day))
                    val hold = store.hold(id)
                    if (setup.mode == WidgetMode.ROTATING && store.pinned(id) == null)
                        minutes = minOf(minutes, WidgetRules.minutesToTurn(setup, now.minute))
                    if (hold != null && WidgetRules.held(hold, now.seconds, now.day)) {
                        val left = hold.atSeconds + WidgetRules.HOLD_SECONDS - now.seconds
                        minutes = minOf(minutes, (left / 60 + 1).toInt())
                    }
                    if (only != null && only != id) continue
                    val options = manager.getAppWidgetOptions(id)
                    val views =
                        sized(options, kind) { size ->
                            render(context, id, snapshot, day, setup, now, size, hold, store)
                        }
                    manager.updateAppWidget(id, views)
                    store.know(id)
                }
                schedule(context, if (available) minutes else null)
            } catch (_: Exception) {
                failure("widget_refresh", "launcher")
            }
        }

    /** Time as the widgets see it; read once so every widget agrees. */
    internal data class Moment(val seconds: Long, val day: Long, val minute: Int, val zone: String) {
        val minutesToMidnight = 24 * 60 - minute

        companion object {
            fun now(): Moment {
                val zone = TimeZone.currentSystemDefault()
                return Moment(
                    System.currentTimeMillis() / 1000,
                    TrainingWidget.today(zone),
                    LocalTime.now(ZoneId.systemDefault()).let { it.hour * 60 + it.minute },
                    zone.id,
                )
            }
        }
    }

    private fun render(
        context: Context,
        id: Int,
        snapshot: WidgetSnapshot,
        day: WidgetSnapshot.Day,
        setup: WidgetSetup,
        now: Moment,
        size: SizeF,
        hold: WidgetRules.Hold?,
        store: WidgetStore,
    ): RemoteViews {
        val wide = size.width >= WidgetKit.WIDE_DP
        val shown =
            WidgetRules.show(
                snapshot,
                day,
                setup,
                wide,
                now.seconds,
                now.minute,
                hold,
                store.pinned(id),
            )
        val pager =
            if (setup.arrows && setup.mode != WidgetMode.FIXED && shown.pages.size > 1)
                WidgetPager(
                    shown.index,
                    shown.pages.size,
                    step(context, id, WidgetRules.step(shown, -1)),
                    step(context, id, WidgetRules.step(shown, 1)),
                )
            else null
        val look =
            WidgetLook(setup, snapshot.accents, now.day) {
                open(context, destination(shown.scene, it))
            }
        return WidgetFrame.draw(
            context,
            look,
            shown.scene,
            size.width.toInt(),
            size.height.toInt(),
            pager,
        )
    }

    /** The same widget for the Settings preview: identical views, but nothing in it can be tapped. */
    fun preview(
        context: Context,
        snapshot: WidgetSnapshot,
        day: WidgetSnapshot.Day,
        setup: WidgetSetup,
        width: Int,
        height: Int,
        page: WidgetPage?,
    ): Pair<RemoteViews, WidgetRules.Shown> {
        val now = Moment.now()
        val wide = width >= WidgetKit.WIDE_DP
        val shown =
            WidgetRules.show(
                snapshot,
                day,
                setup,
                wide,
                now.seconds,
                now.minute,
                pinned = page,
            )
        val pager =
            if (setup.arrows && setup.mode != WidgetMode.FIXED && shown.pages.size > 1)
                WidgetPager(shown.index, shown.pages.size, null, null)
            else null
        val look = WidgetLook(setup, snapshot.accents, day.date) { null }
        return WidgetFrame.draw(context, look, shown.scene, width, height, pager) to shown
    }

    /** Current snapshot sizes: every size the launcher reports, or portrait and landscape. */
    private fun sizes(options: Bundle, kind: WidgetKind): List<SizeF> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            @Suppress("DEPRECATION")
            val reported =
                options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
            if (!reported.isNullOrEmpty()) return reported.distinct().take(MAX_SIZES)
        }
        fun side(key: String) = options.getInt(key).takeIf { it > 0 }
        val small = kind == WidgetKind.SMALL || kind == WidgetKind.RACE || kind == WidgetKind.WEEK
        val width = side(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) ?: if (small) 150 else 300
        val height = side(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT) ?: 150
        val landscapeWidth = side(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH) ?: width
        val landscapeHeight = side(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT) ?: height
        return listOf(
            SizeF(width.toFloat(), height.toFloat()),
            SizeF(landscapeWidth.toFloat(), landscapeHeight.toFloat()),
        )
    }

    private fun sized(options: Bundle, kind: WidgetKind, draw: (SizeF) -> RemoteViews): RemoteViews {
        val sizes = sizes(options, kind)
        if (sizes.distinct().size == 1) return draw(sizes.first())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            return RemoteViews(sizes.distinct().associateWith(draw))
        return RemoteViews(draw(sizes[1]), draw(sizes[0]))
    }

    /** An arrow: shows that page now and keeps it for two hours, or as the page to keep. */
    internal fun step(context: Context, data: Uri?) {
        val id = data?.pathSegments?.getOrNull(0)?.toIntOrNull() ?: return
        val page =
            WidgetPage.entries.firstOrNull { it.name == data.pathSegments.getOrNull(1) } ?: return
        val store = WidgetStore(context)
        val now = Moment.now()
        if (store.pinned(id) != null) store.pin(id, page)
        else store.hold(id, WidgetRules.Hold(page, now.seconds, now.day))
        refresh(context, only = id)
    }

    private fun step(context: Context, id: Int, page: WidgetPage): PendingIntent {
        val data = Uri.parse("rdd://widget-page/$id/${page.name}")
        val intent =
            Intent(context, SmallTrainingWidget::class.java).setAction(STEP_ACTION).setData(data)
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    /**
     * One inexact alarm for whatever comes first: midnight, the next turn or the end of a held
     * page. It never wakes the phone; a sleeping phone updates when it is next used.
     */
    private fun schedule(context: Context, minutes: Int?) {
        val intent = Intent(context, SmallTrainingWidget::class.java).setAction(ROLLOVER_ACTION)
        val pending = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        val alarm = context.getSystemService(AlarmManager::class.java)
        if (minutes == null) {
            alarm.cancel(pending)
            return
        }
        val zone = ZoneId.systemDefault()
        val midnight = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val minute = System.currentTimeMillis() / 60_000 * 60_000
        alarm.set(AlarmManager.RTC, minOf(midnight, minute + minutes * 60_000L), pending)
    }

    internal fun destination(scene: WidgetScene, item: WidgetItem?): Destination {
        val session = item ?: (scene as? WidgetScene.Day)?.items?.singleOrNull()
        if (session != null)
            return when (session.sport) {
                WidgetSport.RUN -> Destination(Discipline.RUNNING, session.id)
                WidgetSport.GYM -> Destination(Discipline.STRENGTH, session.id)
                WidgetSport.CLIMB -> Destination(Discipline.BOULDERING)
                WidgetSport.RACE -> Destination(Discipline.RACE)
                WidgetSport.IDLE -> Destination(null)
            }
        return when (scene) {
            is WidgetScene.Day -> Destination(null)
            is WidgetScene.Race -> Destination(Discipline.RACE)
            is WidgetScene.Week ->
                Destination(
                    if (scene.sport == WidgetSport.GYM) Discipline.STRENGTH else Discipline.RUNNING
                )
            is WidgetScene.Plan -> Destination(Discipline.CALENDAR)
            is WidgetScene.Climb -> Destination(Discipline.BOULDERING)
        }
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
