package com.example.engine

import com.example.model.DifficultyParams
import com.example.model.TaskMetric

/**
 * Gradual, rule-based difficulty adaptation engine (§9).
 * Tracks learning performance and motor control separately and adjusts at most 1-2 parameters
 * smoothly after consecutive successes or failures without abrupt jumps.
 */
class AdaptationEngine(initialLevel: Int = 1) {

    var currentLevel: Int = initialLevel.coerceIn(MIN_LEVEL, MAX_LEVEL)
        private set

    private var successStreak: Int = 0
    private var struggleStreak: Int = 0

    fun currentParams(): DifficultyParams = paramsForLevel(currentLevel)

    fun recordOutcome(metric: TaskMetric): DifficultyParams {
        val strongPerformance = metric.isFirstTryCorrect && metric.motorAccuracyPercent >= 62
        val struggled = !metric.isFirstTryCorrect || metric.attempts >= 3 || metric.motorAccuracyPercent < 42

        if (strongPerformance) {
            successStreak++
            struggleStreak = 0
            if (successStreak >= 2 && currentLevel < MAX_LEVEL) {
                currentLevel++
                successStreak = 0
            }
        } else if (struggled) {
            struggleStreak++
            successStreak = 0
            if (struggleStreak >= 2 && currentLevel > MIN_LEVEL) {
                currentLevel--
                struggleStreak = 0
            }
        } else {
            // Neutral steady progress
            successStreak = (successStreak - 1).coerceAtLeast(0)
            struggleStreak = (struggleStreak - 1).coerceAtLeast(0)
        }

        return currentParams()
    }

    fun reset(): DifficultyParams {
        currentLevel = MIN_LEVEL
        successStreak = 0
        struggleStreak = 0
        return currentParams()
    }

    companion object {
        const val MIN_LEVEL = 1
        const val MAX_LEVEL = 5

        fun paramsForLevel(level: Int): DifficultyParams {
            return when (level.coerceIn(MIN_LEVEL, MAX_LEVEL)) {
                1 -> DifficultyParams(
                    level = 1,
                    targetRadiusNorm = 0.165f,
                    optionCount = 2,
                    holdDurationSec = 2.0f,
                    confirmDwellSec = 0.60f,
                    ballSpeedScale = 0.94f,
                    hintProminence = 1.0f,
                    wordDisplayFull = true
                )
                2 -> DifficultyParams(
                    level = 2,
                    targetRadiusNorm = 0.155f,
                    optionCount = 3,
                    holdDurationSec = 2.3f,
                    confirmDwellSec = 0.65f,
                    ballSpeedScale = 1.00f,
                    hintProminence = 0.92f,
                    wordDisplayFull = true
                )
                3 -> DifficultyParams(
                    level = 3,
                    targetRadiusNorm = 0.145f,
                    optionCount = 3,
                    holdDurationSec = 2.6f,
                    confirmDwellSec = 0.70f,
                    ballSpeedScale = 1.06f,
                    hintProminence = 0.80f,
                    wordDisplayFull = true
                )
                4 -> DifficultyParams(
                    level = 4,
                    targetRadiusNorm = 0.135f,
                    optionCount = 3,
                    holdDurationSec = 2.9f,
                    confirmDwellSec = 0.75f,
                    ballSpeedScale = 1.12f,
                    hintProminence = 0.62f,
                    wordDisplayFull = false
                )
                else -> DifficultyParams(
                    level = 5,
                    targetRadiusNorm = 0.125f,
                    optionCount = 3,
                    holdDurationSec = 3.2f,
                    confirmDwellSec = 0.80f,
                    ballSpeedScale = 1.18f,
                    hintProminence = 0.45f,
                    wordDisplayFull = false
                )
            }
        }
    }
}
