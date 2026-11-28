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
import com.example.model.SparkParticle
import com.example.model.TaskMetric
import com.example.model.TaskType
import com.example.ui.components.resolveConceptColor
import com.example.ui.theme.EidosCyan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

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
    val holdProgress: Float = 0f,
    val isPaused: Boolean = false,
    val statusBanner: String? = null,
    val statusIsPositive: Boolean = true,
    val modeTransitionText: String? = null,
    val feedbackPulses: List<FeedbackPulse> = emptyList(),
    val particles: List<SparkParticle> = emptyList(),
    val orbPulseIntensity: Float = 0f,
    val orbAccentColor: Color = EidosCyan,
    val fieldAccentFlash: Float = 0f,
    val fieldFlashColor: Color = EidosCyan,
    val ambientClockSec: Float = 0f,
    val taskSpawnProgress: Float = 1f,
    val difficulty: DifficultyParams = DifficultyParams(),
    val lastSummary: SessionSummary? = null,
    val sessionHistory: List<SessionSummary> = emptyList(),
    // Auto-calibration state
    val autoCalibMode: Boolean = true,
    val autoCalibProgress: Float = 0f,
    val autoCalibDone: Boolean = false,
    val showFineTuneCalibration: Boolean = false,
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

    private var fieldScaleX: Float = 1f
    private var fieldScaleY: Float = 1f
    private var manualDragTarget: Pair<Float, Float>? = null

    // Per-task runtime tracking
    private var currentTaskIndex: Int = 0
    private var sessionStartMs: Long = 0L
    private var sessionStartDifficulty: Int = 1
    private val sessionMetrics = mutableListOf<TaskMetric>()
    private var taskAttempts: Int = 0
    private var taskFirstCorrectEnteredMs: Long? = null
    private var taskTransitionDelaySec: Float = 0f
    private var taskGraceRemainingSec: Float = 0f
    private var taskSpawnElapsedSec: Float = 1f
    private var statusClearTimerSec: Float = 0f
    private var modeBannerTimerSec: Float = 0f
    private var calibrationBannerTimerSec: Float = 0f
    private var wrongTargetCooldowns = mutableMapOf<String, Float>()
    private var blockedUntilExitTargetIds = mutableSetOf<String>()
    private var lastHoveredTargetId: String? = null
    private var holdRhythmStepFired: Int = 0

    // Auto-calibration sampling state
    private var autoCalibElapsedSec: Float = 0f
    private var autoCalibSampleCount: Int = 0
    private var autoCalibSumX: Float = 0f
    private var autoCalibSumY: Float = 0f
    private var lastRawX: Float = 0f
    private var lastRawY: Float = 0f
    private var autoCalibAdvanceDelaySec: Float = 0f
    private var lastTaskType: TaskType? = null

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

    // --- Navigation & Streamlined Calibration Flow ---

    fun onStartClicked() {
        val state = _uiState.value
        ballPhysics.resetToCenter()
        calibration.resetFilter()
        manualDragTarget = null

        if (state.settings.controlMode == ControlMode.SENSORS && state.isSensorAvailable) {
            sensorController.start()
            resetAutoCalibrationCounters()
            _uiState.update {
                it.copy(
                    screen = AppScreen.CALIBRATION,
                    sensorAccessConfirmed = true,
                    autoCalibMode = true,
                    autoCalibProgress = 0f,
                    autoCalibDone = false,
                    showFineTuneCalibration = false,
                    calibrationJustSaved = false,
                    ball = BallState(),
                    feedbackPulses = emptyList(),
                    particles = emptyList()
                )
            }
        } else {
            startNewGameSession()
        }
    }

    fun openCalibrationFromSettings() {
        val state = _uiState.value
        ballPhysics.resetToCenter()
        calibration.resetFilter()
        manualDragTarget = null
        resetAutoCalibrationCounters()

        if (state.isSensorAvailable) {
            val updatedSettings = state.settings.copy(controlMode = ControlMode.SENSORS)
            storage.saveSettings(updatedSettings)
            sensorController.start()
            _uiState.update {
                it.copy(
                    settings = updatedSettings,
                    screen = AppScreen.CALIBRATION,
                    sensorAccessConfirmed = true,
                    autoCalibMode = false,
                    autoCalibProgress = 0f,
                    autoCalibDone = false,
                    showFineTuneCalibration = true,
                    calibrationJustSaved = false,
                    ball = BallState(),
                    feedbackPulses = emptyList(),
                    particles = emptyList()
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    screen = AppScreen.CALIBRATION,
                    autoCalibMode = false,
                    showFineTuneCalibration = true,
                    sensorNotice = "Датчики движения не обнаружены — доступен ручной режим.",
                    ball = BallState()
                )
            }
        }
    }

    fun toggleFineTuneCalibration() {
        val willShow = !_uiState.value.showFineTuneCalibration
        if (willShow) {
            // Stop auto-advance so user can adjust sensitivity calmly
            autoCalibAdvanceDelaySec = 0f
            _uiState.update {
                it.copy(
                    showFineTuneCalibration = true,
                    autoCalibMode = false
                )
            }
        } else {
            resetAutoCalibrationCounters()
            _uiState.update {
                it.copy(
                    showFineTuneCalibration = false,
                    autoCalibMode = true,
                    autoCalibProgress = 0f,
                    autoCalibDone = false
                )
            }
        }
    }

    private fun resetAutoCalibrationCounters() {
        autoCalibElapsedSec = 0f
        autoCalibSampleCount = 0
        autoCalibSumX = 0f
        autoCalibSumY = 0f
        autoCalibAdvanceDelaySec = 0f
    }

    fun captureNeutralPosition() {
        val raw = sensorController.rawTilt.value
        calibration.captureNeutral(raw)
        storage.saveNeutralCalibration(calibration.neutralX, calibration.neutralY)
        ballPhysics.resetToCenter(clearTrail = false)
        feedbackController.playCalibrated(_uiState.value.settings)
        calibrationBannerTimerSec = 1.6f
        _uiState.update {
            it.copy(
                calibrationJustSaved = true,
                feedbackPulses = it.feedbackPulses + FeedbackPulse(0f, 0f, EidosCyan, true)
            )
        }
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
        blockedUntilExitTargetIds.clear()
        lastHoveredTargetId = null
        holdRhythmStepFired = 0
        taskTransitionDelaySec = 0f
        lastTaskType = null

        val firstTask = taskEngine.nextTask(
            index = 0,
            difficulty = adaptationEngine.currentParams(),
            nowMs = SystemClock.elapsedRealtime(),
            ballNormX = 0f,
            ballNormY = 0f
        )
        taskAttempts = 0
        taskFirstCorrectEnteredMs = null
        taskGraceRemainingSec = TASK_SPAWN_GRACE_SEC
        taskSpawnElapsedSec = 0f

        firstTask?.let {
            lastTaskType = it.type
            modeBannerTimerSec = 1.5f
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
                particles = emptyList(),
                orbPulseIntensity = 0f,
                orbAccentColor = EidosCyan,
                fieldAccentFlash = 0f,
                taskSpawnProgress = 0f,
                statusBanner = null,
                modeTransitionText = firstTask?.let { t -> "${t.type.titleRu} · ${t.type.modeSubtitleRu}" },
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
                particles = emptyList(),
                statusBanner = null,
                modeTransitionText = null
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
            AppScreen.PLAYING -> togglePause()
            AppScreen.SUMMARY -> navigateToStart()
            AppScreen.SETTINGS, AppScreen.STATS -> {
                val dest = state.previousScreen
                if (dest == AppScreen.PLAYING &&
                    state.settings.controlMode == ControlMode.SENSORS &&
                    state.isSensorAvailable &&
                    !state.isPaused
                ) {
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

    // --- 60fps Frame Loop ---

    fun onFrameTick(dtSec: Float) {
        val state = _uiState.value
        if (state.screen != AppScreen.CALIBRATION && state.screen != AppScreen.PLAYING) return
        if (state.screen == AppScreen.PLAYING && state.isPaused) return

        val dt = dtSec.coerceIn(0.001f, 0.05f)
        val nextClock = state.ambientClockSec + dt
        val raw = sensorController.rawTilt.value
        val calibrated = calibration.process(
            raw = raw,
            sensitivity = state.settings.sensitivity,
            smoothing = state.settings.smoothing
        )

        val maxTrail = when {
            state.settings.animationIntensity == AnimationIntensity.REDUCED -> 5
            state.settings.sensorySaturation == SensorySaturation.LOW -> 9
            else -> 18
        }

        val useManual = state.settings.controlMode == ControlMode.MANUAL
        val speedScale = if (state.screen == AppScreen.PLAYING) {
            state.difficulty.ballSpeedScale
        } else {
            1.0f
        }

        val newBall = ballPhysics.step(
            dtSec = dt,
            controlX = if (useManual || (state.screen == AppScreen.CALIBRATION && state.autoCalibMode)) 0f else calibrated.x,
            controlY = if (useManual || (state.screen == AppScreen.CALIBRATION && state.autoCalibMode)) 0f else calibrated.y,
            manualTarget = if (useManual) manualDragTarget else null,
            speedScale = speedScale,
            maxTrailLength = maxTrail
        )

        val nextPulses = state.feedbackPulses
            .map { it.copy(ageSec = it.ageSec + dt) }
            .filterNot { it.isFinished }

        val nextParticles = state.particles
            .map { it.copy(ageSec = it.ageSec + dt) }
            .filterNot { it.isFinished }

        val nextOrbPulse = (state.orbPulseIntensity - dt * 1.9f).coerceAtLeast(0f)
        val nextFieldFlash = (state.fieldAccentFlash - dt * 1.65f).coerceAtLeast(0f)

        var calibSaved = state.calibrationJustSaved
        if (calibrationBannerTimerSec > 0f) {
            calibrationBannerTimerSec -= dt
            if (calibrationBannerTimerSec <= 0f) calibSaved = false
        }

        // --- Seamless Automatic Calibration Logic ---
        if (state.screen == AppScreen.CALIBRATION) {
            if (state.autoCalibMode && !state.autoCalibDone) {
                if (raw.hasReceivedData) {
                    val movement = hypot((raw.x - lastRawX).toDouble(), (raw.y - lastRawY).toDouble()).toFloat()
                    lastRawX = raw.x
                    lastRawY = raw.y

                    // Accumulate steady reading smoothly (tolerant to natural handheld micro-sway)
                    val gain = if (movement < 0.08f) 1.0f else 0.35f
                    autoCalibElapsedSec += dt * gain
                    autoCalibSumX += raw.x
                    autoCalibSumY += raw.y
                    autoCalibSampleCount++

                    val progress = (autoCalibElapsedSec / AUTO_CALIB_DURATION_SEC).coerceIn(0f, 1f)
                    if (progress >= 1f && autoCalibSampleCount > 0) {
                        val avgRaw = RawTiltSample(
                            x = autoCalibSumX / autoCalibSampleCount,
                            y = autoCalibSumY / autoCalibSampleCount,
                            hasReceivedData = true
                        )
                        calibration.captureNeutral(avgRaw)
                        storage.saveNeutralCalibration(calibration.neutralX, calibration.neutralY)
                        ballPhysics.resetToCenter(clearTrail = true)
                        feedbackController.playCalibrated(state.settings)
                        autoCalibAdvanceDelaySec = 0.42f

                        _uiState.update {
                            it.copy(
                                rawTilt = raw,
                                calibratedControl = calibrated,
                                ball = BallState(),
                                autoCalibProgress = 1f,
                                autoCalibDone = true,
                                orbPulseIntensity = 1f,
                                orbAccentColor = EidosCyan,
                                fieldAccentFlash = 0.85f,
                                fieldFlashColor = EidosCyan,
                                feedbackPulses = nextPulses + listOf(
                                    FeedbackPulse(0f, 0f, EidosCyan, true, durationSec = 0.55f),
                                    FeedbackPulse(0f, 0f, Color(0xFF34D399), true, durationSec = 0.65f, delaySec = 0.1f)
                                ),
                                particles = nextParticles,
                                ambientClockSec = nextClock
                            )
                        }
                        return
                    } else {
                        _uiState.update {
                            it.copy(
                                rawTilt = raw,
                                calibratedControl = calibrated,
                                ball = newBall,
                                autoCalibProgress = progress,
                                feedbackPulses = nextPulses,
                                particles = nextParticles,
                                orbPulseIntensity = nextOrbPulse,
                                fieldAccentFlash = nextFieldFlash,
                                ambientClockSec = nextClock
                            )
                        }
                        return
                    }
                } else {
                    // Fallback timer if sensor hardware never emits events (e.g., flat emulator)
                    autoCalibElapsedSec += dt
                    val progress = (autoCalibElapsedSec / 1.4f).coerceIn(0f, 1f)
                    if (progress >= 1f) {
                        feedbackController.playCalibrated(state.settings)
                        autoCalibAdvanceDelaySec = 0.35f
                        _uiState.update {
                            it.copy(
                                rawTilt = raw,
                                calibratedControl = calibrated,
                                ball = BallState(),
                                autoCalibProgress = 1f,
                                autoCalibDone = true,
                                feedbackPulses = nextPulses + FeedbackPulse(0f, 0f, EidosCyan, true),
                                ambientClockSec = nextClock
                            )
                        }
                        return
                    }
                    _uiState.update {
                        it.copy(
                            rawTilt = raw,
                            calibratedControl = calibrated,
                            ball = newBall,
                            autoCalibProgress = progress,
                            feedbackPulses = nextPulses,
                            ambientClockSec = nextClock
                        )
                    }
                    return
                }
            } else if (state.autoCalibMode && state.autoCalibDone) {
                autoCalibAdvanceDelaySec -= dt
                _uiState.update {
                    it.copy(
                        rawTilt = raw,
                        calibratedControl = calibrated,
                        ball = BallState(),
                        feedbackPulses = nextPulses,
                        particles = nextParticles,
                        orbPulseIntensity = nextOrbPulse,
                        fieldAccentFlash = nextFieldFlash,
                        ambientClockSec = nextClock
                    )
                }
                if (autoCalibAdvanceDelaySec <= 0f) {
                    startNewGameSession()
                }
                return
            } else {
                // Fine-tune live preview mode
                _uiState.update {
                    it.copy(
                        rawTilt = raw,
                        calibratedControl = calibrated,
                        ball = newBall,
                        feedbackPulses = nextPulses,
                        particles = nextParticles,
                        orbPulseIntensity = nextOrbPulse,
                        fieldAccentFlash = nextFieldFlash,
                        calibrationJustSaved = calibSaved,
                        ambientClockSec = nextClock
                    )
                }
                return
            }
        }

        // --- Active Playing Logic ---
        var nextStatusBanner = state.statusBanner
        if (statusClearTimerSec > 0f) {
            statusClearTimerSec -= dt
            if (statusClearTimerSec <= 0f) nextStatusBanner = null
        }

        var nextModeBanner = state.modeTransitionText
        if (modeBannerTimerSec > 0f) {
            modeBannerTimerSec -= dt
            if (modeBannerTimerSec <= 0f) nextModeBanner = null
        }

        // Smooth task reveal & cognitive read-grace window
        taskSpawnElapsedSec += dt
        val spawnProgress = (taskSpawnElapsedSec / 0.34f).coerceIn(0f, 1f)
        if (taskGraceRemainingSec > 0f) {
            taskGraceRemainingSec = (taskGraceRemainingSec - dt).coerceAtLeast(0f)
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
                    particles = nextParticles,
                    orbPulseIntensity = nextOrbPulse,
                    fieldAccentFlash = nextFieldFlash,
                    statusBanner = nextStatusBanner,
                    modeTransitionText = nextModeBanner,
                    ambientClockSec = nextClock,
                    taskSpawnProgress = spawnProgress
                )
            }
            if (taskTransitionDelaySec <= 0f) {
                advanceToNextTaskOrSummary(newBall.normX, newBall.normY)
            }
            return
        }

        val rawTask = state.activeTask ?: return
        // Decay wrong-target micro-shake timers
        val task = if (rawTask.targets.any { it.shakeRemainingSec > 0f }) {
            rawTask.copy(
                targets = rawTask.targets.map { t ->
                    if (t.shakeRemainingSec > 0f) {
                        t.copy(shakeRemainingSec = (t.shakeRemainingSec - dt).coerceAtLeast(0f))
                    } else t
                }
            )
        } else {
            rawTask
        }

        val nowMs = SystemClock.elapsedRealtime()

        // Aspect-corrected circular hit test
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
            } else {
                // Once the ball leaves a previously-overlapping target, re-arm it!
                blockedUntilExitTargetIds.remove(target.id)
            }
        }

        val isBlockedByGraceOrReentry = taskGraceRemainingSec > 0f ||
            (insideTargetId != null && insideTargetId in blockedUntilExitTargetIds)

        val hoveredTarget = if (isBlockedByGraceOrReentry) {
            null
        } else {
            task.targets.firstOrNull { it.id == insideTargetId }
        }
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
        var updatedParticles = nextParticles
        var statusPos = state.statusIsPositive
        var updatedOrbPulse = nextOrbPulse
        var updatedOrbAccent = EidosCyan
        var updatedFieldFlash = nextFieldFlash
        var updatedFieldFlashColor = state.fieldFlashColor

        if (hoveredTarget != null && !wrongTargetCooldowns.containsKey(hoveredTarget.id)) {
            val targetAccent = resolveConceptColor(
                concept = hoveredTarget.concept,
                colorMarkerEnabled = state.settings.colorMarkerEnabled,
                saturation = state.settings.sensorySaturation
            )
            updatedOrbAccent = targetAccent

            // Trigger delicate tactile/audio dialogue the moment orb enters a target
            if (hoveredTarget.id != lastHoveredTargetId) {
                lastHoveredTargetId = hoveredTarget.id
                holdRhythmStepFired = 0
                feedbackController.playTargetEnter(hoveredTarget.concept.soundHz, state.settings)
                updatedPulses = updatedPulses + FeedbackPulse(
                    normX = hoveredTarget.normX,
                    normY = hoveredTarget.normY,
                    color = targetAccent,
                    isPositive = true,
                    durationSec = 0.36f
                )
            }

            if (hoveredTarget.id == state.activeTargetId) {
                val rate = 1f / task.requiredHoldSec.coerceAtLeast(0.35f)
                newHoldProgress = (state.holdProgress + dt * rate).coerceAtMost(1f)
            } else {
                newActiveTargetId = hoveredTarget.id
                newHoldProgress = (dt / task.requiredHoldSec.coerceAtLeast(0.35f)).coerceAtMost(1f)
            }

            // Rhythmic hold resonance ticks at 33% and 66% in Hold mode
            if (task.type == TaskType.HOLD) {
                if (newHoldProgress >= 0.33f && holdRhythmStepFired < 1) {
                    holdRhythmStepFired = 1
                    feedbackController.playHoldRhythmTick(1, hoveredTarget.concept.soundHz, state.settings)
                    updatedPulses = updatedPulses + FeedbackPulse(
                        normX = hoveredTarget.normX,
                        normY = hoveredTarget.normY,
                        color = targetAccent,
                        isPositive = true,
                        durationSec = 0.45f
                    )
                } else if (newHoldProgress >= 0.66f && holdRhythmStepFired < 2) {
                    holdRhythmStepFired = 2
                    feedbackController.playHoldRhythmTick(2, hoveredTarget.concept.soundHz, state.settings)
                    updatedPulses = updatedPulses + FeedbackPulse(
                        normX = hoveredTarget.normX,
                        normY = hoveredTarget.normY,
                        color = targetAccent,
                        isPositive = true,
                        durationSec = 0.45f
                    )
                }
            }

            if (newHoldProgress >= 1f) {
                taskAttempts++
                if (hoveredTarget.isCorrect) {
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

                    feedbackController.playSuccess(hoveredTarget.concept.soundHz, state.settings)

                    val celebrateColor = if (state.settings.colorMarkerEnabled) {
                        hoveredTarget.concept.color
                    } else {
                        Color(0xFF34D399)
                    }
                    // Multi-ring luminous shockwave + radial particles + orb surge + arena breath
                    updatedPulses = updatedPulses + listOf(
                        FeedbackPulse(
                            normX = hoveredTarget.normX,
                            normY = hoveredTarget.normY,
                            color = celebrateColor,
                            isPositive = true,
                            durationSec = 0.68f,
                            delaySec = 0f
                        ),
                        FeedbackPulse(
                            normX = hoveredTarget.normX,
                            normY = hoveredTarget.normY,
                            color = Color.White,
                            isPositive = true,
                            durationSec = 0.72f,
                            delaySec = 0.11f
                        )
                    )
                    val particleCount = if (state.settings.animationIntensity == AnimationIntensity.REDUCED) 4 else 10
                    updatedParticles = updatedParticles + List(particleCount) { i ->
                        val angle = (i.toDouble() / particleCount.toDouble()) * 2.0 * PI
                        SparkParticle(
                            originX = hoveredTarget.normX,
                            originY = hoveredTarget.normY,
                            dirX = cos(angle).toFloat(),
                            dirY = sin(angle).toFloat(),
                            maxDist = if (i % 2 == 0) 0.34f else 0.24f,
                            color = if (i % 3 == 0) Color.White else celebrateColor,
                            sizeDp = if (i % 2 == 0) 4.2f else 2.8f,
                            durationSec = 0.58f
                        )
                    }
                    updatedOrbPulse = 1f
                    updatedOrbAccent = celebrateColor
                    updatedFieldFlash = 0.9f
                    updatedFieldFlashColor = celebrateColor

                    nextStatusBanner = when (task.type) {
                        TaskType.HOLD -> "Удержано: ${hoveredTarget.concept.ru} / ${hoveredTarget.concept.en}"
                        TaskType.RECOGNITION -> "Точно: ${hoveredTarget.concept.ru} / ${hoveredTarget.concept.en}"
                        TaskType.RELATION -> "Связь: ${task.focusConcept.ru} → ${hoveredTarget.concept.ru}"
                    }
                    statusPos = true
                    statusClearTimerSec = 0.92f
                    taskTransitionDelaySec = 0.78f
                    newHoldProgress = 1f
                    lastHoveredTargetId = null
                    holdRhythmStepFired = 0

                    _uiState.update {
                        it.copy(
                            rawTilt = raw,
                            calibratedControl = calibrated,
                            ball = newBall,
                            activeTargetId = newActiveTargetId,
                            holdProgress = newHoldProgress,
                            feedbackPulses = updatedPulses,
                            particles = updatedParticles,
                            orbPulseIntensity = updatedOrbPulse,
                            orbAccentColor = updatedOrbAccent,
                            fieldAccentFlash = updatedFieldFlash,
                            fieldFlashColor = updatedFieldFlashColor,
                            statusBanner = nextStatusBanner,
                            statusIsPositive = statusPos,
                            modeTransitionText = nextModeBanner,
                            ambientClockSec = nextClock,
                            taskSpawnProgress = spawnProgress,
                            difficulty = nextDifficulty
                        )
                    }
                    return
                } else {
                    // Gentle, unmistakable error response with damped target micro-shake
                    feedbackController.playError(state.settings)
                    wrongTargetCooldowns[hoveredTarget.id] = 1.15f
                    updatedTask = task.copy(
                        targets = task.targets.map { t ->
                            if (t.id == hoveredTarget.id) {
                                t.copy(wrongTriggered = true, shakeRemainingSec = 0.36f)
                            } else t
                        }
                    )
                    updatedPulses = updatedPulses + FeedbackPulse(
                        normX = hoveredTarget.normX,
                        normY = hoveredTarget.normY,
                        color = Color(0xFFF87171),
                        isPositive = false,
                        durationSec = 0.52f
                    )
                    updatedFieldFlash = 0.5f
                    updatedFieldFlashColor = Color(0xFFF87171)
                    nextStatusBanner = "Другое понятие — попробуйте ещё раз"
                    statusPos = false
                    statusClearTimerSec = 1.4f
                    newHoldProgress = 0f
                    newActiveTargetId = null
                    lastHoveredTargetId = null
                }
            }
        } else {
            lastHoveredTargetId = null
            holdRhythmStepFired = 0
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
                particles = updatedParticles,
                orbPulseIntensity = updatedOrbPulse,
                orbAccentColor = updatedOrbAccent,
                fieldAccentFlash = updatedFieldFlash,
                fieldFlashColor = updatedFieldFlashColor,
                statusBanner = nextStatusBanner,
                statusIsPositive = statusPos,
                modeTransitionText = nextModeBanner,
                ambientClockSec = nextClock,
                taskSpawnProgress = spawnProgress
            )
        }
    }

    private fun advanceToNextTaskOrSummary(ballNormX: Float, ballNormY: Float) {
        currentTaskIndex++
        val state = _uiState.value
        val nextTask = taskEngine.nextTask(
            index = currentTaskIndex,
            difficulty = adaptationEngine.currentParams(),
            nowMs = SystemClock.elapsedRealtime(),
            ballNormX = ballNormX,
            ballNormY = ballNormY
        )

        if (nextTask == null) {
            finishSession()
            return
        }

        ballPhysics.resetTaskMotorMetrics()
        wrongTargetCooldowns.clear()
        blockedUntilExitTargetIds.clear()
        lastHoveredTargetId = null
        holdRhythmStepFired = 0
        taskAttempts = 0
        taskFirstCorrectEnteredMs = null
        taskGraceRemainingSec = TASK_SPAWN_GRACE_SEC
        taskSpawnElapsedSec = 0f

        // Extra re-entry safety: if ball happens to overlap any newly spawned target, require exit first
        nextTask.targets.forEach { target ->
            val dx = (ballNormX - target.normX) * fieldScaleX
            val dy = (ballNormY - target.normY) * fieldScaleY
            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
            if (dist <= target.radiusNorm * 1.12f) {
                blockedUntilExitTargetIds.add(target.id)
            }
        }

        val modeChanged = lastTaskType != nextTask.type
        lastTaskType = nextTask.type
        val modeBanner = if (modeChanged) {
            "${nextTask.type.titleRu} · ${nextTask.type.modeSubtitleRu}"
        } else null
        if (modeChanged) modeBannerTimerSec = 1.45f

        feedbackController.playConceptAppear(nextTask.focusConcept.soundHz, state.settings)

        _uiState.update {
            it.copy(
                activeTask = nextTask,
                activeTargetId = null,
                holdProgress = 0f,
                taskSpawnProgress = 0f,
                orbAccentColor = EidosCyan,
                modeTransitionText = modeBanner,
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
                modeTransitionText = null,
                lastSummary = summary,
                sessionHistory = updatedHistory
            )
        }
    }

    fun getConcept(id: String) = ConceptRepository.getById(id)

    companion object {
        private const val AUTO_CALIB_DURATION_SEC = 1.15f
        private const val TASK_SPAWN_GRACE_SEC = 0.45f
    }
}
