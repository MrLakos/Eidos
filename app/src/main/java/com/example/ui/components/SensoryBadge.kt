package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.Concept
import com.example.model.ConceptShape
import com.example.model.SensorySaturation
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Resolves a concept's display accent color respecting sensory test toggles
 * (color marker on/off and normal/low sensory saturation).
 */
fun resolveConceptColor(
    concept: Concept,
    colorMarkerEnabled: Boolean,
    saturation: SensorySaturation
): Color {
    if (!colorMarkerEnabled) return Color(0xFF94A3B8)
    val base = concept.color
    return if (saturation == SensorySaturation.LOW) {
        // Blend 45% toward cool slate for low sensory saturation mode
        Color(
            red = base.red * 0.58f + 0.42f * 0.52f,
            green = base.green * 0.58f + 0.42f * 0.58f,
            blue = base.blue * 0.58f + 0.42f * 0.66f,
            alpha = 1f
        )
    } else {
        base
    }
}

/**
 * Reusable geometric + pictogram badge for HUD cues, summary chips, and history rows.
 */
@Composable
fun SensoryBadge(
    concept: Concept,
    colorMarkerEnabled: Boolean,
    shapeMarkerEnabled: Boolean,
    saturation: SensorySaturation,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val accent = resolveConceptColor(concept, colorMarkerEnabled, saturation)
    val shape = if (shapeMarkerEnabled) concept.shape else ConceptShape.CIRCLE

    Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = minOf(this.size.width, this.size.height) * 0.44f
        drawConceptShape(
            center = center,
            radius = radius,
            shape = shape,
            fillColor = accent.copy(alpha = 0.16f),
            strokeColor = accent.copy(alpha = 0.85f),
            strokeWidth = 2.dp.toPx()
        )
        drawConceptPictogram(
            iconKey = concept.iconKey,
            center = center,
            size = radius * 0.92f,
            color = accent
        )
    }
}

fun DrawScope.drawConceptShape(
    center: Offset,
    radius: Float,
    shape: ConceptShape,
    fillColor: Color,
    strokeColor: Color,
    strokeWidth: Float
) {
    when (shape) {
        ConceptShape.CIRCLE -> {
            drawCircle(color = fillColor, radius = radius, center = center)
            drawCircle(
                color = strokeColor,
                radius = radius,
                center = center,
                style = Stroke(width = strokeWidth)
            )
        }
        ConceptShape.TRIANGLE -> {
            val path = regularPolygonPath(center, radius * 1.06f, sides = 3, startAngleDeg = -90f)
            drawPath(path = path, color = fillColor)
            drawPath(
                path = path,
                color = strokeColor,
                style = Stroke(width = strokeWidth, join = StrokeJoin.Round)
            )
        }
        ConceptShape.SQUARE -> {
            val path = regularPolygonPath(center, radius * 1.05f, sides = 4, startAngleDeg = -45f)
            drawPath(path = path, color = fillColor)
            drawPath(
                path = path,
                color = strokeColor,
                style = Stroke(width = strokeWidth, join = StrokeJoin.Round)
            )
        }
        ConceptShape.HEXAGON -> {
            val path = regularPolygonPath(center, radius * 1.04f, sides = 6, startAngleDeg = -90f)
            drawPath(path = path, color = fillColor)
            drawPath(
                path = path,
                color = strokeColor,
                style = Stroke(width = strokeWidth, join = StrokeJoin.Round)
            )
        }
        ConceptShape.DIAMOND -> {
            val path = regularPolygonPath(center, radius * 1.08f, sides = 4, startAngleDeg = -90f)
            drawPath(path = path, color = fillColor)
            drawPath(
                path = path,
                color = strokeColor,
                style = Stroke(width = strokeWidth, join = StrokeJoin.Round)
            )
        }
    }
}

