@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.racedaydreams.coach.strength

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.*
import org.racedaydreams.domain.body.MassUnit
import org.racedaydreams.domain.presentation.EntryNumbers
import org.racedaydreams.domain.presentation.MassText
import org.racedaydreams.domain.strength.*

/** Opens the plate calculator beside a set's weight. The weight changes only through [use]. */
@Composable
internal fun PlateCalculatorAction(
    typed: String,
    unit: MassUnit,
    setups: PlateSetups,
    enabled: Boolean,
    save: (PlateSetups) -> Unit,
    use: (String) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    StrengthChipAction("Plates", Glyph.DUMBBELL, onClick = { open = true }, enabled = enabled)
    if (open)
        PlateCalculatorDialog(typed, unit, setups.of(unit), { open = false }) { setup, chosen ->
            open = false
            if (setup != setups.of(unit)) save(setups.with(unit, setup))
            chosen?.let(use)
        }
}

private val setupSaver =
    androidx.compose.runtime.saveable.listSaver<PlateSetup, Int>(
        { setup -> listOf(setup.bar ?: -1) + setup.plates.flatMap { listOf(it.weight, it.count) } },
        { saved ->
            PlateSetup(
                saved.first().takeIf { it >= 0 },
                saved.drop(1).chunked(2).map { (weight, count) -> PlateStock(weight, count) },
            )
        },
    )

/** [done] returns the bar and plates as left, and a weight only when one was chosen. */
@Composable
internal fun PlateCalculatorDialog(
    typed: String,
    unit: MassUnit,
    initial: PlateSetup,
    dismiss: () -> Unit,
    done: (PlateSetup, String?) -> Unit,
) {
    val symbol = MassText.symbol(unit)
    var target by rememberSaveable { mutableStateOf(typed) }
    var setup by rememberSaveable(stateSaver = setupSaver) { mutableStateOf(initial) }
    var barText by rememberSaveable {
        mutableStateOf(initial.bar?.let(PlateCalculator::text).orEmpty())
    }
    var plates by rememberSaveable { mutableStateOf(false) }
    val keyboard = rememberHostDialogKeyboard()
    fun bar(text: String) {
        barText = text
        setup =
            setup.copy(
                bar =
                    EntryNumbers.decimal(text)?.let(PlateCalculator::hundredths)?.takeIf {
                        it in 0..PlateCalculator.MAX_BAR
                    }
            )
    }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { HostDialogTitle("Plate calculator", keyboard) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()).hostDialogKeyboard(keyboard),
                verticalArrangement = Arrangement.spacedBy(CoachSpace.Related),
            ) {
                PlateNumber("Target total ($symbol)", target, "plate-target") { target = it }
                PlateNumber("Bar weight ($symbol)", barText, "plate-bar", ::bar)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip)) {
                    PlateSetup.commonBars(unit).forEach { weight ->
                        CoachFilterChip(
                            setup.bar == weight,
                            { bar(PlateCalculator.text(weight)) },
                            { Text("${PlateCalculator.text(weight)} $symbol") },
                        )
                    }
                }
                PlateAnswer(target, typed, setup, symbol) { done(setup, it) }
                TextButton(
                    { plates = !plates },
                    Modifier.heightIn(min = 48.dp).testTag("plate-stock").semantics {
                        stateDescription = if (plates) "Expanded" else "Collapsed"
                    },
                ) {
                    Text(if (plates) "Plates available ▴" else "Plates available ▾")
                }
                if (plates) PlateStockEditor(setup, symbol) { setup = it }
            }
        },
        confirmButton = {
            TextButton(
                { done(setup, null) },
                Modifier.heightIn(min = 48.dp).testTag("plate-close"),
            ) {
                Text("Close")
            }
        },
    )
}

