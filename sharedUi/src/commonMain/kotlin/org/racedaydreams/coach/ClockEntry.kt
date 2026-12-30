package org.racedaydreams.coach

import androidx.compose.runtime.*
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue

/**
 * For times. Number keyboards have no colon, so the shared fields show the number keyboard for this
 * and write the colons themselves (C1-39).
 */
val ClockKeyboard = KeyboardType.Phone

/** The keyboard to show; [ClockKeyboard] is only this app's marker for a time. */
internal fun KeyboardType.shown(): KeyboardType =
    if (this == ClockKeyboard) KeyboardType.Number else this

/**
 * "3230" is written "32:30" as it is typed, and "10500" is "1:05:00". One or two digits stay as
 * they are, and so does anything typed with its own colons, so a pasted or older time still works.
 */
internal fun clockTyped(text: String): String {
    if (text.any { !it.isDigit() && it != ':' }) return text
    if (text.substringAfterLast(':').length <= 2) return text
    var digits = text.filter(Char::isDigit)
    // The zero in front of "0:30" is not a digit the person typed.
    if (':' in text) digits = digits.trimStart('0').padStart(3, '0')
    if (digits.length > 6) return text
    return digits.reversed().chunked(2).joinToString(":").reversed()
}

/** The text and cursor of a field whose owner keeps only text, as the framework's own does. */
@Composable
internal fun rememberFieldValue(
    value: String,
    clock: Boolean,
    change: (String) -> Unit,
): Pair<TextFieldValue, (TextFieldValue) -> Unit> {
    var state by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    var last by remember(value) { mutableStateOf(value) }
    val shown = if (state.text == value) state else state.copy(text = value)
    SideEffect {
        if (shown.selection != state.selection || shown.composition != state.composition)
            state = shown
    }
    return shown to
        { next ->
            val atEnd = next.selection.collapsed && next.selection.end == next.text.length
            val text = if (clock && atEnd) clockTyped(next.text) else next.text
            state = if (text == next.text) next else TextFieldValue(text, TextRange(text.length))
            if (last != text) {
                last = text
                change(text)
            }
        }
}
