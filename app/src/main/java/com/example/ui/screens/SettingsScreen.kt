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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AnimationIntensity
import com.example.model.ControlMode
import com.example.model.EidosSettings
import com.example.model.SensorySaturation
import com.example.ui.EidosUiState
import com.example.ui.theme.EidosBgDeep
import com.example.ui.theme.EidosCoral
import com.example.ui.theme.EidosCyan
import com.example.ui.theme.EidosCyanContainer
import com.example.ui.theme.EidosCyanGlow
import com.example.ui.theme.EidosOnCyan
import com.example.ui.theme.EidosOutline
import com.example.ui.theme.EidosSurface
import com.example.ui.theme.EidosSurfaceElevated
import com.example.ui.theme.EidosTextMuted
import com.example.ui.theme.EidosTextPrimary
import com.example.ui.theme.EidosTextSecondary
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    uiState: EidosUiState,
    onBack: () -> Unit,
    onSelectControlMode: (ControlMode) -> Unit,
    onUpdateSettings: ((EidosSettings) -> EidosSettings) -> Unit,
    onRecalibrate: () -> Unit,
    onResetAdaptation: () -> Unit,
    onResetAllProgress: () -> Unit
) {
    BackHandler(onBack = onBack)

    val settings = uiState.settings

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
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = EidosTextPrimary
                    )
                }
                Text(
                    text = stringResource(R.string.action_settings),
                    style = MaterialTheme.typography.headlineMedium,
                    color = EidosTextPrimary
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Section 1: Control & Physics
                SettingsCard(title = "Управление шариком") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SegmentedChoiceChip(
                            label = "Датчики",
                            selected = settings.controlMode == ControlMode.SENSORS,
                            enabled = uiState.isSensorAvailable,
                            onClick = { onSelectControlMode(ControlMode.SENSORS) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_mode_sensors")
                        )
                        SegmentedChoiceChip(
                            label = "Ручной",
                            selected = settings.controlMode == ControlMode.MANUAL,
                            enabled = true,
                            onClick = { onSelectControlMode(ControlMode.MANUAL) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_mode_manual")
                        )
                    }

                    if (!uiState.isSensorAvailable) {
                        Text(
                            text = "Датчики движения на этом устройстве недоступны.",
                            style = MaterialTheme.typography.labelSmall,
                            color = EidosTextMuted
                        )
                    }

                    SliderRow(
                        label = "Чувствительность",
                        valueLabel = "${(settings.sensitivity * 100).roundToInt()}%",
                        value = settings.sensitivity,
                        range = 0.4f..2.0f,
                        onValueChange = { v -> onUpdateSettings { it.copy(sensitivity = v) } }
                    )

                    SliderRow(
                        label = "Сглаживание сигнала",
                        valueLabel = "${((settings.smoothing - 0.08f) / 0.47f * 100f).roundToInt().coerceIn(0, 100)}%",
                        value = settings.smoothing,
                        range = 0.08f..0.55f,
                        onValueChange = { v -> onUpdateSettings { it.copy(smoothing = v) } }
                    )

                    OutlinedButton(
                        onClick = onRecalibrate,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, EidosCyan.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_recalibrate_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.cd_recalibrate),
                            tint = EidosCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Повторить калибровку", color = EidosTextPrimary)
                    }
                }

                // Section 2: Audio, Haptics & Motion
                SettingsCard(title = "Обратная связь и доступность") {
                    ToggleRow(
                        title = "Звук",
                        subtitle = "Мягкие короткие сигналы событий",
                        checked = settings.soundEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(soundEnabled = c) } },
                        testTag = "toggle_sound"
                    )

                    if (settings.soundEnabled) {
                        SliderRow(
                            label = "Громкость",
                            valueLabel = "${(settings.soundVolume * 100).roundToInt()}%",
                            value = settings.soundVolume,
                            range = 0.1f..1.0f,
                            onValueChange = { v -> onUpdateSettings { it.copy(soundVolume = v) } }
                        )
                    }

                    ToggleRow(
                        title = "Вибрация",
                        subtitle = "Короткий тактильный отклик при подтверждении",
                        checked = settings.vibrationEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(vibrationEnabled = c) } },
                        testTag = "toggle_vibration"
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Интенсивность анимации",
                            style = MaterialTheme.typography.bodyLarge,
                            color = EidosTextPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SegmentedChoiceChip(
                                label = AnimationIntensity.NORMAL.labelRu,
                                selected = settings.animationIntensity == AnimationIntensity.NORMAL,
                                enabled = true,
                                onClick = {
                                    onUpdateSettings { it.copy(animationIntensity = AnimationIntensity.NORMAL) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            SegmentedChoiceChip(
                                label = AnimationIntensity.REDUCED.labelRu,
                                selected = settings.animationIntensity == AnimationIntensity.REDUCED,
                                enabled = true,
                                onClick = {
                                    onUpdateSettings { it.copy(animationIntensity = AnimationIntensity.REDUCED) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Section 3: Comparative Sensory Channel Toggles (§10)
                SettingsCard(title = "Сенсорные каналы (сравнительные тесты)") {
                    ToggleRow(
                        title = "Цветовой маркер",
                        subtitle = "Индивидуальный цветовой код каждого понятия",
                        checked = settings.colorMarkerEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(colorMarkerEnabled = c) } },
                        testTag = "toggle_color_marker"
                    )
                    ToggleRow(
                        title = "Геометрический маркер",
                        subtitle = "Различение форм: круг, треугольник, ромб, шестиугольник",
                        checked = settings.shapeMarkerEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(shapeMarkerEnabled = c) } },
                        testTag = "toggle_shape_marker"
                    )
                    ToggleRow(
                        title = "Звуковой маркер понятия",
                        subtitle = "Индивидуальный короткий тон при появлении понятия",
                        checked = settings.conceptSoundMarkerEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(conceptSoundMarkerEnabled = c) } },
                        testTag = "toggle_concept_sound"
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Сенсорная насыщенность",
                            style = MaterialTheme.typography.bodyLarge,
                            color = EidosTextPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SegmentedChoiceChip(
                                label = SensorySaturation.NORMAL.labelRu,
                                selected = settings.sensorySaturation == SensorySaturation.NORMAL,
                                enabled = true,
                                onClick = {
                                    onUpdateSettings { it.copy(sensorySaturation = SensorySaturation.NORMAL) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            SegmentedChoiceChip(
                                label = SensorySaturation.LOW.labelRu,
                                selected = settings.sensorySaturation == SensorySaturation.LOW,
                                enabled = true,
                                onClick = {
                                    onUpdateSettings { it.copy(sensorySaturation = SensorySaturation.LOW) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Section 4: Adaptation & Reset
                SettingsCard(title = "Адаптация и локальные данные") {
                    Text(
                        text = "Текущий уровень адаптации: ${uiState.difficulty.level} / 5",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EidosTextSecondary
                    )

                    OutlinedButton(
                        onClick = onResetAdaptation,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, EidosOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reset_adaptation_button")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = EidosCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Сбросить адаптацию сложности", color = EidosTextPrimary)
                    }

                    OutlinedButton(
                        onClick = onResetAllProgress,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, EidosCoral.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reset_progress_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = EidosCoral, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Сбросить прогресс и историю", color = EidosCoral)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        color = EidosSurface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, EidosOutline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = EidosCyanGlow
            )
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = EidosTextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = EidosTextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = EidosOnCyan,
                checkedTrackColor = EidosCyan,
                uncheckedThumbColor = EidosTextSecondary,
                uncheckedTrackColor = EidosSurfaceElevated,
                uncheckedBorderColor = EidosOutline
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge, color = EidosTextPrimary)
            Text(text = valueLabel, style = MaterialTheme.typography.labelMedium, color = EidosCyanGlow)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = EidosCyan,
                activeTrackColor = EidosCyan,
                inactiveTrackColor = EidosOutline
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SegmentedChoiceChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) EidosCyanContainer else EidosSurfaceElevated,
        border = BorderStroke(
            1.dp,
            if (selected) EidosCyan.copy(alpha = 0.85f) else EidosOutline.copy(alpha = 0.5f)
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
