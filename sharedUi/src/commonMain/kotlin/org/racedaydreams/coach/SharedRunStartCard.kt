package org.racedaydreams.coach

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The moment before a run: what will be recorded, in one sentence, and a single dominant start
 * action. Platforms supply the start command, including any permission request.
 */
@Composable
fun SharedRunStartCard(
    title: String,
    description: String,
    startLabel: String,
    enabled: Boolean = true,
    onStart: () -> Unit,
) {
    val colours = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = colours.surfaceContainerHigh,
        border = BorderStroke(1.dp, colours.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth().testTag("run-start-card"),
    ) {
        Column(
            Modifier.padding(CoachSpace.Inset),
            verticalArrangement = Arrangement.spacedBy(CoachSpace.Card),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(8.dp).clip(RoundedCornerShape(50)).background(colours.primary))
                Text(
                    "Phone GPS",
                    style = MaterialTheme.typography.labelLarge,
                    color = colours.onSurfaceVariant,
                )
            }
            Text(
                title,
                style =
                    MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                    ),
            )
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = colours.onSurfaceVariant,
            )
            Button(
                onClick = onStart,
                enabled = enabled,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
            ) {
                Box(Modifier.clearAndSetSemantics {}) {
                    GlyphIcon(Glyph.PLAY, colours.onPrimary, 26.dp)
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    startLabel,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
