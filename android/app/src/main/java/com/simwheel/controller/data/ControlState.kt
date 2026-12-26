package com.simwheel.controller.data

import java.util.concurrent.atomic.AtomicInteger

/**
 * Bitmask tombol yang identik dengan server/Protocol.cs (class Btn).
 */
object Btn {
    const val RB: Int = 1 shl 0         // Shift Up
    const val LB: Int = 1 shl 1         // Shift Down
    const val A: Int = 1 shl 2          // ERS
    const val B: Int = 1 shl 3          // Pit / Secondary
    const val X: Int = 1 shl 4          // Camera
    const val Y: Int = 1 shl 5          // DRS / Nitro
    const val START: Int = 1 shl 6      // Pause
    const val RESET_ALL: Int = 1 shl 15 // Disconnect / Neutralize
}

/**
 * Bitmask buttons_ext (byte 14..15), identik dengan server/Protocol.cs (class BtnExt).
 */
object BtnExt {
    const val DPAD_UP: Int = 1 shl 0
    const val DPAD_DOWN: Int = 1 shl 1
    const val DPAD_LEFT: Int = 1 shl 2
    const val DPAD_RIGHT: Int = 1 shl 3
    const val BACK: Int = 1 shl 4
    const val L3: Int = 1 shl 5          // klik Left Stick
    const val R3: Int = 1 shl 6          // klik Right Stick
    const val QUICK_RESET: Int = 1 shl 7 // utilitas: di PC hanya bisa jadi tombol keyboard
}

/** Mode tampilan saat balapan: PURE = HUD minimalis bebas distraksi, PRO = telemetri lengkap + tombol bantuan balap. */
enum class DriveMode {
    PURE,
    PRO,
}

enum class SteeringMode {
    GYROSCOPE,
    BUTTONS,
}

data class CalibrationSettings(
    val steeringMode: SteeringMode = SteeringMode.GYROSCOPE,
    val sensitivity: Float = 1.2f,
    val deadzonePercent: Float = 4f,
    val hapticOnShift: Boolean = true,
    val hapticOnPedal: Boolean = true,
    val flipScreen: Boolean = false,
    val driveMode: DriveMode = DriveMode.PRO,
    val lastIp: String = "192.168.1.",
)

/**
 * Penyimpanan input real-time bebas alokasi (lock-free) antara thread sensor/UI dan loop UDP 83Hz.
 */
class AtomicControlInput {
    /**
     * true = Pause Overlay terbuka: setir, gas, rem, dan stick dikirim NETRAL walau jari/sensor masih bergerak,
     * supaya memiringkan HP tidak menggerakkan kursor menu game. Tombol tetap terkirim (navigasi menu).
     */
    @Volatile
    var axesSuspended: Boolean = false

    @Volatile
    var steerAxis: Short = 0

    @Volatile
    var gasPedal: Int = 0

    @Volatile
    var brakePedal: Int = 0

    // Stick tambahan protokol v1.1, int8 -127..127 (+ = kanan untuk X, + = atas untuk Y)
    @Volatile
    var leftStickY: Int = 0

    @Volatile
    var rightStickX: Int = 0

    @Volatile
    var rightStickY: Int = 0

    private val buttons = AtomicInteger(0)
    private val buttonsExt = AtomicInteger(0)

    fun setSteerNormalized(norm: Float) {
        val clamped = norm.coerceIn(-1f, 1f)
        steerAxis = (clamped * 32767f).toInt().coerceIn(-32768, 32767).toShort()
    }

    fun setGasFraction(fraction: Float) {
        gasPedal = (fraction.coerceIn(0f, 1f) * 255f).toInt().coerceIn(0, 255)
    }

    fun setBrakeFraction(fraction: Float) {
        brakePedal = (fraction.coerceIn(0f, 1f) * 255f).toInt().coerceIn(0, 255)
    }

    fun setLeftStickYNormalized(norm: Float) {
        leftStickY = Math.round(norm.coerceIn(-1f, 1f) * 127f)
    }

    fun setRightStickNormalized(x: Float, y: Float) {
        rightStickX = Math.round(x.coerceIn(-1f, 1f) * 127f)
        rightStickY = Math.round(y.coerceIn(-1f, 1f) * 127f)
    }

    fun setButtonExt(mask: Int, pressed: Boolean) {
        while (true) {
            val current = buttonsExt.get()
            val next = if (pressed) current or mask else current and mask.inv()
            if (current == next || buttonsExt.compareAndSet(current, next)) return
        }
    }

    fun getButtonsExtMask(): Int = buttonsExt.get()

    fun setButton(mask: Int, pressed: Boolean) {
        while (true) {
            val current = buttons.get()
            val next = if (pressed) current or mask else current and mask.inv()
            if (current == next || buttons.compareAndSet(current, next)) return
        }
    }

    fun getButtonsMask(): Int = buttons.get()

    fun resetAll() {
        axesSuspended = false
        steerAxis = 0
        gasPedal = 0
        brakePedal = 0
        leftStickY = 0
        rightStickX = 0
        rightStickY = 0
        buttons.set(0)
        buttonsExt.set(0)
    }
}
