package com.simwheel.controller.haptics

import android.os.VibrationEffect
import android.os.Vibrator

/**
 * Semua VibrationEffect dibuat SEKALI di sini, jadi memicu getaran dari loop sentuh tidak membuat objek baru.
 *
 * Tingkat pedal: 1 = 25%, 2 = 50%, 3 = 75% (tick makin tegas), 4 = 100% (thud kuat).
 * Motor getar bisa tidak mendukung kontrol amplitudo; karena itu tingkatnya dibedakan juga lewat DURASI.
 * Ubah angka PEDAL_MS / PEDAL_AMPLITUDE di bawah untuk menyetel rasa di HP-mu.
 */
class HapticEngine(private val vibrator: Vibrator?) {

    private val available: Boolean = vibrator?.hasVibrator() == true

    private val shiftEffect: VibrationEffect =
        VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE)

    private val confirmEffect: VibrationEffect =
        VibrationEffect.createOneShot(30L, VibrationEffect.DEFAULT_AMPLITUDE)

    private val pedalEffects: Array<VibrationEffect> = Array(PEDAL_MS.size) { i ->
        VibrationEffect.createOneShot(PEDAL_MS[i], PEDAL_AMPLITUDE[i])
    }

    fun shift() {
        if (!available) return
        vibrator?.vibrate(shiftEffect)
    }

    /** Konfirmasi singkat (mis. mode Pure/Pro berpindah setelah tahan 0,5 detik). */
    fun confirm() {
        if (!available) return
        vibrator?.vibrate(confirmEffect)
    }

    /** level 1..4 (25%, 50%, 75%, 100%). Nilai lain diabaikan. */
    fun pedalLevel(level: Int) {
        if (!available || level < 1 || level > pedalEffects.size) return
        vibrator?.vibrate(pedalEffects[level - 1])
    }

    private companion object {
        val PEDAL_MS = longArrayOf(12L, 16L, 22L, 55L)
        val PEDAL_AMPLITUDE = intArrayOf(70, 110, 160, 255)
    }
}
