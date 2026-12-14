package org.racedaydreams.coach.anatomy

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.racedaydreams.coach.WhyDetails
import org.racedaydreams.domain.strength.BodySide
import org.racedaydreams.domain.strength.MuscleRegion
import org.racedaydreams.domain.strength.MuscleRole

internal enum class MuscleView {
    FRONT,
    BACK,
}

/** One drawable outline. [region] is null for non-muscle anatomy (head, hands, feet, joints). */
@Immutable
internal class MuscleShape(
    val view: MuscleView,
    val region: MuscleRegion?,
    val side: BodySide?,
    val offsetX: Float,
    val path: String,
)

/** Colours chosen so the three levels differ in brightness, not only hue (see the I-1 notes). */
@Immutable
data class MuscleMapPalette(
    val body: Color,
    val neutral: Color,
    val secondary: Color,
    val primary: Color,
    val stretched: Color,
    val outline: Color,
) {
    fun fill(role: MuscleRole?): Color =
        when (role) {
            MuscleRole.PRIMARY -> primary
            MuscleRole.SECONDARY -> secondary
            MuscleRole.STRETCHED -> stretched
            null -> neutral
        }

    companion object {
        val Light =
            MuscleMapPalette(
                body = Color(0xFFEEEEEE),
                neutral = Color(0xFFD6D6D6),
                secondary = Color(0xFFF47C7C),
                primary = Color(0xFFC81E24),
                stretched = Color(0xFF7FA8E0),
                outline = Color(0xFF303030),
            )
        val Dark =
            MuscleMapPalette(
                body = Color(0xFF3A3A3A),
                neutral = Color(0xFF4E4E4E),
                secondary = Color(0xFFB35656),
                primary = Color(0xFFFF5A5A),
                stretched = Color(0xFF4C78B5),
                outline = Color(0xFF0B0B0B),
            )

        @Composable
        fun current(): MuscleMapPalette =
            if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Dark else Light
    }
}

private val parsedShapes: List<Pair<MuscleShape, Path>> by lazy {
    MuscleMapGeometry.shapes.map { it to PathParser().parsePathString(it.path).toPath() }
}

/**
 * Front and back views drawn from the one shared geometry. [roleOf] decides each region's colour,
 * so the same component serves exercise targets now and coverage summaries later. The drawing
 * carries [description] as its only accessibility text.
 */
@Composable
fun MuscleMapFigure(
    description: String,
    roleOf: (MuscleRegion, BodySide?) -> MuscleRole?,
    modifier: Modifier = Modifier,
    width: Dp = 176.dp,
    palette: MuscleMapPalette = MuscleMapPalette.current(),
) {
    Column(modifier.width(width)) {
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            listOf("Front", "Back").forEach {
                Text(
                    it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        val shapes = remember { parsedShapes }
        Canvas(
            Modifier.width(width)
                .aspectRatio(MuscleMapGeometry.WIDTH / MuscleMapGeometry.HEIGHT)
                .semantics { contentDescription = description }
        ) {
            val unit = size.width / MuscleMapGeometry.WIDTH
            val stroke = Stroke(width = 0.22f, join = StrokeJoin.Round)
            scale(unit, unit, pivot = Offset.Zero) {
                for ((shape, path) in shapes) {
                    val role = shape.region?.let { roleOf(it, shape.side) }
                    val fill = if (shape.region == null) palette.body else palette.fill(role)
                    translate(left = shape.offsetX + 0.5f, top = 0.5f) {
                        drawPath(path, fill, style = Fill)
                        // 7E: stretched regions are also striped, because the stretch and
                        // secondary colours are close in brightness.
                        if (role == MuscleRole.STRETCHED)
                            clipPath(path) {
                                stripes(
                                    palette.outline.copy(alpha = 0.55f),
                                    0.25f,
                                    1.4f,
                                    path.getBounds(),
                                )
                            }
                        drawPath(path, palette.outline, style = stroke)
                    }
                }
            }
        }
    }
}

/** Diagonal stripes across [area], [gap] apart, as a non-colour stretch cue. */
private fun DrawScope.stripes(colour: Color, width: Float, gap: Float, area: Rect) {
    var x = area.left - area.height
    while (x < area.right) {
        drawLine(colour, Offset(x, area.bottom), Offset(x + area.height, area.top), width)
        x += gap
    }
}

/** Compact legend: only the roles shown, each with a word, never colour alone. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun MuscleMapLegend(
    roles: List<MuscleRole>,
    modifier: Modifier = Modifier,
    palette: MuscleMapPalette = MuscleMapPalette.current(),
    /** Words for each role; training-coverage maps say "Direct sets" rather than "Primary". */
    label: (MuscleRole) -> String = ::defaultLegendLabel,
) {
    // Wraps at large text instead of clipping the last label.
    androidx.compose.foundation.layout.FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        roles.forEach { role ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(14.dp)
                        .background(palette.fill(role), RoundedCornerShape(3.dp))
                        .then(
                            if (role == MuscleRole.STRETCHED)
                                Modifier.drawBehind {
                                    clipRect {
                                        stripes(
                                            palette.outline.copy(alpha = 0.55f),
                                            1.dp.toPx(),
                                            4.dp.toPx(),
                                            size.toRect(),
                                        )
                                    }
                                }
                            else Modifier
                        )
                        .border(1.dp, palette.outline, RoundedCornerShape(3.dp))
                )
                Spacer(Modifier.width(6.dp))
                Text(label(role), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/**
 * The exercise-detail block: figure, compact legend and an optional "Muscle names" list. Names are
 * always in the figure's spoken description, so the expander is for sighted readers who want them.
 */
@Composable
fun ExerciseMuscleMap(
    exerciseName: String,
    targets: org.racedaydreams.domain.strength.MuscleTargets,
    modifier: Modifier = Modifier,
) {
    val roles = buildList {
        if (targets.primary().isNotEmpty()) add(MuscleRole.PRIMARY)
        if (targets.secondary().isNotEmpty()) add(MuscleRole.SECONDARY)
        if (targets.stretched().isNotEmpty()) add(MuscleRole.STRETCHED)
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            MuscleMapFigure(targets.accessibleDescription(exerciseName), targets::roleOf)
        }
        MuscleMapLegend(roles, Modifier.align(Alignment.CenterHorizontally))
        WhyDetails("Muscle names") {
            if (targets.primary().isNotEmpty())
                Text(
                    "Primary: " + names(targets.primary()),
                    style = MaterialTheme.typography.bodyMedium,
                )
            if (targets.secondary().isNotEmpty())
                Text(
                    "Secondary: " + names(targets.secondary()),
                    style = MaterialTheme.typography.bodyMedium,
                )
            if (targets.stretched().isNotEmpty())
                Text(
                    "Stretched or mobilised (not strength work): " + names(targets.stretched()),
                    style = MaterialTheme.typography.bodyMedium,
                )
            targets.deepNote()?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                "Shows the muscles this exercise is intended to train, not measured muscle activity.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun names(regions: Set<MuscleRegion>): String =
    MuscleRegion.entries.filter { it in regions }.joinToString(", ") { it.label() }

internal fun defaultLegendLabel(role: MuscleRole): String =
    when (role) {
        MuscleRole.PRIMARY -> "Primary"
        MuscleRole.SECONDARY -> "Secondary"
        MuscleRole.STRETCHED -> "Stretch / mobility"
    }
