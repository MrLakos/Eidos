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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SessionSummary
import com.example.model.TaskMetric
import com.example.ui.EidosUiState
import com.example.ui.theme.EidosBgDeep
import com.example.ui.theme.EidosCoral
import com.example.ui.theme.EidosCyan
import com.example.ui.theme.EidosCyanGlow
import com.example.ui.theme.EidosMint
import com.example.ui.theme.EidosOutline
import com.example.ui.theme.EidosSurface
import com.example.ui.theme.EidosSurfaceElevated
import com.example.ui.theme.EidosTextMuted
import com.example.ui.theme.EidosTextPrimary
import com.example.ui.theme.EidosTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsPanelScreen(
    uiState: EidosUiState,
    onBack: () -> Unit,
    onClearHistory: () -> Unit
) {
    BackHandler(onBack = onBack)

    val sessions = uiState.sessionHistory
    val latest = sessions.firstOrNull()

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
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("stats_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = EidosTextPrimary
                        )
                    }
                    Text(
                        text = stringResource(R.string.action_stats),
                        style = MaterialTheme.typography.headlineMedium,
                        color = EidosTextPrimary
                    )
                }

                if (sessions.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onClearHistory,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EidosCoral.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("clear_stats_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = EidosCoral,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Очистить", color = EidosCoral, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (latest == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Analytics,
                            contentDescription = null,
                            tint = EidosTextMuted,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "Пока нет завершённых сессий",
                            style = MaterialTheme.typography.titleMedium,
                            color = EidosTextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Завершите короткую сессию из 9 заданий — здесь появятся раздельные метрики обучения, моторики и условия сенсорного теста.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EidosTextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Latest Session Overview + Sensory Channel Snapshot
                    Surface(
                        color = EidosSurface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, EidosCyan.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Последняя сессия",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = EidosCyanGlow
                                )
                                Text(
                                    text = formatTimestamp(latest.timestampMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EidosTextMuted
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Обучение", style = MaterialTheme.typography.labelSmall, color = EidosTextSecondary)
                                    Text(
                                        "${latest.learningAccuracyPercent}% (${latest.correctFirstTry}/${latest.totalTasks})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EidosMint
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Моторика", style = MaterialTheme.typography.labelSmall, color = EidosTextSecondary)
                                    Text(
                                        "${latest.motorAccuracyPercent}%",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EidosCyanGlow
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Ср. реакция", style = MaterialTheme.typography.labelSmall, color = EidosTextSecondary)
                                    Text(
                                        String.format(Locale.US, "%.1f с", latest.avgReactionTimeMs / 1000.0),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EidosTextPrimary
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ConfigPill("Режим: ${latest.controlMode.labelRu}")
                                ConfigPill("Цвет: ${if (latest.colorMarkerEnabled) "вкл" else "выкл"}")
                                ConfigPill("Форма: ${if (latest.shapeMarkerEnabled) "вкл" else "выкл"}")
                                ConfigPill("Звук: ${if (latest.soundEnabled) "вкл" else "выкл"}")
                                ConfigPill("Насыщенность: ${latest.sensorySaturation.labelRu}")
                            }
                        }
                    }

                    // Per-task Breakdown of Latest Session
                    Surface(
                        color = EidosSurface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, EidosOutline.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Задания последней сессии",
                                style = MaterialTheme.typography.titleMedium,
                                color = EidosTextPrimary
                            )
                            latest.taskMetrics.forEachIndexed { idx, metric ->
                                TaskMetricRow(index = idx + 1, metric = metric)
                            }
                        }
                    }

                    // History of previous local sessions
                    if (sessions.size > 1) {
                        Surface(
                            color = EidosSurface,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, EidosOutline.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "История сессий (${sessions.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = EidosTextPrimary
                                )
                                sessions.drop(1).forEach { s ->
                                    SessionHistoryRow(s)
                                }
                            }
                        }
                    }

                    Text(
                        text = "Данные хранятся локально на устройстве для UX-наблюдений и сравнительных тестов.",
                        style = MaterialTheme.typography.labelSmall,
                        color = EidosTextMuted,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ConfigPill(text: String) {
    Surface(
        color = EidosSurfaceElevated,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = EidosTextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun TaskMetricRow(index: Int, metric: TaskMetric) {
    Surface(
        color = EidosSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (metric.isFirstTryCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = if (metric.isFirstTryCorrect) EidosMint else EidosCoral,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$index. ${metric.taskType.titleRu} · ${metric.conceptRu}",
                    style = MaterialTheme.typography.labelLarge,
                    color = EidosTextPrimary
                )
                Text(
                    text = "Попыток: ${metric.attempts} · Реакция: ${String.format(Locale.US, "%.1fс", metric.reactionTimeMs / 1000.0)} · Ур.${metric.difficultyLevel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = EidosTextSecondary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${metric.motorAccuracyPercent}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = EidosCyanGlow
                )
                Text(
                    text = "моторика",
                    style = MaterialTheme.typography.labelSmall,
                    color = EidosTextMuted
                )
            }
        }
    }
}

@Composable
private fun SessionHistoryRow(summary: SessionSummary) {
    Surface(
        color = EidosSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = formatTimestamp(summary.timestampMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = EidosTextPrimary
                )
                Text(
                    text = "${summary.controlMode.labelRu} · Ур.${summary.startDifficultyLevel}→${summary.endDifficultyLevel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = EidosTextMuted
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Обуч. ${summary.learningAccuracyPercent}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = EidosMint
                )
                Text(
                    text = "Мот. ${summary.motorAccuracyPercent}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = EidosCyanGlow
                )
            }
        }
    }
}

private fun formatTimestamp(ms: Long): String {
    val sdf = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault())
    return sdf.format(Date(ms))
}
