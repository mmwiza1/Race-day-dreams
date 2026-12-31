package org.racedaydreams.coach

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** A readable column in the middle of a wide screen (C1-08); no change on a phone. */
fun Modifier.readableWidth(): Modifier =
    fillMaxWidth()
        .wrapContentWidth(androidx.compose.ui.Alignment.CenterHorizontally)
        .widthIn(max = 840.dp)
        .fillMaxWidth()

@Composable
fun CoachPage(content: @Composable ColumnScope.() -> Unit) {
    val scroll = rememberScrollState()
    HostScrollToTop(scroll)
    Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.TopCenter) {
        Column(
            Modifier.fillMaxHeight()
                .widthIn(max = 840.dp)
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(scroll)
                .padding(CoachSpace.Screen),
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Card),
            content = content,
        )
    }
}

@Composable
fun CoachHeading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
fun CoachButton(text: String, onClick: () -> Unit) {
    Button(
        onClick,
        Modifier.fillMaxWidth().heightIn(min = 56.dp),
        contentPadding = PaddingValues(horizontal = CoachSpace.Inset, vertical = CoachSpace.Related),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun CoachCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors =
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            Modifier.padding(CoachSpace.Inset),
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Related),
            content = content,
        )
    }
}

/** A visible loading label and the Material progress indicator's built-in accessibility state. */
@Composable
fun CoachLoading(label: String) {
    Column(
        Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(CoachSpace.Related),
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}

/** A brief wait: a bar without visible words, so nothing jumps, that screen readers can name. */
@Composable
fun CoachBusy(label: String) {
    LinearProgressIndicator(Modifier.fillMaxWidth().semantics { contentDescription = label })
}
