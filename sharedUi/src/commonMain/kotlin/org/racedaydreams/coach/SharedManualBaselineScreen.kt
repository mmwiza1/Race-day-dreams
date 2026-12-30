package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.racedaydreams.domain.PaceCalculator
import org.racedaydreams.domain.UnitSystem
import org.racedaydreams.domain.baseline.ManualBaselineInput

@Composable
fun SharedManualBaselineScreen(
    state: CoachUiState,
    decimal: (Double) -> String,
    formatPaceSeconds: (Double) -> String,
    save: (ManualBaselineInput) -> Unit,
    onDone: () -> Unit,
    /** Keeps unsaved answers across leaving, rotation and process death (UX26-034). */
    saveDraft: (suspend (String) -> Unit)? = null,
    discardDraft: () -> Unit = {},
) {
    val draft = remember { BaselineDraft.decode(state.baselineDraft) }
    val baseline = state.baseline
    val saved = state.manualBaseline
    val imperial = state.profile?.preferences()?.units() == UnitSystem.IMPERIAL
    val kmPerUnit = if (imperial) 1.609344 else 1.0
    val unit = if (imperial) "mi" else "km"
    var correct by rememberSaveable { mutableStateOf(draft?.correct ?: false) }
    var weekly by rememberSaveable {
        mutableStateOf(
            draft?.weekly ?: saved.weeklyDistanceKm()?.let { decimal(it / kmPerUnit) } ?: ""
        )
    }
    var frequency by rememberSaveable {
        mutableStateOf(draft?.frequency ?: saved.runsPerWeek()?.let(decimal) ?: "")
    }
    var longest by rememberSaveable {
        mutableStateOf(
            draft?.longest ?: saved.longestRunKm()?.let { decimal(it / kmPerUnit) } ?: ""
        )
    }
    var five by rememberSaveable {
        mutableStateOf(draft?.five ?: saved.recent5k()?.let(PaceCalculator::formatTime) ?: "")
    }
    var ten by rememberSaveable {
        mutableStateOf(draft?.ten ?: saved.recent10k()?.let(PaceCalculator::formatTime) ?: "")
    }
    var half by rememberSaveable {
        mutableStateOf(draft?.half ?: saved.recentHalf()?.let(PaceCalculator::formatTime) ?: "")
    }
    var easy by rememberSaveable {
        mutableStateOf(
            draft?.easy
                ?: saved.easyPaceSecondsPerKm()?.let { formatPaceSeconds(it * kmPerUnit) }
                ?: ""
        )
    }
    var weeks by rememberSaveable {
        mutableStateOf(draft?.weeks ?: saved.consistentWeeks()?.toString() ?: "")
    }
    val form = rememberFormState()
    val current = BaselineDraft(correct, weekly, frequency, longest, five, ten, half, easy, weeks)
    val opened = remember { current }
    if (saveDraft != null)
        LaunchedEffect(current) {
            if (current != opened || draft != null) saveDraft(current.encode())
        }
    CoachForm(form) {
        CoachPage {
            CoachHeading("Optional current-running details")
            if (draft != null)
                Text(
                    "Your unsaved answers are back. Save them below, or continue without changes to discard them."
                )
            Text(
                "We only ask for gaps by default. You can correct recorded values if they do not represent your current running. These entries are marked manual, rather than measured."
            )
            // Part 3: a manual entry stays current for 21 days. If it still describes the runner's
            // running, they can confirm it unchanged instead of re-entering it.
            if (saved != ManualBaselineInput.empty()) {
                Text(
                    "Your saved details count as current running for 21 days after you save or confirm them. If they still describe your running, confirm them unchanged; otherwise correct them below."
                )
                OutlinedButton(
                    onClick = { save(saved) },
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("Still accurate: confirm my details")
                }
            }
            CheckRow("Correct values already available", correct) { correct = it }
            if (correct || baseline.weeklyDistanceKm() == null || saved.weeklyDistanceKm() != null)
                BaselineField(
                    "Current weekly distance ($unit)",
                    weekly,
                    { weekly = it },
                    baseline.weeklyDistanceKm()?.let {
                        "Recorded: ${decimal(it / kmPerUnit)} $unit"
                    },
                    KeyboardType.Decimal,
                )
            if (correct || baseline.runsPerWeek() == null || saved.runsPerWeek() != null)
                BaselineField(
                    "Current usual runs/week",
                    frequency,
                    { frequency = it },
                    baseline.runsPerWeek()?.let { "Recorded: ${decimal(it)}" },
                    KeyboardType.Decimal,
                )
            if (correct || baseline.longestRunKm() == null || saved.longestRunKm() != null)
                BaselineField(
                    "Longest recent run ($unit)",
                    longest,
                    { longest = it },
                    baseline.longestRunKm()?.let { "Recorded: ${decimal(it / kmPerUnit)} $unit" },
                    KeyboardType.Decimal,
                )
            if (correct || baseline.recent5k() == null || saved.recent5k() != null)
                BaselineField(
                    "Recent 5K result (MM:SS or H:MM:SS)",
                    five,
                    { five = it },
                    keyboard = ClockKeyboard,
                )
            if (correct || baseline.recent10k() == null || saved.recent10k() != null)
                BaselineField("Recent 10K result", ten, { ten = it }, keyboard = ClockKeyboard)
            if (correct || baseline.recentHalf() == null || saved.recentHalf() != null)
                BaselineField(
                    "Recent half-marathon result",
                    half,
                    { half = it },
                    keyboard = ClockKeyboard,
                )
            if (
                correct ||
                    baseline.easyPaceSecondsPerKm() == null ||
                    saved.easyPaceSecondsPerKm() != null
            )
                BaselineField(
                    "Approximate easy pace (MM:SS/$unit)",
                    easy,
                    { easy = it },
                    keyboard = ClockKeyboard,
                )
            if (correct || baseline.consistentWeeks() == null || saved.consistentWeeks() != null)
                BaselineField(
                    "Weeks running consistently",
                    weeks,
                    { weeks = it },
                    keyboard = KeyboardType.Number,
                )
            Text(
                "Every field is optional. A blank field keeps what your runs show. Use Reset manual corrections to remove earlier entries."
            )
            FormMessage(form)
            Button(
                onClick = {
                    form.submit("Check your details.") {
                        val input =
                            ManualBaselineInput(
                                baselineNumber("Current weekly distance ($unit)", weekly)
                                    ?.times(kmPerUnit),
                                baselineNumber("Current usual runs/week", frequency),
                                baselineNumber("Longest recent run ($unit)", longest)
                                    ?.times(kmPerUnit),
                                baselineDuration("Recent 5K result (MM:SS or H:MM:SS)", five),
                                baselineDuration("Recent 10K result", ten),
                                baselineDuration("Recent half-marathon result", half),
                                baselineDuration("Approximate easy pace (MM:SS/$unit)", easy)
                                    ?.getSeconds()
                                    ?.toDouble()
                                    ?.div(kmPerUnit),
                                weeks.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
                                    ?: if (weeks.isBlank()) null
                                    else
                                        throw FieldProblem(
                                            "Weeks running consistently",
                                            "Enter whole weeks, or leave this empty.",
                                        ),
                            )
                        save(input)
                    }
                },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Save optional baseline")
            }
            OutlinedButton(onClick = { save(ManualBaselineInput.empty()) }, enabled = !state.busy) {
                Text("Reset manual corrections")
            }
            TextButton(
                onClick = {
                    if (saveDraft != null) discardDraft()
                    onDone()
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Continue without changes")
            }
        }
    }
}

@Composable
private fun BaselineField(
    label: String,
    value: String,
    change: (String) -> Unit,
    supporting: String? = null,
    keyboard: KeyboardType = KeyboardType.Text,
) {
    CoachTextInput(label, value, change, keyboard = keyboard, supporting = supporting)
}

/** The baseline form's text exactly as typed, including values that would not save yet. */
internal data class BaselineDraft(
    val correct: Boolean = false,
    val weekly: String = "",
    val frequency: String = "",
    val longest: String = "",
    val five: String = "",
    val ten: String = "",
    val half: String = "",
    val easy: String = "",
    val weeks: String = "",
) {
    fun encode(): String =
        JsonObject(
                (mapOf("correct" to correct.toString()) + FIELDS.zip(texts())).mapValues {
                    JsonPrimitive(it.value)
                }
            )
            .toString()

    private fun texts() = listOf(weekly, frequency, longest, five, ten, half, easy, weeks)

    companion object {
        private val FIELDS =
            listOf("weekly", "frequency", "longest", "five", "ten", "half", "easy", "weeks")

        /** An unreadable draft is ignored; the form then starts from the saved values. */
        fun decode(text: String?): BaselineDraft? =
            text?.let {
                runCatching {
                        val json = Json.parseToJsonElement(it).jsonObject
                        val (weekly, frequency, longest, five, ten) =
                            FIELDS.take(5).map { key ->
                                json[key]?.jsonPrimitive?.content.orEmpty()
                            }
                        val (half, easy, weeks) =
                            FIELDS.drop(5).map { key ->
                                json[key]?.jsonPrimitive?.content.orEmpty()
                            }
                        BaselineDraft(
                            json["correct"]?.jsonPrimitive?.content == "true",
                            weekly,
                            frequency,
                            longest,
                            five,
                            ten,
                            half,
                            easy,
                            weeks,
                        )
                    }
                    .getOrNull()
            }
    }
}

private fun baselineNumber(label: String, value: String): Double? =
    optionalNumberIn(label, value, "Enter a number, or leave this empty.")

private fun baselineDuration(label: String, value: String) =
    value.trim().takeIf(String::isNotEmpty)?.let { inField(label) { PaceCalculator.parseTime(it) } }
