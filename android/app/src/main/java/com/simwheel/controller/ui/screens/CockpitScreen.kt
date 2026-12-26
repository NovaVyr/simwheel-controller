package com.simwheel.controller.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simwheel.controller.data.Btn
import com.simwheel.controller.data.CalibrationSettings
import com.simwheel.controller.data.DriveMode
import com.simwheel.controller.data.LayoutConfig
import com.simwheel.controller.data.LayoutElementId
import com.simwheel.controller.data.LayoutMath
import com.simwheel.controller.data.LayoutPreset
import com.simwheel.controller.data.LayoutPresets
import com.simwheel.controller.data.LayoutRect
import com.simwheel.controller.data.SteeringMode
import com.simwheel.controller.ui.components.CalibrationDrawer
import com.simwheel.controller.ui.components.DriveModeToggle
import com.simwheel.controller.ui.components.LayoutEditFrame
import com.simwheel.controller.ui.components.LayoutEditorBar
import com.simwheel.controller.ui.components.LayoutGridOverlay
import com.simwheel.controller.ui.components.PaddleShifter
import com.simwheel.controller.ui.components.PauseOverlay
import com.simwheel.controller.ui.components.RacingButton
import com.simwheel.controller.ui.components.ShiftDirection
import com.simwheel.controller.ui.components.SteeringBar
import com.simwheel.controller.ui.components.TelemetryText
import com.simwheel.controller.ui.components.VerticalPedalSlider
import com.simwheel.controller.ui.components.VirtualAnalogStick
import com.simwheel.controller.ui.components.formatHz
import com.simwheel.controller.ui.components.formatPing
import com.simwheel.controller.ui.components.instrumentSurface
import com.simwheel.controller.ui.theme.SimWheelColors
import com.simwheel.controller.ui.theme.SimWheelType
import kotlinx.coroutines.delay

data class CockpitUiState(
    val hostIp: String = "192.168.1.100",
    val gasFraction: Float = 0f,
    val brakeFraction: Float = 0f,
    val steerNormalized: Float = 0f,
    val steerAngleDegrees: Float = 0f,
    val buttonsMask: Int = 0,
    val buttonsExtMask: Int = 0,
    val steerLeftPressed: Boolean = false,
    val steerRightPressed: Boolean = false,
    val stickX: Float = 0f,
    val stickY: Float = 0f,
    val settings: CalibrationSettings = CalibrationSettings(),
    val layout: LayoutConfig = LayoutPresets.create(LayoutPreset.GT),
    val isLayoutEditing: Boolean = false,
    val gyroAvailable: Boolean = true,
    val isCalibrationOpen: Boolean = false,
    val isPauseOverlayOpen: Boolean = false,
    /** Paket UDP terkirim per detik (nyata, bukan angka tetap). */
    val hz: Int = 0,
    /** Ping rata-rata halus dalam ms; negatif = belum ada pengukuran. */
    val pingMs: Int = -1,
)

// Inset pedal dari tepi luar layar HP: menjauhkan jempol dari zona gestur Android dan bezel.
private val OUTER_INSET = 28.dp
private val EDGE_VERTICAL_INSET = 14.dp

