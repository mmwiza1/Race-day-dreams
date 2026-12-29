@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class, NativeRuntimeApi::class)

package org.racedaydreams.coach.application

import androidx.compose.ui.uikit.utils.CMPAccessibilityElement
import kotlin.native.runtime.GC
import kotlin.native.runtime.NativeRuntimeApi
import kotlin.test.*
import kotlinx.cinterop.*
import platform.CoreGraphics.CGRect
import platform.Foundation.NSSelectorFromString
import platform.darwin.NSObject
import platform.objc.*

/**
 * C1-34. iOS keeps its half of an item for a moment after Kotlin removed the other half. The test
 * makes that moment on purpose, with the same base class Compose uses. Without the guard the first
 * question ends the whole test program, exactly as it ended the app.
 */
class ScreenReaderGuardTest {
    private class Item(text: String) : CMPAccessibilityElement(NSObject()) {
        private val text = StringBuilder(text).append(" kg").toString()

        override fun accessibilityLabel(): String? = text

        override fun accessibilityActivate(): Boolean = text.isNotEmpty()

        override fun accessibilityElementCount(): Long = text.length.toLong()

        override fun accessibilityElementDidBecomeFocused() {
            check(text.isNotEmpty())
        }

        override fun accessibilityFrame(): CValue<CGRect> =
            platform.CoreGraphics.CGRectMake(1.0, 2.0, 3.0, text.length.toDouble())
    }

    /** What iOS does: finds the code for a question and calls it with the bare pointer. */
    private fun code(self: COpaquePointer, question: String): COpaquePointer =
        class_getMethodImplementation(type, NSSelectorFromString(question))!!
            .reinterpret<COpaque>()
            .also { assertNotNull(self) }

    private val type: ObjCClass

    init {
        ScreenReaderGuard.install()
        type = object_getClass(Item("first"))!!
    }

    private fun label(self: COpaquePointer): String? =
        code(self, LABEL)
            .reinterpret<CFunction<(COpaquePointer?, COpaquePointer?) -> COpaquePointer?>>()
            .invoke(self, NSSelectorFromString(LABEL))
            ?.let { interpretObjCPointerOrNull<platform.Foundation.NSString>(it.rawValue) }
            ?.toString()

    private fun activate(self: COpaquePointer) =
        code(self, "accessibilityActivate")
            .reinterpret<CFunction<(COpaquePointer?, COpaquePointer?) -> Boolean>>()
            .invoke(self, NSSelectorFromString("accessibilityActivate"))

    private fun count(self: COpaquePointer) =
        code(self, "accessibilityElementCount")
            .reinterpret<CFunction<(COpaquePointer?, COpaquePointer?) -> Long>>()
            .invoke(self, NSSelectorFromString("accessibilityElementCount"))

    private fun focused(self: COpaquePointer) =
        code(self, "accessibilityElementDidBecomeFocused")
            .reinterpret<CFunction<(COpaquePointer?, COpaquePointer?) -> Unit>>()
            .invoke(self, NSSelectorFromString("accessibilityElementDidBecomeFocused"))

    private fun height(self: COpaquePointer) =
        code(self, "accessibilityFrame")
            .reinterpret<CFunction<(COpaquePointer?, COpaquePointer?) -> CValue<CGRect>>>()
            .invoke(self, NSSelectorFromString("accessibilityFrame"))
            .useContents { size.height }

    /** Apple's own keep and let go, which Kotlin's classes replace: it holds only iOS's half. */
    private fun apple(self: COpaquePointer, command: String) {
        class_getMethodImplementation(NSObject.`class`(), NSSelectorFromString(command))!!
            .reinterpret<CFunction<(COpaquePointer?, COpaquePointer?) -> COpaquePointer?>>()
            .invoke(self, NSSelectorFromString(command))
    }

    // In a function of its own, so nothing here still points to the item afterwards.
    private fun abandoned(): COpaquePointer = autoreleasepool {
        val item = Item("100")
        val pointer = interpretCPointer<COpaque>(item.objcPtr())!!
        apple(pointer, "retain")
        assertEquals("100 kg", label(pointer))
        pointer
    }

    @Test
    fun an_item_that_is_there_answers_as_before() {
        val item = Item("60")
        val pointer = interpretCPointer<COpaque>(item.objcPtr())!!
        assertEquals("60 kg", label(pointer))
        assertTrue(activate(pointer))
        assertEquals(5, count(pointer))
        focused(pointer)
        assertEquals(5.0, height(pointer))
        assertEquals("60 kg", item.accessibilityLabel())
    }

    @Test
    fun an_item_whose_page_has_gone_answers_nothing_and_the_app_stays_open() {
        val gone = List(20) { abandoned() }
        repeat(3) { GC.collect() }
        val removed = gone.filter { ScreenReaderGuard.alive(it) == null }
        assertTrue(removed.size >= 15, "The dangerous moment was not made: ${removed.size} of 20")
        removed.forEach {
            assertNull(label(it))
            assertFalse(activate(it))
            assertEquals(0, count(it))
            focused(it)
            assertEquals(0.0, height(it))
        }
    }

    private companion object {
        const val LABEL = "accessibilityLabel"
    }
}
