package com.simwheel.controller.viewmodel

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.simwheel.controller.data.AtomicControlInput
import com.simwheel.controller.data.Btn
import com.simwheel.controller.data.CalibrationSettings
import com.simwheel.controller.data.DriveMode
import com.simwheel.controller.haptics.HapticEngine
import com.simwheel.controller.data.LayoutElementId
import com.simwheel.controller.data.LayoutMath
import com.simwheel.controller.data.LayoutPreset
import com.simwheel.controller.data.LayoutPresets
import com.simwheel.controller.data.LayoutRect
import com.simwheel.controller.data.SettingsStore
import com.simwheel.controller.data.SteeringMode
import com.simwheel.controller.network.HandshakeReply
import com.simwheel.controller.network.SimWheelClient
import com.simwheel.controller.sensor.SteeringSensorManager
import com.simwheel.controller.ui.screens.CockpitUiState
import com.simwheel.controller.ui.screens.ConnectUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class SimWheelViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsStore = SettingsStore(application)
    private val controlInput = AtomicControlInput()
    private val client = SimWheelClient(controlInput)

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    // Semua VibrationEffect dibuat sekali di dalam HapticEngine (tanpa alokasi saat memicu getaran)
    private val haptics = HapticEngine(vibrator)

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    // true = tampilan landscape dibalik 180 derajat (port charger di sisi lain). Diterapkan oleh MainActivity.
    private val _flipScreen = MutableStateFlow(false)
    val flipScreen: StateFlow<Boolean> = _flipScreen.asStateFlow()

    private val _connectState = MutableStateFlow(ConnectUiState())
    val connectState: StateFlow<ConnectUiState> = _connectState.asStateFlow()

    private val _cockpitState = MutableStateFlow(CockpitUiState())
    val cockpitState: StateFlow<CockpitUiState> = _cockpitState.asStateFlow()

    private var buttonSteerJob: Job? = null
    private var telemetryJob: Job? = null
    private var sensitivitySaveJob: Job? = null
    private var deadzoneSaveJob: Job? = null
    private var buttonSteerNorm = 0f

    /** true selama jari menahan stick analog virtual (stick mengalahkan mapping gyro). */
    @Volatile
    private var stickActive = false

    private val sensorManager = SteeringSensorManager(application) { normalized, angleDeg ->
        if (_isConnected.value && _cockpitState.value.settings.steeringMode == SteeringMode.GYROSCOPE) {
            controlInput.setSteerNormalized(normalized)
            // Casual Gamepad: kemiringan HP juga menggerakkan Right Stick X (kamera) bila diaktifkan.
            if (_cockpitState.value.layout.gyroRightStick && !stickActive) {
                controlInput.setRightStickNormalized(normalized, 0f)
            }
            _cockpitState.update {
                it.copy(
                    steerNormalized = normalized,
                    steerAngleDegrees = angleDeg,
                )
            }
        }
    }

    init {
        val gyroReady = sensorManager.isAvailable
        _connectState.update {
            it.copy(
                gyroAvailable = gyroReady,
                steeringMode = if (gyroReady) SteeringMode.GYROSCOPE else SteeringMode.BUTTONS,
            )
        }
        _cockpitState.update { it.copy(gyroAvailable = gyroReady) }

        viewModelScope.launch {
            settingsStore.settings.collect { loaded ->
                val effectiveMode = if (!gyroReady && loaded.steeringMode == SteeringMode.GYROSCOPE) {
                    SteeringMode.BUTTONS
                } else {
                    loaded.steeringMode
                }
                val effectiveSettings = loaded.copy(steeringMode = effectiveMode)
                sensorManager.sensitivity = effectiveSettings.sensitivity
                sensorManager.deadzonePercent = effectiveSettings.deadzonePercent

                _flipScreen.value = effectiveSettings.flipScreen
                _connectState.update { state ->
                    val ip = if (state.ipAddress == "192.168.1.") effectiveSettings.lastIp else state.ipAddress
                    state.copy(
                        ipAddress = ip,
                        steeringMode = effectiveMode,
                        flipScreen = effectiveSettings.flipScreen,
                    )
                }
                _cockpitState.update { it.copy(settings = effectiveSettings) }

                if (_isConnected.value) {
                    syncSteeringDriver(effectiveMode)
                }
            }
        }

        viewModelScope.launch {
            settingsStore.layout.collect { loaded ->
                _cockpitState.update { state ->
                    // Jangan timpa draft yang sedang diedit; hasil edit disimpan saat SELESAI/commit.
                    if (state.isLayoutEditing) state else state.copy(layout = loaded)
                }
            }
        }
    }

    fun onIpChange(ip: String) {
        _connectState.update { it.copy(ipAddress = ip, errorMessage = null) }
    }

    fun onPinChange(pin: String) {
        _connectState.update { it.copy(pin = pin, errorMessage = null) }
    }

    fun connect() {
        val ip = _connectState.value.ipAddress.trim()
        val pin = _connectState.value.pin.trim()
        if (_connectState.value.isConnecting) return

        viewModelScope.launch {
            _connectState.update { it.copy(isConnecting = true, errorMessage = null) }
            val reply = client.connect(ip, pin) { reason ->
                viewModelScope.launch {
                    client.disconnect()   // tutup soket sisa sesi yang diputus PC
                    stopDriversAndReturnToConnect(reason)
                }
            }

            when (reply) {
                is HandshakeReply.Ok -> {
                    settingsStore.setLastIp(ip)
                    val activeSettings = _cockpitState.value.settings
                    val activeLayout = _cockpitState.value.layout
                    _cockpitState.value = CockpitUiState(
                        hostIp = ip,
                        settings = activeSettings,
                        layout = activeLayout,
                        gyroAvailable = sensorManager.isAvailable,
                    )
                    _connectState.update { it.copy(isConnecting = false, errorMessage = null) }
                    _isConnected.value = true
                    syncSteeringDriver(activeSettings.steeringMode)
                    startTelemetryLoop()
                }
                is HandshakeReply.BadPin -> {
                    _connectState.update {
                        it.copy(
                            isConnecting = false,
                            errorMessage = "Wrong PIN. Attempts left: ${reply.attemptsLeft}.",
                        )
                    }
                }
                is HandshakeReply.Cooldown -> {
                    _connectState.update {
                        it.copy(
                            isConnecting = false,
                            errorMessage = "Too many wrong attempts. Wait ${reply.seconds} seconds.",
                        )
                    }
                }
                HandshakeReply.Busy -> {
                    _connectState.update {
                        it.copy(
                            isConnecting = false,
                            errorMessage = "The PC server is in use by another device.",
                        )
                    }
                }
                is HandshakeReply.Error -> {
                    _connectState.update {
                        it.copy(isConnecting = false, errorMessage = reply.message)
                    }
                }
            }
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            client.disconnect()
            stopDriversAndReturnToConnect(null)
        }
    }

    fun onGasChange(fraction: Float) {
        controlInput.setGasFraction(fraction)
        _cockpitState.update { it.copy(gasFraction = fraction.coerceIn(0f, 1f)) }
    }

    fun onBrakeChange(fraction: Float) {
        controlInput.setBrakeFraction(fraction)
        _cockpitState.update { it.copy(brakeFraction = fraction.coerceIn(0f, 1f)) }
    }

    fun onButtonChange(mask: Int, pressed: Boolean) {
        controlInput.setButton(mask, pressed)
        _cockpitState.update { it.copy(buttonsMask = controlInput.getButtonsMask()) }
        if (pressed && (mask == Btn.RB || mask == Btn.LB) && _cockpitState.value.settings.hapticOnShift) {
            triggerShiftHaptic()
        }
    }

    /** Tombol buttons_ext (D-Pad, Back, L3, R3, QuickReset). */
    fun onButtonExtChange(mask: Int, pressed: Boolean) {
        controlInput.setButtonExt(mask, pressed)
        _cockpitState.update { it.copy(buttonsExtMask = controlInput.getButtonsExtMask()) }
    }

    /**
     * Tombol PAUSE: kirim Start ke PC (ditahan selama jari menempel) DAN buka Pause Overlay.
     * Kokpit tetap tersusun di bawah overlay, jadi "lepas" dari jari yang masih di tombol PAUSE tetap sampai.
     */
    fun onPausePressedChange(pressed: Boolean) {
        onButtonChange(Btn.START, pressed)
        if (pressed) openPauseOverlay()
    }

    private fun openPauseOverlay() {
        // Selama overlay terbuka klien mengirim setir/gas/rem NETRAL (agar memiringkan HP tidak menggerakkan menu game)
        controlInput.axesSuspended = true
        resetVirtualStick(resetActive = false)
        _cockpitState.update { it.copy(isPauseOverlayOpen = true) }
    }

    /** Tutup overlay TANPA mengirim apa pun (untuk menyamakan kondisi jika overlay dan game tidak sinkron). */
    fun closePauseOverlay() {
        controlInput.axesSuspended = false
        _cockpitState.update { it.copy(isPauseOverlayOpen = false) }
    }

    /** RESUME: kirim Start sekali lagi (toggle pause di game) lalu tutup overlay. */
    fun resumeFromPause() {
        viewModelScope.launch {
            controlInput.setButton(Btn.START, true)
            _cockpitState.update { it.copy(buttonsMask = controlInput.getButtonsMask()) }
            delay(START_TAP_MS)
            controlInput.setButton(Btn.START, false)
            _cockpitState.update { it.copy(buttonsMask = controlInput.getButtonsMask()) }
            closePauseOverlay()
        }
    }

    /** Pure Cockpit <-> Pro Telemetry (dipicu tahan 0,5 detik di UI). Pilihan disimpan. */
    fun toggleDriveMode() {
        val next = if (_cockpitState.value.settings.driveMode == DriveMode.PRO) DriveMode.PURE else DriveMode.PRO
        haptics.confirm()
        viewModelScope.launch {
            settingsStore.setDriveMode(next)
        }
    }

    fun onSteerLeftChange(pressed: Boolean) {
        _cockpitState.update { it.copy(steerLeftPressed = pressed) }
    }

    fun onSteerRightChange(pressed: Boolean) {
        _cockpitState.update { it.copy(steerRightPressed = pressed) }
    }

    fun recenterGyro() {
        sensorManager.recenter()
        controlInput.setSteerNormalized(0f)
        _cockpitState.update { it.copy(steerNormalized = 0f, steerAngleDegrees = 0f) }
    }

    fun openCalibration() {
        _cockpitState.update { it.copy(isCalibrationOpen = true) }
    }

    fun closeCalibration() {
        _cockpitState.update { it.copy(isCalibrationOpen = false) }
    }

    fun setSteeringMode(mode: SteeringMode) {
        val allowed = if (!sensorManager.isAvailable) SteeringMode.BUTTONS else mode
        viewModelScope.launch {
            settingsStore.setSteeringMode(allowed)
        }
    }

    fun setSensitivity(value: Float) {
        sensorManager.sensitivity = value
        _cockpitState.update { it.copy(settings = it.settings.copy(sensitivity = value)) }
        sensitivitySaveJob?.cancel()
        sensitivitySaveJob = viewModelScope.launch {
            delay(SLIDER_SAVE_DELAY_MS)
            settingsStore.setSensitivity(value)
        }
    }

    fun setDeadzone(value: Float) {
        sensorManager.deadzonePercent = value
        _cockpitState.update { it.copy(settings = it.settings.copy(deadzonePercent = value)) }
        deadzoneSaveJob?.cancel()
        deadzoneSaveJob = viewModelScope.launch {
            delay(SLIDER_SAVE_DELAY_MS)
            settingsStore.setDeadzonePercent(value)
        }
    }

    fun setHapticOnShift(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setHapticOnShift(enabled)
        }
    }

    /** Dipanggil pedal saat nilai NAIK melewati 25% / 50% / 75% / 100% (level 1..4). */
    fun onPedalLevelReached(level: Int) {
        val state = _cockpitState.value
        if (state.settings.hapticOnPedal && !state.isPauseOverlayOpen) haptics.pedalLevel(level)
    }

    fun setHapticOnPedal(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setHapticOnPedal(enabled)
        }
    }

    fun setFlipScreen(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setFlipScreen(enabled)
        }
    }

    // ---- Layout Customizer (drag, resize, visibility, preset, JSON lokal) ----

    fun openLayoutEditor() {
        haptics.confirm()
        _cockpitState.update { it.copy(isLayoutEditing = true) }
    }

    fun closeLayoutEditor() {
        persistLayout()
        _cockpitState.update { it.copy(isLayoutEditing = false) }
    }

    /** Dipanggil setiap gerakan drag/resize (draft); JSON baru ditulis saat jari dilepas / SELESAI. */
    fun onLayoutItemChange(id: LayoutElementId, rect: LayoutRect) {
        _cockpitState.update { state ->
            state.copy(
                layout = state.layout.withRect(
                    id,
                    LayoutMath.normalize(rect, id.minWidth, id.minHeight),
                ),
            )
        }
    }

    /** Simpan draft setelah drag/resize selesai, supaya konfigurasi tidak hilang jika aplikasi ditutup. */
    fun commitLayout() {
        persistLayout()
    }

    fun toggleLayoutVisibility(id: LayoutElementId) {
        if (!id.optional) return
        haptics.confirm()
        _cockpitState.update { state ->
            state.copy(layout = state.layout.toggleVisibility(id))
        }
        persistLayout()
    }

    fun applyLayoutPreset(preset: LayoutPreset) {
        haptics.confirm()
        _cockpitState.update { it.copy(layout = LayoutPresets.create(preset)) }
        persistLayout()
    }

    /** Reset semua posisi/ukuran/visibility kembali ke preset yang sedang dipakai. */
    fun resetLayout() {
        val preset = _cockpitState.value.layout.preset
        haptics.confirm()
        _cockpitState.update { it.copy(layout = LayoutPresets.create(preset)) }
        persistLayout()
    }

    fun setGyroRightStick(enabled: Boolean) {
        _cockpitState.update { it.copy(layout = it.layout.copy(gyroRightStick = enabled)) }
        if (!stickActive) {
            val state = _cockpitState.value
            val steer = if (enabled && state.settings.steeringMode == SteeringMode.GYROSCOPE) {
                state.steerNormalized
            } else {
                0f
            }
            controlInput.setRightStickNormalized(steer, 0f)
        }
        persistLayout()
    }

    /**
     * Stick analog virtual (preset Casual Gamepad): X -> Right Stick X (kamera),
     * Y -> Left Stick Y (maju/mundur). Saat dilepas, mapping gyro (jika aktif) mengambil alih lagi.
     */
    fun onVirtualStickChange(x: Float, y: Float) {
        val sx = x.coerceIn(-1f, 1f)
        val sy = y.coerceIn(-1f, 1f)
        controlInput.setLeftStickYNormalized(sy)
        if (stickActive) {
            controlInput.setRightStickNormalized(sx, 0f)
        }
        _cockpitState.update { it.copy(stickX = sx, stickY = sy) }
    }

    /**
     * true = jari masih menempel di stick (walau tepat di titik tengah). Selama aktif, kemiringan
     * gyro tidak boleh merebut Right Stick X; saat dilepas, mapping gyro dipulihkan.
     */
    fun onVirtualStickActiveChange(active: Boolean) {
        stickActive = active
        if (!active) {
            controlInput.setLeftStickYNormalized(0f)
            val state = _cockpitState.value
            val gyroSteer = if (state.layout.gyroRightStick &&
                state.settings.steeringMode == SteeringMode.GYROSCOPE
            ) {
                state.steerNormalized
            } else {
                0f
            }
            controlInput.setRightStickNormalized(gyroSteer, 0f)
            _cockpitState.update { it.copy(stickX = 0f, stickY = 0f) }
        }
    }

    private fun resetVirtualStick(resetActive: Boolean = true) {
        // Pause Overlay: jari mungkin masih menempel di stick; pertahankan status "dipegang" agar
        // setelah RESUME stick langsung responsif. Disconnect/stop: reset total.
        if (resetActive) stickActive = false
        controlInput.setLeftStickYNormalized(0f)
        controlInput.setRightStickNormalized(0f, 0f)
        _cockpitState.update { it.copy(stickX = 0f, stickY = 0f) }
    }

    private fun persistLayout() {
        val config = _cockpitState.value.layout
        viewModelScope.launch {
            settingsStore.setLayout(config)
        }
    }

    /** Hz nyata = selisih paket UDP terkirim per detik; ping = rata-rata halus PING/PONG lewat TCP. */
    private fun startTelemetryLoop() {
        telemetryJob?.cancel()
        telemetryJob = viewModelScope.launch {
            var last = client.packetsSent
            while (isActive && _isConnected.value) {
                delay(1_000L)
                val now = client.packetsSent
                val hz = (now - last).toInt().coerceAtLeast(0)
                last = now
                val ping = client.pingMs.let { if (it < 0f) -1 else it.roundToInt() }
                _cockpitState.update { it.copy(hz = hz, pingMs = ping) }
            }
        }
    }

    private fun syncSteeringDriver(mode: SteeringMode) {
        if (mode == SteeringMode.GYROSCOPE && sensorManager.isAvailable) {
            stopButtonSteerLoop()
            sensorManager.start()
        } else {
            sensorManager.stop()
            // Gyro berhenti mengirim: jangan biarkan kamera (Right Stick X) tertahan di kemiringan terakhir
            if (!stickActive) controlInput.setRightStickNormalized(0f, 0f)
            startButtonSteerLoop()
        }
    }

    private fun startButtonSteerLoop() {
        if (buttonSteerJob?.isActive == true) return
        buttonSteerNorm = 0f
        buttonSteerJob = viewModelScope.launch {
            while (isActive && _isConnected.value) {
                val state = _cockpitState.value
                val target = when {
                    state.steerLeftPressed && !state.steerRightPressed -> -1f
                    state.steerRightPressed && !state.steerLeftPressed -> 1f
                    else -> 0f
                }
                val step = if (target == 0f) 0.16f else 0.10f * state.settings.sensitivity.coerceIn(0.5f, 2.5f)
                buttonSteerNorm = when {
                    buttonSteerNorm < target -> (buttonSteerNorm + step).coerceAtMost(target)
                    buttonSteerNorm > target -> (buttonSteerNorm - step).coerceAtLeast(target)
                    else -> target
                }
                controlInput.setSteerNormalized(buttonSteerNorm)
                _cockpitState.update {
                    it.copy(steerNormalized = buttonSteerNorm, steerAngleDegrees = 0f)
                }
                delay(12L)
            }
        }
    }

    private fun stopButtonSteerLoop() {
        buttonSteerJob?.cancel()
        buttonSteerJob = null
        buttonSteerNorm = 0f
    }

    private fun stopDriversAndReturnToConnect(message: String?) {
        sensorManager.stop()
        stopButtonSteerLoop()
        telemetryJob?.cancel()
        telemetryJob = null
        stickActive = false
        controlInput.resetAll()
        _isConnected.value = false
        _cockpitState.update {
            it.copy(
                gasFraction = 0f,
                brakeFraction = 0f,
                steerNormalized = 0f,
                steerAngleDegrees = 0f,
                buttonsMask = 0,
                buttonsExtMask = 0,
                steerLeftPressed = false,
                steerRightPressed = false,
                isCalibrationOpen = false,
                isPauseOverlayOpen = false,
                isLayoutEditing = false,
                stickX = 0f,
                stickY = 0f,
                hz = 0,
                pingMs = -1,
            )
        }
        if (message != null) {
            _connectState.update { it.copy(errorMessage = message) }
        }
    }

    private fun triggerShiftHaptic() = haptics.shift()

    override fun onCleared() {
        telemetryJob?.cancel()
        sensorManager.stop()
        stopButtonSteerLoop()
        // viewModelScope sudah dibatalkan di titik ini, jadi disconnect() dari onStop bisa saja tidak sempat jalan
        client.shutdown()
        super.onCleared()
    }

    private companion object {
        /** Lama Start ditahan saat RESUME (cukup untuk 6 paket UDP pada ~83 Hz). */
        const val START_TAP_MS = 80L

        /** Slider ditulis ke DataStore setelah jari berhenti, bukan di setiap gerakan. */
        const val SLIDER_SAVE_DELAY_MS = 250L
    }
}
