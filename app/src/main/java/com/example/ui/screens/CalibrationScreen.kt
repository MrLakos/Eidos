package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.ui.theme.EidosTextMuted
import com.example.ui.theme.EidosTextPrimary
import com.example.ui.theme.EidosTextSecondary
import kotlin.math.roundToInt

/**
 * Effortless, nearly-invisible auto-calibration screen:
 * Automatically locks neutral orientation in ~1.2s of comfortable holding and enters the game.
 * Optional subtle "Тонкая настройка" expands manual neutral & sensitivity controls on demand.
 */
@Composable
fun CalibrationScreen(
    uiState: EidosUiState,
    onBack: () -> Unit,
    onCaptureNeutral: () -> Unit,
    onResetNeutral: () -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onStartSession: () -> Unit,
    onSkipToManual: () -> Unit,
    onToggleFineTune: () -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Minimal Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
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

            // Serene prompt above the living field
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = when {
                        uiState.autoCalibDone -> "Готово!"
                        uiState.showFineTuneCalibration -> "Тонкая настройка наклона"
                        else -> "Удерживайте телефон удобно"
                    },
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (uiState.autoCalibDone) EidosMint else EidosTextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = when {
                        uiState.autoCalibDone -> "Нейтральное положение определено"
                        uiState.showFineTuneCalibration -> "Наклоните смартфон, чтобы проверить отклик шарика"
                        else -> "Автоматически определяем нейтральное положение…"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = EidosTextSecondary,
                    textAlign = TextAlign.Center
                )
            }

            // Live Game Field with automatic progress ring around the orb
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
                    orbPulseIntensity = uiState.orbPulseIntensity,
                    orbAccentColor = uiState.orbAccentColor,
                    fieldAccentFlash = uiState.fieldAccentFlash,
                    fieldFlashColor = uiState.fieldFlashColor,
                    ambientClockSec = uiState.ambientClockSec,
                    showNeutralGuide = true,
                    autoCalibProgress = if (uiState.autoCalibMode) uiState.autoCalibProgress else 0f,
                    onFieldSizeChanged = onFieldSizeChanged,
                    onManualDrag = onManualDrag,
                    onManualRelease = onManualRelease
                )

                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.calibrationJustSaved || uiState.autoCalibDone,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 28.dp)
                ) {
                    Surface(
                        color = EidosMintContainer.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, EidosMint.copy(alpha = 0.7f))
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
                                text = "Нейтраль зафиксирована",
                                style = MaterialTheme.typography.labelMedium,
                                color = EidosMint
                            )
                        }
                    }
                }
            }

            // Compact unobtrusive bottom footer (expands only when fine-tune is requested)
            if (!uiState.showFineTuneCalibration) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onToggleFineTune,
                        modifier = Modifier.testTag("toggle_fine_tune_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = EidosTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = "Настроить вручную",
                            style = MaterialTheme.typography.labelLarge,
                            color = EidosTextSecondary
                        )
                    }

                    TextButton(
                        onClick = onStartSession,
                        modifier = Modifier.testTag("begin_session_button")
                    ) {
                        Text(
                            text = "Пропустить →",
                            style = MaterialTheme.typography.labelLarge,
                            color = EidosCyanGlow
                        )
                    }
                }
            } else {
                // Expandable Fine-Tune Panel (when explicitly opened from Settings/Pause or tapped)
                Surface(
                    color = EidosSurface.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, EidosOutline.copy(alpha = 0.55f)),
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
                                    .weight(0.7f)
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
                                .height(50.dp)
                                .testTag("begin_session_button")
                        ) {
                            Text(
                                text = "Готово — начать сессию",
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
}
