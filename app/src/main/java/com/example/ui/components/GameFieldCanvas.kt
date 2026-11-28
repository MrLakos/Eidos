package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AnimationIntensity
import com.example.model.BallState
import com.example.model.ConceptShape
import com.example.model.ControlMode
import com.example.model.EidosSettings
import com.example.model.FeedbackPulse
import com.example.model.SensorySaturation
import com.example.model.TargetLabelMode
import com.example.model.TargetZone
import com.example.ui.theme.EidosBgDeep
import com.example.ui.theme.EidosCyan
import com.example.ui.theme.EidosCyanGlow
import com.example.ui.theme.EidosOutline
import com.example.ui.theme.EidosSurface
import com.example.ui.theme.EidosTextPrimary
import kotlin.math.roundToInt

/**
 * Interactive EIDOS game field rendering the deep blue-graphite arena, concentric guide geometry,
 * sensory target zones with progress arcs, legible floating concept labels, luminous trail,
 * and volumetric glowing orb.
 * Supports smooth manual drag input when in MANUAL control mode.
 */
@Composable
fun GameFieldCanvas(
    ball: BallState,
    targets: List<TargetZone>,
    activeTargetId: String?,
    holdProgress: Float,
    feedbackPulses: List<FeedbackPulse>,
    settings: EidosSettings,
    showNeutralGuide: Boolean = false,
    onFieldSizeChanged: (Float, Float) -> Unit,
    onManualDrag: (Float, Float) -> Unit,
    onManualRelease: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                val padPx = with(density) { 16.dp.toPx() }
                val arenaW = (size.width - padPx * 2f).coerceAtLeast(1f)
                val arenaH = (size.height - padPx * 2f).coerceAtLeast(1f)
                onFieldSizeChanged(arenaW, arenaH)
            }
    ) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val padPx = with(density) { 16.dp.toPx() }
        val arenaW = (widthPx - padPx * 2f).coerceAtLeast(1f)
        val arenaH = (heightPx - padPx * 2f).coerceAtLeast(1f)
        val halfW = arenaW / 2f
        val halfH = arenaH / 2f
        val unitRadius = minOf(halfW, halfH)
        val centerX = widthPx / 2f
        val centerY = heightPx / 2f

        LaunchedEffect(arenaW, arenaH) {
            onFieldSizeChanged(arenaW, arenaH)
        }

        val pointerMod = if (settings.controlMode == ControlMode.MANUAL) {
            Modifier.pointerInput(widthPx, heightPx, settings.controlMode) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val nx0 = ((down.position.x - centerX) / halfW).coerceIn(-1f, 1f)
                    val ny0 = ((down.position.y - centerY) / halfH).coerceIn(-1f, 1f)
                    onManualDrag(nx0, ny0)
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull()
                        if (change != null && change.pressed) {
                            val nx = ((change.position.x - centerX) / halfW).coerceIn(-1f, 1f)
                            val ny = ((change.position.y - centerY) / halfH).coerceIn(-1f, 1f)
                            onManualDrag(nx, ny)
                        }
                    } while (event.changes.any { it.pressed })
                    onManualRelease()
                }
            }
        } else {
            Modifier
        }

        Box(modifier = Modifier.fillMaxSize().then(pointerMod)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val p = 16.dp.toPx()
                val aw = (size.width - p * 2f).coerceAtLeast(1f)
                val ah = (size.height - p * 2f).coerceAtLeast(1f)
                val hw = aw / 2f
                val hh = ah / 2f
                val unit = minOf(hw, hh)

                // 1. Deep atmospheric radial field backdrop
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF101A30),
                            Color(0xFF0A1020),
                            EidosBgDeep
                        ),
                        center = Offset(cx, cy),
                        radius = maxOf(aw, ah) * 0.72f
                    ),
                    topLeft = Offset(p, p),
                    size = Size(aw, ah),
                    cornerRadius = CornerRadius(28.dp.toPx())
                )

                // 2. Subtle geometric guide rings & cardinal hairlines
                val guideAlpha = if (settings.sensorySaturation == SensorySaturation.LOW) 0.14f else 0.22f
                for (factor in listOf(0.28f, 0.58f, 0.88f)) {
                    drawCircle(
                        color = EidosOutline.copy(alpha = guideAlpha),
                        radius = unit * factor,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
                drawLine(
                    color = EidosOutline.copy(alpha = guideAlpha * 0.7f),
                    start = Offset(cx - hw * 0.88f, cy),
                    end = Offset(cx + hw * 0.88f, cy),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = EidosOutline.copy(alpha = guideAlpha * 0.7f),
                    start = Offset(cx, cy - hh * 0.88f),
                    end = Offset(cx, cy + hh * 0.88f),
                    strokeWidth = 1.dp.toPx()
                )

                // Calibration neutral target crosshair
                if (showNeutralGuide) {
                    val neutralR = unit * 0.18f
                    drawCircle(
                        color = EidosCyan.copy(alpha = 0.12f),
                        radius = neutralR,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = EidosCyan.copy(alpha = 0.55f),
                        radius = neutralR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                    drawCircle(
                        color = EidosCyanGlow.copy(alpha = 0.75f),
                        radius = 3.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                }

                // 3. Soft boundary border with subtle collision feedback glow
                val hitGlow = ball.boundaryHitIntensity.coerceIn(0f, 1f)
                val borderColor = if (hitGlow > 0.05f) {
                    Color(
                        red = EidosOutline.red + (EidosCyan.red - EidosOutline.red) * hitGlow,
                        green = EidosOutline.green + (EidosCyan.green - EidosOutline.green) * hitGlow,
                        blue = EidosOutline.blue + (EidosCyan.blue - EidosOutline.blue) * hitGlow,
                        alpha = 0.55f + hitGlow * 0.4f
                    )
                } else {
                    EidosOutline.copy(alpha = 0.55f)
                }
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(p, p),
                    size = Size(aw, ah),
                    cornerRadius = CornerRadius(28.dp.toPx()),
                    style = Stroke(width = (1.5f + hitGlow * 1.8f).dp.toPx())
                )

                // 4. Target Zones
                targets.forEach { target ->
                    val tx = cx + target.normX * hw
                    val ty = cy + target.normY * hh
                    val tr = target.radiusNorm * unit
                    val isHovered = target.id == activeTargetId
                    val accent = resolveConceptColor(
                        concept = target.concept,
                        colorMarkerEnabled = settings.colorMarkerEnabled,
                        saturation = settings.sensorySaturation
                    )
                    val dimFactor = if (target.wrongTriggered) 0.38f else 1f
                    val zoneShape = if (settings.shapeMarkerEnabled) target.concept.shape else ConceptShape.CIRCLE

                    // Ambient outer halo when hovered
                    if (isHovered && settings.animationIntensity == AnimationIntensity.NORMAL) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.24f),
                                    Color.Transparent
                                ),
                                center = Offset(tx, ty),
                                radius = tr * 1.48f
                            ),
                            radius = tr * 1.48f,
                            center = Offset(tx, ty)
                        )
                    }

                    // Zone geometric body
                    drawConceptShape(
                        center = Offset(tx, ty),
                        radius = tr,
                        shape = zoneShape,
                        fillColor = accent.copy(alpha = (if (isHovered) 0.22f else 0.11f) * dimFactor),
                        strokeColor = accent.copy(alpha = (if (isHovered) 0.92f else 0.58f) * dimFactor),
                        strokeWidth = (if (isHovered) 2.6f else 1.8f).dp.toPx()
                    )

                    // Pictogram inside target
                    drawConceptPictogram(
                        iconKey = target.concept.iconKey,
                        center = Offset(tx, ty),
                        size = tr * 0.84f,
                        color = accent.copy(alpha = 0.92f * dimFactor)
                    )

                    // Smooth hold progress ring
                    if (isHovered && holdProgress > 0.01f) {
                        val arcRadius = tr + 7.dp.toPx()
                        drawArc(
                            color = accent.copy(alpha = 0.22f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(tx - arcRadius, ty - arcRadius),
                            size = Size(arcRadius * 2f, arcRadius * 2f),
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = accent,
                            startAngle = -90f,
                            sweepAngle = 360f * holdProgress.coerceIn(0f, 1f),
                            useCenter = false,
                            topLeft = Offset(tx - arcRadius, ty - arcRadius),
                            size = Size(arcRadius * 2f, arcRadius * 2f),
                            style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // 5. Gentle confirmation / error expanding ripples (no harsh flashes)
                feedbackPulses.forEach { pulse ->
                    val px = cx + pulse.normX * hw
                    val py = cy + pulse.normY * hh
                    val ease = 1f - (1f - pulse.progress) * (1f - pulse.progress)
                    val alpha = (1f - pulse.progress).coerceIn(0f, 1f) *
                        if (settings.animationIntensity == AnimationIntensity.REDUCED) 0.4f else 0.72f
                    val radius = unit * (0.14f + ease * 0.24f)
                    drawCircle(
                        color = pulse.color.copy(alpha = alpha),
                        radius = radius,
                        center = Offset(px, py),
                        style = Stroke(width = (3.5f * (1f - pulse.progress) + 1f).dp.toPx())
                    )
                }

                // 6. Velocity-scaled luminous orb trail
                val trail = ball.trail
                val ballR = (unit * 0.058f).coerceIn(13.dp.toPx(), 22.dp.toPx())
                if (trail.size > 1) {
                    val trailGain = if (settings.animationIntensity == AnimationIntensity.REDUCED) 0.45f else 1f
                    trail.forEachIndexed { idx, pt ->
                        val frac = (idx + 1).toFloat() / trail.size.toFloat()
                        val alpha = (frac * frac) * (0.08f + pt.speedNorm * 0.28f) * trailGain
                        val ptR = ballR * (0.35f + 0.55f * frac)
                        drawCircle(
                            color = EidosCyan.copy(alpha = alpha.coerceIn(0f, 0.35f)),
                            radius = ptR,
                            center = Offset(cx + pt.normX * hw, cy + pt.normY * hh)
                        )
                    }
                }

                // 7. Volumetric glowing EIDOS orb
                val bx = cx + ball.normX * hw
                val by = cy + ball.normY * hh

                // Outer soft luminous halo
                val haloScale = if (settings.animationIntensity == AnimationIntensity.REDUCED) 1.85f else 2.4f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            EidosCyan.copy(alpha = 0.32f + ball.speedNorm * 0.14f),
                            EidosCyan.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(bx, by),
                        radius = ballR * haloScale
                    ),
                    radius = ballR * haloScale,
                    center = Offset(bx, by)
                )

                // Shifted 3D specular center responding subtly to velocity
                val tiltShiftX = (ball.vx * 0.22f).coerceIn(-0.28f, 0.28f) * ballR
                val tiltShiftY = (ball.vy * 0.22f).coerceIn(-0.28f, 0.28f) * ballR
                val highlightCenter = Offset(
                    bx - ballR * 0.26f + tiltShiftX,
                    by - ballR * 0.28f + tiltShiftY
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFF5FEFF),
                            EidosCyanGlow,
                            EidosCyan,
                            Color(0xFF0369A1)
                        ),
                        center = highlightCenter,
                        radius = ballR * 1.25f
                    ),
                    radius = ballR,
                    center = Offset(bx, by)
                )

                // Crisp luminous rim
                drawCircle(
                    color = Color.White.copy(alpha = if (activeTargetId != null) 0.72f else 0.38f),
                    radius = ballR,
                    center = Offset(bx, by),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }

            // 8. High-contrast Compose text labels anchored cleanly beneath each target zone
            targets.forEach { target ->
                val tx = centerX + target.normX * halfW
                val ty = centerY + target.normY * halfH
                val tr = target.radiusNorm * unitRadius
                val labelText = when (target.labelMode) {
                    TargetLabelMode.BOTH -> "${target.concept.ru} / ${target.concept.en}"
                    TargetLabelMode.RU_ONLY -> target.concept.ru
                    TargetLabelMode.EN_ONLY -> target.concept.en
                    TargetLabelMode.SYMBOL_ONLY -> ""
                }
                if (labelText.isNotEmpty()) {
                    val accent = resolveConceptColor(
                        concept = target.concept,
                        colorMarkerEnabled = settings.colorMarkerEnabled,
                        saturation = settings.sensorySaturation
                    )
                    val isNearBottom = target.normY > 0.62f
                    val marginPx = with(density) { 8.dp.toPx() }
                    val minX = padPx + marginPx
                    val maxX = widthPx - padPx - marginPx

                    Surface(
                        color = EidosSurface.copy(alpha = if (target.wrongTriggered) 0.45f else 0.88f),
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            width = 1.dp,
                            color = accent.copy(alpha = if (target.id == activeTargetId) 0.88f else 0.38f)
                        ),
                        modifier = Modifier.layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                            val desiredX = tx - placeable.width / 2f
                            val clampedX = desiredX.coerceIn(
                                minX,
                                (maxX - placeable.width).coerceAtLeast(minX)
                            )
                            val desiredY = if (isNearBottom) {
                                ty - tr - placeable.height - marginPx
                            } else {
                                ty + tr + marginPx
                            }
                            val clampedY = desiredY.coerceIn(
                                padPx + marginPx,
                                (heightPx - padPx - marginPx - placeable.height).coerceAtLeast(padPx)
                            )
                            layout(constraints.maxWidth, constraints.maxHeight) {
                                placeable.placeRelative(clampedX.roundToInt(), clampedY.roundToInt())
                            }
                        }
                    ) {
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp
                            ),
                            color = if (target.wrongTriggered) {
                                EidosTextPrimary.copy(alpha = 0.45f)
                            } else {
                                EidosTextPrimary
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
