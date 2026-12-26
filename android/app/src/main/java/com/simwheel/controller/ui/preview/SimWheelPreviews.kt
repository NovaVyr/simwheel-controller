package com.simwheel.controller.ui.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.simwheel.controller.data.Btn
import com.simwheel.controller.data.BtnExt
import com.simwheel.controller.data.CalibrationSettings
import com.simwheel.controller.data.DriveMode
import com.simwheel.controller.data.LayoutPreset
import com.simwheel.controller.data.LayoutPresets
import com.simwheel.controller.data.SteeringMode
import com.simwheel.controller.ui.screens.CockpitScreen
import com.simwheel.controller.ui.screens.CockpitUiState
import com.simwheel.controller.ui.screens.ConnectScreen
import com.simwheel.controller.ui.screens.ConnectUiState
import com.simwheel.controller.ui.theme.SimWheelTheme

private const val LANDSCAPE_SPEC = "spec:width=891dp,height=411dp,dpi=420"

@Preview(name = "Connect Screen", device = LANDSCAPE_SPEC, showBackground = true, backgroundColor = 0xFF000000)
@Composable
fun ConnectScreenPreview() {
    SimWheelTheme {
        ConnectScreen(
            state = ConnectUiState(
                ipAddress = "192.168.1.42",
                pin = "482917",
                gyroAvailable = true,
                steeringMode = SteeringMode.GYROSCOPE,
            ),
            onIpChange = {},
            onPinChange = {},
            onConnectClick = {},
            onFlipScreenChange = {},
        )
    }
}

@Preview(name = "Connect Error", device = LANDSCAPE_SPEC, showBackground = true, backgroundColor = 0xFF000000)
@Composable
fun ConnectScreenErrorPreview() {
    SimWheelTheme {
        ConnectScreen(
            state = ConnectUiState(
                ipAddress = "192.168.1.42",
                pin = "111222",
                errorMessage = "Wrong PIN. Attempts left: 2.",
                gyroAvailable = true,
            ),
            onIpChange = {},
            onPinChange = {},
            onConnectClick = {},
            onFlipScreenChange = {},
        )
    }
}

@Preview(name = "Cockpit Pro Telemetry (Gyro)", device = LANDSCAPE_SPEC, showBackground = true, backgroundColor = 0xFF000000)
@Composable
fun CockpitProPreview() {
    PreviewCockpit(
        CockpitUiState(
            hostIp = "192.168.1.42",
            gasFraction = 0.72f,
            brakeFraction = 0.35f,
            steerNormalized = -0.44f,
            steerAngleDegrees = -16.5f,
            buttonsMask = Btn.RB or Btn.Y,
            hz = 83,
            pingMs = 6,
            settings = CalibrationSettings(steeringMode = SteeringMode.GYROSCOPE, driveMode = DriveMode.PRO),
        ),
    )
}

@Preview(name = "Cockpit Pure Cockpit", device = LANDSCAPE_SPEC, showBackground = true, backgroundColor = 0xFF000000)
@Composable
fun CockpitPurePreview() {
    PreviewCockpit(
        CockpitUiState(
            hostIp = "192.168.1.42",
            gasFraction = 1f,
            brakeFraction = 0.2f,
            steerNormalized = 0.3f,
            steerAngleDegrees = 13.5f,
            hz = 83,
            pingMs = 6,
            settings = CalibrationSettings(steeringMode = SteeringMode.GYROSCOPE, driveMode = DriveMode.PURE),
        ),
    )
}

@Preview(name = "Cockpit Button Mode", device = LANDSCAPE_SPEC, showBackground = true, backgroundColor = 0xFF000000)
@Composable
fun CockpitButtonModePreview() {
    PreviewCockpit(
        CockpitUiState(
            hostIp = "192.168.1.42",
            gasFraction = 0.88f,
            brakeFraction = 0f,
            steerNormalized = 0.65f,
            steerAngleDegrees = 0f,
            steerRightPressed = true,
            hz = 83,
            pingMs = 48,
            settings = CalibrationSettings(steeringMode = SteeringMode.BUTTONS),
        ),
    )
}

@Preview(name = "Pause Overlay", device = LANDSCAPE_SPEC, showBackground = true, backgroundColor = 0xFF000000)
@Composable
fun CockpitPauseOverlayPreview() {
    PreviewCockpit(
        CockpitUiState(
            hostIp = "192.168.1.42",
            buttonsMask = Btn.START or Btn.A,
            buttonsExtMask = BtnExt.DPAD_RIGHT,
            isPauseOverlayOpen = true,
            settings = CalibrationSettings(steeringMode = SteeringMode.GYROSCOPE, sensitivity = 1.45f, deadzonePercent = 5f),
        ),
    )
}

