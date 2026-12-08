package org.racedaydreams.coach

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.LocalDate

/**
 * Native presentation a host may offer to shared screens. Every hook defaults to null, so Android
 * (and any host that does not opt in) keeps its existing Material dialogs and text fields exactly.
 */

/** A destructive confirmation: what will happen, the destructive action and a safe Cancel. */
class HostConfirmationRequest(
    val title: String,
    val message: String,
    val confirm: String,
    val cancel: String,
)

/** Presents destructive confirmations natively (UIAlertController on iOS). */
interface HostConfirmations {
    /**
     * Shows [request]. Calls at most one of [onConfirm] or [onCancel], at most once. The returned
     * function withdraws a confirmation that is still showing without calling either.
     */
    fun present(
        request: HostConfirmationRequest,
        onConfirm: () -> Unit,
        onCancel: () -> Unit,
    ): () -> Unit
}

val LocalHostConfirmations = staticCompositionLocalOf<HostConfirmations?> { null }

/**
 * A destructive confirmation shown while this is in the composition. With a host it is presented
 * natively, once, for as long as the caller keeps it composed; without one it is [material], the
 * screen's existing dialog, unchanged.
 */
@Composable
fun DestructiveConfirmation(
    title: String,
    message: String,
    confirm: String,
    cancel: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    material: @Composable () -> Unit,
) {
    val host = LocalHostConfirmations.current
    if (host == null) {
        material()
        return
    }
    val confirmed by rememberUpdatedState(onConfirm)
    val cancelled by rememberUpdatedState(onCancel)
    // Keyed on the host only: recompositions while it is showing never present it a second time.
    DisposableEffect(host) {
        val withdraw =
            host.present(
                HostConfirmationRequest(title, message, confirm, cancel),
                { confirmed() },
                { cancelled() },
            )
        onDispose(withdraw)
    }
}

/**
 * A date-only field the host may present natively. [value] is ISO `YYYY-MM-DD` text, or blank when
 * no date is chosen; [onChange] receives the same form. Cancelling never calls [onChange].
 */
fun interface HostDateInput {
    @Composable
    fun Field(
        label: String,
        value: String,
        onChange: (String) -> Unit,
        optional: Boolean,
        enabled: Boolean,
    )
}

/** Null (the default, and always on Android) keeps each screen's existing date entry. */
val LocalHostDateInput = staticCompositionLocalOf<HostDateInput?> { null }

/** ISO `YYYY-MM-DD` text for a date-only value; no time zone is involved. */
fun LocalDate.isoDateText(): String =
    "${getYear().toString().padStart(4, '0')}-" +
        "${getMonthValue().toString().padStart(2, '0')}-" +
        getDayOfMonth().toString().padStart(2, '0')

/** The date in ISO `YYYY-MM-DD` [text], or null when it is not exactly one valid calendar date. */
fun isoDateOrNull(text: String): LocalDate? {
    val match = Regex("""(\d{4})-(\d{2})-(\d{2})""").matchEntire(text.trim()) ?: return null
    val (year, month, day) = match.destructured
    return runCatching { CalendarDates.of(year.toInt(), month.toInt(), day.toInt()) }.getOrNull()
}

/**
 * A date field whose screen keeps its own text format (such as DD/MM/YYYY). With a host date input
 * it is presented natively, converting through [parse] and [format]; otherwise [typed], the
 * screen's existing field, is shown unchanged.
 */
@Composable
fun HostFormattedDateField(
    label: String,
    text: String,
    onText: (String) -> Unit,
    enabled: Boolean,
    parse: (String) -> LocalDate,
    format: (LocalDate) -> String,
    typed: @Composable () -> Unit,
) {
    val host = LocalHostDateInput.current
    if (host == null) {
        typed()
        return
    }
    val iso = runCatching { parse(text).isoDateText() }.getOrDefault("")
    host.Field(
        label,
        iso,
        { chosen -> isoDateOrNull(chosen)?.let { onText(format(it)) } },
        false,
        enabled,
    )
}

/**
 * A host control that hides the keyboard (the iOS number pad has no Return key). The host is told
 * while a text field inside a [hostKeyboardDone] region has focus, and [hide] then clears that
 * focus. Null, the default and always on Android, adds nothing. The control never saves or submits
 * anything, and it never changes the Compose layout.
 */
fun interface HostKeyboardEditing {
    /** [hide] is non-null while a field in the region identified by [owner] has focus. */
    fun editing(owner: Any, hide: (() -> Unit)?)
}

val LocalHostKeyboardEditing = staticCompositionLocalOf<HostKeyboardEditing?> { null }

/**
 * Reports focus inside this region to the host's keyboard control. Routes are covered by the host.
 * Dialogs cover the host's navigation bar and use [rememberHostDialogKeyboard] instead.
 */
@Composable
fun Modifier.hostKeyboardDone(): Modifier {
    val host = LocalHostKeyboardEditing.current ?: return this
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val owner = remember { Any() }
    DisposableEffect(host, owner) { onDispose { host.editing(owner, null) } }
    return onFocusChanged { state ->
        host.editing(
            owner,
            if (state.hasFocus) {
                {
                    focus.clearFocus()
                    keyboard?.hide()
                }
            } else null,
        )
    }
}

/**
 * The keyboard control drawn inside a dialog, which covers the host's navigation bar on iOS. Null,
 * always on Android, draws nothing. Done only clears focus: it never saves or submits.
 */
@Stable
class HostDialogKeyboard internal constructor() {
    var editing by mutableStateOf(false)
        internal set
}

@Composable
fun rememberHostDialogKeyboard(): HostDialogKeyboard? {
    LocalHostKeyboardEditing.current ?: return null
    return remember { HostDialogKeyboard() }
}

/** Tracks focus inside the dialog's fields for [keyboard]; adds nothing when it is null. */
fun Modifier.hostDialogKeyboard(keyboard: HostDialogKeyboard?): Modifier =
    if (keyboard == null) this else onFocusChanged { keyboard.editing = it.hasFocus }

/** The dialog's Done control, shown only while one of its fields has focus. */
@Composable
fun HostDialogKeyboardDone(keyboard: HostDialogKeyboard?, modifier: Modifier = Modifier) {
    if (keyboard?.editing != true) return
    // Read inside the dialog: a dialog has its own focus owner, separate from the route's.
    val focus = LocalFocusManager.current
    val softKeyboard = LocalSoftwareKeyboardController.current
    Surface(modifier, shape = MaterialTheme.shapes.small, tonalElevation = 3.dp) {
        TextButton(
            onClick = {
                focus.clearFocus()
                softKeyboard?.hide()
            },
            modifier =
                Modifier.heightIn(min = 48.dp).semantics { contentDescription = "Hide keyboard" },
        ) {
            Text("Done")
        }
    }
}

/** An alert dialog title; on iOS it carries the Done control while a field has focus. */
@Composable
fun HostDialogTitle(title: String, keyboard: HostDialogKeyboard?) {
    if (keyboard == null) {
        Text(title)
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f))
        HostDialogKeyboardDone(keyboard)
    }
}
