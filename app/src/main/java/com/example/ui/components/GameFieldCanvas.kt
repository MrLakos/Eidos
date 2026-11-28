package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AnchorNode
import com.example.model.AnimationIntensity
import com.example.model.BallState
import com.example.model.ConceptShape
import com.example.model.ControlMode
import com.example.model.EidosSettings
import com.example.model.FeedbackPulse
import com.example.model.SensorySaturation
import com.example.model.SparkParticle
import com.example.model.TargetLabelMode
import com.example.model.TargetZone
import com.example.model.TaskType
import com.example.ui.theme.EidosAmber
import com.example.ui.theme.EidosBgDeep
import com.example.ui.theme.EidosCyan
import com.example.ui.theme.EidosCyanGlow
import com.example.ui.theme.EidosMint
import com.example.ui.theme.EidosOutline
import com.example.ui.theme.EidosSurface
import com.example.ui.theme.EidosTextPrimary
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 3-Layer Interactive EIDOS Field:
 * - Layer 1 (Bottom Canvas): Deep arena, mode-distinct geometry (Hold resonance waves /
 *   Recognition precision radar / Relation constellation anchor & energy bridges), target zones & progress rings.
 * - Layer 2 (Middle Compose Overlay): Legible concept labels positioned cleanly below/above targets.
 * - Layer 3 (Top Canvas): Luminous orb trail, Volumetric Glowing Orb (ALWAYS above text!), shockwaves, & sparks.
 */
