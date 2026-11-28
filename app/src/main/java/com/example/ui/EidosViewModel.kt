package com.example.ui

import android.app.Application
import android.os.SystemClock
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import com.example.data.ConceptRepository
import com.example.data.SessionStatsStorage
import com.example.engine.AdaptationEngine
import com.example.engine.BallPhysics
import com.example.engine.CalibratedControl
import com.example.engine.Calibration
import com.example.engine.FeedbackController
import com.example.engine.RawTiltSample
import com.example.engine.SensorController
import com.example.engine.TaskEngine
import com.example.model.ActiveTask
import com.example.model.AnimationIntensity
import com.example.model.AppScreen
import com.example.model.BallState
import com.example.model.ControlMode
import com.example.model.DifficultyParams
import com.example.model.EidosSettings
import com.example.model.FeedbackPulse
import com.example.model.SensorySaturation
import com.example.model.SessionSummary
import com.example.model.TaskMetric
import com.example.model.TaskType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.hypot

data class EidosUiState(
    val screen: AppScreen = AppScreen.START,
    val previousScreen: AppScreen = AppScreen.START,
    val settings: EidosSettings = EidosSettings(),
    val isSensorAvailable: Boolean = false,
    val sensorName: String = "",
    val sensorAccessConfirmed: Boolean = false,
    val sensorNotice: String? = null,
    val rawTilt: RawTiltSample = RawTiltSample(),
    val calibratedControl: CalibratedControl = CalibratedControl(),
    val ball: BallState = BallState(),
    val activeTask: ActiveTask? = null,
    val activeTargetId: String? = null,
    val holdProgress: Float = 0f,          // 0..1 progress ring on currently hovered target
    val isPaused: Boolean = false,
    val statusBanner: String? = null,
    val statusIsPositive: Boolean = true,
    val feedbackPulses: List<FeedbackPulse> = emptyList(),
    val difficulty: DifficultyParams = DifficultyParams(),
    val lastSummary: SessionSummary? = null,
    val sessionHistory: List<SessionSummary> = emptyList(),
    val calibrationJustSaved: Boolean = false
)

class EidosViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = SessionStatsStorage(application)
    private val sensorController = SensorController(application)
    private val feedbackController = FeedbackController(application)
    private val ballPhysics = BallPhysics()
    private val taskEngine = TaskEngine()
    private val adaptationEngine: AdaptationEngine
    private val calibration: Calibration

    private val _uiState = MutableStateFlow(EidosUiState())
    val uiState: StateFlow<EidosUiState> = _uiState.asStateFlow()

    // Field geometry aspect ratio (width / height) for pixel-accurate circular collision checks
    private var fieldScaleX: Float = 1f
    private var fieldScaleY: Float = 1f

    // Manual drag steering state (normalized coordinates)
    private var manualDragTarget: Pair<Float, Float>? = null

    // Per-task runtime tracking
    private var currentTaskIndex: Int = 0
    private var sessionStartMs: Long = 0L
    private var sessionStartDifficulty: Int = 1
    private val sessionMetrics = mutableListOf<TaskMetric>()
    private var taskAttempts: Int = 0
    private var taskFirstCorrectEnteredMs: Long? = null
    private var taskTransitionDelaySec: Float = 0f
    private var statusClearTimerSec: Float = 0f
    private var calibrationBannerTimerSec: Float = 0f
    private var wrongTargetCooldowns = mutableMapOf<String, Float>()

    init {
        val hasSensor = sensorController.isSensorAvailable
        val savedSettings = storage.loadSettings(hasSensor)
        val (nx, ny) = storage.loadNeutralCalibration()
        calibration = Calibration(nx, ny)
        val savedLevel = storage.loadDifficultyLevel()
        adaptationEngine = AdaptationEngine(savedLevel)
        val history = storage.loadSessions()

        _uiState.value = EidosUiState(
            screen = AppScreen.START,
            settings = savedSettings,
            isSensorAvailable = hasSensor,
            sensorName = sensorController.sensorName,
            sensorAccessConfirmed = hasSensor && savedSettings.controlMode == ControlMode.SENSORS,
            sensorNotice = if (!hasSensor) "Датчики движения не обнаружены — включён ручной режим." else null,
            difficulty = adaptationEngine.currentParams(),
            sessionHistory = history,
            lastSummary = history.firstOrNull()
        )
    }

    fun onAppResumed() {
        val state = _uiState.value
        if (state.settings.controlMode == ControlMode.SENSORS &&
            state.isSensorAvailable &&
            (state.screen == AppScreen.CALIBRATION || state.screen == AppScreen.PLAYING)
        ) {
            sensorController.start()
        }
    }

    fun onAppPaused() {
        sensorController.stop()
        manualDragTarget = null
        if (_uiState.value.screen == AppScreen.PLAYING && !_uiState.value.isPaused) {
            _uiState.update { it.copy(isPaused = true) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        sensorController.stop()
        feedbackController.release()
    }

    fun updateFieldDimensions(widthPx: Float, heightPx: Float) {
        if (widthPx <= 1f || heightPx <= 1f) return
        val minDim = minOf(widthPx, heightPx)
        fieldScaleX = widthPx / minDim
        fieldScaleY = heightPx / minDim
    }

    // --- Navigation & Flow ---

    fun onStartClicked() {
        val state = _uiState.value
        ballPhysics.resetToCenter()
        calibration.resetFilter()
        manualDragTarget = null

        if (state.settings.controlMode == ControlMode.SENSORS && state.isSensorAvailable) {
            sensorController.start()
            _uiState.update {
                it.copy(
                    screen = AppScreen.CALIBRATION,
                    sensorAccessConfirmed = true,
                    calibrationJustSaved = false,
                    ball = BallState()
                )
            }
        } else {
            // In manual mode, user can still inspect calibration or jump straight in — start session immediately for short path!
            startNewGameSession()
        }
    }

    fun openCalibrationFromSettings() {
        val state = _uiState.value
        ballPhysics.resetToCenter()
        calibration.resetFilter()
        manualDragTarget = null
        if (state.isSensorAvailable) {
            val updatedSettings = state.settings.copy(controlMode = ControlMode.SENSORS)
            storage.saveSettings(updatedSettings)
            sensorController.start()
            _uiState.update {
                it.copy(
                    settings = updatedSettings,
                    screen = AppScreen.CALIBRATION,
                    sensorAccessConfirmed = true,
                    calibrationJustSaved = false,
                    ball = BallState()
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    screen = AppScreen.CALIBRATION,
                    sensorNotice = "Датчики движения не обнаружены — доступен ручной режим.",
                    ball = BallState()
                )
            }
        }
    }

    fun captureNeutralPosition() {
        val raw = sensorController.rawTilt.value
        calibration.captureNeutral(raw)
        storage.saveNeutralCalibration(calibration.neutralX, calibration.neutralY)
        ballPhysics.resetToCenter(clearTrail = false)
        feedbackController.playCalibrated(_uiState.value.settings)
        calibrationBannerTimerSec = 1.6f
        _uiState.update { it.copy(calibrationJustSaved = true) }
    }

    fun resetNeutralPosition() {
        calibration.resetNeutral()
        storage.saveNeutralCalibration(calibration.neutralX, calibration.neutralY)
        ballPhysics.resetToCenter(clearTrail = true)
        _uiState.update { it.copy(calibrationJustSaved = false) }
    }

    fun skipCalibrationToManual() {
        sensorController.stop()
        val updated = _uiState.value.settings.copy(controlMode = ControlMode.MANUAL)
        storage.saveSettings(updated)
        _uiState.update { it.copy(settings = updated) }
        startNewGameSession()
    }

    fun startNewGameSession() {
        val state = _uiState.value
        if (state.settings.controlMode == ControlMode.SENSORS && state.isSensorAvailable) {
            sensorController.start()
        } else {
            sensorController.stop()
        }

        taskEngine.startNewSession()
        sessionMetrics.clear()
        currentTaskIndex = 0
        sessionStartMs = SystemClock.elapsedRealtime()
        sessionStartDifficulty = adaptationEngine.currentLevel
        ballPhysics.resetToCenter(clearTrail = true)
        ballPhysics.resetTaskMotorMetrics()
        calibration.resetFilter()
        manualDragTarget = null
        wrongTargetCooldowns.clear()
        taskTransitionDelaySec = 0f

        val firstTask = taskEngine.nextTask(
            index = 0,
            difficulty = adaptationEngine.currentParams(),
            nowMs = SystemClock.elapsedRealtime()
        )
        taskAttempts = 0
        taskFirstCorrectEnteredMs = null

        firstTask?.let {
            feedbackController.playConceptAppear(it.focusConcept.soundHz, state.settings)
        }

        _uiState.update {
            it.copy(
                screen = AppScreen.PLAYING,
                isPaused = false,
                activeTask = firstTask,
                activeTargetId = null,
                holdProgress = 0f,
                ball = BallState(),
                feedbackPulses = emptyList(),
                statusBanner = null,
                difficulty = adaptationEngine.currentParams()
            )
        }
    }

    fun navigateToStart() {
        sensorController.stop()
        manualDragTarget = null
        _uiState.update {
            it.copy(
                screen = AppScreen.START,
                isPaused = false,
                activeTask = null,
                holdProgress = 0f,
                feedbackPulses = emptyList(),
                statusBanner = null
            )
        }
    }

    fun openSettings() {
        val current = _uiState.value.screen
        if (current == AppScreen.PLAYING) {
            sensorController.stop()
        }
        _uiState.update {
            it.copy(
                previousScreen = if (current == AppScreen.SETTINGS || current == AppScreen.STATS) it.previousScreen else current,
                screen = AppScreen.SETTINGS,
                isPaused = current == AppScreen.PLAYING || it.isPaused
            )
        }
    }

    fun openStatsPanel() {
        val current = _uiState.value.screen
        _uiState.update {
            it.copy(
                previousScreen = if (current == AppScreen.SETTINGS || current == AppScreen.STATS) it.previousScreen else current,
                screen = AppScreen.STATS
            )
        }
    }

    fun navigateBack() {
        val state = _uiState.value
        when (state.screen) {
            AppScreen.START -> Unit
            AppScreen.CALIBRATION -> navigateToStart()
            AppScreen.PLAYING -> {
                if (state.isPaused) {
                    togglePause()
                } else {
                    togglePause()
                }
            }
            AppScreen.SUMMARY -> navigateToStart()
            AppScreen.SETTINGS, AppScreen.STATS -> {
                val dest = state.previousScreen
                if (dest == AppScreen.PLAYING && state.settings.controlMode == ControlMode.SENSORS && state.isSensorAvailable && !state.isPaused) {
                    sensorController.start()
                }
                _uiState.update { it.copy(screen = dest) }
            }
        }
    }

    fun togglePause() {
        val state = _uiState.value
        if (state.screen != AppScreen.PLAYING) return
        val willPause = !state.isPaused
        if (willPause) {
            sensorController.stop()
            manualDragTarget = null
        } else if (state.settings.controlMode == ControlMode.SENSORS && state.isSensorAvailable) {
            sensorController.start()
        }
        _uiState.update { it.copy(isPaused = willPause) }
    }

    // --- Manual Pointer Input ---

    fun onManualPointerDownOrMove(normX: Float, normY: Float) {
        if (_uiState.value.settings.controlMode != ControlMode.MANUAL) return
        manualDragTarget = normX.coerceIn(-0.96f, 0.96f) to normY.coerceIn(-0.96f, 0.96f)
    }

    fun onManualPointerUp() {
        manualDragTarget = null
    }

    // --- Settings Updates ---

    fun setControlMode(mode: ControlMode) {
        val state = _uiState.value
        if (mode == ControlMode.SENSORS && !state.isSensorAvailable) {
            _uiState.update {
                it.copy(sensorNotice = "Датчики движения не поддерживаются на этом устройстве.")
            }
            return
        }
        val updated = state.settings.copy(controlMode = mode)
        storage.saveSettings(updated)
        if (mode == ControlMode.MANUAL) {
            sensorController.stop()
        } else if (state.screen == AppScreen.CALIBRATION || (state.screen == AppScreen.PLAYING && !state.isPaused)) {
            sensorController.start()
        }
        _uiState.update { it.copy(settings = updated) }
    }

    fun updateSettings(transform: (EidosSettings) -> EidosSettings) {
        val updated = transform(_uiState.value.settings)
        storage.saveSettings(updated)
        _uiState.update { it.copy(settings = updated) }
    }

    fun resetAdaptation() {
        val params = adaptationEngine.reset()
        storage.saveDifficultyLevel(params.level)
        _uiState.update { it.copy(difficulty = params) }
    }

    fun clearSessionHistory() {
        storage.clearSessionHistory()
        _uiState.update { it.copy(sessionHistory = emptyList(), lastSummary = null) }
    }

    fun resetAllProgress() {
        val params = adaptationEngine.reset()
        storage.resetProgressAndAdaptation()
        _uiState.update {
            it.copy(
                difficulty = params,
                sessionHistory = emptyList(),
                lastSummary = null
            )
        }
    }

    // --- Frame Loop (called from Compose LaunchedEffect withFrameNanos) ---

    fun onFrameTick(dtSec: Float) {
        val state = _uiState.value
        if (state.screen != AppScreen.CALIBRATION && state.screen != AppScreen.PLAYING) return
        if (state.screen == AppScreen.PLAYING && state.isPaused) return

        val dt = dtSec.coerceIn(0.001f, 0.05f)
        val raw = sensorController.rawTilt.value
        val calibrated = calibration.process(
            raw = raw,
            sensitivity = state.settings.sensitivity,
            smoothing = state.settings.smoothing
        )

        val maxTrail = when {
            state.settings.animationIntensity == AnimationIntensity.REDUCED -> 5
            state.settings.sensorySaturation == SensorySaturation.LOW -> 8
            else -> 16
        }

        val useManual = state.settings.controlMode == ControlMode.MANUAL
        val speedScale = if (state.screen == AppScreen.PLAYING) {
            state.difficulty.ballSpeedScale
        } else {
            1.0f
        }

        val newBall = ballPhysics.step(
            dtSec = dt,
            controlX = if (useManual) 0f else calibrated.x,
            controlY = if (useManual) 0f else calibrated.y,
            manualTarget = if (useManual) manualDragTarget else null,
            speedScale = speedScale,
            maxTrailLength = maxTrail
        )

        // Advance visual pulses
        val nextPulses = state.feedbackPulses
            .map { it.copy(ageSec = it.ageSec + dt) }
            .filterNot { it.isFinished }

        // Handle calibration banner timer
        var calibSaved = state.calibrationJustSaved
        if (calibrationBannerTimerSec > 0f) {
            calibrationBannerTimerSec -= dt
            if (calibrationBannerTimerSec <= 0f) calibSaved = false
        }

        if (state.screen == AppScreen.CALIBRATION) {
            _uiState.update {
                it.copy(
                    rawTilt = raw,
                    calibratedControl = calibrated,
                    ball = newBall,
                    feedbackPulses = nextPulses,
                    calibrationJustSaved = calibSaved
                )
            }
            return
        }

        // --- Active Playing Logic ---
        var nextStatusBanner = state.statusBanner
        if (statusClearTimerSec > 0f) {
            statusClearTimerSec -= dt
            if (statusClearTimerSec <= 0f) {
                nextStatusBanner = null
            }
        }

        // Cooldown decay for wrong targets
        if (wrongTargetCooldowns.isNotEmpty()) {
            val iter = wrongTargetCooldowns.entries.iterator()
            while (iter.hasNext()) {
                val entry = iter.next()
                entry.setValue(entry.value - dt)
                if (entry.value <= 0f) iter.remove()
            }
        }

        // Waiting between completed task and next task
        if (taskTransitionDelaySec > 0f) {
            taskTransitionDelaySec -= dt
            _uiState.update {
                it.copy(
                    rawTilt = raw,
                    calibratedControl = calibrated,
                    ball = newBall,
                    feedbackPulses = nextPulses,
                    statusBanner = nextStatusBanner
                )
            }
            if (taskTransitionDelaySec <= 0f) {
                advanceToNextTaskOrSummary()
            }
            return
        }

        val task = state.activeTask ?: return
        val nowMs = SystemClock.elapsedRealtime()

        // Find if the ball center is inside any target zone (aspect-corrected circular hit test)
        var insideTargetId: String? = null
        var bestDistToCorrect = Float.MAX_VALUE
        var bestCorrectRadius = task.difficulty.targetRadiusNorm

        for (target in task.targets) {
            val dx = (newBall.normX - target.normX) * fieldScaleX
            val dy = (newBall.normY - target.normY) * fieldScaleY
            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
            if (target.isCorrect) {
                bestDistToCorrect = dist
                bestCorrectRadius = target.radiusNorm
            }
            if (dist <= target.radiusNorm * 0.96f) {
                insideTargetId = target.id
            }
        }

        val hoveredTarget = task.targets.firstOrNull { it.id == insideTargetId }
        val isHoldingCorrect = hoveredTarget?.isCorrect == true

        if (isHoldingCorrect && taskFirstCorrectEnteredMs == null) {
            taskFirstCorrectEnteredMs = nowMs
        }

        ballPhysics.recordMotorSample(
            distanceToBestTarget = bestDistToCorrect,
            targetRadius = bestCorrectRadius,
            isHoldingInside = isHoldingCorrect
        )

        var newActiveTargetId = state.activeTargetId
        var newHoldProgress = state.holdProgress
        var updatedTask = task
        var updatedPulses = nextPulses
        var statusPos = state.statusIsPositive

        if (hoveredTarget != null && !wrongTargetCooldowns.containsKey(hoveredTarget.id)) {
            if (hoveredTarget.id == state.activeTargetId) {
                val rate = 1f / task.requiredHoldSec.coerceAtLeast(0.35f)
                newHoldProgress = (state.holdProgress + dt * rate).coerceAtMost(1f)
            } else {
                newActiveTargetId = hoveredTarget.id
                newHoldProgress = (dt / task.requiredHoldSec.coerceAtLeast(0.35f)).coerceAtMost(1f)
            }

            if (newHoldProgress >= 1f) {
                taskAttempts++
                if (hoveredTarget.isCorrect) {
                    // Task completed!
                    val completionMs = (nowMs - task.startedAtMs).coerceAtLeast(100L)
                    val reactionMs = ((taskFirstCorrectEnteredMs ?: nowMs) - task.startedAtMs).coerceAtLeast(100L)
                    val motorPercent = ballPhysics.computeTaskMotorAccuracyPercent()
                    val metric = TaskMetric(
                        taskType = task.type,
                        conceptId = hoveredTarget.concept.id,
                        conceptRu = hoveredTarget.concept.ru,
                        conceptEn = hoveredTarget.concept.en,
                        isFirstTryCorrect = taskAttempts == 1,
                        attempts = taskAttempts,
                        reactionTimeMs = reactionMs,
                        completionTimeMs = completionMs,
                        motorAccuracyPercent = motorPercent,
                        difficultyLevel = task.difficulty.level,
                        controlMode = state.settings.controlMode
                    )
                    sessionMetrics.add(metric)
                    val nextDifficulty = adaptationEngine.recordOutcome(metric)
                    storage.saveDifficultyLevel(nextDifficulty.level)

                    feedbackController.playSuccess(state.settings)
                    updatedPulses = updatedPulses + FeedbackPulse(
                        normX = hoveredTarget.normX,
                        normY = hoveredTarget.normY,
                        color = if (state.settings.colorMarkerEnabled) hoveredTarget.concept.color else Color(0xFF34D399),
                        isPositive = true
                    )
                    nextStatusBanner = when (task.type) {
                        TaskType.HOLD -> "Удержано: ${hoveredTarget.concept.ru} / ${hoveredTarget.concept.en}"
                        TaskType.RECOGNITION -> "Верно: ${hoveredTarget.concept.ru} / ${hoveredTarget.concept.en}"
                        TaskType.RELATION -> "Связь найдена: ${hoveredTarget.concept.ru}"
                    }
                    statusPos = true
                    statusClearTimerSec = 0.85f
                    taskTransitionDelaySec = 0.72f
                    newHoldProgress = 1f

                    _uiState.update {
                        it.copy(
                            rawTilt = raw,
                            calibratedControl = calibrated,
                            ball = newBall,
                            activeTargetId = newActiveTargetId,
                            holdProgress = newHoldProgress,
                            feedbackPulses = updatedPulses,
                            statusBanner = nextStatusBanner,
                            statusIsPositive = statusPos,
                            difficulty = nextDifficulty
                        )
                    }
                    return
                } else {
                    // Wrong target chosen — gentle feedback, dim target briefly, allow retry
                    feedbackController.playError(state.settings)
                    wrongTargetCooldowns[hoveredTarget.id] = 1.15f
                    updatedTask = task.copy(
                        targets = task.targets.map { t ->
                            if (t.id == hoveredTarget.id) t.copy(wrongTriggered = true) else t
                        }
                    )
                    updatedPulses = updatedPulses + FeedbackPulse(
                        normX = hoveredTarget.normX,
                        normY = hoveredTarget.normY,
                        color = Color(0xFFF87171),
                        isPositive = false
                    )
                    nextStatusBanner = "Другое понятие — попробуйте ещё раз"
                    statusPos = false
                    statusClearTimerSec = 1.4f
                    newHoldProgress = 0f
                    newActiveTargetId = null
                }
            }
        } else {
            // Smooth decay when exiting target zone (consistent rule per §6A)
            if (state.holdProgress > 0f) {
                val decayRate = if (task.type == TaskType.HOLD) 0.55f else 1.4f
                newHoldProgress = (state.holdProgress - dt * decayRate).coerceAtLeast(0f)
                if (newHoldProgress <= 0.001f) {
                    newActiveTargetId = null
                }
            } else {
                newActiveTargetId = null
            }
        }

        _uiState.update {
            it.copy(
                rawTilt = raw,
                calibratedControl = calibrated,
                ball = newBall,
                activeTask = updatedTask,
                activeTargetId = newActiveTargetId,
                holdProgress = newHoldProgress,
                feedbackPulses = updatedPulses,
                statusBanner = nextStatusBanner,
                statusIsPositive = statusPos
            )
        }
    }

    private fun advanceToNextTaskOrSummary() {
        currentTaskIndex++
        val state = _uiState.value
        val nextTask = taskEngine.nextTask(
            index = currentTaskIndex,
            difficulty = adaptationEngine.currentParams(),
            nowMs = SystemClock.elapsedRealtime()
        )

        if (nextTask == null) {
            finishSession()
            return
        }

        ballPhysics.resetTaskMotorMetrics()
        wrongTargetCooldowns.clear()
        taskAttempts = 0
        taskFirstCorrectEnteredMs = null
        feedbackController.playConceptAppear(nextTask.focusConcept.soundHz, state.settings)

        _uiState.update {
            it.copy(
                activeTask = nextTask,
                activeTargetId = null,
                holdProgress = 0f,
                difficulty = adaptationEngine.currentParams()
            )
        }
    }

    private fun finishSession() {
        sensorController.stop()
        manualDragTarget = null
        val state = _uiState.value
        val total = sessionMetrics.size.coerceAtLeast(1)
        val correctFirstTry = sessionMetrics.count { it.isFirstTryCorrect }
        val totalMistakes = sessionMetrics.sumOf { (it.attempts - 1).coerceAtLeast(0) }
        val learningPercent = ((correctFirstTry.toFloat() / total.toFloat()) * 100f).toInt().coerceIn(0, 100)
        val motorPercent = if (sessionMetrics.isEmpty()) 0 else {
            sessionMetrics.map { it.motorAccuracyPercent }.average().toInt().coerceIn(0, 100)
        }
        val avgReactionMs = if (sessionMetrics.isEmpty()) 0L else {
            sessionMetrics.map { it.reactionTimeMs }.average().toLong()
        }
        val totalDurationMs = (SystemClock.elapsedRealtime() - sessionStartMs).coerceAtLeast(0L)
        val masteredIds = sessionMetrics
            .filter { it.isFirstTryCorrect }
            .map { it.conceptId }
            .distinct()
            .ifEmpty { sessionMetrics.map { it.conceptId }.distinct() }

        val nowWallMs = System.currentTimeMillis()
        val summary = SessionSummary(
            id = nowWallMs,
            timestampMs = nowWallMs,
            totalTasks = sessionMetrics.size,
            correctFirstTry = correctFirstTry,
            totalMistakes = totalMistakes,
            learningAccuracyPercent = learningPercent,
            motorAccuracyPercent = motorPercent,
            avgReactionTimeMs = avgReactionMs,
            totalDurationMs = totalDurationMs,
            controlMode = state.settings.controlMode,
            startDifficultyLevel = sessionStartDifficulty,
            endDifficultyLevel = adaptationEngine.currentLevel,
            masteredConceptIds = masteredIds,
            taskMetrics = sessionMetrics.toList(),
            colorMarkerEnabled = state.settings.colorMarkerEnabled,
            shapeMarkerEnabled = state.settings.shapeMarkerEnabled,
            soundEnabled = state.settings.soundEnabled,
            sensorySaturation = state.settings.sensorySaturation
        )

        val updatedHistory = storage.appendSession(summary)

        _uiState.update {
            it.copy(
                screen = AppScreen.SUMMARY,
                isPaused = false,
                activeTask = null,
                activeTargetId = null,
                holdProgress = 0f,
                lastSummary = summary,
                sessionHistory = updatedHistory
            )
        }
    }

    fun getConcept(id: String) = ConceptRepository.getById(id)
}
