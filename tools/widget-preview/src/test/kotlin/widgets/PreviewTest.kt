package org.racedaydreams.widgets

import android.app.Application
import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Path
import android.view.View
import android.widget.FrameLayout
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.racedaydreams.coach.widgets.*
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import preview.Samples

/** Draws the app's own widgets off-device, writes the pictures and lists anything cut off. */
abstract class Previews(private val style: WidgetStyle) {
    private val out = File(System.getProperty("out")!!)
    private val folder = "${style.ordinal.let { listOf("2", "1", "3")[it] }}-${style.name.lowercase()}"
    private val sizes = linkedMapOf(
        "small" to (158 to 180), "medium" to (330 to 180), "large" to (330 to 380),
        "min-small" to (110 to 110), "min-medium" to (250 to 110),
        "ios-small" to (158 to 158), "ios-medium" to (338 to 158), "ios-large" to (338 to 354))
    private val report = StringBuilder("kind,direction,scene,size,dark,text,problem\n")

    private fun page(name: String) = when (name) {
        "strength", "timed-long-name" -> 1
        "week-run" -> 2
        "week-gym", "week-gym-done" -> 3
        "race", "race-soon" -> 4
        "climb", "week-plan" -> 5
        else -> 0
    }

    @Test fun draw() {
        for (night in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            RuntimeEnvironment.setQualifiers("w411dp-h891dp-${if (night) "night" else "notnight"}-xhdpi")
            RuntimeEnvironment.setFontScale(scale)
            for ((name, scene) in Samples.scenes) for ((size, dp) in sizes) {
                val plan = scene is WidgetScene.Plan
                if (size.endsWith("large") && !plan || plan && size.endsWith("small")) continue
                val tag = "$name--$size--${if (night) "dark" else "light"}--${if (scale > 1) "200" else "100"}"
                val said = "$folder,$name,$size,$night,$scale"
                shot("static/$folder/$tag", "static,$said", scene, dp, null, false)
                shot("dynamic/$folder/$tag", "dynamic,$said", scene, dp, page(name), false)
                if (size == "small" || size == "medium")
                    shot("dynamic/$folder/$tag--simple", "simple,$said", scene, dp, page(name), true)
            }
        }
        File(out, "cut-off-$folder.csv").writeText(report.toString())
        val problems = report.lines().drop(1).filter { it.isNotEmpty() }
        assertTrue("${problems.size} cut off:\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    private fun shot(file: String, label: String, scene: WidgetScene, dp: Pair<Int, Int>, page: Int?, simple: Boolean) {
        val context = RuntimeEnvironment.getApplication()
        val tap = PendingIntent.getActivity(context, 0, Intent(), PendingIntent.FLAG_IMMUTABLE)
        val look = WidgetLook(WidgetSetup(style = style, simple = simple), emptyMap(), Samples.today) { tap }
        val views = WidgetFrame.draw(context, look, scene, dp.first, dp.second, page?.let { WidgetPager(it, 6, tap, tap) })
        WidgetFrame.problems(context, views, dp.first, dp.second).forEach { report.append("$label,${it.replace(',', ' ')}\n") }
        val density = context.resources.displayMetrics.density
        val w = (dp.first * density).toInt()
        val h = (dp.second * density).toInt()
        val host = FrameLayout(context)
        host.addView(views.apply(context, host))
        host.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        host.layout(0, 0, w, h)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.clipPath(Path().apply { val r = 24 * density; addRoundRect(0f, 0f, w.toFloat(), h.toFloat(), r, r, Path.Direction.CW) })
        host.draw(canvas)
        File(out, "$file.png").apply { parentFile!!.mkdirs() }.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
class StridePreviews : Previews(WidgetStyle.STRIDE)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
class ClearPreviews : Previews(WidgetStyle.CLEAR)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
class AgendaPreviews : Previews(WidgetStyle.AGENDA)
