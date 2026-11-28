package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.AnimationIntensity
import com.example.model.ControlMode
import com.example.model.DifficultyParams
import com.example.model.EidosSettings
import com.example.model.SensorySaturation
import com.example.model.SessionSummary
import com.example.model.TaskMetric
import com.example.model.TaskType
import org.json.JSONArray
import org.json.JSONObject

class SessionStatsStorage(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(hasMotionSensor: Boolean): EidosSettings {
        val defaultMode = if (hasMotionSensor) ControlMode.SENSORS else ControlMode.MANUAL
        val modeName = prefs.getString(KEY_CONTROL_MODE, defaultMode.name)
        val controlMode = runCatching { ControlMode.valueOf(modeName ?: defaultMode.name) }
            .getOrDefault(defaultMode)
            .let { if (it == ControlMode.SENSORS && !hasMotionSensor) ControlMode.MANUAL else it }

        val animName = prefs.getString(KEY_ANIM_INTENSITY, AnimationIntensity.NORMAL.name)
        val animIntensity = runCatching { AnimationIntensity.valueOf(animName ?: "") }
            .getOrDefault(AnimationIntensity.NORMAL)

        val satName = prefs.getString(KEY_SATURATION, SensorySaturation.NORMAL.name)
        val saturation = runCatching { SensorySaturation.valueOf(satName ?: "") }
            .getOrDefault(SensorySaturation.NORMAL)

        return EidosSettings(
            controlMode = controlMode,
            sensitivity = prefs.getFloat(KEY_SENSITIVITY, 1.0f).coerceIn(0.4f, 2.0f),
            smoothing = prefs.getFloat(KEY_SMOOTHING, 0.22f).coerceIn(0.08f, 0.55f),
            soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, true),
            soundVolume = prefs.getFloat(KEY_SOUND_VOLUME, 0.65f).coerceIn(0f, 1f),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION_ENABLED, true),
            animationIntensity = animIntensity,
            colorMarkerEnabled = prefs.getBoolean(KEY_COLOR_MARKER, true),
            shapeMarkerEnabled = prefs.getBoolean(KEY_SHAPE_MARKER, true),
            conceptSoundMarkerEnabled = prefs.getBoolean(KEY_CONCEPT_SOUND_MARKER, true),
            sensorySaturation = saturation
        )
    }

    fun saveSettings(settings: EidosSettings) {
        prefs.edit()
            .putString(KEY_CONTROL_MODE, settings.controlMode.name)
            .putFloat(KEY_SENSITIVITY, settings.sensitivity)
            .putFloat(KEY_SMOOTHING, settings.smoothing)
            .putBoolean(KEY_SOUND_ENABLED, settings.soundEnabled)
            .putFloat(KEY_SOUND_VOLUME, settings.soundVolume)
            .putBoolean(KEY_VIBRATION_ENABLED, settings.vibrationEnabled)
            .putString(KEY_ANIM_INTENSITY, settings.animationIntensity.name)
            .putBoolean(KEY_COLOR_MARKER, settings.colorMarkerEnabled)
            .putBoolean(KEY_SHAPE_MARKER, settings.shapeMarkerEnabled)
            .putBoolean(KEY_CONCEPT_SOUND_MARKER, settings.conceptSoundMarkerEnabled)
            .putString(KEY_SATURATION, settings.sensorySaturation.name)
            .apply()
    }

    fun loadNeutralCalibration(): Pair<Float, Float> {
        val nx = prefs.getFloat(KEY_NEUTRAL_X, 0f)
        val ny = prefs.getFloat(KEY_NEUTRAL_Y, 0.35f) // comfortable natural handheld angle
        return nx to ny
    }

    fun saveNeutralCalibration(neutralX: Float, neutralY: Float) {
        prefs.edit()
            .putFloat(KEY_NEUTRAL_X, neutralX)
            .putFloat(KEY_NEUTRAL_Y, neutralY)
            .apply()
    }

    fun loadDifficultyLevel(): Int {
        return prefs.getInt(KEY_DIFFICULTY_LEVEL, 1).coerceIn(1, 5)
    }

    fun saveDifficultyLevel(level: Int) {
        prefs.edit().putInt(KEY_DIFFICULTY_LEVEL, level.coerceIn(1, 5)).apply()
    }

    fun loadSessions(): List<SessionSummary> {
        val raw = prefs.getString(KEY_SESSIONS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    add(parseSession(arr.getJSONObject(i)))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun appendSession(summary: SessionSummary): List<SessionSummary> {
        val updated = (listOf(summary) + loadSessions()).take(MAX_STORED_SESSIONS)
        val arr = JSONArray()
        updated.forEach { arr.put(serializeSession(it)) }
        prefs.edit().putString(KEY_SESSIONS_JSON, arr.toString()).apply()
        return updated
    }

    fun clearSessionHistory() {
        prefs.edit().remove(KEY_SESSIONS_JSON).apply()
    }

    fun resetProgressAndAdaptation() {
        prefs.edit()
            .remove(KEY_SESSIONS_JSON)
            .putInt(KEY_DIFFICULTY_LEVEL, 1)
            .apply()
    }

    private fun serializeSession(s: SessionSummary): JSONObject {
        val metricsArr = JSONArray()
        s.taskMetrics.forEach { m ->
            metricsArr.put(
                JSONObject().apply {
                    put("taskType", m.taskType.name)
                    put("conceptId", m.conceptId)
                    put("conceptRu", m.conceptRu)
                    put("conceptEn", m.conceptEn)
                    put("isFirstTryCorrect", m.isFirstTryCorrect)
                    put("attempts", m.attempts)
                    put("reactionTimeMs", m.reactionTimeMs)
                    put("completionTimeMs", m.completionTimeMs)
                    put("motorAccuracyPercent", m.motorAccuracyPercent)
                    put("difficultyLevel", m.difficultyLevel)
                    put("controlMode", m.controlMode.name)
                }
            )
        }
        val conceptsArr = JSONArray()
        s.masteredConceptIds.forEach { conceptsArr.put(it) }

        return JSONObject().apply {
            put("id", s.id)
            put("timestampMs", s.timestampMs)
            put("totalTasks", s.totalTasks)
            put("correctFirstTry", s.correctFirstTry)
            put("totalMistakes", s.totalMistakes)
            put("learningAccuracyPercent", s.learningAccuracyPercent)
            put("motorAccuracyPercent", s.motorAccuracyPercent)
            put("avgReactionTimeMs", s.avgReactionTimeMs)
            put("totalDurationMs", s.totalDurationMs)
            put("controlMode", s.controlMode.name)
            put("startDifficultyLevel", s.startDifficultyLevel)
            put("endDifficultyLevel", s.endDifficultyLevel)
            put("masteredConceptIds", conceptsArr)
            put("taskMetrics", metricsArr)
            put("colorMarkerEnabled", s.colorMarkerEnabled)
            put("shapeMarkerEnabled", s.shapeMarkerEnabled)
            put("soundEnabled", s.soundEnabled)
            put("sensorySaturation", s.sensorySaturation.name)
        }
    }

    private fun parseSession(obj: JSONObject): SessionSummary {
        val conceptsArr = obj.optJSONArray("masteredConceptIds") ?: JSONArray()
        val mastered = buildList {
            for (i in 0 until conceptsArr.length()) {
                add(conceptsArr.getString(i))
            }
        }
        val metricsArr = obj.optJSONArray("taskMetrics") ?: JSONArray()
        val metrics = buildList {
            for (i in 0 until metricsArr.length()) {
                val m = metricsArr.getJSONObject(i)
                add(
                    TaskMetric(
                        taskType = runCatching { TaskType.valueOf(m.getString("taskType")) }
                            .getOrDefault(TaskType.HOLD),
                        conceptId = m.optString("conceptId"),
                        conceptRu = m.optString("conceptRu"),
                        conceptEn = m.optString("conceptEn"),
                        isFirstTryCorrect = m.optBoolean("isFirstTryCorrect", true),
                        attempts = m.optInt("attempts", 1),
                        reactionTimeMs = m.optLong("reactionTimeMs", 0L),
                        completionTimeMs = m.optLong("completionTimeMs", 0L),
                        motorAccuracyPercent = m.optInt("motorAccuracyPercent", 0),
                        difficultyLevel = m.optInt("difficultyLevel", 1),
                        controlMode = runCatching {
                            ControlMode.valueOf(m.optString("controlMode", ControlMode.MANUAL.name))
                        }.getOrDefault(ControlMode.MANUAL)
                    )
                )
            }
        }

        return SessionSummary(
            id = obj.optLong("id", 0L),
            timestampMs = obj.optLong("timestampMs", 0L),
            totalTasks = obj.optInt("totalTasks", 0),
            correctFirstTry = obj.optInt("correctFirstTry", 0),
            totalMistakes = obj.optInt("totalMistakes", 0),
            learningAccuracyPercent = obj.optInt("learningAccuracyPercent", 0),
            motorAccuracyPercent = obj.optInt("motorAccuracyPercent", 0),
            avgReactionTimeMs = obj.optLong("avgReactionTimeMs", 0L),
            totalDurationMs = obj.optLong("totalDurationMs", 0L),
            controlMode = runCatching {
                ControlMode.valueOf(obj.optString("controlMode", ControlMode.MANUAL.name))
            }.getOrDefault(ControlMode.MANUAL),
            startDifficultyLevel = obj.optInt("startDifficultyLevel", 1),
            endDifficultyLevel = obj.optInt("endDifficultyLevel", 1),
            masteredConceptIds = mastered,
            taskMetrics = metrics,
            colorMarkerEnabled = obj.optBoolean("colorMarkerEnabled", true),
            shapeMarkerEnabled = obj.optBoolean("shapeMarkerEnabled", true),
            soundEnabled = obj.optBoolean("soundEnabled", true),
            sensorySaturation = runCatching {
                SensorySaturation.valueOf(obj.optString("sensorySaturation", SensorySaturation.NORMAL.name))
            }.getOrDefault(SensorySaturation.NORMAL)
        )
    }

    companion object {
        private const val PREFS_NAME = "eidos_local_storage"
        private const val MAX_STORED_SESSIONS = 30
        private const val KEY_CONTROL_MODE = "control_mode"
        private const val KEY_SENSITIVITY = "sensitivity"
        private const val KEY_SMOOTHING = "smoothing"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_SOUND_VOLUME = "sound_volume"
        private const val KEY_VIBRATION_ENABLED = "vibration_enabled"
        private const val KEY_ANIM_INTENSITY = "anim_intensity"
        private const val KEY_COLOR_MARKER = "color_marker"
        private const val KEY_SHAPE_MARKER = "shape_marker"
        private const val KEY_CONCEPT_SOUND_MARKER = "concept_sound_marker"
        private const val KEY_SATURATION = "sensory_saturation"
        private const val KEY_NEUTRAL_X = "neutral_x"
        private const val KEY_NEUTRAL_Y = "neutral_y"
        private const val KEY_DIFFICULTY_LEVEL = "difficulty_level"
        private const val KEY_SESSIONS_JSON = "sessions_json"
    }
}
