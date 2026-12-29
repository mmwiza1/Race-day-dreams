package org.racedaydreams.coach

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.datetime.LocalTime
import org.racedaydreams.domain.presentation.EntryNumbers
import org.racedaydreams.domain.time.LocalDate

/*
 * 0.38: the app's one form. Every text field is a CoachTextInput; docs/UI_DESIGN_STANDARDS.md,
 * "Forms", says how to use it, and FormStandardTest fails when a screen draws its own.
 */

/** What is wrong with one named field. Forms show it on that field and again beside Save. */
class FieldProblem(val field: String, message: String) : IllegalArgumentException(message)

/** Names the field that [work] reads, so its error lands there. An already named one is kept. */
inline fun <T> inField(label: String, work: () -> T): T =
    try {
        work()
    } catch (named: FieldProblem) {
        throw named
    } catch (problem: IllegalArgumentException) {
        throw FieldProblem(label, problem.message ?: "Check this value.")
    }

/** The number typed in the field [label]. A comma decimal is read; nothing is ever made zero. */
fun numberIn(label: String, text: String, message: String): Double =
    EntryNumbers.decimal(text) ?: throw FieldProblem(label, message)

/** As [numberIn], and null for an optional field that was left empty. */
fun optionalNumberIn(label: String, text: String, message: String): Double? =
    if (text.isBlank()) null else numberIn(label, text, message)

/** The whole number typed in the field [label]. */
fun wholeIn(label: String, text: String, message: String): Int =
    text.trim().toIntOrNull() ?: throw FieldProblem(label, message)

/** The 24-hour time typed in the field [label], such as 08:00. */
fun clockIn(label: String, text: String): LocalTime =
    try {
        LocalTime.parse(text.trim())
    } catch (_: IllegalArgumentException) {
        throw FieldProblem(label, "Enter a 24-hour time, for example 19:30.")
    }

/** The date chosen in the field [label], from the ISO text it keeps. */
fun dateIn(label: String, text: String): LocalDate =
    isoDateOrNull(text) ?: throw FieldProblem(label, "Choose a date.")

/** The problem a form shows now. It clears when that field is edited or the form is sent again. */
@Stable
class FormState internal constructor(message: String? = null, field: String? = null) {
    var message by mutableStateOf(message)
        private set

    var field by mutableStateOf(field)
        private set

    /** Counts showings, so sending the same mistake twice moves to the field again. */
    internal var shown by mutableIntStateOf(0)
        private set

    fun show(message: String?, field: String? = null) {
        this.message = message
        this.field = field.takeIf { message != null }
        if (message != null) shown++
    }

    fun clear() = show(null)

    /** Runs a save. An unreadable value is shown and nothing typed is lost. */
    fun submit(otherwise: String, save: () -> Unit) {
        clear()
        try {
            save()
        } catch (problem: Exception) {
            if (problem is kotlin.coroutines.cancellation.CancellationException) throw problem
            show(problem.message ?: otherwise, (problem as? FieldProblem)?.field)
        }
    }

    internal fun edited(label: String) {
        if (field == label) clear()
    }

    internal companion object {
        val Saver =
            Saver<FormState, List<String?>>(
                save = { listOf(it.message, it.field) },
                restore = { FormState(it[0], it[1]) },
            )
    }
}

@Composable
fun rememberFormState(vararg inputs: Any?): FormState =
    rememberSaveable(inputs = inputs, saver = FormState.Saver) { FormState() }

val LocalFormState = staticCompositionLocalOf<FormState?> { null }

/** Fields inside [content] show the problem of [form] that names them. */
@Composable
fun CoachForm(form: FormState, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalFormState provides form, content = content)

/** The reason a form was not saved, beside its Save button and read out when it appears. */
@Composable
fun FormMessage(message: String?, modifier: Modifier = Modifier) {
    if (message == null) return
    Text(
        message,
        color = MaterialTheme.colorScheme.error,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
fun FormMessage(form: FormState, modifier: Modifier = Modifier) =
    FormMessage(form.message, modifier)

/** Brings the field named [label] into view each time its form shows a problem with it. */
@Composable
internal fun Modifier.revealProblem(
    form: FormState?,
    label: String,
    focus: () -> Unit = {},
): Modifier {
    val view = remember { BringIntoViewRequester() }
    if (form != null)
        LaunchedEffect(form.shown) {
            // A restored form keeps its error without moving the page.
            if (form.shown > 0 && form.field == label) {
                view.bringIntoView()
                runCatching(focus)
            }
        }
    return bringIntoViewRequester(view)
}

/**
 * The one text field. [label] always shows and carries the unit and "optional", such as "Distance
 * (km)" or "Notes (optional)". [supporting] explains the format. An [error], or the surrounding
 * [CoachForm]'s problem with this label, replaces it, marks the field and is read with it. [lines]
 * above one makes room for notes, where Return starts a new line.
 */
@Composable
fun CoachTextInput(
    label: String,
    value: String,
    change: (String) -> Unit,
    decimal: Boolean = false,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    error: String? = null,
    keyboard: KeyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Text,
    lines: Int = 1,
    enabled: Boolean = true,
    readOnly: Boolean = false,
) {
    val form = LocalFormState.current
    val problem = error ?: form?.message?.takeIf { form.field == label }
    val focus = LocalFocusManager.current
    val requester = remember { FocusRequester() }
    val (field, edit) =
        rememberFieldValue(value, keyboard == ClockKeyboard) {
            change(it)
            form?.edited(label)
        }
    OutlinedTextField(
        field,
        edit,
        label = { Text(label) },
        modifier =
            modifier
                .fillMaxWidth()
                .revealProblem(form, label) { requester.requestFocus() }
                .focusRequester(requester)
                .then(
                    if (problem == null) Modifier else Modifier.semantics { this.error(problem) }
                ),
        enabled = enabled,
        readOnly = readOnly,
        shape = MaterialTheme.shapes.medium,
        isError = problem != null,
        supportingText =
            if (problem != null)
            // Read once, as the field's error.
            ({ Text(problem, Modifier.clearAndSetSemantics {}) })
            else supporting?.let { { Text(it) } },
        keyboardOptions =
            KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                keyboardType = keyboard.shown(),
                imeAction = if (lines > 1) ImeAction.Default else ImeAction.Next,
            ),
        keyboardActions =
            KeyboardActions(
                // The next field below, or away with the keyboard after the last. Never a save.
                onNext = { if (!focus.moveFocus(FocusDirection.Down)) focus.clearFocus() }
            ),
        singleLine = lines == 1,
        minLines = lines,
    )
}

/** Asks about a value worth checking (DATA-03). "Change it" keeps what was typed. */
@Composable
fun ConfirmValueDialog(question: String, save: () -> Unit, change: () -> Unit) =
    AlertDialog(
        onDismissRequest = change,
        title = { Text("Check this value") },
        text = { Text(question) },
        confirmButton = { TextButton(save) { Text("Yes, save it") } },
        dismissButton = { TextButton(change) { Text("Change it") } },
    )
