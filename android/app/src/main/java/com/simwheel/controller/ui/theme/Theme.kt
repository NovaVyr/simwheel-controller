package com.simwheel.controller.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SimWheelDarkColorScheme = darkColorScheme(
    primary = SimWheelColors.Accent,
    onPrimary = SimWheelColors.Background,
    secondary = SimWheelColors.Gas,
    onSecondary = SimWheelColors.TextPrimary,
    error = SimWheelColors.Brake,
    onError = SimWheelColors.TextPrimary,
    background = SimWheelColors.Background,
    onBackground = SimWheelColors.TextPrimary,
    surface = SimWheelColors.Panel,
    onSurface = SimWheelColors.TextPrimary,
    surfaceVariant = SimWheelColors.PanelRaised,
    onSurfaceVariant = SimWheelColors.TextSecondary,
    outline = SimWheelColors.Hairline,
)

val SimWheelTypography = Typography(
    titleLarge = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = SimWheelColors.TextPrimary,
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = SimWheelColors.TextPrimary,
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        color = SimWheelColors.TextSecondary,
    ),
    labelLarge = SimWheelType.TelemetryLarge,
    labelMedium = SimWheelType.TelemetrySmall,
)

/** Sudut kontrol kecil (tombol, chip, kolom isian). */
val ControlShape = RoundedCornerShape(10.dp)

/** Sudut permukaan besar (pedal, paddle, panel). */
val PanelShape = RoundedCornerShape(12.dp)

private val SimWheelShapes = Shapes(
    extraSmall = ControlShape,
    small = ControlShape,
    medium = PanelShape,
    large = PanelShape,
    extraLarge = PanelShape,
)

@Composable
fun SimWheelTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SimWheelDarkColorScheme,
        typography = SimWheelTypography,
        shapes = SimWheelShapes,
        content = content,
    )
}