@Preview(name = "Cockpit Calibration Drawer", device = LANDSCAPE_SPEC, showBackground = true, backgroundColor = 0xFF000000)
@Composable
fun CockpitCalibrationDrawerPreview() {
    PreviewCockpit(
        CockpitUiState(
            hostIp = "192.168.1.42",
            gasFraction = 0.40f,
            brakeFraction = 0.15f,
            steerNormalized = 0.12f,
            steerAngleDegrees = 4.2f,
            isCalibrationOpen = true,
            settings = CalibrationSettings(
                steeringMode = SteeringMode.GYROSCOPE,
                sensitivity = 1.45f,
                deadzonePercent = 5f,
                hapticOnShift = true,
            ),
        ),
    )
}

@Preview(name = "Cockpit Preset F1", device = LANDSCAPE_SPEC, showBackground = true, backgroundColor = 0xFF000000)
@Composable
fun CockpitF1Preview() {
    PreviewCockpit(
        CockpitUiState(
            hostIp = "192.168.1.42",
            gasFraction = 0.90f,
            brakeFraction = 0.10f,
            steerNormalized = 0.20f,
            steerAngleDegrees = 7.5f,
            buttonsMask = Btn.Y,
            hz = 83,
            pingMs = 7,
            settings = CalibrationSettings(steeringMode = SteeringMode.GYROSCOPE, driveMode = DriveMode.PRO),
            layout = LayoutPresets.create(LayoutPreset.F1),
        ),
    )
}

@Preview(name = "Cockpit Preset Rally", device = LANDSCAPE_SPEC, showBackground = true, backgroundColor = 0xFF000000)
@Composable
fun CockpitRallyPreview() {
    PreviewCockpit(
        CockpitUiState(
            hostIp = "192.168.1.42",
            gasFraction = 0.55f,
            brakeFraction = 0.45f,
            buttonsMask = Btn.B,
            hz = 83,
            pingMs = 9,
            settings = CalibrationSettings(steeringMode = SteeringMode.GYROSCOPE, driveMode = DriveMode.PRO),
            layout = LayoutPresets.create(LayoutPreset.RALLY),
        ),
    )
}

@Preview(name = "Cockpit Preset Casual (Stick)", device = LANDSCAPE_SPEC, showBackground = true, backgroundColor = 0xFF000000)
@Composable
fun CockpitCasualPreview() {
    PreviewCockpit(
        CockpitUiState(
            hostIp = "192.168.1.42",
            gasFraction = 0.30f,
            brakeFraction = 0f,
            stickX = 0.45f,
            stickY = -0.60f,
            hz = 83,
            pingMs = 12,
            settings = CalibrationSettings(steeringMode = SteeringMode.GYROSCOPE, driveMode = DriveMode.PRO),
            layout = LayoutPresets.create(LayoutPreset.CASUAL),
        ),
    )
}

@Preview(name = "Cockpit Layout Editor", device = LANDSCAPE_SPEC, showBackground = true, backgroundColor = 0xFF000000)
@Composable
fun CockpitLayoutEditorPreview() {
    PreviewCockpit(
        CockpitUiState(
            hostIp = "192.168.1.42",
            settings = CalibrationSettings(steeringMode = SteeringMode.GYROSCOPE, driveMode = DriveMode.PRO),
            layout = LayoutPresets.create(LayoutPreset.GT),
            isLayoutEditing = true,
        ),
    )
}

@Composable
private fun PreviewCockpit(state: CockpitUiState) {
    SimWheelTheme {
        CockpitScreen(
            state = state,
            onGasChange = {},
            onBrakeChange = {},
            onButtonChange = { _, _ -> },
            onButtonExtChange = { _, _ -> },
            onPausePressedChange = {},
            onResumeFromPause = {},
            onClosePauseOverlay = {},
            onToggleDriveMode = {},
            onSteerLeftChange = {},
            onSteerRightChange = {},
            onVirtualStickChange = { _, _ -> },
            onVirtualStickActiveChange = {},
            onRecenterGyro = {},
            onOpenCalibration = {},
            onCloseCalibration = {},
            onSteeringModeChange = {},
            onSensitivityChange = {},
            onDeadzoneChange = {},
            onHapticChange = {},
            onHapticPedalChange = {},
            onFlipScreenChange = {},
            onPedalLevelReached = {},
            onOpenLayoutEditor = {},
            onCloseLayoutEditor = {},
            onLayoutItemChange = { _, _ -> },
            onLayoutCommit = {},
            onLayoutVisibilityToggle = {},
            onLayoutPresetChange = {},
            onLayoutReset = {},
            onGyroRightStickChange = {},
            onDisconnect = {},
        )
    }
}
