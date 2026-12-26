package com.simwheel.controller.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.simwheel.controller.data.SteeringMode
import com.simwheel.controller.ui.theme.PanelShape
import com.simwheel.controller.ui.theme.SimWheelColors
import com.simwheel.controller.ui.theme.SimWheelType
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Penunjuk setir (-1.0f..+1.0f): sudut besar + bar dari titik tengah. Isi menyesuaikan tinggi slot layout:
 * slot tinggi = sudut besar, slot pendek = satu baris angka. compact (mode Pure) = hanya bar.
 */
@Composable
fun SteeringBar(
    steerNormalized: Float,
    angleDegrees: Float,
    steeringMode: SteeringMode,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val clamped = steerNormalized.coerceIn(-1f, 1f)

    if (compact) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            SteerTrack(clamped, Modifier.fillMaxWidth())
        }
        return
    }

    val percent = (abs(clamped) * 100f).roundToInt()
    // Mode tombol tidak punya sudut HP: tampilkan seberapa jauh setir sudah berbelok
    val readout = if (steeringMode == SteeringMode.GYROSCOPE) formatAngle(angleDegrees) else "$percent%"

    BoxWithConstraints(modifier = modifier.instrumentSurface(shape = PanelShape)) {
        // Slot dikecilkan pengguna di Layout Editor: tidak ada tempat untuk angka
        if (maxHeight < 46.dp) {
            SteerTrack(clamped, Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 16.dp))
            return@BoxWithConstraints
        }
        val tall = maxHeight >= 96.dp
        val heroSize = with(LocalDensity.current) { ((maxHeight - 48.dp) * 0.62f).coerceAtMost(60.dp).toSp() }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = if (tall) 8.dp else 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            if (tall) {
                TelemetryText(
                    text = readout,
                    style = SimWheelType.TelemetryHero.copy(fontSize = heroSize, lineHeight = heroSize),
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TelemetryText(text = "Steering", style = SimWheelType.Label)
                    TelemetryText(text = readout, style = SimWheelType.TelemetryMedium)
                }
            }
            SteerTrack(clamped, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SteerTrack(value: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.height(22.dp)) {
        val trackH = 12.dp.toPx()
        val top = (size.height - trackH) / 2f
        val midX = size.width / 2f
        val barWidth = midX * abs(value)

        drawRoundRect(SimWheelColors.Hairline, Offset(0f, top), Size(size.width, trackH), CornerRadius(trackH / 2f))
        drawRoundRect(
            color = SimWheelColors.Accent,
            topLeft = Offset(if (value < 0f) midX - barWidth else midX, top),
            size = Size(barWidth, trackH),
            cornerRadius = CornerRadius(3.dp.toPx()),
        )
        // Penanda lurus (0 derajat)
        drawRect(SimWheelColors.TextSecondary, Offset(midX - 1.dp.toPx(), 0f), Size(2.dp.toPx(), size.height))
    }
}
