package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ConceptRepository
import com.example.model.SessionSummary
import com.example.ui.EidosUiState
import com.example.ui.components.SensoryBadge
import com.example.ui.theme.EidosBgDeep
import com.example.ui.theme.EidosCyan
import com.example.ui.theme.EidosCyanGlow
import com.example.ui.theme.EidosMint
import com.example.ui.theme.EidosOnCyan
import com.example.ui.theme.EidosOutline
import com.example.ui.theme.EidosSurface
import com.example.ui.theme.EidosSurfaceElevated
import com.example.ui.theme.EidosTextMuted
import com.example.ui.theme.EidosTextPrimary
import com.example.ui.theme.EidosTextSecondary
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SummaryScreen(
    uiState: EidosUiState,
    onPlayAgain: () -> Unit,
    onGoHome: () -> Unit,
    onOpenStats: () -> Unit
) {
    BackHandler(onBack = onGoHome)

    val summary: SessionSummary? = uiState.lastSummary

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Итог сессии",
                    style = MaterialTheme.typography.headlineLarge,
                    color = EidosTextPrimary
                )
                if (summary != null) {
                    val totalSec = (summary.totalDurationMs / 1000L).coerceAtLeast(1L)
                    Text(
                        text = "Выполнено заданий: ${summary.totalTasks} · Время: ${totalSec} сек",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EidosTextSecondary
                    )
                }
            }

            if (summary != null) {
                // Separate Learning Metrics Card (§4.4 & §9)
                Surface(
                    color = EidosSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, EidosMint.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                tint = EidosMint,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Результат обучения",
                                style = MaterialTheme.typography.titleMedium,
                                color = EidosMint
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(
                                value = "${summary.learningAccuracyPercent}%",
                                label = "С первой попытки",
                                accent = EidosMint,
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                value = "${summary.totalMistakes}",
                                label = "Ошибок",
                                accent = EidosTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                value = formatSec(summary.avgReactionTimeMs),
                                label = "Ср. реакция",
                                accent = EidosTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Separate Motor Control Metrics Card (§4.4 & §9)
                Surface(
                    color = EidosSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, EidosCyan.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TrackChanges,
                                contentDescription = null,
                                tint = EidosCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Точность управления (моторика)",
                                style = MaterialTheme.typography.titleMedium,
                                color = EidosCyanGlow
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(
                                value = "${summary.motorAccuracyPercent}%",
                                label = "Стабильность",
                                accent = EidosCyanGlow,
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                value = summary.controlMode.labelRu,
                                label = "Режим",
                                accent = EidosTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                value = "${summary.startDifficultyLevel} → ${summary.endDifficultyLevel}",
                                label = "Сложность",
                                accent = EidosTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(
                            text = "Моторная точность и узнавание понятий оцениваются раздельно.",
                            style = MaterialTheme.typography.labelSmall,
                            color = EidosTextMuted
                        )
                    }
                }

                // Mastered / Encountered Concepts
                val concepts = summary.masteredConceptIds.mapNotNull { ConceptRepository.getById(it) }
                if (concepts.isNotEmpty()) {
                    Surface(
                        color = EidosSurface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, EidosOutline.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Освоенные понятия",
                                style = MaterialTheme.typography.titleMedium,
                                color = EidosTextPrimary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                concepts.forEach { concept ->
                                    Surface(
                                        color = EidosSurfaceElevated,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, EidosOutline.copy(alpha = 0.5f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            SensoryBadge(
                                                concept = concept,
                                                colorMarkerEnabled = uiState.settings.colorMarkerEnabled,
                                                shapeMarkerEnabled = uiState.settings.shapeMarkerEnabled,
                                                saturation = uiState.settings.sensorySaturation,
                                                size = 24.dp
                                            )
                                            Text(
                                                text = "${concept.ru} / ${concept.en}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = EidosTextPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Primary Actions
            Button(
                onClick = onPlayAgain,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EidosCyan,
                    contentColor = EidosOnCyan
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("play_again_button")
            ) {
                Icon(Icons.Rounded.Replay, contentDescription = null)
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = stringResource(R.string.action_play_again),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenStats,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EidosOutline),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("summary_stats_button")
                ) {
                    Icon(Icons.Rounded.Analytics, contentDescription = null, tint = EidosTextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Детали", color = EidosTextPrimary)
                }

                OutlinedButton(
                    onClick = onGoHome,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EidosOutline),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("summary_home_button")
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, tint = EidosTextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(stringResource(R.string.action_home), color = EidosTextPrimary)
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = EidosSurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = EidosTextSecondary,
                maxLines = 1
            )
        }
    }
}

private fun formatSec(ms: Long): String {
    val sec = ms / 1000.0
    return String.format(Locale.US, "%.1f с", sec)
}
