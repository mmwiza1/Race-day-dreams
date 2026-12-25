package org.racedaydreams.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Parcel
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.R
import org.racedaydreams.coach.widgets.TrainingWidget.Destination
import org.racedaydreams.coach.widgets.TrainingWidget.Discipline
import org.racedaydreams.coach.widgets.WidgetItem
import org.racedaydreams.coach.widgets.WidgetMark
import org.racedaydreams.coach.widgets.WidgetMode
import org.racedaydreams.coach.widgets.WidgetPage
import org.racedaydreams.coach.widgets.WidgetRules
import org.racedaydreams.coach.widgets.WidgetScene
import org.racedaydreams.coach.widgets.WidgetSetup
import org.racedaydreams.coach.widgets.WidgetSetups
import org.racedaydreams.coach.widgets.WidgetSnapshot
import org.racedaydreams.coach.widgets.WidgetSport
import org.racedaydreams.coach.widgets.WidgetStyle

@RunWith(AndroidJUnit4::class)
class TrainingWidgetIntegrationTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val today = 20_810L
    private val run =
        WidgetItem(WidgetSport.RUN, "Intervals", today, "Wed 23 Dec", "6 × 800 m", id = "run")
    private val lift =
        WidgetItem(
            WidgetSport.GYM,
            "Single-arm kettlebell suitcase hold",
            today,
            "Wed 23 Dec",
            "3 × 35 s / side",
            "6 exercises · ~43 min",
            "Full body",
            id = "gym",
        )
    private val scenes =
        listOf(
            WidgetScene.Day(listOf(run.copy(mark = WidgetMark.DONE), lift)),
            WidgetScene.Day(listOf(lift)),
            WidgetScene.Week(
                WidgetSport.RUN,
                "21.4",
                "km",
                "of 38 km planned",
                "of 38 km",
                21.4,
                38.0,
                "2 of 4 runs",
                "Next run Fri",
            ),
            WidgetScene.Plan(
                "21–27 Dec",
                (0..6).map {
                    WidgetScene.Cell(
                        today - 2 + it,
                        "MTWTFSS"[it].toString(),
                        21 + it,
                        if (it == 2) listOf(WidgetSport.GYM to WidgetMark.PLANNED) else emptyList(),
                    )
                },
                listOf(lift),
            ),
            WidgetScene.Climb(
                "Sat 19 Dec",
                7,
                "2 flashes · 1 h 35 min",
                "Fri 25 Dec",
                listOf(WidgetScene.Project("a", "Blue arête", "14 attempts")),
            ),
            WidgetScene.Day(
                listOf(
                    lift.copy(
                        title = "HYROX runs and stations",
                        figure = "3 rounds",
                        detail = "600 m runs · ~48 min",
                        context = "Race-specific",
                    )
                )
            ),
            WidgetScene.Week(
                WidgetSport.GYM,
                "1",
                "of 2",
                "sessions",
                "of 2",
                1.0,
                2.0,
                "Race-specific",
                "Next session on Fri",
                "HYROX this week",
            ),
        )
    private val race =
        WidgetScene.Race(
            "race",
            "Edinburgh Winter Half Marathon",
            today + 9,
            "Fri 1 Jan",
            "Half marathon",
            "Main goal",
            14,
        )
    private val pages =
        mapOf(
            WidgetPage.DAY to 0,
            WidgetPage.STRENGTH to 1,
            WidgetPage.RUN_WEEK to 2,
            WidgetPage.WEEK_PLAN to 3,
            WidgetPage.CLIMB_PROGRESS to 4,
            WidgetPage.HYROX to 5,
            WidgetPage.HYROX_WEEK to 6,
        )
    private val day =
        WidgetSnapshot.Day(
            today,
            pages,
            scenes[0] as WidgetScene.Day,
            listOf(WidgetPage.DAY),
            emptyList(),
            true,
            race.id,
        )
    private val snapshot =
        WidgetSnapshot("UTC", listOf(day), scenes, listOf(race), WidgetSetups())
    /** Numbers no launcher uses, so a real widget on the test phone is never touched. */
    private val id = 910_001
    private val other = 910_002

    @After
    fun clear() {
        val saved = context.getSharedPreferences("widgets", Context.MODE_PRIVATE)
        val edit = saved.edit()
        saved.all.keys.filter { it.startsWith("91000") }.forEach(edit::remove)
        edit.commit()
    }

    @Test
    fun everyWidgetIsOfferedWithASetupScreenAndPicture() {
        val installed =
            AppWidgetManager.getInstance(context)
                .getInstalledProvidersForPackage(context.packageName, null)
                .associateBy { it.provider }
        assertEquals(WidgetKind.entries.size, installed.size)
        for (kind in WidgetKind.entries) {
            val info = installed[ComponentName(context, kind.provider)]
            assertNotNull(kind.name, info)
            assertEquals(R.layout.training_widget_placeholder, info!!.initialLayout)
            assertTrue(kind.name, info.minWidth > 0 && info.minHeight > 0)
            assertTrue(kind.name, info.previewImage != 0)
            assertEquals(WidgetConfigureActivity::class.java.name, info.configure?.className)
        }
        // Widgets placed before 0.31 used these two names and still show today.
        for (kind in listOf(WidgetKind.SMALL, WidgetKind.MEDIUM)) {
            val setup = kind.base(snapshot, day)
            assertEquals(WidgetMode.FIXED, setup.mode)
            assertEquals(listOf(WidgetPage.DAY), setup.pages)
        }
    }

    @Test
    fun everyPageSurvivesTheLauncherAndFitsLargeText() {
        val problems = mutableListOf<String>()
        instrumentation.runOnMainSync {
            for (scale in listOf(1f, 2f)) {
                val scaled =
                    context.createConfigurationContext(
                        Configuration(context.resources.configuration).apply { fontScale = scale }
                    )
                for (style in WidgetStyle.entries) for (page in pages.keys + WidgetPage.RACE) for ((
                    width,
                    height) in listOf(150 to 150, 324 to 150, 324 to 320)) {
                    if (page == WidgetPage.WEEK_PLAN && width < 244) continue
                    val setup = WidgetSetup(style = style, pages = listOf(page, WidgetPage.DAY))
                    val (views, shown) =
                        TrainingWidgets.preview(scaled, snapshot, day, setup, width, height, page)
                    assertEquals(page, shown.page)
                    WidgetFrame.problems(scaled, parcelled(views), width, height).forEach {
                        problems += "$style $page ${width}x$height text x$scale: $it"
                    }
                }
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    /** 0.35: pictures of the real widgets for review. */
    @Test
    fun hyroxPagesAreDrawn() {
        val folder = java.io.File(context.filesDir, "hyrox-0.35").apply { mkdirs() }
        instrumentation.runOnMainSync {
            for (page in listOf(WidgetPage.HYROX, WidgetPage.HYROX_WEEK)) {
                val setup = WidgetSetup(pages = listOf(page))
                val (views, shown) =
                    TrainingWidgets.preview(context, snapshot, day, setup, 324, 150, page)
                assertEquals(page, shown.page)
                val host = laidOut(views, 324, 150)
                val image =
                    android.graphics.Bitmap.createBitmap(
                        host.width,
                        host.height,
                        android.graphics.Bitmap.Config.ARGB_8888,
                    )
                host.draw(android.graphics.Canvas(image))
                java.io.File(folder, "40-widget-${page.name.lowercase()}.png").outputStream().use {
                    image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                }
            }
        }
    }

    @Test
    fun twoSessionsOpenSeparatelyAndArrowsAreLargeAndLabelled() {
        instrumentation.runOnMainSync {
            val opened = PendingIntent.getActivity(context, 0, Intent(), PendingIntent.FLAG_IMMUTABLE)
            val look = WidgetLook(WidgetSetup(), emptyMap(), today) { opened }
            val pager = WidgetPager(0, 3, opened, opened)
            val views = WidgetFrame.draw(context, look, scenes[0], 324, 150, pager)
            val host = laidOut(views, 324, 150)
            val touch = mutableListOf<View>()
            collect(host) { if (it.isClickable) touch += it }
            val spoken = touch.mapNotNull { it.contentDescription?.toString() }
            assertTrue("$spoken", spoken.any { "Intervals" in it && "Done" in it })
            assertTrue("$spoken", spoken.any { "suitcase hold" in it })
            val arrows = touch.filter { "page" in it.contentDescription?.toString().orEmpty() }
            assertEquals(spoken.toString(), 2, arrows.size)
            val least = (47 * context.resources.displayMetrics.density).toInt()
            for (arrow in arrows) assertTrue(arrow.width >= least && arrow.height >= least)
        }
        assertEquals(
            Destination(Discipline.STRENGTH, "gym"),
            TrainingWidgets.destination(scenes[0], lift),
        )
        assertEquals(Destination(Discipline.CALENDAR), TrainingWidgets.destination(scenes[3], null))
        assertEquals(Destination(Discipline.RACE), TrainingWidgets.destination(race, null))
        assertEquals(
            Destination(Discipline.BOULDERING),
            TrainingWidgets.destination(scenes[4], null),
        )
    }

    @Test
    fun linksOnlyOpenScreens() {
        val uri = Uri.parse("rdd://training-widget?discipline=STRENGTH&activity=gym")
        val action = "org.racedaydreams.widget.OPEN"
        assertEquals(
            Destination(Discipline.STRENGTH, "gym"),
            TrainingWidgets.consume(Intent(action, uri)),
        )
        assertNull(TrainingWidgets.consume(Intent(Intent.ACTION_VIEW, uri)))
        assertNull(
            TrainingWidgets.consume(Intent(action, Uri.parse("rdd://training-widget/start")))
        )
        assertEquals(
            Destination(null),
            TrainingWidgets.consume(Intent(action, Uri.parse("rdd://training-widget?activity=x"))),
        )
    }

    @Test
    fun eachWidgetKeepsItsOwnSetupThroughRestartRestoreAndRemoval() {
        val base = WidgetSetup()
        val chosen = base.copy(mode = WidgetMode.ROTATING, minutes = 30, style = WidgetStyle.CLEAR)
        WidgetStore(context).apply {
            save(id, chosen, base)
            know(id)
        }
        // A new instance reads what is on disk, as after a restart.
        val store = WidgetStore(context)
        assertEquals(chosen, store.setup(id, base))
        assertEquals(base, store.setup(other, base))
        // Later changes of the standard setup still arrive where this widget did not differ.
        assertFalse(store.setup(id, base.copy(marks = false)).marks)

        val hold = WidgetRules.Hold(WidgetPage.RACE, 1_000, today)
        store.hold(id, hold)
        assertEquals(hold, store.hold(id))
        store.pin(id, WidgetPage.RUN)
        assertNull(store.hold(id))
        assertEquals(WidgetPage.RUN, store.pinned(id))

        store.renumber(intArrayOf(id), intArrayOf(other))
        assertEquals(chosen, store.setup(other, base))
        assertEquals(WidgetPage.RUN, store.pinned(other))
        assertTrue(store.isKnown(other))
        assertFalse(store.isChanged(id) || store.isKnown(id))

        store.save(other, base, base)
        assertFalse(store.isChanged(other))
    }

    private fun parcelled(views: RemoteViews): RemoteViews {
        val parcel = Parcel.obtain()
        return try {
            views.writeToParcel(parcel, 0)
            parcel.setDataPosition(0)
            RemoteViews.CREATOR.createFromParcel(parcel)
        } finally {
            parcel.recycle()
        }
    }

    private fun laidOut(views: RemoteViews, width: Int, height: Int): View {
        val density = context.resources.displayMetrics.density
        val host = FrameLayout(context)
        host.addView(parcelled(views).apply(context, host))
        val right = (width * density).toInt()
        val bottom = (height * density).toInt()
        host.measure(
            View.MeasureSpec.makeMeasureSpec(right, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(bottom, View.MeasureSpec.EXACTLY),
        )
        host.layout(0, 0, right, bottom)
        return host
    }

    private fun collect(view: View, found: (View) -> Unit) {
        if (view.visibility != View.VISIBLE) return
        found(view)
        if (view is ViewGroup) for (index in 0 until view.childCount) collect(view.getChildAt(index), found)
    }
}
