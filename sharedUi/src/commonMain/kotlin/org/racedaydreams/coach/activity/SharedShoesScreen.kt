package org.racedaydreams.coach.activity

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import org.racedaydreams.coach.*
import org.racedaydreams.coach.FormMessage
import org.racedaydreams.domain.UnitSystem
import org.racedaydreams.domain.activity.Shoe
import org.racedaydreams.domain.activity.ShoeMileage
import org.racedaydreams.domain.time.Instant
import org.racedaydreams.domain.time.LocalDate

@Composable
fun SharedShoesScreen(
    state: CoachUiState,
    today: LocalDate,
    now: () -> Instant,
    newId: () -> String,
    formatDecimal: (Double) -> String,
    formatDistance: (Double) -> String,
    firstRunDate: (Instant) -> String,
    saveShoe: (Shoe, () -> Unit) -> Unit,
) {
    var showEditor by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    val metrics =
        remember(state.shoes, state.activities, today) {
            state.shoes.associate { shoe ->
                shoe.id() to ShoeMileage.calculate(shoe, state.activities, today)
            }
        }
    CoachPage {
        ScreenHeader(Discipline.RUNNING, Glyph.GAUGE, "Running kit", "Your shoes")
        Text(
            "Mileage is recalculated from the current run assignments. Import updates and later corrections therefore change the recorded total.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!showEditor)
            PrimaryAction(Discipline.RUNNING, "Add shoes", Glyph.PLUS, enabled = !state.busy) {
                editingId = null
                showEditor = true
            }
        if (showEditor)
            ShoeEditor(
                state.shoes.firstOrNull { it.id() == editingId },
                state,
                today,
                newId,
                formatDecimal,
                saveShoe,
            ) {
                showEditor = false
            }
        if (state.shoes.isEmpty() && !showEditor)
            Panel {
                Text(
                    "No shoes yet",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "No shoes have been added. You can assign shoes to runs after adding them here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        state.shoes.forEach { shoe ->
            val summary = metrics.getValue(shoe.id())
            ShoeHistoryCard(
                shoe = shoe,
                summary = summary,
                busy = state.busy,
                formatDistance = formatDistance,
                formatFirstRunDate = firstRunDate,
                insights = {
                    org.racedaydreams.domain.polish.TrainingInsights.shoes(
                        shoe,
                        state.activities,
                        now(),
                        state.shoeDiscomfort,
                    )
                },
                onEdit = {
                    editingId = shoe.id()
                    showEditor = true
                },
            )
        }
    }
}

@Composable
private fun ShoeEditor(
    shoe: Shoe?,
    state: CoachUiState,
    today: LocalDate,
    newId: () -> String,
    formatDecimal: (Double) -> String,
    saveShoe: (Shoe, () -> Unit) -> Unit,
    onDone: () -> Unit,
) {
    val id = shoe?.id() ?: "new"
    val imperial = state.profile?.preferences()?.units() == UnitSystem.IMPERIAL
    val metresPerUnit = if (imperial) 1609.344 else 1000.0
    var brand by rememberSaveable(id) { mutableStateOf(shoe?.brand() ?: "") }
    var name by rememberSaveable(id) { mutableStateOf(shoe?.model() ?: "") }
    var date by rememberSaveable(id) { mutableStateOf(shoe?.purchaseDate()?.toString() ?: "") }
    var starting by
        rememberSaveable(id) {
            mutableStateOf(
                shoe?.startingDistanceMetres()?.let { formatDecimal(it / metresPerUnit) } ?: ""
            )
        }
    var retired by rememberSaveable(id) { mutableStateOf(shoe?.retired() ?: false) }
    var default by rememberSaveable(id) { mutableStateOf(shoe?.defaultShoe() ?: false) }
    var notes by rememberSaveable(id) { mutableStateOf(shoe?.notes() ?: "") }
    val form = rememberFormState(id)
    val mileageLabel = "Starting mileage (${if (imperial) "mi" else "km"}, optional)"
    CoachForm(form) {
        Panel {
            Text(
                if (shoe == null) "Add shoes" else "Edit shoes",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            CoachTextInput("Brand (optional)", brand, { brand = it })
            CoachTextInput("Model", name, { name = it })
            CoachDateField(
                "Purchase date (optional)",
                date,
                { date = it },
                optional = true,
                latest = today,
            )
            CoachTextInput(mileageLabel, starting, { starting = it }, decimal = true)
            Text(
                "Leave starting mileage blank if it is unknown. Enter 0 only if no earlier running mileage needs to be included."
            )
            ShoeCheckRow("Retired", retired) {
                retired = it
                if (it) default = false
            }
            if (!retired) ShoeCheckRow("Use as default for new runs", default) { default = it }
            CoachTextInput("Shoe notes (optional)", notes, { notes = it }, lines = 2)
            FormMessage(form)
            PrimaryAction(
                Discipline.RUNNING,
                "Save shoes",
                Glyph.CHECK,
                enabled = !state.busy,
                onClick = {
                    form.submit("Check the shoe details.") {
                        val purchase = isoDateOrNull(date)
                        inField("Purchase date (optional)") {
                            require(
                                purchase == null || purchase.toEpochDay() <= today.toEpochDay()
                            ) {
                                "Purchase date cannot be in the future."
                            }
                        }
                        if (name.isBlank())
                            throw FieldProblem("Model", "Enter the model, for example Pegasus.")
                        val mileage =
                            optionalNumberIn(
                                    mileageLabel,
                                    starting,
                                    "Enter a number, or leave this empty.",
                                )
                                ?.also {
                                    if (it < 0)
                                        throw FieldProblem(mileageLabel, "Enter zero or more.")
                                }
                                ?.times(metresPerUnit)
                        val result =
                            Shoe(
                                shoe?.id() ?: newId(),
                                brand.trim(),
                                name.trim(),
                                purchase,
                                mileage,
                                retired,
                                notes.trim().takeIf { it.isNotEmpty() },
                                default && !retired,
                            )
                        saveShoe(result, onDone)
                    }
                },
            )
            TextButton(onClick = onDone, modifier = Modifier.heightIn(min = CoachSpace.Touch)) {
                Text("Cancel shoe changes")
            }
        }
    }
}

@Composable
private fun ShoeCheckRow(label: String, checked: Boolean, changed: (Boolean) -> Unit) {
    // One toggleable row announced as a single checkbox (was a checkbox plus a separate button).
    org.racedaydreams.coach.CheckRow(label, checked, onCheckedChange = changed)
}
