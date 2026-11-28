package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AnimationIntensity
import com.example.model.ControlMode
import com.example.ui.EidosUiState
import com.example.ui.theme.EidosBgDeep
import com.example.ui.theme.EidosCyan
import com.example.ui.theme.EidosCyanContainer
import com.example.ui.theme.EidosCyanGlow
import com.example.ui.theme.EidosOnCyan
import com.example.ui.theme.EidosOutline
import com.example.ui.theme.EidosSurface
import com.example.ui.theme.EidosTextMuted
import com.example.ui.theme.EidosTextPrimary
import com.example.ui.theme.EidosTextSecondary

@Composable
fun StartScreen(
    uiState: EidosUiState,
    onStartClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onStatsClick: () -> Unit,
    onSelectControlMode: (ControlMode) -> Unit
) {
    val reducedMotion = uiState.settings.animationIntensity == AnimationIntensity.REDUCED
    val infiniteTransition = rememberInfiniteTransition(label = "ambient_orb")
    val breath by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_scale"
    )
    val orbScale = if (reducedMotion) 1f else breath

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EidosBgDeep)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        // Subtle living field backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.36f
            val minDim = minOf(size.width, size.height)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        EidosCyan.copy(alpha = 0.14f),
                        Color(0xFF0C162A).copy(alpha = 0.45f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = minDim * 0.56f * orbScale
                ),
                radius = minDim * 0.56f * orbScale,
                center = Offset(cx, cy)
            )

            for (factor in listOf(0.20f, 0.34f, 0.48f)) {
                drawCircle(
                    color = EidosOutline.copy(alpha = 0.32f),
                    radius = minDim * factor,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Centerpiece volumetric orb
            val orbR = (minDim * 0.085f).coerceIn(28.dp.toPx(), 42.dp.toPx()) * orbScale
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFF5FEFF),
                        EidosCyanGlow,
                        EidosCyan,
                        Color(0xFF0369A1)
                    ),
                    center = Offset(cx - orbR * 0.25f, cy - orbR * 0.28f),
                    radius = orbR * 1.25f
                ),
                radius = orbR,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.42f),
                radius = orbR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top subtle control mode status badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = EidosSurface.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, EidosOutline.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.settings.controlMode == ControlMode.SENSORS) {
                                Icons.Rounded.ScreenRotation
                            } else {
                                Icons.Rounded.TouchApp
                            },
                            contentDescription = null,
                            tint = EidosCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Управление: ${uiState.settings.controlMode.labelRu}",
                            style = MaterialTheme.typography.labelMedium,
                            color = EidosTextPrimary
                        )
                    }
                }

                Surface(
                    color = EidosSurface.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, EidosOutline.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "Ур. ${uiState.difficulty.level}/5",
                        style = MaterialTheme.typography.labelMedium,
                        color = EidosTextSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            // Center title positioned calmly beneath the ambient orb
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 156.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displayLarge,
                    color = EidosTextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.app_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = EidosTextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                if (uiState.sensorNotice != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        color = EidosSurface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EidosOutline.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = uiState.sensorNotice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = EidosTextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Bottom minimalist controls
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Quick control mode selector pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ControlModePill(
                        label = stringResource(R.string.mode_sensors),
                        selected = uiState.settings.controlMode == ControlMode.SENSORS,
                        enabled = uiState.isSensorAvailable,
                        onClick = { onSelectControlMode(ControlMode.SENSORS) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_sensors_button")
                    )
                    ControlModePill(
                        label = stringResource(R.string.mode_manual),
                        selected = uiState.settings.controlMode == ControlMode.MANUAL,
                        enabled = true,
                        onClick = { onSelectControlMode(ControlMode.MANUAL) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_manual_button")
                    )
                }

                Button(
                    onClick = onStartClick,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EidosCyan,
                        contentColor = EidosOnCyan
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("start_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.action_start),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSettingsClick,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, EidosOutline),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = EidosTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.action_settings),
                            color = EidosTextPrimary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = onStatsClick,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, EidosOutline),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("stats_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Analytics,
                            contentDescription = stringResource(R.string.cd_stats),
                            tint = EidosTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.action_stats),
                            color = EidosTextPrimary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                if (uiState.sessionHistory.isNotEmpty()) {
                    val last = uiState.sessionHistory.first()
                    Text(
                        text = "Последняя сессия: обучение ${last.learningAccuracyPercent}% · моторика ${last.motorAccuracyPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = EidosTextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun ControlModePill(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) EidosCyanContainer else EidosSurface.copy(alpha = 0.65f),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                selected -> EidosCyan.copy(alpha = 0.85f)
                !enabled -> EidosOutline.copy(alpha = 0.25f)
                else -> EidosOutline.copy(alpha = 0.6f)
            }
        ),
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = when {
                    selected -> EidosCyanGlow
                    !enabled -> EidosTextMuted.copy(alpha = 0.5f)
                    else -> EidosTextSecondary
                }
            )
        }
    }
}
