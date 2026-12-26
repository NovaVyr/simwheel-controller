package com.simwheel.controller

import android.annotation.SuppressLint
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simwheel.controller.ui.screens.CockpitScreen
import com.simwheel.controller.ui.screens.ConnectScreen
import com.simwheel.controller.ui.theme.SimWheelTheme
import com.simwheel.controller.viewmodel.SimWheelViewModel

// Penguncian orientasi memang disengaja (lihat komentar di LaunchedEffect di bawah)
@SuppressLint("SourceLockedOrientationActivity")
class MainActivity : ComponentActivity() {

    private val viewModel: SimWheelViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableImmersiveFullscreen()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            SimWheelTheme {
                val isConnected by viewModel.isConnected.collectAsStateWithLifecycle()
                val connectState by viewModel.connectState.collectAsStateWithLifecycle()
                val cockpitState by viewModel.cockpitState.collectAsStateWithLifecycle()
                val flipScreen by viewModel.flipScreen.collectAsStateWithLifecycle()

                // Orientasi DIKUNCI landscape tetap (abaikan sensor), jadi layar tidak pernah berputar/terbalik
                // otomatis walau HP diputar 90 derajat atau lebih saat menyetir. Flip 180 hanya lewat pengaturan.
                // (SCREEN_ORIENTATION_LOCKED tidak dipakai: ia mengunci rotasi SAAT ITU, bisa saja portrait.)
                LaunchedEffect(flipScreen) {
                    requestedOrientation = if (flipScreen) {
                        ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                    }
                }

                if (isConnected) {
                    CockpitScreen(
                        state = cockpitState,
                        onGasChange = viewModel::onGasChange,
                        onBrakeChange = viewModel::onBrakeChange,
                        onButtonChange = viewModel::onButtonChange,
                        onButtonExtChange = viewModel::onButtonExtChange,
                        onPausePressedChange = viewModel::onPausePressedChange,
                        onResumeFromPause = viewModel::resumeFromPause,
                        onClosePauseOverlay = viewModel::closePauseOverlay,
                        onToggleDriveMode = viewModel::toggleDriveMode,
                        onSteerLeftChange = viewModel::onSteerLeftChange,
                        onSteerRightChange = viewModel::onSteerRightChange,
                        onVirtualStickChange = viewModel::onVirtualStickChange,
                        onVirtualStickActiveChange = viewModel::onVirtualStickActiveChange,
                        onRecenterGyro = viewModel::recenterGyro,
                        onOpenCalibration = viewModel::openCalibration,
                        onCloseCalibration = viewModel::closeCalibration,
                        onSteeringModeChange = viewModel::setSteeringMode,
                        onSensitivityChange = viewModel::setSensitivity,
                        onDeadzoneChange = viewModel::setDeadzone,
                        onHapticChange = viewModel::setHapticOnShift,
                        onHapticPedalChange = viewModel::setHapticOnPedal,
                        onFlipScreenChange = viewModel::setFlipScreen,
                        onPedalLevelReached = viewModel::onPedalLevelReached,
                        onOpenLayoutEditor = viewModel::openLayoutEditor,
                        onCloseLayoutEditor = viewModel::closeLayoutEditor,
                        onLayoutItemChange = viewModel::onLayoutItemChange,
                        onLayoutCommit = viewModel::commitLayout,
                        onLayoutVisibilityToggle = viewModel::toggleLayoutVisibility,
                        onLayoutPresetChange = viewModel::applyLayoutPreset,
                        onLayoutReset = viewModel::resetLayout,
                        onGyroRightStickChange = viewModel::setGyroRightStick,
                        onDisconnect = viewModel::disconnect,
                    )
                } else {
                    ConnectScreen(
                        state = connectState,
                        onIpChange = viewModel::onIpChange,
                        onPinChange = viewModel::onPinChange,
                        onConnectClick = viewModel::connect,
                        onFlipScreenChange = viewModel::setFlipScreen,
                    )
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enableImmersiveFullscreen()
        }
    }

    override fun onStop() {
        super.onStop()
        if (viewModel.isConnected.value && !isChangingConfigurations) {
            // UX Flow: tutup/keluar aplikasi -> kirim RESET_ALL & kembali ke layar Connect
            viewModel.disconnect()
        }
    }

    private fun enableImmersiveFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