@Composable
fun CockpitScreen(
    state: CockpitUiState,
    onGasChange: (Float) -> Unit,
    onBrakeChange: (Float) -> Unit,
    onButtonChange: (mask: Int, pressed: Boolean) -> Unit,
    onButtonExtChange: (mask: Int, pressed: Boolean) -> Unit,
    onPausePressedChange: (Boolean) -> Unit,
    onResumeFromPause: () -> Unit,
    onClosePauseOverlay: () -> Unit,
    onToggleDriveMode: () -> Unit,
    onSteerLeftChange: (Boolean) -> Unit,
    onSteerRightChange: (Boolean) -> Unit,
    onVirtualStickChange: (x: Float, y: Float) -> Unit,
    onVirtualStickActiveChange: (Boolean) -> Unit,
    onRecenterGyro: () -> Unit,
    onOpenCalibration: () -> Unit,
    onCloseCalibration: () -> Unit,
    onSteeringModeChange: (SteeringMode) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onDeadzoneChange: (Float) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onHapticPedalChange: (Boolean) -> Unit,
    onFlipScreenChange: (Boolean) -> Unit,
    onPedalLevelReached: (Int) -> Unit,
    onOpenLayoutEditor: () -> Unit,
    onCloseLayoutEditor: () -> Unit,
    onLayoutItemChange: (LayoutElementId, LayoutRect) -> Unit,
    onLayoutCommit: () -> Unit,
    onLayoutVisibilityToggle: (LayoutElementId) -> Unit,
    onLayoutPresetChange: (LayoutPreset) -> Unit,
    onLayoutReset: () -> Unit,
    onGyroRightStickChange: (Boolean) -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPro = state.settings.driveMode == DriveMode.PRO
    val isGyro = state.settings.steeringMode == SteeringMode.GYROSCOPE
    val editing = state.isLayoutEditing
    val cutout = WindowInsets.displayCutout.asPaddingValues()
    val layoutDirection = LocalLayoutDirection.current
    val gyroSteeringRect = remember(state.layout) { LayoutMath.steeringRectInGyro(state.layout) }

    // Back menutup panel yang terbuka. Tanpa panel, Back diabaikan: jempol di tepi layar mudah memicunya
    // saat balapan, dan dulu itu langsung memutus koneksi. Keluar lewat tombol Disconnect.
    BackHandler {
        when {
            state.isCalibrationOpen -> onCloseCalibration()
            state.isPauseOverlayOpen -> onClosePauseOverlay()
            editing -> onCloseLayoutEditor()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SimWheelColors.Background),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    // Poni kamera di sisi layar bisa lebih lebar dari inset biasa
                    start = maxOf(OUTER_INSET, cutout.calculateStartPadding(layoutDirection)),
                    end = maxOf(OUTER_INSET, cutout.calculateEndPadding(layoutDirection)),
                    top = EDGE_VERTICAL_INSET,
                    bottom = EDGE_VERTICAL_INSET,
                ),
        ) {
            val arenaWidth = maxWidth
            val arenaHeight = maxHeight
            val arenaWidthPx = with(LocalDensity.current) { arenaWidth.toPx() }
            val arenaHeightPx = with(LocalDensity.current) { arenaHeight.toPx() }

            if (editing) {
                LayoutGridOverlay(modifier = Modifier.fillMaxSize())
            }

            for (item in state.layout.items) {
                val shouldRender = if (editing) {
                    item.visible
                } else {
                    item.visible && elementActiveInMode(item.id, isPro, isGyro)
                }
                if (!shouldRender) continue
                val rect = if (item.id == LayoutElementId.STEERING && isGyro && !editing) gyroSteeringRect else item.rect

                // key: identitas elemen harus stabil. Kalau elemen lain disembunyikan/ditampilkan,
                // state lokal (tombol tertekan, sentuhan stick) tidak boleh berpindah slot.
                key(item.id) {
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = LayoutMath.px(rect.x, arenaWidthPx),
                                    y = LayoutMath.px(rect.y, arenaHeightPx),
                                )
                            }
                            .size(
                                width = arenaWidth * rect.width,
                                height = arenaHeight * rect.height,
                            ),
                    ) {
                        CockpitElement(
                            id = item.id,
                            rect = rect,
                            state = state,
                            isPro = isPro,
                            isGyro = isGyro,
                            onGasChange = onGasChange,
                            onBrakeChange = onBrakeChange,
                            onButtonChange = onButtonChange,
                            onPausePressedChange = onPausePressedChange,
                            onToggleDriveMode = onToggleDriveMode,
                            onSteerLeftChange = onSteerLeftChange,
                            onSteerRightChange = onSteerRightChange,
                            onVirtualStickChange = onVirtualStickChange,
                            onVirtualStickActiveChange = onVirtualStickActiveChange,
                            onRecenterGyro = onRecenterGyro,
                            onOpenCalibration = onOpenCalibration,
                            onOpenLayoutEditor = onOpenLayoutEditor,
                            onDisconnect = onDisconnect,
                            onPedalLevelReached = onPedalLevelReached,
                            modifier = Modifier.fillMaxSize(),
                        )

                        if (editing) {
                            LayoutEditFrame(
                                item = item,
                                arenaWidthPx = arenaWidthPx,
                                arenaHeightPx = arenaHeightPx,
                                onRectChange = { changed -> onLayoutItemChange(item.id, changed) },
                                onCommit = onLayoutCommit,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }

            if (editing) {
                LayoutEditorBar(
                    layout = state.layout,
                    onPresetChange = onLayoutPresetChange,
                    onVisibilityToggle = onLayoutVisibilityToggle,
                    onReset = onLayoutReset,
                    onGyroRightStickChange = onGyroRightStickChange,
                    onDone = onCloseLayoutEditor,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }

        // Pause Overlay: kokpit di bawahnya TETAP tersusun, supaya jari yang masih menahan tombol PAUSE
        // tetap mengirim "lepas" (Start tidak akan nyangkut).
        if (state.isPauseOverlayOpen) {
            PauseOverlay(
                settings = state.settings,
                buttonsMask = state.buttonsMask,
                buttonsExtMask = state.buttonsExtMask,
                onButtonChange = onButtonChange,
                onButtonExtChange = onButtonExtChange,
                onSensitivityChange = onSensitivityChange,
                onDeadzoneChange = onDeadzoneChange,
                onRecenter = onRecenterGyro,
                onResume = onResumeFromPause,
                onClose = onClosePauseOverlay,
            )
        }

        if (state.isCalibrationOpen) {
            CalibrationDrawer(
                settings = state.settings,
                gyroAvailable = state.gyroAvailable,
                onSteeringModeChange = onSteeringModeChange,
                onSensitivityChange = onSensitivityChange,
                onDeadzoneChange = onDeadzoneChange,
                onHapticChange = onHapticChange,
                onHapticPedalChange = onHapticPedalChange,
                onFlipScreenChange = onFlipScreenChange,
                onDismiss = onCloseCalibration,
            )
        }
    }
}

/** Elemen mana yang relevan pada mode balap saat ini. Mode edit mengabaikan filter ini. */
private fun elementActiveInMode(id: LayoutElementId, isPro: Boolean, isGyro: Boolean): Boolean =
    when (id) {
        LayoutElementId.TELEMETRY,
        LayoutElementId.DRS,
        LayoutElementId.ERS,
        LayoutElementId.CAM -> isPro

        LayoutElementId.STEER_LEFT,
        LayoutElementId.STEER_RIGHT -> !isGyro

        else -> true
    }

/**
 * Isi satu elemen kokpit. Posisi & ukuran sudah diatur parent; komponen di sini tetap
 * memakai PointerId independen masing-masing (pedal/paddle/tombol bisa dipakai bersamaan).
 */
@Composable
private fun CockpitElement(
    id: LayoutElementId,
    rect: LayoutRect,
    state: CockpitUiState,
    isPro: Boolean,
    isGyro: Boolean,
    onGasChange: (Float) -> Unit,
    onBrakeChange: (Float) -> Unit,
    onButtonChange: (mask: Int, pressed: Boolean) -> Unit,
    onPausePressedChange: (Boolean) -> Unit,
    onToggleDriveMode: () -> Unit,
    onSteerLeftChange: (Boolean) -> Unit,
    onSteerRightChange: (Boolean) -> Unit,
    onVirtualStickChange: (x: Float, y: Float) -> Unit,
    onVirtualStickActiveChange: (Boolean) -> Unit,
    onRecenterGyro: () -> Unit,
    onOpenCalibration: () -> Unit,
    onOpenLayoutEditor: () -> Unit,
    onDisconnect: () -> Unit,
    onPedalLevelReached: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (id) {
        LayoutElementId.BRAKE -> VerticalPedalSlider(
            label = "Brake",
            value = state.brakeFraction,
            accentColor = SimWheelColors.Brake,
            onValueChange = onBrakeChange,
            onLevelReached = onPedalLevelReached,
            showReadout = isPro,
            modifier = modifier,
        )

        LayoutElementId.GAS -> VerticalPedalSlider(
            label = "Gas",
            value = state.gasFraction,
            accentColor = SimWheelColors.Gas,
            onValueChange = onGasChange,
            onLevelReached = onPedalLevelReached,
            showReadout = isPro,
            modifier = modifier,
        )

        LayoutElementId.PADDLE_DOWN -> PaddleShifter(
            direction = ShiftDirection.DOWN,
            isPressedExternal = (state.buttonsMask and Btn.LB) != 0,
            onPressedChange = { pressed -> onButtonChange(Btn.LB, pressed) },
            modifier = modifier,
        )

        LayoutElementId.PADDLE_UP -> PaddleShifter(
            direction = ShiftDirection.UP,
            isPressedExternal = (state.buttonsMask and Btn.RB) != 0,
            onPressedChange = { pressed -> onButtonChange(Btn.RB, pressed) },
            modifier = modifier,
        )

        LayoutElementId.HUD -> HudBar(
            isPro = isPro,
            showRecenter = isGyro,
            onToggleDriveMode = onToggleDriveMode,
            onRecenterGyro = onRecenterGyro,
            onOpenCalibration = onOpenCalibration,
            onOpenLayoutEditor = onOpenLayoutEditor,
            onDisconnect = onDisconnect,
            modifier = modifier,
        )

        LayoutElementId.STEERING -> SteeringBar(
            steerNormalized = state.steerNormalized,
            angleDegrees = state.steerAngleDegrees,
            steeringMode = state.settings.steeringMode,
            compact = !isPro,
            modifier = modifier,
        )

        LayoutElementId.TELEMETRY -> TelemetryPanel(
            state = state,
            modifier = modifier,
        )

        LayoutElementId.DRS -> RacingButton(
            label = "DRS",
            subLabel = "Y",
            isPressedExternal = (state.buttonsMask and Btn.Y) != 0,
            fontSize = buttonFontSize(rect),
            onPressedChange = { pressed -> onButtonChange(Btn.Y, pressed) },
            modifier = modifier,
        )

        LayoutElementId.ERS -> RacingButton(
            label = "ERS",
            subLabel = "A",
            isPressedExternal = (state.buttonsMask and Btn.A) != 0,
            fontSize = buttonFontSize(rect),
            onPressedChange = { pressed -> onButtonChange(Btn.A, pressed) },
            modifier = modifier,
        )

        LayoutElementId.CAM -> RacingButton(
            label = "Camera",
            subLabel = "X",
            isPressedExternal = (state.buttonsMask and Btn.X) != 0,
            fontSize = buttonFontSize(rect),
            onPressedChange = { pressed -> onButtonChange(Btn.X, pressed) },
            modifier = modifier,
        )

        LayoutElementId.PAUSE -> RacingButton(
            label = "Pause",
            subLabel = "Start",
            isPressedExternal = (state.buttonsMask and Btn.START) != 0,
            fontSize = buttonFontSize(rect),
            onPressedChange = onPausePressedChange,
            modifier = modifier,
        )

        LayoutElementId.HANDBRAKE -> RacingButton(
            label = "Handbrake",
            subLabel = "B",
            isPressedExternal = (state.buttonsMask and Btn.B) != 0,
            fontSize = buttonFontSize(rect),
            onPressedChange = { pressed -> onButtonChange(Btn.B, pressed) },
            modifier = modifier,
        )

        LayoutElementId.STEER_LEFT -> RacingButton(
            label = "Left",
            isPressedExternal = state.steerLeftPressed,
            fontSize = buttonFontSize(rect),
            onPressedChange = onSteerLeftChange,
            modifier = modifier,
        )

        LayoutElementId.STEER_RIGHT -> RacingButton(
            label = "Right",
            isPressedExternal = state.steerRightPressed,
            fontSize = buttonFontSize(rect),
            onPressedChange = onSteerRightChange,
            modifier = modifier,
        )

        LayoutElementId.STICK -> VirtualAnalogStick(
            x = state.stickX,
            y = state.stickY,
            onValueChange = onVirtualStickChange,
            onTouchActiveChange = onVirtualStickActiveChange,
            modifier = modifier,
        )
    }
}

private fun buttonFontSize(rect: LayoutRect): TextUnit = when {
    rect.height >= 0.20f -> 17.sp
    rect.height >= 0.13f -> 15.sp
    else -> 13.sp
}

// ---- HUD ----

/** Pro: semua tombol. Pure: hanya ganti mode, luruskan (drift gyro), dan jalan masuk ke Layout Customizer. */
@Composable
private fun HudBar(
    isPro: Boolean,
    showRecenter: Boolean,
    onToggleDriveMode: () -> Unit,
    onRecenterGyro: () -> Unit,
    onOpenCalibration: () -> Unit,
    onOpenLayoutEditor: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DriveModeToggle(
            isPro = isPro,
            onToggle = onToggleDriveMode,
            modifier = Modifier.weight(1.2f).fillMaxHeight(),
        )
        if (showRecenter) {
            Box(
                modifier = Modifier
                    .weight(1.9f)
                    .fillMaxHeight()
                    .instrumentSurface()
                    .clickable(onClick = onRecenterGyro),
                contentAlignment = Alignment.Center,
            ) {
                TelemetryText(text = "Center", style = SimWheelType.TelemetrySmall)
            }
        }
        HudIcon(Icons.Default.GridOn, "Edit layout", onOpenLayoutEditor, Modifier.weight(1f))
        if (isPro) {
            HudIcon(Icons.Default.Settings, "Open settings", onOpenCalibration, Modifier.weight(1f))
            DisconnectButton(onDisconnect, Modifier.weight(1f))
        }
    }
}

