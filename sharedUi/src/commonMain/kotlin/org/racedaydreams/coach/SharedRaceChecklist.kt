package org.racedaydreams.coach

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.racedaydreams.domain.RaceGoal

private val raceChecklistLabels =
    listOf(
        "Shoes & socks",
        "Race number / timing chip",
        "Phone charged",
        "Familiar fuel / hydration plan",
        "Kit & travel arrangements",
    )

/** 0.35: no phone here, because a HYROX event may not allow one on the course. */
private val hyroxChecklistLabels =
    listOf(
        "Shoes with grip & socks",
        "Registration, photo ID & start time",
        "Clothing you have trained in",
        "Familiar food & drink",
        "Your event's rules on gloves, tape & chalk read",
        "Station order & weights known",
        "Kit & travel arrangements",
    )

@Composable
fun SharedRaceChecklist(
    goal: RaceGoal,
    load: suspend (String) -> Boolean,
    save: suspend (String, String, Boolean) -> Unit,
) {
    val labels =
        if (goal.distance() == org.racedaydreams.domain.RaceDistance.HYROX) hyroxChecklistLabels
        else raceChecklistLabels
    val key = "${goal.raceDate()}:${goal.raceName()}"
    val scope = rememberCoroutineScope()
    var values by remember(key) { mutableStateOf<Map<String, Boolean>?>(null) }
    var error by remember(key) { mutableStateOf<String?>(null) }
    var busy by remember(key) { mutableStateOf(false) }
    var attempt by remember(key) { mutableIntStateOf(0) }
    LaunchedEffect(key, attempt) {
        error = null
        try {
            values = labels.associateWith { load("$key:$it") }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            error = "Could not load the race checklist."
        }
    }
    ExpressiveSection(
        "Race morning checklist",
        Glyph.LIST,
        ChartHue.BLUE,
        caption = "Use the items relevant to your race. No extra training is required.",
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
    ) {
        val saved = values
        if (saved == null && error == null) QuietNote("Loading checklist…")
        if (saved == null && error != null) {
            TextButton(onClick = { attempt++ }) { Text("Retry checklist") }
        }
        if (saved != null)
            Column {
                labels.forEach { label ->
                    val checked = saved[label] == true
                    CheckRow(label, checked, enabled = !busy) { selected ->
                        if (!busy) {
                            busy = true
                            error = null
                            scope.launch {
                                try {
                                    save("$key:$label", label, selected)
                                    values = saved + (label to selected)
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    error = "Could not save the checklist item. Try again."
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    }
                }
            }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}
