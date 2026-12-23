package preview

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Path
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Inflates each design as RemoteViews with Android's own views, draws it, and lists anything cut off. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
open class PreviewTest {
    private val out = File(System.getProperty("out")!!)
    private val sizes = linkedMapOf(
        "small" to (158 to 180), "medium" to (330 to 180), "large" to (330 to 380),
        "min-small" to (110 to 110), "min-medium" to (250 to 110), "ios-small" to (158 to 158), "ios-medium" to (338 to 158), "ios-large" to (338 to 354))
    private val report = StringBuilder("direction,scene,size,theme,text,problem\n")

    @Test fun draw() {
        File(out, "static").deleteRecursively()
        for (night in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            RuntimeEnvironment.setQualifiers("w411dp-h891dp-${if (night) "night" else "notnight"}-xhdpi")
            RuntimeEnvironment.setFontScale(scale)
            val context = RuntimeEnvironment.getApplication()
            for (direction in listOf(Clear, Stride, Agenda)) for ((name, scene) in Samples.scenes) for ((size, dp) in sizes) {
                if (size.endsWith("large") != (size.endsWith("large") && scene is Month) ) continue
                if (scene is Month && size.endsWith("small")) continue
                shot(context, direction, name, scene, size, dp, night, scale)
            }
        }
        File(out, "cut-off-static.csv").writeText(report.toString())
        println("PROBLEMS " + (report.lines().size - 2))
    }

    private fun shot(context: Application, direction: Direction, name: String, scene: Scene, size: String, dp: Pair<Int, Int>, night: Boolean, scale: Float) =
        render(context, dp, "${direction.id},$name,$size,${if (night) "dark" else "light"},${if (scale > 1) "200" else "100"}", File(out, "static/${direction.id}/$name--$size--${if (night) "dark" else "light"}--${if (scale > 1) "200" else "100"}.png"), report) { direction.draw(Kit(context, dp.first, dp.second, it), scene) }
}

/** Draws one widget at the first fitting step where nothing is cut off, and reports it if none works. */
fun render(context: Application, dp: Pair<Int, Int>, label: String, file: File, report: StringBuilder, draw: (Int) -> android.widget.RemoteViews) {
        val density = context.resources.displayMetrics.density
        val w = (dp.first * density).toInt(); val h = (dp.second * density).toInt()
        lateinit var host: FrameLayout
        for (level in 0 until LEVELS) {
            host = FrameLayout(context)
            host.addView(draw(level).apply(context, host))
            host.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
            host.layout(0, 0, w, h)
            var problems = 0
            check(host, 0, h) { problems++ }
            if (problems == 0) break
        }
        check(host, 0, h) { report.append("$label,$it\n") }
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.clipPath(Path().apply { val r = 24 * density; addRoundRect(0f, 0f, w.toFloat(), h.toFloat(), r, r, Path.Direction.CW) })
        host.draw(canvas)
        file.apply { parentFile!!.mkdirs() }.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

/** [bottom] is the space the parents leave; text laid out past it cannot be seen. */
private fun check(view: View, top: Int, bottom: Int, problem: (String) -> Unit) {
        if (view is TextView && view.text.isNotEmpty()) {
            val l = view.layout
            val said = view.text.toString().replace(',', ' ')
            if (l == null || view.width == 0 || view.height == 0) problem("hidden: $said")
            else if (l.getEllipsisCount(l.lineCount - 1) > 0) problem("shortened: $said")
            else if (l.height > view.height + 1 || top + view.bottom > bottom || top + view.top < 0) problem("clipped: $said")
            else if ((0 until l.lineCount - 1).any { val e = l.getLineEnd(it); e > 0 && view.text[e - 1].isLetterOrDigit() && view.text[e].isLetterOrDigit() }) problem("word split: $said")
        }
        if (view is ImageView || view is ProgressBar) if (view.width == 0 || view.height < (view.layoutParams.height.takeIf { it > 0 } ?: 1) || top + view.bottom > bottom) problem("clipped: ${view.javaClass.simpleName}")
        if (view is ViewGroup) for (n in 0 until view.childCount) check(view.getChildAt(n), top + view.top, minOf(bottom, top + view.bottom - view.paddingBottom), problem)
    }
