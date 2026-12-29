@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package org.racedaydreams.coach.application

import androidx.compose.ui.uikit.utils.CMPAccessibilityElement
import kotlin.concurrent.Volatile
import kotlinx.cinterop.*
import platform.CoreGraphics.CGRect
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSSelectorFromString
import platform.darwin.IMP
import platform.objc.*
import platform.posix.free

/**
 * Keeps the app open when iOS reads an item of a page that has just gone (C1-34).
 *
 * Every item VoiceOver can read exists twice: a Kotlin object with the text, and the object iOS
 * holds. Kotlin's memory cleaner removes the first; the second follows at the next turn of the main
 * thread. A question from iOS in between reached Compose with no Kotlin object behind it, and the
 * app closed. Compose 1.8.2 up to 1.10.3 all read the text without looking.
 *
 * Here iOS gets "nothing" for such an item, which it already understands. Living items answer
 * exactly as before. If Compose ever changes these names, nothing is changed and nothing breaks.
 */
internal object ScreenReaderGuard {
    // Class, then selector. Replaced as a whole, because iOS may ask from any thread.
    @Volatile private var originals: Map<NativePtr, Map<NativePtr, COpaquePointer>> = emptyMap()
    @Volatile private var construct: COpaquePointer? = null

    /** Once, before the first page. Compose makes its classes when it first needs them. */
    fun install() {
        if (construct != null) return
        val type = CMPAccessibilityElement.`class`() ?: return
        val selector = NSSelectorFromString("initWithAccessibilityContainer:") ?: return
        val method = class_getInstanceMethod(type, selector) ?: return
        val inherited = method_getImplementation(method) ?: return
        construct = inherited.reinterpret<COpaque>()
        val ours =
            staticCFunction {
                self: COpaquePointer?,
                command: COpaquePointer?,
                container: COpaquePointer? ->
                alive(self)?.let { protect(object_getClass(it)) }
                constructor().invoke(self, command, container)
            }
        if (
            !class_addMethod(
                type,
                selector,
                ours.reinterpret(),
                method_getTypeEncoding(method)?.toKString(),
            )
        )
            method_setImplementation(method, ours.reinterpret())
    }

    private fun constructor() =
        checkNotNull(construct)
            .reinterpret<
                CFunction<(COpaquePointer?, COpaquePointer?, COpaquePointer?) -> COpaquePointer?>
            >()

    /** The Kotlin object behind [self], or null when it has already been removed. */
    internal fun alive(self: COpaquePointer?): ObjCObject? =
        self?.let { interpretObjCPointerOrNull<ObjCObject>(it.rawValue) }

    internal fun protect(type: ObjCClass?) {
        val key = type?.objcPtr() ?: return
        if (key in originals) return
        val found = HashMap<NativePtr, COpaquePointer>()
        val methods = ArrayList<Pair<Method, IMP>>()
        memScoped {
            val count = alloc<UIntVar>()
            val list = class_copyMethodList(type, count.ptr) ?: return@memScoped
            for (index in 0 until count.value.toInt()) {
                val method = list[index] ?: continue
                val selector = method_getName(method) ?: continue
                val name = sel_getName(selector)?.toKString() ?: continue
                if (READ.none { name.startsWith(it) } || !plainArguments(method)) continue
                val shape = method_getTypeEncoding(method)?.get(0)?.toInt()?.toChar() ?: continue
                val guard = guard(shape, method) ?: continue
                found[selector.rawValue] = method_getImplementation(method)!!.reinterpret<COpaque>()
                methods += method to guard
            }
            free(list)
        }
        // Known before the first call can arrive.
        originals = originals + (key to found)
        methods.forEach { (method, guard) -> method_setImplementation(method, guard) }
    }

    private fun original(self: ObjCObject, command: COpaquePointer?): COpaquePointer {
        var type = object_getClass(self)
        while (type != null) {
            originals[type.objcPtr()]?.get(command!!.rawValue)?.let {
                return it
            }
            type = class_getSuperclass(type)
        }
        error("A guarded question has no original")
    }

