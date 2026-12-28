package org.racedaydreams.coach.body

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.domain.body.*
import org.racedaydreams.domain.body.MeasurementPlausibility
import org.racedaydreams.domain.time.Instant

/** Real date/number/access presentation. Unknown Apple read access must never be called denied. */
class BodyMeasurementsPresentation(
    val now: () -> Instant,
    val manualDate: () -> String,
    val formatNumber: (Double) -> String,
    val formatWeightDate: (BodyWeight) -> String,
    val formatHeightDate: (BodyHeight) -> String,
    val formatEvidenceTime: (Instant) -> String,
    val heightIsOld: (BodyHeight) -> Boolean,
    val basisAccessNote: (BodyWeight) -> String?,
    val weightAccessNote: (BodyWeight) -> String?,
    val heightAccessNote: (BodyHeight, Boolean) -> String?,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedBodyMeasurementsContent(
    state: BodyMeasurementsState,
    onBack: () -> Unit,
    onProtein: (Boolean) -> Unit,
    onWeight: (String) -> Unit,
    onHeightSave: (String, HeightUnit) -> Unit,
    onWeightSave: (String, MassUnit) -> Unit,
    onHeightUnit: (HeightUnit) -> Unit,
    onMoreHeights: () -> Unit,
    presentation: BodyMeasurementsPresentation,
    providerControls: @Composable () -> Unit,
    appBarBack: Boolean = false,
) {
    var measurements by rememberSaveable { mutableStateOf(false) }
    var height by rememberSaveable { mutableStateOf("") }
    var weight by rememberSaveable { mutableStateOf("") }
    var unit by rememberSaveable { mutableStateOf(MassUnit.KG) }
    var weightCount by rememberSaveable { mutableIntStateOf(10) }
    val heightUnit = state.preferences.heightUnit()
    val heightForm = rememberFormState()
    val weightForm = rememberFormState()
    var question by rememberSaveable { mutableStateOf<String?>(null) }
    var asksHeight by rememberSaveable { mutableStateOf(false) }
    CoachPage {
        // Android hosts pass appBarBack = true: the shell's app bar already has Back for this
        // route (audit C-04). iOS has no app bar Back, so it keeps this in-content control.
        if (!appBarBack)
            TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) { Text("Back") }
        ScreenHeader(Discipline.RECOVERY, Glyph.BODY, "Body", "Body & protein guidance")
        QuietNote(
            "Optional measurements and general adult nutrition guidance. Your programme works without them."
        )
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        FormMessage(state.error)
        state.notice?.let {
            Text(it, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        ProteinGuidanceCard(
            state = state,
            onProtein = onProtein,
            onChooseWeight = { measurements = true },
            formatNumber = presentation.formatNumber,
            formatBasisDate = presentation.formatWeightDate,
            basisAccessNote = state.advice?.basis()?.let(presentation.basisAccessNote),
        )
        ExpressiveSection("Your measurements", Glyph.BODY, ChartHue.TEAL) {
            val latestHeight = state.heights.firstOrNull { !it.at().isAfter(presentation.now()) }
            if (latestHeight == null) Text("No height measurement recorded.")
            else {
                Text(
                    "Latest height: ${presentation.formatNumber(heightUnit.fromMetres(latestHeight.metres()))} ${heightUnit.label()}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(bodySource(latestHeight.provider(), latestHeight.origin()))
                Text(presentation.formatHeightDate(latestHeight))
                if (presentation.heightIsOld(latestHeight))
                    Text(
                        "This is an older measurement; its source date is shown. You can record another if it has changed.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                presentation.heightAccessNote(latestHeight, true)?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall)
                }
            }
            TextButton(
                onClick = { measurements = !measurements },
                modifier =
                    Modifier.heightIn(min = 48.dp).semantics {
                        stateDescription = if (measurements) "Expanded" else "Collapsed"
                    },
            ) {
                Text(
                    if (measurements) "Hide measurement history & entry"
                    else "Measurement history & manual entry"
                )
            }
            if (measurements) {
                Text(
                    "Record a measurement",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text("Manual entry is recorded now · ${presentation.manualDate()}")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                    verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                ) {
                    HeightUnit.values().forEach { value ->
                        CoachFilterChip(
                            heightUnit == value,
                            {
                                height = ""
                                onHeightUnit(value)
                            },
                            enabled = !state.busy,
                            label = { Text(value.label()) },
                        )
                    }
                }
                val heightLabel = "Height (${heightUnit.label()})"
                CoachForm(heightForm) {
                    CoachTextInput(heightLabel, height, { height = it }, decimal = true)
                }
                Button(
                    onClick = {
                        heightForm.submit("Check the height.") {
                            val typed = numberIn(heightLabel, height, "Enter a number.")
                            val metres = if (typed > 0) heightUnit.toMetres(typed) else 0.0
                            if (metres <= 0 || metres > 3)
                                throw FieldProblem(
                                    heightLabel,
                                    "Enter a height above zero and up to 3 metres.",
                                )
                            question =
                                MeasurementPlausibility.heightQuestion(
                                    metres,
                                    "$height ${heightUnit.label()}",
                                )
                            asksHeight = true
                            if (question == null) onHeightSave(height, heightUnit)
                        }
                    },
                    enabled = !state.busy && height.isNotBlank(),
                ) {
                    Text("Save height measurement")
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                    verticalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
                ) {
                    MassUnit.values().forEach { value ->
                        CoachFilterChip(
                            unit == value,
                            {
                                weight = ""
                                unit = value
                            },
                            enabled = !state.busy,
                            label = { Text(value.name.lowercase()) },
                        )
                    }
                }
                val weightLabel = "Body weight (${unit.name.lowercase()})"
                CoachForm(weightForm) {
                    CoachTextInput(weightLabel, weight, { weight = it }, decimal = true)
                }
                Button(
                    onClick = {
                        weightForm.submit("Check the weight.") {
                            val kilograms = bodyWeightIn(weightLabel, weight, unit)
                            question =
                                MeasurementPlausibility.weightQuestion(
                                    kilograms,
                                    state.weights.maxByOrNull { it.at() }?.kilograms(),
                                    unit,
                                )
                            asksHeight = false
                            if (question == null) onWeightSave(weight, unit)
                        }
                    },
                    enabled = !state.busy && weight.isNotBlank(),
                ) {
                    Text("Save body-weight measurement")
                }
                Text(
                    "Weight history",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (state.weights.isEmpty())
                    Text("No weight measurements recorded. No daily protein amount is inferred.")
                state.weights.take(weightCount).forEach { row ->
                    HorizontalDivider()
                    Text(
                        "${presentation.formatNumber(row.kilograms())} kg · ${presentation.formatWeightDate(row)}"
                    )
                    Text(bodySource(row.provider(), row.origin()))
                    Text(
                        "Recorded ${presentation.formatEvidenceTime(row.at())}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    presentation.weightAccessNote(row)?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall)
                    }
                    if (state.preferences.basis()?.matches(row) == true)
                        Text("Chosen for general guidance")
                    else
                        OutlinedButton(onClick = { onWeight(row.id()) }, enabled = !state.busy) {
                            Text("Use this weight for guidance")
                        }
                }
                if (state.weights.size > weightCount)
                    TextButton(onClick = { weightCount += 10 }) {
                        Text("Show more weight measurements")
                    }
                Text(
                    "Height history",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                state.heights.forEach { row ->
                    HorizontalDivider()
                    Text(
                        "${presentation.formatNumber(heightUnit.fromMetres(row.metres()))} ${heightUnit.label()} · ${presentation.formatHeightDate(row)}"
                    )
                    Text(bodySource(row.provider(), row.origin()))
                    Text(
                        "Recorded ${presentation.formatEvidenceTime(row.at())}" +
                            (row.importedAt()?.let {
                                " · imported ${presentation.formatEvidenceTime(it)}"
                            }
                                ?: if (row.provider() == "manual") " · manually entered"
                                else " · import time unavailable"),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    presentation.heightAccessNote(row, false)?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (state.moreHeights)
                    TextButton(onClick = onMoreHeights, enabled = !state.busy) {
                        Text("Show more height measurements")
                    }
            }
        }
        providerControls()
    }
    question?.let {
        ConfirmValueDialog(
            it,
            save = {
                question = null
                if (asksHeight) onHeightSave(height, heightUnit) else onWeightSave(weight, unit)
            },
            change = { question = null },
        )
    }
}

/** The typed body weight in kilograms, refused only when it cannot be one. */
fun bodyWeightIn(label: String, text: String, unit: MassUnit): Double {
    val typed = numberIn(label, text, "Enter a number, for example 72.5.")
    if (typed <= 0) throw FieldProblem(label, "Enter a weight above zero.")
    val kilograms = unit.toKilograms(typed)
    if (kilograms > 1000) throw FieldProblem(label, "Enter a weight up to 1,000 kg.")
    return kilograms
}