@Composable
private fun HudIcon(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .instrumentSurface()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = SimWheelColors.TextPrimary,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Ketuk dua kali untuk memutus: ketukan pertama hanya bertanya, supaya tidak putus karena tersenggol. */
@Composable
private fun DisconnectButton(onDisconnect: () -> Unit, modifier: Modifier = Modifier) {
    var asking by remember { mutableStateOf(false) }
    LaunchedEffect(asking) {
        if (asking) {
            delay(DISCONNECT_CONFIRM_MS)
            asking = false
        }
    }
    if (!asking) {
        HudIcon(Icons.Default.PowerSettingsNew, "Disconnect", { asking = true }, modifier)
    } else {
        Box(
            modifier = modifier
                .fillMaxHeight()
                .instrumentSurface(fill = SimWheelColors.Accent)
                .semantics { contentDescription = "Tap again to disconnect" }
                .clickable(onClick = onDisconnect),
            contentAlignment = Alignment.Center,
        ) {
            TelemetryText(text = "Quit?", style = SimWheelType.TelemetrySmall, color = SimWheelColors.Background)
        }
    }
}

private const val DISCONNECT_CONFIRM_MS = 3_000L

/** Satu baris status koneksi. Angka berubah kuning kalau koneksi melambat. */
@Composable
private fun TelemetryPanel(
    state: CockpitUiState,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "PC ${state.hostIp}",
            style = SimWheelType.Label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        TelemetryText(
            text = formatHz(state.hz),
            style = SimWheelType.TelemetrySmall,
            color = if (state.hz in 1 until 70) SimWheelColors.Warning else SimWheelColors.TextPrimary,
        )
        TelemetryText(
            text = "ping " + formatPing(state.pingMs),
            style = SimWheelType.TelemetrySmall,
            color = if (state.pingMs > 30) SimWheelColors.Warning else SimWheelColors.TextPrimary,
        )
    }
}
