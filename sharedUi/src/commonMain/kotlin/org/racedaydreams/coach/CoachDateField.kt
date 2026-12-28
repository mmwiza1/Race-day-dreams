package org.racedaydreams.coach

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.racedaydreams.domain.time.CalendarDates
import org.racedaydreams.domain.time.LocalDate

private const val DAY_MILLIS = 86_400_000L
private val MONTHS =
    listOf(
        "January",
        "February",
        "March",
        "April",
        "May",
        "June",
        "July",
        "August",
        "September",
        "October",
        "November",
        "December",
    )

/** The date where the athlete is now. */
fun deviceToday(): LocalDate =
    CalendarDates.ofEpochDay(
        Clock.System.todayIn(TimeZone.currentSystemDefault()).toEpochDays().toLong()
    )

/** Whether [date] may be chosen (bounds inclusive; [excluded] never). */
fun selectableDate(
    date: LocalDate,
    earliest: LocalDate?,
    latest: LocalDate?,
    excluded: LocalDate?,
): Boolean =
    (earliest == null || date.toEpochDay() >= earliest.toEpochDay()) &&
        (latest == null || date.toEpochDay() <= latest.toEpochDay()) &&
        date != excluded

/**
 * The one date field (UI-04). [value] is ISO text as drafts store it, or blank; the athlete sees "4
 * March 2026" and a calendar, never a typed format. iPhone shows its own calendar sheet. [compact]
 * is the small pill under a page title. A surrounding [CoachForm] shows this field's problem here.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoachDateField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    optional: Boolean = false,
    latest: LocalDate? = null,
    compact: Boolean = false,
    earliest: LocalDate? = null,
    excluded: LocalDate? = null,
    enabled: Boolean = true,
) {
    val form = LocalFormState.current
    val problem = form?.message?.takeIf { form.field == label }
    val change: (String) -> Unit = {
        onChange(it)
        form?.edited(label)
    }
    val host = LocalHostDateInput.current
    var open by rememberSaveable { mutableStateOf(false) }
    val chosen = isoDateOrNull(value)
    val shown =
        chosen?.let { "${it.getDayOfMonth()} ${MONTHS[it.getMonthValue() - 1]} ${it.getYear()}" }
            ?: "Choose date"
    val spoken = "$label: $shown"
    Column(Modifier.revealProblem(form, label)) {
        when {
            host != null -> host.Field(label, value, change, optional, enabled)
            compact -> DatePill(shown, spoken, enabled) { open = true }
            else ->
                OutlinedButton(
                    onClick = { open = true },
                    enabled = enabled,
                    border =
                        if (problem == null) ButtonDefaults.outlinedButtonBorder(enabled)
                        else BorderStroke(2.dp, MaterialTheme.colorScheme.error),
                    modifier =
                        Modifier.fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .then(
                                if (problem == null) Modifier
                                else Modifier.semantics { this.error(problem) }
                            ),
                ) {
                    Text(spoken)
                }
        }
        if (problem != null)
            Text(
                problem,
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    // Android's own button already reads it; iPhone's native one cannot.
                    .then(if (host == null) Modifier.clearAndSetSemantics {} else Modifier),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        if (host == null && optional && chosen != null)
            TextButton({ change("") }, Modifier.heightIn(min = 48.dp), enabled = enabled) {
                Text("Clear date")
            }
    }
    if (!open || host != null) return
    val start = (chosen ?: deviceToday()).toEpochDay()
    val picker =
        rememberDatePickerState(
            initialSelectedDateMillis = start * DAY_MILLIS,
            selectableDates =
                if (latest == null && earliest == null && excluded == null)
                    DatePickerDefaults.AllDates
                else
                    object : SelectableDates {
                        override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                            selectableDate(
                                CalendarDates.ofEpochDay(utcTimeMillis.floorDiv(DAY_MILLIS)),
                                earliest,
                                latest,
                                excluded,
                            )

                        override fun isSelectableYear(year: Int): Boolean =
                            (latest == null || year <= latest.getYear()) &&
                                (earliest == null || year >= earliest.getYear())
                    },
        )
    DatePickerDialog(
        onDismissRequest = { open = false },
        confirmButton = {
            TextButton(
                onClick = {
                    picker.selectedDateMillis?.let {
                        change(CalendarDates.ofEpochDay(it.floorDiv(DAY_MILLIS)).isoDateText())
                    }
                    open = false
                }
            ) {
                Text("Choose date")
            }
        },
        dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } },
    ) {
        DatePicker(picker)
    }
}

/** A small date pill under a page title; its accessible text keeps the field's name. */
@Composable
private fun DatePill(shown: String, spoken: String, enabled: Boolean, open: () -> Unit) {
    val colours = MaterialTheme.colorScheme
    Surface(
        onClick = open,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        color = colours.secondaryContainer,
        contentColor = colours.onSecondaryContainer,
        modifier =
            Modifier.heightIn(min = 48.dp).clearAndSetSemantics {
                text = AnnotatedString(spoken)
                role = Role.Button
                onClick {
                    open()
                    true
                }
            },
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlyphIcon(Glyph.CALENDAR, colours.onSecondaryContainer, 18.dp)
            Text(shown, style = MaterialTheme.typography.labelLarge)
            Text("▾", color = colours.onSecondaryContainer)
        }
    }
}