@Composable
private fun PlateNumber(label: String, value: String, tag: String, change: (String) -> Unit) =
    OutlinedTextField(
        value,
        { if (it.length <= 8) change(it) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth().testTag(tag),
    )

@Composable
private fun PlateAnswer(
    target: String,
    typed: String,
    setup: PlateSetup,
    symbol: String,
    use: (String) -> Unit,
) {
    val bar = setup.bar
    val wanted = EntryNumbers.decimal(target)?.let(PlateCalculator::hundredths)
    Column(
        Modifier.fillMaxWidth().testTag("plate-answer").semantics {
            liveRegion = LiveRegionMode.Polite
        },
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Related),
    ) {
        when {
            bar == null -> Text("Enter what your bar weighs.")
            target.isBlank() -> Text("Enter the total you want to lift, bar included.")
            wanted == null || wanted !in 0..PlateCalculator.MAX_TARGET ->
                Text("Enter the target as a number with up to two decimal places.")
            else -> {
                val answer =
                    remember(wanted, setup) { PlateCalculator.solve(wanted, bar, setup.plates) }
                val exact = answer.exact
                if (exact != null) PlateLoading(exact, symbol, typed, use)
                else {
                    Text(
                        if (wanted < bar)
                            "The empty bar already weighs more than ${PlateCalculator.text(wanted)} $symbol."
                        else
                            "These plates cannot make exactly ${PlateCalculator.text(wanted)} $symbol. The closest are:"
                    )
                    listOfNotNull(answer.lighter, answer.heavier).forEach {
                        PlateLoading(it, symbol, typed, use)
                    }
                }
            }
        }
        QuietNote("Your set changes only if you choose a weight here.")
    }
}

@Composable
private fun PlateLoading(
    loading: PlateCalculator.Loading,
    symbol: String,
    typed: String,
    use: (String) -> Unit,
) {
    val total = PlateCalculator.text(loading.total)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "$total $symbol",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                if (loading.side.isEmpty()) "Empty bar, no plates"
                else
                    "Each side: " +
                        loading.side
                            .groupBy { it }
                            .entries
                            .joinToString(" + ") { (weight, same) ->
                                (if (same.size > 1) "${same.size} × " else "") +
                                    PlateCalculator.text(weight)
                            }
            )
            if (EntryNumbers.decimal(typed)?.let(PlateCalculator::hundredths) != loading.total)
                Button({ use(total) }, Modifier.heightIn(min = 48.dp).testTag("plate-use-$total")) {
                    Text("Use $total $symbol")
                }
        }
    }
}

@Composable
private fun PlateStockEditor(setup: PlateSetup, symbol: String, change: (PlateSetup) -> Unit) {
    var added by rememberSaveable { mutableStateOf("") }
    Text(
        "How many of each plate you have in total. Both sides are loaded the same, so an odd plate is left out.",
        style = MaterialTheme.typography.bodySmall,
    )
    setup.plates.forEach { plate ->
        val name = "${PlateCalculator.text(plate.weight)} $symbol"
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CoachSpace.Tiny),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text("$name × ${plate.count}", Modifier.widthIn(min = 96.dp))
            TextButton(
                { change(setup.with(plate.copy(count = plate.count - 1))) },
                Modifier.size(48.dp).semantics { contentDescription = "Fewer $name plates" },
                enabled = plate.count > 0,
                contentPadding = PaddingValues(0.dp),
            ) {
                Text("−", style = MaterialTheme.typography.titleLarge)
            }
            TextButton(
                { change(setup.with(plate.copy(count = plate.count + 1))) },
                Modifier.size(48.dp).semantics { contentDescription = "More $name plates" },
                enabled = plate.count < PlateCalculator.MAX_COUNT,
                contentPadding = PaddingValues(0.dp),
            ) {
                Text("+", style = MaterialTheme.typography.titleLarge)
            }
            TextButton(
                { change(setup.without(plate.weight)) },
                Modifier.heightIn(min = 48.dp).semantics {
                    contentDescription = "Remove $name plates"
                },
            ) {
                Text("Remove")
            }
        }
    }
    val weight =
        EntryNumbers.decimal(added)?.let(PlateCalculator::hundredths)?.takeIf {
            it in 1..PlateCalculator.MAX_PLATE && setup.plates.none { p -> p.weight == it }
        }
    PlateNumber("Another plate size ($symbol)", added, "plate-new") { added = it }
    TextButton(
        {
            weight?.let { change(setup.with(PlateStock(it, 2))) }
            added = ""
        },
        Modifier.heightIn(min = 48.dp),
        enabled = weight != null && setup.plates.size < PlateCalculator.MAX_SIZES,
    ) {
        Text("Add plate size")
    }
}
