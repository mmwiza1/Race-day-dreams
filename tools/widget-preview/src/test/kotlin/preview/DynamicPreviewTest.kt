package preview

import android.app.Application
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The same widget on each of its pages, with its controls. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
class DynamicPreviewTest {
    private val out = File(System.getProperty("out")!!)
    private val small = listOf("intervals", "strength", "week-run", "week-gym", "race", "climb", "partial", "rest", "eased", "race-soon", "week-gym-done", "timed-long-name", "empty")
    private val medium = small + listOf("three", "hybrid", "week-plan")
    private val sizes = linkedMapOf("small" to (158 to 180), "medium" to (330 to 180), "large" to (330 to 380), "min-small" to (110 to 110), "min-medium" to (250 to 110), "ios-small" to (158 to 158), "ios-medium" to (338 to 158))

    /** One list for every preview: today, strength, running week, strength week, race, climbing or week plan. */
    private fun page(name: String) = when (name) { "strength", "timed-long-name" -> 1; "week-run" -> 2; "week-gym", "week-gym-done" -> 3; "race", "race-soon" -> 4; "climb", "week-plan" -> 5; else -> 0 }

    @Test fun draw() {
        val report = StringBuilder("direction,scene,size,theme,text,problem\n")
        File(out, "dynamic").deleteRecursively()
        for (night in listOf(false, true)) for (scale in listOf(1f, 2f)) {
            RuntimeEnvironment.setQualifiers("w411dp-h891dp-${if (night) "night" else "notnight"}-xhdpi")
            RuntimeEnvironment.setFontScale(scale)
            val context = RuntimeEnvironment.getApplication()
            for (d in listOf(Clear, Stride, Agenda)) for ((size, dp) in sizes) for (name in if (size.endsWith("small")) small else medium) for (simple in listOf(false, true)) {
                if (size == "large" && name != "week-plan" || simple && size !in setOf("small", "medium")) continue
                val tag = "$name--$size--${if (night) "dark" else "light"}--${if (scale > 1) "200" else "100"}${if (simple) "--simple" else ""}"
                render(context, dp, "${d.id},$name,$size${if (simple) " simple" else ""},$night,$scale", File(out, "dynamic/${d.id}/$tag.png"), report) { level ->
                    dynamic(d, Samples.scenes.getValue(name), Pages(page(name), 6), { w, corner, rail -> Kit(context, w, dp.second, level, corner, simple, rail) }, dp.first)
                }
            }
        }
        File(out, "cut-off-dynamic.csv").writeText(report.toString())
    }
}
