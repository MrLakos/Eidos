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

enum class TaskType(val titleRu: String, val shortHintRu: String) {
    HOLD("Удержание", "Удерживайте шарик внутри зоны"),
    RECOGNITION("Узнавание", "Направьте шарик к верному понятию"),
    RELATION("Связь понятий", "Найдите связанное понятие")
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
    val sensitivity: Float = 1.0f,         // 0.4f .. 2.0f
    val smoothing: Float = 0.22f,          // 0.08f (very smooth) .. 0.55f (snappy)
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 0.65f,        // 0.0f .. 1.0f
    val vibrationEnabled: Boolean = true,
    val animationIntensity: AnimationIntensity = AnimationIntensity.NORMAL,
    // Comparative sensory test toggles (§10)
    val colorMarkerEnabled: Boolean = true,
    val shapeMarkerEnabled: Boolean = true,
    val conceptSoundMarkerEnabled: Boolean = true,
    val sensorySaturation: SensorySaturation = SensorySaturation.NORMAL
)

data class DifficultyParams(
    val level: Int = 1,                    // 1..5 gradual adaptation
    val targetRadiusNorm: Float = 0.145f,  // normalized to min(fieldWidth, fieldHeight)
    val optionCount: Int = 2,              // 2 or 3 for Recognition / Relation
    val holdDurationSec: Float = 2.2f,     // seconds to hold in Hold task
    val confirmDwellSec: Float = 0.65f,    // seconds to confirm choice in Recognition / Relation
    val ballSpeedScale: Float = 1.0f,      // subtle speed scaling
    val hintProminence: Float = 1.0f,      // 1.0 = full bilingual + markers, lower = subtler cue
    val wordDisplayFull: Boolean = true    // true = RU / EN, false = single-language challenge
)

data class TargetZone(
    val id: String,
    val concept: Concept,
    val normX: Float,                      // -1..1 relative to field center
    val normY: Float,                      // -1..1 relative to field center
    val radiusNorm: Float,                 // normalized radius
    val isCorrect: Boolean,
    val labelMode: TargetLabelMode = TargetLabelMode.BOTH,
    val wrongTriggered: Boolean = false
)

enum class TargetLabelMode {
    BOTH, RU_ONLY, EN_ONLY, SYMBOL_ONLY
}

data class ActiveTask(
    val index: Int,
    val totalInSession: Int,
    val type: TaskType,
    val focusConcept: Concept,
    val promptPrimary: String,
    val promptSecondary: String?,
    val targets: List<TargetZone>,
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
    val durationSec: Float = 0.65f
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
    // Snapshot of sensory channels used in this test session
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
