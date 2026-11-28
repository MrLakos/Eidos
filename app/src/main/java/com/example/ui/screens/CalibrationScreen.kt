package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.EidosUiState
import com.example.ui.components.GameFieldCanvas
import com.example.ui.theme.EidosBgDeep
import com.example.ui.theme.EidosCyan
import com.example.ui.theme.EidosCyanGlow
import com.example.ui.theme.EidosMint
import com.example.ui.theme.EidosMintContainer
import com.example.ui.theme.EidosOnCyan
import com.example.ui.theme.EidosOutline
import com.example.ui.theme.EidosSurface
import com.example.ui.theme.EidosSurfaceElevated
import com.example.ui.theme.EidosTextMuted
import com.example.ui.theme.EidosTextPrimary
import com.example.ui.theme.EidosTextSecondary
import kotlin.math.roundToInt

@Composable
fun CalibrationScreen(
    uiState: EidosUiState,
    onBack: () -> Unit,
    onCaptureNeutral: () -> Unit,
    onResetNeutral: () -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onStartSession: () -> Unit,
    onSkipToManual: () -> Unit,
    onFieldSizeChanged: (Float, Float) -> Unit,
    onManualDrag: (Float, Float) -> Unit,
    onManualRelease: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EidosBgDeep)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Compact Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("calibration_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = EidosTextPrimary
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.action_calibrate),
                            style = MaterialTheme.typography.titleLarge,
                            color = EidosTextPrimary
                        )
                        Text(
                            text = if (uiState.isSensorAvailable) {
                                "Датчик активен"
                            } else {
                                "Датчик недоступен — ручной режим"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (uiState.isSensorAvailable) EidosCyan else EidosTextMuted
                        )
                    }
                }

                TextButton(
                    onClick = onSkipToManual,
                    modifier = Modifier.testTag("skip_to_manual_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_skip_to_manual),
                        style = MaterialTheme.typography.labelLarge,
                        color = EidosTextSecondary
                    )
                }
            }

            // Instruction & 2-axis live tilt gauge
            Surface(
                color = EidosSurface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, EidosOutline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.calibration_instruction),
                        style = MaterialTheme.typography.bodyMedium,
                        color = EidosTextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AxisTiltMeter(
                            label = "Ось X",
                            value = uiState.calibratedControl.rawOffsetX,
                            modifier = Modifier.weight(1f)
                        )
                        AxisTiltMeter(
                            label = "Ось Y",
                            value = uiState.calibratedControl.rawOffsetY,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Live Game Field preview with central neutral ring
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                GameFieldCanvas(
                    ball = uiState.ball,
                    targets = emptyList(),
                    activeTargetId = null,
                    holdProgress = 0f,
                    feedbackPulses = uiState.feedbackPulses,
                    settings = uiState.settings,
                    showNeutralGuide = true,
                    onFieldSizeChanged = onFieldSizeChanged,
                    onManualDrag = onManualDrag,
                    onManualRelease = onManualRelease
                )

                if (uiState.calibrationJustSaved) {
                    Surface(
                        color = EidosMintContainer.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, EidosMint.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 28.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EidosMint,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Нейтральное положение сохранено",
                                style = MaterialTheme.typography.labelMedium,
                                color = EidosMint
                            )
                        }
                    }
                }
            }

            // Sensitivity + Calibration Actions
            Surface(
                color = EidosSurface.copy(alpha = 0.9f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, EidosOutline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Чувствительность",
                            style = MaterialTheme.typography.labelLarge,
                            color = EidosTextSecondary
                        )
                        Text(
                            text = "${(uiState.settings.sensitivity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = EidosCyanGlow
                        )
                    }

                    Slider(
                        value = uiState.settings.sensitivity,
                        onValueChange = onSensitivityChange,
                        valueRange = 0.4f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = EidosCyan,
                            activeTrackColor = EidosCyan,
                            inactiveTrackColor = EidosOutline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calibration_sensitivity_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCaptureNeutral,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, EidosCyan.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("set_neutral_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = null,
                                tint = EidosCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.action_set_neutral),
                                color = EidosTextPrimary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        OutlinedButton(
                            onClick = onResetNeutral,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, EidosOutline),
                            modifier = Modifier
                                .weight(0.75f)
                                .height(48.dp)
                                .testTag("reset_neutral_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.action_reset_neutral),
                                tint = EidosTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Button(
                        onClick = onStartSession,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EidosCyan,
                            contentColor = EidosOnCyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("begin_session_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_begin_session),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Text(
                        text = stringResource(R.string.calibration_disclaimer),
                        style = MaterialTheme.typography.labelSmall,
                        color = EidosTextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun AxisTiltMeter(
    label: String,
    value: Float,
    modifier: Modifier = Modifier
) {
    val clamped = value.coerceIn(-1f, 1f)
    val deg = (clamped * 35f).roundToInt()
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = EidosTextSecondary)
            Text(
                text = "${if (deg > 0) "+" else ""}$deg°",
                style = MaterialTheme.typography.labelSmall,
                color = EidosCyanGlow
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(EidosSurfaceElevated)
        ) {
            val frac = ((clamped + 1f) / 2f).coerceIn(0.05f, 0.95f)
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .fillMaxHeight()
                    .align(Alignment.CenterStart)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 14.dp, height = 6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(EidosCyan)
                        .align(Alignment.CenterEnd)
                )
            }
        }
    }
}
