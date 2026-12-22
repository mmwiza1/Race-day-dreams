package org.racedaydreams.coach

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

/**
 * A horizontally scrolling chip row whose clipped edges fade while more chips lie beyond them, so a
 * row that happens to end exactly at the edge still shows it continues. The fade is drawn with
 * DstOut over the row itself (theme-independent) and is purely visual.
 */
@Composable
internal fun LibraryChipScrollRow(content: @Composable RowScope.() -> Unit) {
    val scroll = rememberScrollState()
    Row(
        Modifier.fillMaxWidth()
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                val fade = 32.dp.toPx()
                if (scroll.canScrollForward)
                    drawRect(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, Color.Black),
                            startX = size.width - fade,
                            endX = size.width,
                        ),
                        blendMode = BlendMode.DstOut,
                    )
                if (scroll.canScrollBackward)
                    drawRect(
                        Brush.horizontalGradient(
                            listOf(Color.Black, Color.Transparent),
                            startX = 0f,
                            endX = fade,
                        ),
                        blendMode = BlendMode.DstOut,
                    )
            }
            .horizontalScroll(scroll),
        horizontalArrangement = Arrangement.spacedBy(CoachSpace.Chip),
        content = content,
    )
}

@Composable
fun LibrarySearchIcon() {
    val colour = LocalContentColor.current
    Canvas(Modifier.size(24.dp)) {
        drawCircle(
            colour,
            size.minDimension * .27f,
            Offset(size.width * .42f, size.height * .42f),
            style = Stroke(2.dp.toPx()),
        )
        drawLine(
            colour,
            Offset(size.width * .62f, size.height * .62f),
            Offset(size.width * .88f, size.height * .88f),
            2.dp.toPx(),
        )
    }
}

/** Decorative "opens a page" chevron, shared with the expressive rows; hidden from readers. */
@Composable
fun LibraryOpenIcon() {
    GlyphIcon(Glyph.CHEVRON, MaterialTheme.colorScheme.onSurfaceVariant, 20.dp)
}

@Composable
fun LibraryMovementIcon() {
    val colour = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(Modifier.fillMaxSize()) {
        drawLine(
            colour,
            Offset(size.width * .2f, size.height * .5f),
            Offset(size.width * .8f, size.height * .5f),
            2.dp.toPx(),
        )
        for (x in listOf(.2f, .8f)) drawLine(
            colour,
            Offset(size.width * x, size.height * .25f),
            Offset(size.width * x, size.height * .75f),
            4.dp.toPx(),
        )
    }
}

/** Compact, readable at200%; name/alias matching remains owned by the existing callers. */
@Composable
fun CoachExerciseSearch(query: String, change: (String) -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    OutlinedTextField(
        value = query,
        onValueChange = change,
        label = { Text("Search") },
        placeholder = { Text("Name or alias") },
        modifier =
            Modifier.fillMaxWidth().testTag("exercise-search").semantics {
                contentDescription = "Search exercises by name or alias"
            },
        singleLine = true,
        shape = MaterialTheme.shapes.extraLarge,
        leadingIcon = { LibrarySearchIcon() },
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions =
            KeyboardActions(
                onSearch = {
                    // Leaving the field keeps the keyboard from returning over the results.
                    focus.clearFocus()
                    keyboard?.hide()
                }
            ),
    )
}
