package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

fun friendlyDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.UK))

fun shortDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("d MMM uuuu", Locale.UK))

/** 0.28 UX26-021: whether [date] may be chosen (bounds inclusive; [excluded] never). */
internal fun selectableDate(
    date: LocalDate,
    earliest: LocalDate?,
    latest: LocalDate?,
    excluded: LocalDate?,
): Boolean =
    (earliest == null || date >= earliest) &&
        (latest == null || date <= latest) &&
        date != excluded

/**
 * Date is stored as ISO in drafts; the runner only sees a natural date and a native-style picker.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateInput(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    optional: Boolean = false,
    latest: LocalDate? = null,
    compact: Boolean = false,
    earliest: LocalDate? = null,
    excluded: LocalDate? = null,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val parsed = runCatching { LocalDate.parse(value) }.getOrNull()
    val text = "$label: ${parsed?.let(::friendlyDate) ?: "Choose date"}"
    if (compact) {
        // A small date pill under a page title; its accessible text keeps the field's name.
        val colours = MaterialTheme.colorScheme
        Surface(
            onClick = { open = true },
            shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
            color = colours.secondaryContainer,
            contentColor = colours.onSecondaryContainer,
            modifier =
                Modifier.heightIn(min = 48.dp).clearAndSetSemantics {
                    this.text = androidx.compose.ui.text.AnnotatedString(text)
                    role = Role.Button
                    onClick {
                        open = true
                        true
                    }
                },
        ) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                GlyphIcon(Glyph.CALENDAR, colours.onSecondaryContainer, 18.dp)
                Text(
                    parsed?.let(::friendlyDate) ?: "Choose date",
                    style = MaterialTheme.typography.labelLarge,
                )
                Text("▾", color = colours.onSecondaryContainer)
            }
        }
    } else
        OutlinedButton(
            onClick = { open = true },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(text)
        }
    if (optional && parsed != null)
        TextButton(onClick = { onChange("") }, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Clear date")
        }
    if (open) {
        val picker =
            rememberDatePickerState(
                initialSelectedDateMillis =
                    (parsed ?: LocalDate.now())
                        .atStartOfDay(ZoneOffset.UTC)
                        .toInstant()
                        .toEpochMilli(),
                selectableDates =
                    if (latest == null && earliest == null && excluded == null)
                        DatePickerDefaults.AllDates
                    else
                        object : SelectableDates {
                            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                                selectableDate(
                                    Instant.ofEpochMilli(utcTimeMillis)
                                        .atOffset(ZoneOffset.UTC)
                                        .toLocalDate(),
                                    earliest,
                                    latest,
                                    excluded,
                                )

                            override fun isSelectableYear(year: Int): Boolean =
                                (latest == null || year <= latest.year) &&
                                    (earliest == null || year >= earliest.year)
                        },
            )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        picker.selectedDateMillis?.let {
                            onChange(
                                Instant.ofEpochMilli(it)
                                    .atOffset(ZoneOffset.UTC)
                                    .toLocalDate()
                                    .toString()
                            )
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
}

fun workoutName(category: org.racedaydreams.domain.WorkoutCategory) =
    org.racedaydreams.domain.presentation.CalendarData.label(category)