    /** Only objects and whole numbers travel the same way whatever their type. */
    private fun MemScope.plainArguments(method: Method): Boolean {
        val total = method_getNumberOfArguments(method).toInt()
        if (total > 4) return false
        val text = allocArray<ByteVar>(64)
        return (2 until total).all {
            method_getArgumentType(method, it.toUInt(), text, 64.convert())
            text.toKString().firstOrNull() in listOf('@', '#', 'q', 'Q')
        }
    }

    private fun guard(shape: Char, method: Method): IMP? =
        when (shape) {
            '@' ->
                staticCFunction {
                        self: COpaquePointer?,
                        command: COpaquePointer?,
                        a: COpaquePointer?,
                        b: COpaquePointer? ->
                        alive(self)?.let {
                            original(it, command)
                                .reinterpret<
                                    CFunction<
                                        (
                                            COpaquePointer?,
                                            COpaquePointer?,
                                            COpaquePointer?,
                                            COpaquePointer?,
                                        ) -> COpaquePointer?
                                    >
                                >()
                                .invoke(self, command, a, b)
                        }
                    }
                    .reinterpret()
            'q',
            'Q' ->
                staticCFunction {
                        self: COpaquePointer?,
                        command: COpaquePointer?,
                        a: COpaquePointer?,
                        b: COpaquePointer? ->
                        alive(self)?.let {
                            original(it, command)
                                .reinterpret<
                                    CFunction<
                                        (
                                            COpaquePointer?,
                                            COpaquePointer?,
                                            COpaquePointer?,
                                            COpaquePointer?,
                                        ) -> Long
                                    >
                                >()
                                .invoke(self, command, a, b)
                        } ?: 0L
                    }
                    .reinterpret()
            'B' ->
                staticCFunction {
                        self: COpaquePointer?,
                        command: COpaquePointer?,
                        a: COpaquePointer?,
                        b: COpaquePointer? ->
                        alive(self)?.let {
                            original(it, command)
                                .reinterpret<
                                    CFunction<
                                        (
                                            COpaquePointer?,
                                            COpaquePointer?,
                                            COpaquePointer?,
                                            COpaquePointer?,
                                        ) -> Boolean
                                    >
                                >()
                                .invoke(self, command, a, b)
                        } ?: false
                    }
                    .reinterpret()
            'v' ->
                staticCFunction {
                        self: COpaquePointer?,
                        command: COpaquePointer?,
                        a: COpaquePointer?,
                        b: COpaquePointer? ->
                        alive(self)?.let {
                            original(it, command)
                                .reinterpret<
                                    CFunction<
                                        (
                                            COpaquePointer?,
                                            COpaquePointer?,
                                            COpaquePointer?,
                                            COpaquePointer?,
                                        ) -> Unit
                                    >
                                >()
                                .invoke(self, command, a, b)
                        }
                        Unit
                    }
                    .reinterpret()
            '{' ->
                if (
                    method_getTypeEncoding(method)?.toKString()?.startsWith("{CGRect=") == true &&
                        method_getNumberOfArguments(method) == 2u
                )
                    staticCFunction { self: COpaquePointer?, command: COpaquePointer? ->
                            alive(self)?.let {
                                original(it, command)
                                    .reinterpret<
                                        CFunction<
                                            (COpaquePointer?, COpaquePointer?) -> CValue<CGRect>
                                        >
                                    >()
                                    .invoke(self, command)
                            } ?: CGRectMake(0.0, 0.0, 0.0, 0.0)
                        }
                        .reinterpret()
                else null
            else -> null
        }

    /** What iOS asks an item. Memory management and everything else stays untouched. */
    private val READ =
        listOf(
            "accessibility",
            "isAccessibility",
            "canBecomeFocused",
            "parentFocusEnvironment",
            "preferredFocusEnvironments",
            "focusItemContainer",
            "coordinateSpace",
            "frame",
        )
}
