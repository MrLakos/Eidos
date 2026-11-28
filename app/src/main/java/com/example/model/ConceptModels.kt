package com.example.model

import androidx.compose.ui.graphics.Color

enum class ConceptShape(val labelRu: String) {
    CIRCLE("Круг"),
    TRIANGLE("Треугольник"),
    SQUARE("Квадрат"),
    HEXAGON("Шестиугольник"),
    DIAMOND("Ромб")
}

enum class RelationType(val labelRu: String) {
    NEEDS("нуждается в"),
    GROWS("растёт"),
    TRANSFORMS_INTO("превращается в"),
    FOUND_IN("находится в"),
    USED_FOR("используется для"),
    CAUSES("вызывает")
}

data class Concept(
    val id: String,
    val ru: String,
    val en: String,
    val description: String,
    val category: String,
    val colorHex: Long,
    val shape: ConceptShape,
    val iconKey: String,
    val soundHz: Float
) {
    val color: Color get() = Color(colorHex)
}

data class ConceptRelation(
    val fromId: String,
    val toId: String,
    val relation: RelationType,
    val promptRu: String
)

enum class TaskType(
    val titleRu: String,
    val modeSubtitleRu: String,
    val shortHintRu: String,
    val accentHex: Long
) {
    HOLD(
        titleRu = "Удержание",
        modeSubtitleRu = "Фокус и равновесие",
        shortHintRu = "Удерживайте шарик в зоне резонанса",
        accentHex = 0xFF38BDF8
    ),
    RECOGNITION(
        titleRu = "Узнавание",
        modeSubtitleRu = "Точный выбор образа",
        shortHintRu = "Направьте шарик к верному понятию",
        accentHex = 0xFF34D399
    ),
    RELATION(
        titleRu = "Связь понятий",
        modeSubtitleRu = "Смысловой мост",
        shortHintRu = "Соедините опору с подходящим понятием",
        accentHex = 0xFFFBBF24
    );

    val accentColor: Color get() = Color(accentHex)
}

enum class ControlMode(val labelRu: String) {
    SENSORS("Датчики"),
    MANUAL("Ручной")
}

enum class AnimationIntensity(val labelRu: String) {
    NORMAL("Обычная"),
    REDUCED("Сниженная")
}

enum class SensorySaturation(val labelRu: String) {
    NORMAL("Обычная"),
    LOW("Низкая")
}

data class EidosSettings(
    val controlMode: ControlMode = ControlMode.SENSORS,
    val sensitivity: Float = 1.0f,
    val smoothing: Float = 0.22f,
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 0.65f,
    val vibrationEnabled: Boolean = true,
    val animationIntensity: AnimationIntensity = AnimationIntensity.NORMAL,
    val colorMarkerEnabled: Boolean = true,
    val shapeMarkerEnabled: Boolean = true,
    val conceptSoundMarkerEnabled: Boolean = true,
    val sensorySaturation: SensorySaturation = SensorySaturation.NORMAL
)

data class DifficultyParams(
    val level: Int = 1,
    val targetRadiusNorm: Float = 0.145f,
    val optionCount: Int = 2,
    val holdDurationSec: Float = 2.2f,
    val confirmDwellSec: Float = 0.65f,
    val ballSpeedScale: Float = 1.0f,
    val hintProminence: Float = 1.0f,
    val wordDisplayFull: Boolean = true
)

data class TargetZone(
    val id: String,
    val concept: Concept,
    val normX: Float,
    val normY: Float,
    val radiusNorm: Float,
    val isCorrect: Boolean,
    val labelMode: TargetLabelMode = TargetLabelMode.BOTH,
    val wrongTriggered: Boolean = false,
    val shakeRemainingSec: Float = 0f
)

enum class TargetLabelMode {
    BOTH, RU_ONLY, EN_ONLY, SYMBOL_ONLY
}

data class AnchorNode(
    val concept: Concept,
    val normX: Float,
    val normY: Float,
    val radiusNorm: Float = 0.125f
)

data class ActiveTask(
    val index: Int,
    val totalInSession: Int,
    val type: TaskType,
    val focusConcept: Concept,
    val promptPrimary: String,
    val promptSecondary: String?,
    val targets: List<TargetZone>,
    val anchorNode: AnchorNode? = null,
    val requiredHoldSec: Float,
    val difficulty: DifficultyParams,
    val startedAtMs: Long
)

data class FeedbackPulse(
    val normX: Float,
    val normY: Float,
    val color: Color,
    val isPositive: Boolean,
    val ageSec: Float = 0f,
    val durationSec: Float = 0.72f,
    val delaySec: Float = 0f
) {
    val activeAgeSec: Float get() = (ageSec - delaySec).coerceAtLeast(0f)
    val isStarted: Boolean get() = ageSec >= delaySec
    val progress: Float get() = (activeAgeSec / durationSec).coerceIn(0f, 1f)
    val isFinished: Boolean get() = ageSec >= (durationSec + delaySec)
}

data class SparkParticle(
    val originX: Float,
    val originY: Float,
    val dirX: Float,
    val dirY: Float,
    val maxDist: Float,
    val color: Color,
    val sizeDp: Float,
    val ageSec: Float = 0f,
    val durationSec: Float = 0.62f
) {
    val progress: Float get() = (ageSec / durationSec).coerceIn(0f, 1f)
    val isFinished: Boolean get() = ageSec >= durationSec
}

data class TrailPoint(
    val normX: Float,
    val normY: Float,
    val speedNorm: Float
)

data class BallState(
    val normX: Float = 0f,
    val normY: Float = 0f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val speedNorm: Float = 0f,
    val boundaryHitIntensity: Float = 0f,
    val trail: List<TrailPoint> = emptyList()
)

data class TaskMetric(
    val taskType: TaskType,
    val conceptId: String,
    val conceptRu: String,
    val conceptEn: String,
    val isFirstTryCorrect: Boolean,
    val attempts: Int,
    val reactionTimeMs: Long,
    val completionTimeMs: Long,
    val motorAccuracyPercent: Int,
    val difficultyLevel: Int,
    val controlMode: ControlMode
)

data class SessionSummary(
    val id: Long,
    val timestampMs: Long,
    val totalTasks: Int,
    val correctFirstTry: Int,
    val totalMistakes: Int,
    val learningAccuracyPercent: Int,
    val motorAccuracyPercent: Int,
    val avgReactionTimeMs: Long,
    val totalDurationMs: Long,
    val controlMode: ControlMode,
    val startDifficultyLevel: Int,
    val endDifficultyLevel: Int,
    val masteredConceptIds: List<String>,
    val taskMetrics: List<TaskMetric>,
    val colorMarkerEnabled: Boolean,
    val shapeMarkerEnabled: Boolean,
    val soundEnabled: Boolean,
    val sensorySaturation: SensorySaturation
)

enum class AppScreen {
    START,
    CALIBRATION,
    PLAYING,
    SUMMARY,
    SETTINGS,
    STATS
}
