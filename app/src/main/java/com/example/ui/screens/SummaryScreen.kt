package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.ShowChart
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ConceptRepository
import com.example.model.SessionSummary
import com.example.model.TaskType
import com.example.ui.EidosUiState
import com.example.ui.components.SensoryBadge
import com.example.ui.theme.EidosAmber
import com.example.ui.theme.EidosBgDeep
import com.example.ui.theme.EidosCoral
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
import java.util.Locale
import kotlin.math.abs

private data class SessionReflection(
    val headline: String,
    val whatWentWell: String,
    val growthArea: String,
    val trainedSkills: List<String>
)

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
    val previousSummary: SessionSummary? = uiState.sessionHistory.getOrNull(1)
    val recentChronological: List<SessionSummary> = uiState.sessionHistory.take(6).reversed()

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
                        text = "Заданий: ${summary.totalTasks} · Длительность: ${totalSec} сек",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EidosTextSecondary
                    )
                }
            }

            if (summary != null) {
                val reflection = buildSessionReflection(summary)

                // 1. Human-Centered Motivating Reflection Card
                Surface(
                    color = EidosSurface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, EidosCyan.copy(alpha = 0.48f)),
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
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = EidosCyanGlow,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = reflection.headline,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = EidosTextPrimary
                            )
                        }

                        // What went well
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EidosMint,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Получилось хорошо",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EidosMint
                                )
                                Text(
                                    text = reflection.whatWentWell,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = EidosTextPrimary
                                )
                            }
                        }

                        // What was more challenging
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = EidosAmber,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Что было сложнее",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EidosAmber
                                )
                                Text(
                                    text = reflection.growthArea,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = EidosTextSecondary
                                )
                            }
                        }

                        // Skills trained chips
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Тренируемые навыки",
                                style = MaterialTheme.typography.labelSmall,
                                color = EidosTextMuted
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                reflection.trainedSkills.forEach { skill ->
                                    Surface(
                                        color = EidosSurfaceElevated,
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, EidosOutline.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = skill,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EidosTextPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Dynamics vs Previous Sessions Card
                Surface(
                    color = EidosSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, EidosOutline.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ShowChart,
                                    contentDescription = null,
                                    tint = EidosCyanGlow,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Динамика прогресса",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = EidosTextPrimary
                                )
                            }
                            Text(
                                text = if (recentChronological.size > 1) {
                                    "Последние ${recentChronological.size}"
                                } else "Сессия #1",
                                style = MaterialTheme.typography.labelSmall,
                                color = EidosTextMuted
                            )
                        }

                        if (previousSummary != null) {
                            val learningDelta = summary.learningAccuracyPercent - previousSummary.learningAccuracyPercent
                            val motorDelta = summary.motorAccuracyPercent - previousSummary.motorAccuracyPercent
                            val reactionDeltaMs = summary.avgReactionTimeMs - previousSummary.avgReactionTimeMs

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DeltaChip(
                                    label = "Обучение",
                                    deltaText = formatSignedPercent(learningDelta),
                                    isPositive = learningDelta >= 0,
                                    isNeutral = learningDelta == 0,
                                    modifier = Modifier.weight(1f)
                                )
                                DeltaChip(
                                    label = "Моторика",
                                    deltaText = formatSignedPercent(motorDelta),
                                    isPositive = motorDelta >= 0,
                                    isNeutral = motorDelta == 0,
                                    modifier = Modifier.weight(1f)
                                )
                                DeltaChip(
                                    label = "Реакция",
                                    deltaText = formatReactionDelta(reactionDeltaMs),
                                    isPositive = reactionDeltaMs <= 0,
                                    isNeutral = abs(reactionDeltaMs) < 80L,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            SessionDynamicsChart(
                                sessions = recentChronological,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                LegendDot(color = EidosMint, label = "Обучение (%)")
                                LegendDot(color = EidosCyan, label = "Моторика (%)")
                            }
                        } else {
                            Text(
                                text = "Первая точка отсчёта сохранена. Пройдите ещё одну сессию — здесь появится график вашей динамики по обучению и точности управления.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EidosTextSecondary
                            )
                        }
                    }
                }

                // 3. Separate Learning Metrics Card (§4.4 & §9)
                Surface(
                    color = EidosSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, EidosMint.copy(alpha = 0.38f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                tint = EidosMint,
                                modifier = Modifier.size(18.dp)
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
                                label = "С 1-й попытки",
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

                // 4. Separate Motor Control Metrics Card (§4.4 & §9)
                Surface(
                    color = EidosSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, EidosCyan.copy(alpha = 0.38f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TrackChanges,
                                contentDescription = null,
                                tint = EidosCyan,
                                modifier = Modifier.size(18.dp)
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
                            text = "Моторная стабильность и освоение понятий оцениваются раздельно.",
                            style = MaterialTheme.typography.labelSmall,
                            color = EidosTextMuted
                        )
                    }
                }

                // 5. Mastered / Encountered Concepts
                val concepts = summary.masteredConceptIds.mapNotNull { ConceptRepository.getById(it) }
                if (concepts.isNotEmpty()) {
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
private fun SessionDynamicsChart(
    sessions: List<SessionSummary>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (sessions.size < 2) return@Canvas
        val padX = 14.dp.toPx()
        val padY = 12.dp.toPx()
        val w = (size.width - padX * 2f).coerceAtLeast(1f)
        val h = (size.height - padY * 2f).coerceAtLeast(1f)

        // Subtle horizontal reference gridlines (50%, 100%)
        for (pct in listOf(0f, 0.5f, 1f)) {
            val y = padY + h * (1f - pct)
            drawLine(
                color = EidosOutline.copy(alpha = 0.35f),
                start = Offset(padX, y),
                end = Offset(padX + w, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val stepX = w / (sessions.size - 1).coerceAtLeast(1)

        fun buildPoints(selector: (SessionSummary) -> Int): List<Offset> {
            return sessions.mapIndexed { idx, s ->
                val x = padX + idx * stepX
                val norm = (selector(s).coerceIn(0, 100)) / 100f
                val y = padY + h * (1f - norm)
                Offset(x, y)
            }
        }

        val motorPts = buildPoints { it.motorAccuracyPercent }
        val learnPts = buildPoints { it.learningAccuracyPercent }

        fun drawCurve(points: List<Offset>, color: Color) {
            val path = Path()
            points.forEachIndexed { idx, pt ->
                if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            points.forEachIndexed { idx, pt ->
                val isLast = idx == points.lastIndex
                drawCircle(
                    color = color,
                    radius = if (isLast) 5.dp.toPx() else 3.2.dp.toPx(),
                    center = pt
                )
                if (isLast) {
                    drawCircle(
                        color = color.copy(alpha = 0.28f),
                        radius = 9.dp.toPx(),
                        center = pt
                    )
                }
            }
        }

        drawCurve(motorPts, EidosCyan)
        drawCurve(learnPts, EidosMint)
    }
}

@Composable
private fun DeltaChip(
    label: String,
    deltaText: String,
    isPositive: Boolean,
    isNeutral: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = when {
        isNeutral -> EidosTextSecondary
        isPositive -> EidosMint
        else -> EidosCoral
    }
    Surface(
        color = if (isPositive && !isNeutral) EidosMintContainer.copy(alpha = 0.55f) else EidosSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = deltaText,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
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

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = EidosTextSecondary)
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

private fun buildSessionReflection(summary: SessionSummary): SessionReflection {
    val byType = summary.taskMetrics.groupBy { it.taskType }

    val headline = when {
        summary.learningAccuracyPercent >= 88 && summary.motorAccuracyPercent >= 78 ->
            "Уверенный баланс и ясность"
        summary.learningAccuracyPercent >= 80 ->
            "Отличное понимание понятий"
        summary.motorAccuracyPercent >= 78 ->
            "Плавный и точный контроль шарика"
        summary.endDifficultyLevel > summary.startDifficultyLevel ->
            "Темп и сложность уверенно растут"
        else ->
            "Хорошая тренировка — ритм формируется"
    }

    // Find strongest task type from real session metrics
    val bestTypeEntry = byType.maxByOrNull { (_, list) ->
        val acc = list.count { it.isFirstTryCorrect }.toFloat() / list.size.coerceAtLeast(1)
        val motor = list.map { it.motorAccuracyPercent }.average().toFloat() / 100f
        acc * 0.7f + motor * 0.3f
    }
    val whatWentWell = if (bestTypeEntry != null) {
        val typeAcc = ((bestTypeEntry.value.count { it.isFirstTryCorrect }.toFloat() /
            bestTypeEntry.value.size.coerceAtLeast(1)) * 100f).toInt()
        when (bestTypeEntry.key) {
            TaskType.HOLD ->
                "Режим «Удержание» — спокойный фокус и стабильность (${summary.motorAccuracyPercent}%)."
            TaskType.RECOGNITION ->
                "«Узнавание» образов — $typeAcc% точных попаданий с первой попытки."
            TaskType.RELATION ->
                "«Связь понятий» — уверенное установление смысловых связей ($typeAcc%)."
        }
    } else {
        "Вы завершили полную сессию и сохранили стабильный темп."
    }

    // Find growth area from real session metrics
    val hardestTypeEntry = byType.minByOrNull { (_, list) ->
        val acc = list.count { it.isFirstTryCorrect }.toFloat() / list.size.coerceAtLeast(1)
        val avgTimePenalty = (list.map { it.reactionTimeMs }.average().toFloat() / 10000f).coerceAtMost(0.4f)
        acc - avgTimePenalty
    }
    val growthArea = when {
        summary.totalMistakes > 0 && hardestTypeEntry != null -> {
            val mistakesInType = hardestTypeEntry.value.sumOf { (it.attempts - 1).coerceAtLeast(0) }
            if (mistakesInType > 0) {
                "В режиме «${hardestTypeEntry.key.titleRu}» потребовались повторные попытки ($mistakesInType) — попробуйте чуть дольше считывать образ перед выбором."
            } else {
                "В «${hardestTypeEntry.key.titleRu}» реакция была чуть медленнее остальных режимов — скорость вырастет за пару сессий."
            }
        }
        summary.motorAccuracyPercent < 68 ->
            "Контроль шарика у краёв поля давался сложнее — в следующей сессии попробуйте мягче дозировать наклон или снизить чувствительность."
        summary.endDifficultyLevel > summary.startDifficultyLevel ->
            "Система повысила уровень сложности (${summary.startDifficultyLevel} → ${summary.endDifficultyLevel}): цели стали компактнее, подсказки — тоньше."
        else ->
            "Все режимы пройдены без ошибок — следующая сессия проверит устойчивость на более высоком уровне."
    }

    val trainedSkills = buildList {
        if (byType.containsKey(TaskType.HOLD)) add("Сенсомоторный баланс")
        if (byType.containsKey(TaskType.RECOGNITION)) add("Зрительное узнавание")
        if (byType.containsKey(TaskType.RELATION)) add("Ассоциативные связи")
        if (isEmpty()) add("Внимание и координация")
    }

    return SessionReflection(
        headline = headline,
        whatWentWell = whatWentWell,
        growthArea = growthArea,
        trainedSkills = trainedSkills
    )
}

private fun formatSignedPercent(delta: Int): String = when {
    delta > 0 -> "+$delta%"
    delta < 0 -> "$delta%"
    else -> "0%"
}

private fun formatReactionDelta(deltaMs: Long): String {
    if (abs(deltaMs) < 80L) return "ровно"
    val sec = abs(deltaMs) / 1000.0
    return if (deltaMs < 0) {
        String.format(Locale.US, "-%.1f с", sec)
    } else {
        String.format(Locale.US, "+%.1f с", sec)
    }
}

private fun formatSec(ms: Long): String {
    val sec = ms / 1000.0
    return String.format(Locale.US, "%.1f с", sec)
}