private fun regularPolygonPath(
    center: Offset,
    radius: Float,
    sides: Int,
    startAngleDeg: Float
): Path {
    val path = Path()
    for (i in 0 until sides) {
        val rad = (startAngleDeg + i * (360f / sides)) * (PI / 180.0)
        val px = center.x + (cos(rad) * radius).toFloat()
        val py = center.y + (sin(rad) * radius).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    return path
}

/**
 * Clean geometric vector pictograms drawn natively on Canvas for all 12 Nature concepts.
 */
fun DrawScope.drawConceptPictogram(
    iconKey: String,
    center: Offset,
    size: Float,
    color: Color
) {
    val stroke = Stroke(width = (size * 0.14f).coerceAtLeast(1.8f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val cx = center.x
    val cy = center.y
    val r = size * 0.52f

    when (iconKey) {
        "water" -> {
            val drop = Path().apply {
                moveTo(cx, cy - r)
                cubicTo(cx + r * 0.85f, cy - r * 0.05f, cx + r * 0.85f, cy + r * 0.9f, cx, cy + r * 0.95f)
                cubicTo(cx - r * 0.85f, cy + r * 0.9f, cx - r * 0.85f, cy - r * 0.05f, cx, cy - r)
                close()
            }
            drawPath(drop, color = color.copy(alpha = 0.25f))
            drawPath(drop, color = color, style = stroke)
        }
        "tree" -> {
            val crown = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r * 0.78f, cy + r * 0.35f)
                lineTo(cx - r * 0.78f, cy + r * 0.35f)
                close()
            }
            drawPath(crown, color = color.copy(alpha = 0.22f))
            drawPath(crown, color = color, style = stroke)
            drawLine(color, Offset(cx, cy + r * 0.35f), Offset(cx, cy + r * 0.95f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        }
        "plant" -> {
            drawLine(color, Offset(cx, cy + r * 0.9f), Offset(cx, cy - r * 0.2f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            val leftLeaf = Path().apply {
                moveTo(cx, cy + r * 0.2f)
                quadraticTo(cx - r * 0.85f, cy - r * 0.1f, cx - r * 0.65f, cy - r * 0.75f)
                quadraticTo(cx - r * 0.05f, cy - r * 0.55f, cx, cy + r * 0.2f)
            }
            val rightLeaf = Path().apply {
                moveTo(cx, cy + r * 0.05f)
                quadraticTo(cx + r * 0.85f, cy - r * 0.25f, cx + r * 0.65f, cy - r * 0.9f)
                quadraticTo(cx + r * 0.05f, cy - r * 0.65f, cx, cy + r * 0.05f)
            }
            drawPath(leftLeaf, color = color, style = stroke)
            drawPath(rightLeaf, color = color, style = stroke)
        }
        "sun" -> {
            drawCircle(color = color.copy(alpha = 0.25f), radius = r * 0.45f, center = center)
            drawCircle(color = color, radius = r * 0.45f, center = center, style = stroke)
            for (i in 0 until 8) {
                val rad = i * (PI / 4.0)
                val sx = cx + (cos(rad) * r * 0.7f).toFloat()
                val sy = cy + (sin(rad) * r * 0.7f).toFloat()
                val ex = cx + (cos(rad) * r * 1.02f).toFloat()
                val ey = cy + (sin(rad) * r * 1.02f).toFloat()
                drawLine(color, Offset(sx, sy), Offset(ex, ey), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
        }
        "fire" -> {
            val flame = Path().apply {
                moveTo(cx, cy - r)
                cubicTo(cx + r * 0.95f, cy - r * 0.15f, cx + r * 0.8f, cy + r * 0.95f, cx, cy + r * 0.95f)
                cubicTo(cx - r * 0.85f, cy + r * 0.95f, cx - r * 0.85f, cy + r * 0.05f, cx - r * 0.2f, cy - r * 0.35f)
                quadraticTo(cx - r * 0.15f, cy - r * 0.7f, cx, cy - r)
                close()
            }
            drawPath(flame, color = color.copy(alpha = 0.24f))
            drawPath(flame, color = color, style = stroke)
        }
        "stone" -> {
            val rock = Path().apply {
                moveTo(cx - r * 0.8f, cy + r * 0.55f)
                lineTo(cx - r * 0.55f, cy - r * 0.5f)
                lineTo(cx + r * 0.2f, cy - r * 0.75f)
                lineTo(cx + r * 0.85f, cy - r * 0.1f)
                lineTo(cx + r * 0.65f, cy + r * 0.65f)
                close()
            }
            drawPath(rock, color = color.copy(alpha = 0.22f))
            drawPath(rock, color = color, style = stroke)
        }
        "rain" -> {
            val offsets = listOf(-0.48f, 0f, 0.48f)
            offsets.forEachIndexed { idx, ox ->
                val yShift = if (idx == 1) -0.15f else 0.12f
                drawLine(
                    color = color,
                    start = Offset(cx + r * ox + r * 0.14f, cy - r * 0.55f + r * yShift),
                    end = Offset(cx + r * ox - r * 0.14f, cy + r * 0.55f + r * yShift),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round
                )
            }
        }
        "river" -> {
            for (row in listOf(-0.28f, 0.32f)) {
                val wave = Path().apply {
                    val y0 = cy + r * row
                    moveTo(cx - r * 0.9f, y0)
                    quadraticTo(cx - r * 0.45f, y0 - r * 0.35f, cx, y0)
                    quadraticTo(cx + r * 0.45f, y0 + r * 0.35f, cx + r * 0.9f, y0)
                }
                drawPath(wave, color = color, style = stroke)
            }
        }
        "ice" -> {
            for (i in 0 until 3) {
                val rad = (i * 60.0) * (PI / 180.0)
                val dx = (cos(rad) * r * 0.9f).toFloat()
                val dy = (sin(rad) * r * 0.9f).toFloat()
                drawLine(color, Offset(cx - dx, cy - dy), Offset(cx + dx, cy + dy), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
            drawCircle(color = color, radius = r * 0.22f, center = center, style = stroke)
        }
        "cloud" -> {
            val cloud = Path().apply {
                moveTo(cx - r * 0.65f, cy + r * 0.45f)
                cubicTo(cx - r * 1.05f, cy + r * 0.45f, cx - r * 0.95f, cy - r * 0.2f, cx - r * 0.45f, cy - r * 0.22f)
                cubicTo(cx - r * 0.32f, cy - r * 0.8f, cx + r * 0.45f, cy - r * 0.78f, cx + r * 0.52f, cy - r * 0.15f)
                cubicTo(cx + r * 1.0f, cy - r * 0.12f, cx + r * 0.98f, cy + r * 0.45f, cx + r * 0.58f, cy + r * 0.45f)
                close()
            }
            drawPath(cloud, color = color.copy(alpha = 0.22f))
            drawPath(cloud, color = color, style = stroke)
        }
        "grow" -> {
            drawLine(color, Offset(cx, cy + r * 0.85f), Offset(cx, cy - r * 0.85f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            val arrow = Path().apply {
                moveTo(cx - r * 0.5f, cy - r * 0.3f)
                lineTo(cx, cy - r * 0.85f)
                lineTo(cx + r * 0.5f, cy - r * 0.3f)
            }
            drawPath(arrow, color = color, style = stroke)
            drawLine(color, Offset(cx - r * 0.55f, cy + r * 0.85f), Offset(cx + r * 0.55f, cy + r * 0.85f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        }
        "drink" -> {
            val cup = Path().apply {
                moveTo(cx - r * 0.62f, cy - r * 0.7f)
                lineTo(cx - r * 0.42f, cy + r * 0.78f)
                lineTo(cx + r * 0.42f, cy + r * 0.78f)
                lineTo(cx + r * 0.62f, cy - r * 0.7f)
                close()
            }
            drawPath(cup, color = color.copy(alpha = 0.20f))
            drawPath(cup, color = color, style = stroke)
            drawLine(color, Offset(cx - r * 0.46f, cy - r * 0.08f), Offset(cx + r * 0.46f, cy - r * 0.08f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        }
        else -> {
            drawCircle(color = color, radius = r * 0.45f, center = center, style = stroke)
        }
    }
}
