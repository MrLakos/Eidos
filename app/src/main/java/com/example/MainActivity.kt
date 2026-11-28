package com.example

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppScreen
import com.example.ui.EidosViewModel
import com.example.ui.screens.CalibrationScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StartScreen
import com.example.ui.screens.StatsPanelScreen
import com.example.ui.screens.SummaryScreen
import com.example.ui.theme.EidosTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            EidosTheme {
                EidosApp(
                    onKeepScreenOnChanged = { keepOn ->
                        if (keepOn) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun EidosApp(
    onKeepScreenOnChanged: (Boolean) -> Unit,
    viewModel: EidosViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Pause sensors and active game cleanly when app goes to background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onAppResumed()
                Lifecycle.Event.ON_PAUSE -> viewModel.onAppPaused()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Keep screen awake during active tilt play & calibration
    val activeMotionLoop = (uiState.screen == AppScreen.CALIBRATION) ||
        (uiState.screen == AppScreen.PLAYING && !uiState.isPaused)

    LaunchedEffect(activeMotionLoop) {
        onKeepScreenOnChanged(activeMotionLoop)
        if (!activeMotionLoop) return@LaunchedEffect

        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSec = (frameNanos - lastNanos) / 1_000_000_000f
                    viewModel.onFrameTick(dtSec)
                }
                lastNanos = frameNanos
            }
        }
    }

    Crossfade(
        targetState = uiState.screen,
        animationSpec = tween(durationMillis = 220),
        label = "eidos_screen_transition"
    ) { screen ->
        when (screen) {
            AppScreen.START -> StartScreen(
                uiState = uiState,
                onStartClick = viewModel::onStartClicked,
                onSettingsClick = viewModel::openSettings,
                onStatsClick = viewModel::openStatsPanel,
                onSelectControlMode = viewModel::setControlMode
            )

            AppScreen.CALIBRATION -> CalibrationScreen(
                uiState = uiState,
                onBack = viewModel::navigateBack,
                onCaptureNeutral = viewModel::captureNeutralPosition,
                onResetNeutral = viewModel::resetNeutralPosition,
                onSensitivityChange = { s -> viewModel.updateSettings { it.copy(sensitivity = s) } },
                onStartSession = viewModel::startNewGameSession,
                onSkipToManual = viewModel::skipCalibrationToManual,
                onToggleFineTune = viewModel::toggleFineTuneCalibration,
                onFieldSizeChanged = viewModel::updateFieldDimensions,
                onManualDrag = viewModel::onManualPointerDownOrMove,
                onManualRelease = viewModel::onManualPointerUp
            )

            AppScreen.PLAYING -> GameScreen(
                uiState = uiState,
                onTogglePause = viewModel::togglePause,
                onOpenSettings = viewModel::openSettings,
                onOpenCalibration = viewModel::openCalibrationFromSettings,
                onRestartSession = viewModel::startNewGameSession,
                onGoHome = viewModel::navigateToStart,
                onFieldSizeChanged = viewModel::updateFieldDimensions,
                onManualDrag = viewModel::onManualPointerDownOrMove,
                onManualRelease = viewModel::onManualPointerUp
            )

            AppScreen.SUMMARY -> SummaryScreen(
                uiState = uiState,
                onPlayAgain = viewModel::startNewGameSession,
                onGoHome = viewModel::navigateToStart,
                onOpenStats = viewModel::openStatsPanel
            )

            AppScreen.SETTINGS -> SettingsScreen(
                uiState = uiState,
                onBack = viewModel::navigateBack,
                onSelectControlMode = viewModel::setControlMode,
                onUpdateSettings = viewModel::updateSettings,
                onRecalibrate = viewModel::openCalibrationFromSettings,
                onResetAdaptation = viewModel::resetAdaptation,
                onResetAllProgress = viewModel::resetAllProgress
            )

            AppScreen.STATS -> StatsPanelScreen(
                uiState = uiState,
                onBack = viewModel::navigateBack,
                onClearHistory = viewModel::clearSessionHistory
            )
        }
    }
}
