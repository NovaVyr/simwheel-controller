package com.simwheel.controller.ui.components

import kotlin.math.abs
import kotlin.math.roundToInt

// Format teks telemetri LEBAR-TETAP (tanpa dependensi Compose supaya mudah diuji unit test).
// Pengisi kosongnya FIGURE SPACE: selebar satu digit "tnum", jadi teks tidak bergeser saat angka berubah.

private const val PAD = '\u2007'

/** 0..100 -> selalu 4 karakter: "  0%", " 42%", "100%". */
fun formatPercent3(percent: Int): String =
    percent.coerceIn(0, 100).toString().padStart(3, PAD) + "%"

/** Sudut setir dibulatkan: "\u221216°" (kiri), "0°", "16°" (kanan). */
fun formatAngle(degrees: Float): String {
    val whole = degrees.coerceIn(-999f, 999f).roundToInt()
    return (if (whole < 0) "\u2212" else "") + abs(whole) + "°"
}

/** Frekuensi paket: " 83 Hz", "100 Hz". */
fun formatHz(hz: Int): String =
    hz.coerceIn(0, 999).toString().padStart(3, PAD) + " Hz"

/** Ping: "  6 ms", "120 ms"; belum ada pengukuran (< 0) = " -- ms". */
fun formatPing(ms: Int): String =
    (if (ms < 0) "--" else ms.coerceAtMost(999).toString()).padStart(3, PAD) + " ms"
