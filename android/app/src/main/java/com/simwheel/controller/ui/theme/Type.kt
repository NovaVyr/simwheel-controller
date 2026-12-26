package com.simwheel.controller.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Gaya teks: huruf bawaan sistem. SEMUA angka live (persentase pedal, sudut setir, Hz, ping) memakai
 * fontFeatureSettings "tnum" supaya tiap digit sama lebar, dipasangkan dengan format di TelemetryFormat.kt.
 */
object SimWheelType {
    const val TABULAR_NUMBERS = "tnum"

    val Label = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = TABULAR_NUMBERS,
        color = SimWheelColors.TextSecondary,
    )

    val TelemetrySmall = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = TABULAR_NUMBERS,
        color = SimWheelColors.TextPrimary,
    )

    val TelemetryMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = TABULAR_NUMBERS,
        color = SimWheelColors.TextPrimary,
    )

    val TelemetryLarge = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = TABULAR_NUMBERS,
        color = SimWheelColors.TextPrimary,
    )

    /** Angka besar di pedal dan sudut setir. Ukurannya disesuaikan komponen dengan ruang yang ada. */
    val TelemetryHero = TextStyle(
        fontSize = 34.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = TABULAR_NUMBERS,
        color = SimWheelColors.TextPrimary,
    )

    /** Teks penjelasan pendek. */
    val Caption = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = SimWheelColors.TextSecondary,
    )

    /** Teks tombol (label utama). */
    val Button = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = TABULAR_NUMBERS,
        color = SimWheelColors.TextPrimary,
    )
}
