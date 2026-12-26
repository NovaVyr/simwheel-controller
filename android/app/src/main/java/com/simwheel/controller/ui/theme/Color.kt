package com.simwheel.controller.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Palet controller: latar hitam penuh (HP hanya alat kendali, game tampil di laptop), kontrol abu gelap,
 * dan dua warna yang punya arti tetap: Brake = REM, Gas = GAS. Selain itu putih dan abu.
 */
object SimWheelColors {
    // Permukaan
    val Background = Color(0xFF000000)
    val Panel = Color(0xFF1C1D1F)           // pedal, paddle, tombol
    val PanelRaised = Color(0xFF242628)     // overlay / drawer
    val Hairline = Color(0xFF2E3033)        // garis pemisah halus
    val HairlineStrong = Color(0xFF6E7175)  // garis yang harus terlihat jelas

    // Warna fungsional
    val Brake = Color(0xFFB8433A)
    val Gas = Color(0xFF437F4E)
    val Accent = Color(0xFFF0EFEC)          // kontrol yang sedang ditekan / dipilih (teks di atasnya: Background)
    val Warning = Color(0xFFE0A83A)         // peringatan: ping tinggi, Hz turun

    // Teks
    val TextPrimary = Color(0xFFF0EFEC)
    val TextSecondary = Color(0xFFB3B2AE)
    val TextDim = Color(0xFF8A8A87)
}
