package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ControlMode
import com.example.model.TaskType
import com.example.ui.EidosUiState
import com.example.ui.components.GameFieldCanvas
import com.example.ui.components.SensoryBadge
import com.example.ui.theme.EidosBgDeep
import com.example.ui.theme.EidosCoral
import com.example.ui.theme.EidosCoralContainer
import com.example.ui.theme.EidosCyan
import com.example.ui.theme.EidosMint
import com.example.ui.theme.EidosMintContainer
import com.example.ui.theme.EidosOnCyan
import com.example.ui.theme.EidosOutline
import com.example.ui.theme.EidosSurface
import com.example.ui.theme.EidosSurfaceElevated
import com.example.ui.theme.EidosTextMuted
import com.example.ui.theme.EidosTextPrimary
import com.example.ui.theme.EidosTextSecondary

@Composable
fun GameScreen(
    uiState: EidosUiState,
    onTogglePause: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCalibration: () -> Unit,
    onRestartSession: () -> Unit,
    onGoHome: () -> Unit,
    onFieldSizeChanged: (Float, Float) -> Unit,
    onManualDrag: (Float, Float) -> Unit,
    onManualRelease: () -> Unit
) {
    BackHandler(onBack = onTogglePause)

    val task = uiState.activeTask
    val modeAccent = task?.type?.accentColor ?: EidosCyan
    val modeIcon = when (task?.type) {
        TaskType.HOLD -> Icons.Rounded.CenterFocusStrong
        TaskType.RECOGNITION -> Icons.Rounded.Explore
        TaskType.RELATION -> Icons.Rounded.Hub
        null -> Icons.Rounded.CenterFocusStrong
    }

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
                .widthIn(max = 640.dp)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 1. Mode-Tinted Compact Top HUD
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = modeIcon,
                                contentDescription = null,
                                tint = modeAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = task?.type?.titleRu ?: "EIDOS",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = modeAccent
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ур. ${uiState.difficulty.level}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EidosTextMuted
                            )
                            if (task != null) {
                                Text(
                                    text = "${task.index + 1} / ${task.totalInSession}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EidosTextPrimary
                                )
                            }
                        }
                    }

                    val sessionProgress = if (task != null && task.totalInSession > 0) {
                        (task.index.toFloat() / task.totalInSession.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    LinearProgressIndicator(
                        progress = { sessionProgress },
                        color = modeAccent,
                        trackColor = EidosSurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                }

                Surface(
                    color = EidosSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EidosOutline.copy(alpha = 0.6f))
                ) {
                    IconButton(
                        onClick = onTogglePause,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pause_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = stringResource(R.string.cd_pause),
                            tint = EidosTextPrimary
                        )
                    }
                }
            }

            // 2. Mode-Differentiated Concept / Question Header
            if (task != null) {
                val badgeAlpha = if (task.type == TaskType.RECOGNITION) {
                    task.difficulty.hintProminence.coerceIn(0.35f, 1f)
                } else {
                    1f
                }

                Surface(
                    color = EidosSurface.copy(alpha = 0.90f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.2.dp, modeAccent.copy(alpha = 0.48f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SensoryBadge(
                            concept = task.focusConcept,
                            colorMarkerEnabled = uiState.settings.colorMarkerEnabled,
                            shapeMarkerEnabled = uiState.settings.shapeMarkerEnabled,
                            saturation = uiState.settings.sensorySaturation,
                            size = 44.dp,
                            modifier = Modifier.alpha(badgeAlpha)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (task.type == TaskType.RELATION && !task.promptSecondary.isNullOrBlank()) {
                                // In Relation mode, spotlight the semantic question first!
                                Text(
                                    text = task.promptSecondary,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = EidosTextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Опора: ${task.promptPrimary}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = modeAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    text = task.promptPrimary,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = EidosTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!task.promptSecondary.isNullOrBlank()) {
                                    Text(
                                        text = task.promptSecondary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = EidosTextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Main 3-Layer Game Field (Orb always glides ABOVE text labels!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                GameFieldCanvas(
                    ball = uiState.ball,
                    targets = task?.targets.orEmpty(),
                    activeTargetId = uiState.activeTargetId,
                    holdProgress = uiState.holdProgress,
                    feedbackPulses = uiState.feedbackPulses,
                    settings = uiState.settings,
                    taskType = task?.type,
                    anchorNode = task?.anchorNode,
                    particles = uiState.particles,
                    orbPulseIntensity = uiState.orbPulseIntensity,
                    orbAccentColor = uiState.orbAccentColor,
                    fieldAccentFlash = uiState.fieldAccentFlash,
                    fieldFlashColor = uiState.fieldFlashColor,
                    ambientClockSec = uiState.ambientClockSec,
                    taskSpawnProgress = uiState.taskSpawnProgress,
                    showNeutralGuide = false,
                    onFieldSizeChanged = onFieldSizeChanged,
                    onManualDrag = onManualDrag,
                    onManualRelease = onManualRelease
                )

                // Brief non-blocking mode shift pill at top of field when switching task modes
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.modeTransitionText != null,
                    enter = fadeIn() + slideInVertically { -it / 2 },
                    exit = fadeOut() + slideOutVertically { -it / 2 },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 24.dp)
                ) {
                    val label = uiState.modeTransitionText.orEmpty()
                    Surface(
                        color = EidosSurface.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, modeAccent.copy(alpha = 0.72f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = modeIcon,
                                contentDescription = null,
                                tint = modeAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = modeAccent
                            )
                        }
                    }
                }
            }

            // 4. Compact Bottom Status / Control Hint
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
                contentAlignment = Alignment.Center
            ) {
                val banner = uiState.statusBanner
                if (banner != null) {
                    Surface(
                        color = if (uiState.statusIsPositive) {
                            EidosMintContainer.copy(alpha = 0.92f)
                        } else {
                            EidosCoralContainer.copy(alpha = 0.92f)
                        },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(
                            1.dp,
                            if (uiState.statusIsPositive) EidosMint.copy(alpha = 0.65f) else EidosCoral.copy(alpha = 0.65f)
                        )
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (uiState.statusIsPositive) EidosMint else EidosCoral,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }
                } else {
                    val hint = if (uiState.settings.controlMode == ControlMode.MANUAL) {
                        stringResource(R.string.manual_drag_hint)
                    } else {
                        task?.type?.shortHintRu ?: stringResource(R.string.sensor_tilt_hint)
                    }
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.labelSmall,
                        color = EidosTextMuted,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Clean Pause Overlay
        AnimatedVisibility(
            visible = uiState.isPaused,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = EidosSurface,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, EidosOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 360.dp)
                        .padding(horizontal = 24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.action_pause),
                            style = MaterialTheme.typography.headlineMedium,
                            color = EidosTextPrimary
                        )
                        Text(
                            text = "Режим: ${uiState.settings.controlMode.labelRu} · Уровень ${uiState.difficulty.level}/5",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EidosTextSecondary
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = onTogglePause,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EidosCyan,
                                contentColor = EidosOnCyan
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("resume_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.action_resume),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        if (uiState.isSensorAvailable) {
                            OutlinedButton(
                                onClick = onOpenCalibration,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, EidosOutline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("pause_calibrate_button")
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, tint = EidosCyan, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("Калибровка", color = EidosTextPrimary)
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenSettings,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, EidosOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pause_settings_button")
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = EidosTextSecondary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(stringResource(R.string.action_settings), color = EidosTextPrimary)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRestartSession,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, EidosOutline),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pause_restart_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = EidosTextSecondary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("Заново", color = EidosTextPrimary, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onGoHome,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, EidosOutline),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pause_home_button")
                            ) {
                                Icon(Icons.Rounded.Home, contentDescription = null, tint = EidosTextSecondary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("Главная", color = EidosTextPrimary, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