@Composable
fun GameFieldCanvas(
    ball: BallState,
    targets: List<TargetZone>,
    activeTargetId: String?,
    holdProgress: Float,
    feedbackPulses: List<FeedbackPulse>,
    settings: EidosSettings,
    taskType: TaskType? = null,
    anchorNode: AnchorNode? = null,
    particles: List<SparkParticle> = emptyList(),
    orbPulseIntensity: Float = 0f,
    orbAccentColor: Color = EidosCyan,
    fieldAccentFlash: Float = 0f,
    fieldFlashColor: Color = EidosCyan,
    ambientClockSec: Float = 0f,
    taskSpawnProgress: Float = 1f,
    showNeutralGuide: Boolean = false,
    autoCalibProgress: Float = 0f,
    onFieldSizeChanged: (Float, Float) -> Unit,
    onManualDrag: (Float, Float) -> Unit,
    onManualRelease: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val reducedMotion = settings.animationIntensity == AnimationIntensity.REDUCED

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                val padPx = with(density) { 14.dp.toPx() }
                val arenaW = (size.width - padPx * 2f).coerceAtLeast(1f)
                val arenaH = (size.height - padPx * 2f).coerceAtLeast(1f)
                onFieldSizeChanged(arenaW, arenaH)
            }
    ) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val padPx = with(density) { 14.dp.toPx() }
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

            // =================================================================
            // LAYER 1 (BOTTOM): Arena, Mode-Distinct Geometry, Anchor & Targets
            // =================================================================
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val p = 14.dp.toPx()
                val aw = (size.width - p * 2f).coerceAtLeast(1f)
                val ah = (size.height - p * 2f).coerceAtLeast(1f)
                val hw = aw / 2f
                val hh = ah / 2f
                val unit = minOf(hw, hh)

                val modeTint = when (taskType) {
                    TaskType.HOLD -> EidosCyan
                    TaskType.RECOGNITION -> EidosMint
                    TaskType.RELATION -> EidosAmber
                    null -> EidosCyan
                }

                // 1. Deep atmospheric field backdrop subtly tinted by current mode
                val centerTint = Color(
                    red = 0.055f + modeTint.red * 0.055f,
                    green = 0.085f + modeTint.green * 0.055f,
                    blue = 0.165f + modeTint.blue * 0.055f,
                    alpha = 1f
                )
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(centerTint, Color(0xFF0A1020), EidosBgDeep),
                        center = Offset(cx, cy),
                        radius = maxOf(aw, ah) * 0.74f
                    ),
                    topLeft = Offset(p, p),
                    size = Size(aw, ah),
                    cornerRadius = CornerRadius(28.dp.toPx())
                )

                // 2. Mode-distinct spatial geometry
                val guideAlpha = if (settings.sensorySaturation == SensorySaturation.LOW) 0.14f else 0.24f
                when (taskType) {
                    TaskType.HOLD -> {
                        // Subtle concentric sanctuary rings around center + breathing sonar waves around target
                        for (factor in listOf(0.32f, 0.64f)) {
                            drawCircle(
                                color = EidosCyan.copy(alpha = guideAlpha * 0.65f),
                                radius = unit * factor,
                                center = Offset(cx, cy),
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                        val holdTarget = targets.firstOrNull()
                        if (holdTarget != null) {
                            val tx = cx + holdTarget.normX * hw
                            val ty = cy + holdTarget.normY * hh
                            val tr = holdTarget.radiusNorm * unit
                            val wavePhase = if (reducedMotion) 0.4f else ((ambientClockSec * 0.45f) % 1f)
                            for (w in 0..1) {
                                val phase = (wavePhase + w * 0.5f) % 1f
                                val r = tr * (1.08f + phase * 0.95f)
                                val a = (1f - phase) * (if (activeTargetId != null) 0.34f else 0.20f)
                                drawCircle(
                                    color = modeTint.copy(alpha = a.coerceIn(0f, 0.4f)),
                                    radius = r,
                                    center = Offset(tx, ty),
                                    style = Stroke(width = 1.4.dp.toPx())
                                )
                            }
                        }
                    }

                    TaskType.RECOGNITION -> {
                        // Crisp precision radar compass + directional spokes toward each target
                        for (factor in listOf(0.26f, 0.56f, 0.86f)) {
                            drawCircle(
                                color = EidosMint.copy(alpha = guideAlpha * 0.55f),
                                radius = unit * factor,
                                center = Offset(cx, cy),
                                style = Stroke(
                                    width = 1.dp.toPx(),
                                    pathEffect = if (factor > 0.5f) {
                                        PathEffect.dashPathEffect(floatArrayOf(8f, 10f))
                                    } else null
                                )
                            )
                        }
                        drawLine(
                            color = EidosMint.copy(alpha = guideAlpha * 0.42f),
                            start = Offset(cx - hw * 0.86f, cy),
                            end = Offset(cx + hw * 0.86f, cy),
                            strokeWidth = 1.dp.toPx()
                        )
                        drawLine(
                            color = EidosMint.copy(alpha = guideAlpha * 0.42f),
                            start = Offset(cx, cy - hh * 0.86f),
                            end = Offset(cx, cy + hh * 0.86f),
                            strokeWidth = 1.dp.toPx()
                        )
                        // Subtle radar sightlines from center toward candidate choices
                        targets.forEach { target ->
                            val tx = cx + target.normX * hw
                            val ty = cy + target.normY * hh
                            val isHovered = target.id == activeTargetId
                            drawLine(
                                color = EidosMint.copy(alpha = if (isHovered) 0.42f else 0.14f),
                                start = Offset(cx, cy),
                                end = Offset(tx, ty),
                                strokeWidth = if (isHovered) 2.dp.toPx() else 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                            )
                        }
                    }

                    TaskType.RELATION -> {
                        // Constellation star-field rings + illuminated Anchor Node + interactive energy tethers
                        drawCircle(
                            color = EidosAmber.copy(alpha = guideAlpha * 0.45f),
                            radius = unit * 0.82f,
                            center = Offset(cx, cy),
                            style = Stroke(
                                width = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 11f))
                            )
                        )
                        if (anchorNode != null) {
                            val ax = cx + anchorNode.normX * hw
                            val ay = cy + anchorNode.normY * hh
                            val ar = anchorNode.radiusNorm * unit * (0.75f + 0.25f * taskSpawnProgress)
                            val anchorColor = resolveConceptColor(
                                concept = anchorNode.concept,
                                colorMarkerEnabled = settings.colorMarkerEnabled,
                                saturation = settings.sensorySaturation
                            )

                            // Constellation tethers from Anchor Node to each candidate target
                            targets.forEach { target ->
                                val tx = cx + target.normX * hw
                                val ty = cy + target.normY * hh
                                val isHovered = target.id == activeTargetId
                                val tetherColor = if (isHovered) EidosAmber else EidosAmber.copy(alpha = 0.34f)
                                drawLine(
                                    color = tetherColor.copy(alpha = if (isHovered) 0.35f + holdProgress * 0.6f else 0.22f),
                                    start = Offset(ax, ay),
                                    end = Offset(tx, ty),
                                    strokeWidth = if (isHovered) (2.4f + holdProgress * 2.4f).dp.toPx() else 1.4.dp.toPx(),
                                    pathEffect = if (isHovered) null else PathEffect.dashPathEffect(floatArrayOf(8f, 10f))
                                )
                            }

                            // Glowing Anchor Node
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(EidosAmber.copy(alpha = 0.24f), Color.Transparent),
                                    center = Offset(ax, ay),
                                    radius = ar * 1.85f
                                ),
                                radius = ar * 1.85f,
                                center = Offset(ax, ay)
                            )
                            drawCircle(
                                color = EidosAmber.copy(alpha = 0.45f),
                                radius = ar + 5.dp.toPx(),
                                center = Offset(ax, ay),
                                style = Stroke(
                                    width = 1.2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                                )
                            )
                            drawConceptShape(
                                center = Offset(ax, ay),
                                radius = ar,
                                shape = if (settings.shapeMarkerEnabled) anchorNode.concept.shape else ConceptShape.CIRCLE,
                                fillColor = anchorColor.copy(alpha = 0.24f),
                                strokeColor = EidosAmber.copy(alpha = 0.92f),
                                strokeWidth = 2.2.dp.toPx()
                            )
                            drawConceptPictogram(
                                iconKey = anchorNode.concept.iconKey,
                                center = Offset(ax, ay),
                                size = ar * 0.85f,
                                color = anchorColor
                            )
                        }
                    }

                    null -> {
                        // Calibration neutral geometry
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
                            start = Offset(cx - hw * 0.85f, cy),
                            end = Offset(cx + hw * 0.85f, cy),
                            strokeWidth = 1.dp.toPx()
                        )
                        drawLine(
                            color = EidosOutline.copy(alpha = guideAlpha * 0.7f),
                            start = Offset(cx, cy - hh * 0.85f),
                            end = Offset(cx, cy + hh * 0.85f),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }

                // Calibration neutral crosshair & auto-calibration progress ring
                if (showNeutralGuide) {
                    val neutralR = unit * 0.22f
                    drawCircle(
                        color = EidosCyan.copy(alpha = 0.10f),
                        radius = neutralR,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = EidosCyan.copy(alpha = 0.35f),
                        radius = neutralR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                    if (autoCalibProgress > 0.01f) {
                        drawArc(
                            color = EidosCyanGlow,
                            startAngle = -90f,
                            sweepAngle = 360f * autoCalibProgress.coerceIn(0f, 1f),
                            useCenter = false,
                            topLeft = Offset(cx - neutralR, cy - neutralR),
                            size = Size(neutralR * 2f, neutralR * 2f),
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    drawCircle(
                        color = EidosCyanGlow.copy(alpha = 0.75f),
                        radius = 3.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                }

                // 3. Arena Boundary Frame with collision + success/error dialogue glow
                val hitGlow = ball.boundaryHitIntensity.coerceIn(0f, 1f)
                val flash = fieldAccentFlash.coerceIn(0f, 1f)
                val baseBorder = EidosOutline.copy(alpha = 0.55f)
                val borderColor = when {
                    flash > 0.04f -> Color(
                        red = baseBorder.red + (fieldFlashColor.red - baseBorder.red) * flash,
                        green = baseBorder.green + (fieldFlashColor.green - baseBorder.green) * flash,
                        blue = baseBorder.blue + (fieldFlashColor.blue - baseBorder.blue) * flash,
                        alpha = 0.55f + flash * 0.42f
                    )
                    hitGlow > 0.04f -> Color(
                        red = baseBorder.red + (modeTint.red - baseBorder.red) * hitGlow,
                        green = baseBorder.green + (modeTint.green - baseBorder.green) * hitGlow,
                        blue = baseBorder.blue + (modeTint.blue - baseBorder.blue) * hitGlow,
                        alpha = 0.55f + hitGlow * 0.4f
                    )
                    else -> modeTint.copy(alpha = 0.28f)
                }
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(p, p),
                    size = Size(aw, ah),
                    cornerRadius = CornerRadius(28.dp.toPx()),
                    style = Stroke(width = (1.5f + maxOf(hitGlow, flash) * 2.2f).dp.toPx())
                )

                // 4. Target Zones (scale in smoothly on spawn; subtle breathing & shake feedback)
                val spawnScale = 0.72f + 0.28f * (1f - (1f - taskSpawnProgress) * (1f - taskSpawnProgress))
                targets.forEach { target ->
                    val shakeOffset = if (target.shakeRemainingSec > 0f && !reducedMotion) {
                        (sin(target.shakeRemainingSec * 52f) * 8.dp.toPx() * (target.shakeRemainingSec / 0.36f))
                    } else 0f

                    val tx = cx + target.normX * hw + shakeOffset
                    val ty = cy + target.normY * hh
                    val isHovered = target.id == activeTargetId
                    val hoverScale = if (isHovered && !reducedMotion) 1f + holdProgress * 0.08f else 1f
                    val tr = target.radiusNorm * unit * spawnScale * hoverScale
                    val accent = resolveConceptColor(
                        concept = target.concept,
                        colorMarkerEnabled = settings.colorMarkerEnabled,
                        saturation = settings.sensorySaturation
                    )
                    val dimFactor = (if (target.wrongTriggered) 0.36f else 1f) * taskSpawnProgress
                    val zoneShape = if (settings.shapeMarkerEnabled) target.concept.shape else ConceptShape.CIRCLE

                    // Luminous aura when hovered
                    if (isHovered && !reducedMotion) {
                        val pulse = 1f + 0.08f * sin(ambientClockSec * 8f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.26f + holdProgress * 0.16f),
                                    Color.Transparent
                                ),
                                center = Offset(tx, ty),
                                radius = tr * 1.58f * pulse
                            ),
                            radius = tr * 1.58f * pulse,
                            center = Offset(tx, ty)
                        )
                    }

                    // Mode-specific outer lock-on ring (Recognition rotating lock brackets / Hold subtle rotation)
                    if (isHovered && taskType == TaskType.RECOGNITION && !reducedMotion) {
                        rotate(degrees = ambientClockSec * 55f, pivot = Offset(tx, ty)) {
                            drawCircle(
                                color = EidosMint.copy(alpha = 0.55f),
                                radius = tr + 11.dp.toPx(),
                                center = Offset(tx, ty),
                                style = Stroke(
                                    width = 1.6.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 16f))
                                )
                            )
                        }
                    }

                    // Target geometric body (gentle rotation while locking in during Hold!)
                    val shapeRotation = if (isHovered && taskType == TaskType.HOLD && !reducedMotion) {
                        holdProgress * 18f
                    } else 0f

                    rotate(degrees = shapeRotation, pivot = Offset(tx, ty)) {
                        drawConceptShape(
                            center = Offset(tx, ty),
                            radius = tr,
                            shape = zoneShape,
                            fillColor = accent.copy(alpha = (if (isHovered) 0.24f + holdProgress * 0.14f else 0.11f) * dimFactor),
                            strokeColor = accent.copy(alpha = (if (isHovered) 0.95f else 0.60f) * dimFactor),
                            strokeWidth = (if (isHovered) 2.8f else 1.8f).dp.toPx()
                        )
                    }

                    // Pictogram inside target
                    drawConceptPictogram(
                        iconKey = target.concept.iconKey,
                        center = Offset(tx, ty),
                        size = tr * 0.84f,
                        color = accent.copy(alpha = 0.94f * dimFactor)
                    )

                    // Smooth Hold / Confirm progress arc around target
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
                            style = Stroke(width = 4.8.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }

            // =================================================================
            // LAYER 2 (MIDDLE): Floating Text Labels (BELOW the glowing orb!)
            // =================================================================
            val marginPx = with(density) { 8.dp.toPx() }
            val minX = padPx + marginPx
            val maxX = widthPx - padPx - marginPx

            // Anchor Node Label (for Relation constellation mode)
            if (anchorNode != null) {
                val ax = centerX + anchorNode.normX * halfW
                val ay = centerY + anchorNode.normY * halfH
                val ar = anchorNode.radiusNorm * unitRadius
                val labelAbove = anchorNode.normY < 0f
                Surface(
                    color = EidosSurface.copy(alpha = 0.90f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EidosAmber.copy(alpha = 0.72f)),
                    modifier = Modifier.layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                        val desiredX = (ax - placeable.width / 2f)
                            .coerceIn(minX, (maxX - placeable.width).coerceAtLeast(minX))
                        val desiredY = if (labelAbove) {
                            ay - ar - placeable.height - marginPx
                        } else {
                            ay + ar + marginPx
                        }.coerceIn(
                            padPx + marginPx,
                            (heightPx - padPx - marginPx - placeable.height).coerceAtLeast(padPx)
                        )
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.placeRelative(desiredX.roundToInt(), desiredY.roundToInt())
                        }
                    }
                ) {
                    Text(
                        text = anchorNode.concept.ru,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = EidosAmber,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            // Candidate Target Labels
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
                    val isNearBottom = target.normY > 0.52f

                    Surface(
                        color = EidosSurface.copy(alpha = if (target.wrongTriggered) 0.42f else 0.84f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = accent.copy(alpha = if (target.id == activeTargetId) 0.90f else 0.36f)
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

            // =================================================================
            // LAYER 3 (TOP): Luminous Trail, Volumetric Glowing Orb & Dialogue FX
            // Always rendered ABOVE target shapes and floating word labels!
            // =================================================================
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val p = 14.dp.toPx()
                val aw = (size.width - p * 2f).coerceAtLeast(1f)
                val ah = (size.height - p * 2f).coerceAtLeast(1f)
                val hw = aw / 2f
                val hh = ah / 2f
                val unit = minOf(hw, hh)

                // 1. Staggered luminous shockwaves
                feedbackPulses.forEach { pulse ->
                    if (!pulse.isStarted) return@forEach
                    val px = cx + pulse.normX * hw
                    val py = cy + pulse.normY * hh
                    val ease = 1f - (1f - pulse.progress) * (1f - pulse.progress)
                    val alpha = (1f - pulse.progress).coerceIn(0f, 1f) *
                        if (reducedMotion) 0.45f else 0.82f
                    val radius = unit * (0.14f + ease * 0.30f)
                    drawCircle(
                        color = pulse.color.copy(alpha = alpha),
                        radius = radius,
                        center = Offset(px, py),
                        style = Stroke(width = (4.2f * (1f - pulse.progress) + 1f).dp.toPx())
                    )
                }

                // 2. Radial celebration spark particles
                particles.forEach { sp ->
                    val ease = 1f - (1f - sp.progress) * (1f - sp.progress)
                    val sx = cx + (sp.originX + sp.dirX * sp.maxDist * ease) * hw
                    val sy = cy + (sp.originY + sp.dirY * sp.maxDist * ease) * hh
                    val alpha = (1f - sp.progress).coerceIn(0f, 1f) * if (reducedMotion) 0.55f else 0.92f
                    val rad = (sp.sizeDp * (1f - sp.progress * 0.55f)).dp.toPx()
                    drawCircle(
                        color = sp.color.copy(alpha = alpha),
                        radius = rad.coerceAtLeast(1f),
                        center = Offset(sx, sy)
                    )
                }

                // 3. Velocity-scaled luminous orb trail
                val trail = ball.trail
                val baseBallR = (unit * 0.058f).coerceIn(13.dp.toPx(), 22.dp.toPx())
                val holdScaleBoost = if (activeTargetId != null) {
                    val pulse = if (reducedMotion) 0f else (sin(ambientClockSec * 10f) * 0.04f)
                    1f + holdProgress * 0.14f + pulse
                } else 1f
                val celebrateBoost = 1f + orbPulseIntensity * 0.24f
                val ballR = baseBallR * holdScaleBoost * celebrateBoost

                // Smoothly blend orb hue from cyan toward hovered/success concept hue
                val hueBlend = when {
                    orbPulseIntensity > 0.05f -> orbPulseIntensity.coerceIn(0f, 0.85f)
                    activeTargetId != null -> (0.25f + holdProgress * 0.55f).coerceIn(0f, 0.8f)
                    else -> 0f
                }
                val activeOrbMid = Color(
                    red = EidosCyan.red + (orbAccentColor.red - EidosCyan.red) * hueBlend,
                    green = EidosCyan.green + (orbAccentColor.green - EidosCyan.green) * hueBlend,
                    blue = EidosCyan.blue + (orbAccentColor.blue - EidosCyan.blue) * hueBlend,
                    alpha = 1f
                )

                if (trail.size > 1) {
                    val trailGain = if (reducedMotion) 0.45f else 1f
                    trail.forEachIndexed { idx, pt ->
                        val frac = (idx + 1).toFloat() / trail.size.toFloat()
                        val alpha = (frac * frac) * (0.08f + pt.speedNorm * 0.30f) * trailGain
                        val ptR = baseBallR * (0.35f + 0.55f * frac)
                        drawCircle(
                            color = activeOrbMid.copy(alpha = alpha.coerceIn(0f, 0.38f)),
                            radius = ptR,
                            center = Offset(cx + pt.normX * hw, cy + pt.normY * hh)
                        )
                    }
                }

                // 4. Volumetric Glowing Orb
                val bx = cx + ball.normX * hw
                val by = cy + ball.normY * hh

                // Subtle drop shadow directly under orb so it visibly floats above labels
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(bx, by + ballR * 0.22f),
                        radius = ballR * 1.45f
                    ),
                    radius = ballR * 1.45f,
                    center = Offset(bx, by + ballR * 0.22f)
                )

                // Outer luminous aura
                val haloScale = (if (reducedMotion) 1.9f else 2.55f) + orbPulseIntensity * 0.9f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            activeOrbMid.copy(alpha = (0.36f + ball.speedNorm * 0.14f + orbPulseIntensity * 0.28f).coerceAtMost(0.75f)),
                            activeOrbMid.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(bx, by),
                        radius = ballR * haloScale
                    ),
                    radius = ballR * haloScale,
                    center = Offset(bx, by)
                )

                // 3D-lit sphere gradient shifting slightly with velocity
                val tiltShiftX = (ball.vx * 0.22f).coerceIn(-0.28f, 0.28f) * ballR
                val tiltShiftY = (ball.vy * 0.22f).coerceIn(-0.28f, 0.28f) * ballR
                val highlightCenter = Offset(
                    bx - ballR * 0.26f + tiltShiftX,
                    by - ballR * 0.28f + tiltShiftY
                )
                val deepRim = Color(
                    red = activeOrbMid.red * 0.28f,
                    green = activeOrbMid.green * 0.42f,
                    blue = (activeOrbMid.blue * 0.65f).coerceAtLeast(0.32f),
                    alpha = 1f
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFF8FEFF),
                            Color(
                                red = (activeOrbMid.red + 0.45f).coerceAtMost(1f),
                                green = (activeOrbMid.green + 0.35f).coerceAtMost(1f),
                                blue = (activeOrbMid.blue + 0.3f).coerceAtMost(1f),
                                alpha = 1f
                            ),
                            activeOrbMid,
                            deepRim
                        ),
                        center = highlightCenter,
                        radius = ballR * 1.25f
                    ),
                    radius = ballR,
                    center = Offset(bx, by)
                )

                // Crisp rim highlight
                drawCircle(
                    color = Color.White.copy(alpha = if (activeTargetId != null || orbPulseIntensity > 0.1f) 0.85f else 0.44f),
                    radius = ballR,
                    center = Offset(bx, by),
                    style = Stroke(width = (1.4f + orbPulseIntensity * 1.2f).dp.toPx())
                )
            }
        }
    }
}
