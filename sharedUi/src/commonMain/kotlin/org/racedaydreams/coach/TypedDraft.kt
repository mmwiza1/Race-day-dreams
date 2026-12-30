package org.racedaydreams.coach

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import org.racedaydreams.coach.strength.GymNowRetainedState

/** The device's store for unfinished input, the one Gym Now uses. Null in previews and tests. */
val LocalTypedDrafts = staticCompositionLocalOf<GymNowRetainedState?> { null }

/**
 * What is typed in one form and not saved yet (C1-31, C1-38). Every change is written at once, so
 * it is still there after going back, closing the app or a restart of the phone. It is input only:
 * nothing reads it except the same form. A value equal to its starting value is not kept, so an
 * untouched form leaves nothing behind.
 */
@Stable
class TypedDraft
internal constructor(
    private val store: GymNowRetainedState?,
    private val form: String,
    private val version: MutableState<Int>,
    private val shown: MutableState<Boolean>,
) {
    /** True when the form opened with earlier entries, until they are discarded. */
    val restored: Boolean
        get() = shown.value

    /** One field. Its name is part of the stored key, so it must not change between releases. */
    @Composable
    fun text(name: String, initial: String = ""): MutableState<String> {
        val key = "draft.$form.$name"
        val value =
            rememberSaveable(form, name, version.value) {
                val kept = store?.get(key) as? String
                if (kept != null && kept != initial) shown.value = true
                mutableStateOf(kept ?: initial)
            }
        return remember(value) {
            object : MutableState<String> {
                override var value: String
                    get() = value.value
                    set(next) {
                        value.value = next
                        keep(key, next.takeIf { it != initial })
                    }

                override fun component1() = this.value

                override fun component2(): (String) -> Unit = { this.value = it }
            }
        }
    }

    @Composable
    fun flag(name: String, initial: Boolean = false): MutableState<Boolean> {
        val text = text(name, initial.toString())
        return remember(text) {
            object : MutableState<Boolean> {
                override var value: Boolean
                    get() = text.value == "true"
                    set(next) {
                        text.value = next.toString()
                    }

                override fun component1() = value

                override fun component2(): (Boolean) -> Unit = { value = it }
            }
        }
    }

    private fun keep(key: String, value: String?) {
        val store = store ?: return
        val index = "draft.$form"
        val names = store.strings(index).orEmpty()
        if (value == null) {
            store.remove(key)
            if (key in names) names(store, index, names - key)
        } else {
            store[key] = value
            if (key !in names) names(store, index, names + key)
        }
    }

    private fun names(store: GymNowRetainedState, index: String, names: List<String>) =
        if (names.isEmpty()) store.remove(index) else store.set(index, names)

    /** After a successful save: nothing may come back as an unfinished entry. */
    fun clear() {
        val index = "draft.$form"
        store?.strings(index).orEmpty().forEach { store?.remove(it) }
        store?.remove(index)
    }

    /** The person chose to start again. */
    fun discard() {
        clear()
        shown.value = false
        version.value += 1
    }
}

/** The unfinished entries of [form]; use one name for each thing the form can be about. */
@Composable
fun rememberTypedDraft(form: String): TypedDraft {
    val store = LocalTypedDrafts.current
    val version = rememberSaveable(form) { mutableStateOf(0) }
    val shown = rememberSaveable(form) { mutableStateOf(false) }
    return remember(store, form, version, shown) { TypedDraft(store, form, version, shown) }
}

/** Says that earlier entries are back, and lets the person drop them. */
@Composable
fun TypedDraftNotice(draft: TypedDraft) {
    if (draft.restored)
        CoachCard {
            Text(
                "Your unsaved entries were restored.",
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            TextButton(
                onClick = draft::discard,
                modifier = Modifier.heightIn(min = CoachSpace.Touch),
            ) {
                Text("Discard unsaved entries")
            }
        }
}
