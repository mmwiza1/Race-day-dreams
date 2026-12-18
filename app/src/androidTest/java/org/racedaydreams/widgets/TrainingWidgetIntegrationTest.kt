package org.racedaydreams.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Parcel
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.RemoteViews
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.R
import org.racedaydreams.coach.widgets.TrainingWidget.Card
import org.racedaydreams.coach.widgets.TrainingWidget.Day
import org.racedaydreams.coach.widgets.TrainingWidget.Destination
import org.racedaydreams.coach.widgets.TrainingWidget.Discipline
import org.racedaydreams.coach.widgets.TrainingWidget.Status

@RunWith(AndroidJUnit4::class)
class TrainingWidgetIntegrationTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val strength =
        Card(
            Discipline.STRENGTH,
            "fixture-strength",
            0,
            "Full body",
            "3 × 35 s / side",
            "6 exercises · ~43 min",
            "Single-arm kettlebell suitcase hold",
            "Today",
        )

    @Test
    fun bothProvidersAreDiscoverableAndHaveAWidgetLayout() {
        val installed =
            AppWidgetManager.getInstance(context)
                .getInstalledProvidersForPackage(context.packageName, null)
                .associateBy { it.provider }
        for (provider in
            listOf(SmallTrainingWidget::class.java, MediumTrainingWidget::class.java)) {
            val info = installed[ComponentName(context, provider)]
            assertNotNull(provider.simpleName, info)
            assertEquals(R.layout.training_widget_placeholder, info!!.initialLayout)
            assertTrue(info.minWidth > 0 && info.minHeight > 0)
        }
    }

    @Test
    fun compactTimedSignatureSurvivesRemoteViewsParcelAndLargeText() {
        instrumentation.runOnMainSync {
            val enlarged =
                context.createConfigurationContext(
                    Configuration(context.resources.configuration).apply { fontScale = 2f }
                )
            val widget =
                render(enlarged, Day(0, Status.UPCOMING, listOf(strength)), false, 116, 132)
            val name = widget.findViewById<TextView>(R.id.widget_title)
            val principal = widget.findViewById<TextView>(R.id.widget_principal)
            assertEquals(strength.signature, name.text.toString())
            assertEquals(strength.principal, principal.text.toString())
            assertTrue(name.textSize > principal.textSize)
            assertFullyVisible(name)
            assertFullyVisible(principal)
            assertEquals(
                View.GONE,
                widget.findViewById<View>(R.id.widget_signature_label).visibility,
            )
            assertEquals(View.GONE, widget.findViewById<View>(R.id.widget_footer).visibility)
        }
    }

    @Test
    fun mediumHybridPreservesBothDestinationsAndWorkoutContext() {
        instrumentation.runOnMainSync {
            val standard =
                context.createConfigurationContext(
                    Configuration(context.resources.configuration).apply { fontScale = 1f }
                )
            val run =
                Card(Discipline.RUNNING, "fixture-run", 0, "Intervals", "6 × 800 m", day = "Today")
            val root =
                render(standard, Day(0, Status.UPCOMING, listOf(run, strength)), true, 324, 180)
            val tiles = root.findViewById<LinearLayout>(R.id.widget_cards)
            assertEquals(2, tiles.childCount)
            assertEquals(
                "Intervals",
                tiles.getChildAt(0).findViewById<TextView>(R.id.widget_title).text.toString(),
            )
            val gym = tiles.getChildAt(1)
            assertEquals(
                strength.signature,
                gym.findViewById<TextView>(R.id.widget_title).text.toString(),
            )
            val detail = gym.findViewById<TextView>(R.id.widget_detail)
            assertEquals(strength.detail, detail.text.toString())
            assertFullyVisible(detail)
            assertTrue(tiles.getChildAt(0).isClickable)
            assertTrue(gym.isClickable)
        }

        val uri = Uri.parse("rdd://training-widget?discipline=STRENGTH&activity=fixture-strength")
        val intent = Intent("org.racedaydreams.widget.OPEN", uri)
        assertEquals(
            Destination(Discipline.STRENGTH, "fixture-strength"),
            TrainingWidgets.consume(intent),
        )
        assertNull(TrainingWidgets.consume(Intent(Intent.ACTION_VIEW, uri)))
    }

    private fun render(
        context: Context,
        day: Day,
        medium: Boolean,
        widthDp: Int,
        heightDp: Int,
    ): View {
        val parcel = Parcel.obtain()
        val remote =
            try {
                TrainingWidgets.render(context, day, medium, heightDp).writeToParcel(parcel, 0)
                parcel.setDataPosition(0)
                RemoteViews.CREATOR.createFromParcel(parcel)
            } finally {
                parcel.recycle()
            }
        val view = remote.apply(context, FrameLayout(context))
        val density = context.resources.displayMetrics.density
        val width = (widthDp * density).roundToInt()
        val height = (heightDp * density).roundToInt()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, width, height)
        return view
    }

    private fun assertFullyVisible(text: TextView) {
        val layout = text.layout
        val lastLine = layout.lineCount - 1
        assertTrue("No text lines for ${text.text}", lastLine >= 0)
        assertEquals("Ellipsised ${text.text}", 0, layout.getEllipsisCount(lastLine))
        assertEquals(text.text.length, layout.getLineEnd(lastLine))
        assertTrue("Clipped ${text.text}", layout.getLineBottom(lastLine) <= text.height)
        var bottom = text.bottom
        var parent = text.parent
        while (parent is View) {
            assertTrue("Clipped ${text.text} by its container", bottom <= parent.height)
            bottom += parent.top
            parent = parent.parent
        }
    }
}
