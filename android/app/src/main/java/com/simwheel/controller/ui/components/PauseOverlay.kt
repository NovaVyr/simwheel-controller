package com.simwheel.controller.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simwheel.controller.data.Btn
import com.simwheel.controller.data.BtnExt
import com.simwheel.controller.data.CalibrationSettings
import com.simwheel.controller.ui.theme.SimWheelColors
import com.simwheel.controller.ui.theme.SimWheelType
import java.util.Locale
import kotlin.math.roundToInt

private val FACE_SIZE = 58.dp
private val DPAD_SIZE = 58.dp
private val GRID_GAP = 6.dp

/**
 * Pause Overlay di layar HP, terbuka saat tombol PAUSE ditekan (sinyal Start sudah dikirim ke PC).
 * Selama terbuka, setir/gas/rem dikirim NETRAL oleh klien (axesSuspended), jadi hanya tombol di overlay
 * ini yang menggerakkan menu game.
 *
 * Isi: tombol navigasi dual-legend Xbox/PS (A/✕ B/○ X/□ Y/△), D-Pad, RESTART cepat,
 * slider live Steering Sensitivity & Deadzone, tombol Re-Center, RESUME (kirim Start lagi lalu tutup),
 * dan CLOSE (tutup tanpa mengirim apa pun, untuk menyamakan kondisi jika overlay dan game tidak sinkron).
 */
@Composable
fun PauseOverlay(
    settings: CalibrationSettings,
    buttonsMask: Int,
    buttonsExtMask: Int,
    onButtonChange: (mask: Int, pressed: Boolean) -> Unit,
    onButtonExtChange: (mask: Int, pressed: Boolean) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onDeadzoneChange: (Float) -> Unit,
    onRecenter: () -> Unit,
    onResume: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SimWheelColors.Background)
            // Menelan sentuhan baru supaya tidak tembus ke kokpit di bawahnya
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .displayCutoutPadding()
                .padding(horizontal = 28.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TelemetryText(text = "Paused", style = SimWheelType.TelemetryLarge)
                    TelemetryText(
                        text = "Steering and pedals are off",
                        style = SimWheelType.Label,
                    )
                }
                OverlayTextButton(label = "Close", onClick = onClose)
            }

            HairlineDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // Kolom 1: tombol wajah, legenda ganda Xbox / PlayStation
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TelemetryText(text = "Menu buttons", style = SimWheelType.Label)
                    FaceButton("Y", PsSymbol.TRIANGLE, (buttonsMask and Btn.Y) != 0) { onButtonChange(Btn.Y, it) }
                    Row(horizontalArrangement = Arrangement.spacedBy(FACE_SIZE + GRID_GAP * 2)) {
                        FaceButton("X", PsSymbol.SQUARE, (buttonsMask and Btn.X) != 0) { onButtonChange(Btn.X, it) }
                        FaceButton("B", PsSymbol.CIRCLE, (buttonsMask and Btn.B) != 0) { onButtonChange(Btn.B, it) }
                    }
                    FaceButton("A", PsSymbol.CROSS, (buttonsMask and Btn.A) != 0) { onButtonChange(Btn.A, it) }
                }

                // Kolom 2: D-Pad
                Column(
                    modifier = Modifier.weight(0.9f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TelemetryText(text = "D-pad", style = SimWheelType.Label)
                    DPadButton(PadArrow.UP, (buttonsExtMask and BtnExt.DPAD_UP) != 0, "D-pad up") {
                        onButtonExtChange(BtnExt.DPAD_UP, it)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(DPAD_SIZE + GRID_GAP * 2)) {
                        DPadButton(PadArrow.LEFT, (buttonsExtMask and BtnExt.DPAD_LEFT) != 0, "D-pad left") {
                            onButtonExtChange(BtnExt.DPAD_LEFT, it)
                        }
                        DPadButton(PadArrow.RIGHT, (buttonsExtMask and BtnExt.DPAD_RIGHT) != 0, "D-pad right") {
                            onButtonExtChange(BtnExt.DPAD_RIGHT, it)
                        }
                    }
                    DPadButton(PadArrow.DOWN, (buttonsExtMask and BtnExt.DPAD_DOWN) != 0, "D-pad down") {
                        onButtonExtChange(BtnExt.DPAD_DOWN, it)
                    }
                }

                // Kolom 3: slider live, re-center, restart, resume
                Column(
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LiveSlider(
                        title = "Sensitivity",
                        valueText = String.format(Locale.US, "%.2fx", settings.sensitivity),
                        value = settings.sensitivity,
                        range = 0.5f..2.5f,
                        onValueChange = onSensitivityChange,
                    )
                    LiveSlider(
                        title = "Center deadzone",
                        valueText = "${settings.deadzonePercent.roundToInt()}%",
                        value = settings.deadzonePercent,
                        range = 0f..15f,
                        onValueChange = onDeadzoneChange,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RacingButton(
                            label = "Center steering",
                            fontSize = 14.sp,
                            onPressedChange = { pressed -> if (pressed) onRecenter() },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        RacingButton(
                            label = "Restart race",
                            isPressedExternal = (buttonsExtMask and BtnExt.QUICK_RESET) != 0,
                            fontSize = 14.sp,
                            onPressedChange = { pressed -> onButtonExtChange(BtnExt.QUICK_RESET, pressed) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }

                    RacingButton(
                        label = "Resume",
                        isPressedExternal = true,   // tombol utama: selalu terang
                        fontSize = 20.sp,
                        onPressedChange = { pressed -> if (pressed) onResume() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                }
            }
        }
    }
}

// ---- bagian kecil ----

@Composable
private fun LiveSlider(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TelemetryText(text = title, style = SimWheelType.Label)
            TelemetryText(text = valueText, style = SimWheelType.TelemetryMedium)
        }
        InstrumentSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            label = title,
        )
    }
}

@Composable
private fun OverlayTextButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .instrumentSurface()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        TelemetryText(text = label, style = SimWheelType.TelemetrySmall)
    }
}

/** Tombol wajah dengan legenda ganda: huruf Xbox besar + simbol PlayStation kecil (digambar, bukan font). */
@Composable
private fun FaceButton(
    xboxLabel: String,
    symbol: PsSymbol,
    isPressedExternal: Boolean,
    onPressedChange: (Boolean) -> Unit,
) {
    var local by remember { mutableStateOf(false) }
    val active = local || isPressedExternal
    Box(
        modifier = Modifier
            .size(FACE_SIZE)
            .instrumentSurface(fill = if (active) SimWheelColors.Accent else SimWheelColors.Panel)
            .semantics {
                contentDescription = "$xboxLabel or ${symbol.spoken} button"
                role = Role.Button
            }
            .multiTouchPress(onPressedChange = onPressedChange, onLocalPressedChange = { local = it }),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TelemetryText(
                text = xboxLabel,
                style = SimWheelType.TelemetryLarge,
                color = if (active) SimWheelColors.Background else SimWheelColors.TextPrimary,
            )
            Canvas(modifier = Modifier.size(16.dp)) {
                drawPsSymbol(symbol, if (active) SimWheelColors.Background else SimWheelColors.TextSecondary, 2.dp.toPx())
            }
        }
    }
}

@Composable
private fun DPadButton(
    arrow: PadArrow,
    isPressedExternal: Boolean,
    description: String,
    onPressedChange: (Boolean) -> Unit,
) {
    var local by remember { mutableStateOf(false) }
    val active = local || isPressedExternal
    Box(
        modifier = Modifier
            .size(DPAD_SIZE)
            .instrumentSurface(fill = if (active) SimWheelColors.Accent else SimWheelColors.Panel)
            .semantics {
                contentDescription = description
                role = Role.Button
            }
            .multiTouchPress(onPressedChange = onPressedChange, onLocalPressedChange = { local = it }),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(22.dp)) {
            drawPadArrow(arrow, if (active) SimWheelColors.Background else SimWheelColors.TextPrimary, 3.dp.toPx())
        }
    }
}

private enum class PadArrow { UP, DOWN, LEFT, RIGHT }

/** Panah chevron untuk D-Pad (digambar dengan garis, tanpa font). */
private fun DrawScope.drawPadArrow(arrow: PadArrow, color: Color, strokeWidth: Float) {
    val w = size.width
    val h = size.height
    val pad = strokeWidth
    when (arrow) {
        PadArrow.UP -> {
            drawLine(color, Offset(pad, h * 0.70f), Offset(w / 2f, h * 0.25f), strokeWidth, StrokeCap.Square)
            drawLine(color, Offset(w - pad, h * 0.70f), Offset(w / 2f, h * 0.25f), strokeWidth, StrokeCap.Square)
        }
        PadArrow.DOWN -> {
            drawLine(color, Offset(pad, h * 0.30f), Offset(w / 2f, h * 0.75f), strokeWidth, StrokeCap.Square)
            drawLine(color, Offset(w - pad, h * 0.30f), Offset(w / 2f, h * 0.75f), strokeWidth, StrokeCap.Square)
        }
        PadArrow.LEFT -> {
            drawLine(color, Offset(w * 0.70f, pad), Offset(w * 0.25f, h / 2f), strokeWidth, StrokeCap.Square)
            drawLine(color, Offset(w * 0.70f, h - pad), Offset(w * 0.25f, h / 2f), strokeWidth, StrokeCap.Square)
        }
        PadArrow.RIGHT -> {
            drawLine(color, Offset(w * 0.30f, pad), Offset(w * 0.75f, h / 2f), strokeWidth, StrokeCap.Square)
            drawLine(color, Offset(w * 0.30f, h - pad), Offset(w * 0.75f, h / 2f), strokeWidth, StrokeCap.Square)
        }
    }
}

internal enum class PsSymbol(val spoken: String) {
    CROSS("cross"),
    CIRCLE("circle"),
    SQUARE("square"),
    TRIANGLE("triangle"),
}

/** Menggambar simbol tombol PlayStation tanpa font/ikon (tidak ada alokasi Path). */
private fun DrawScope.drawPsSymbol(symbol: PsSymbol, color: Color, strokeWidth: Float) {
    val w = size.width
    val h = size.height
    val pad = strokeWidth
    when (symbol) {
        PsSymbol.CROSS -> {
            drawLine(color, Offset(pad, pad), Offset(w - pad, h - pad), strokeWidth, StrokeCap.Square)
            drawLine(color, Offset(w - pad, pad), Offset(pad, h - pad), strokeWidth, StrokeCap.Square)
        }
        PsSymbol.CIRCLE -> drawCircle(
            color = color,
            radius = (minOf(w, h) - strokeWidth * 2f) / 2f,
            style = Stroke(width = strokeWidth),
        )
        PsSymbol.SQUARE -> drawRect(
            color = color,
            topLeft = Offset(pad, pad),
            size = Size(w - pad * 2f, h - pad * 2f),
            style = Stroke(width = strokeWidth),
        )
        PsSymbol.TRIANGLE -> {
            val top = Offset(w / 2f, pad)
            val left = Offset(pad, h - pad)
            val right = Offset(w - pad, h - pad)
            drawLine(color, top, left, strokeWidth, StrokeCap.Square)
            drawLine(color, left, right, strokeWidth, StrokeCap.Square)
            drawLine(color, right, top, strokeWidth, StrokeCap.Square)
        }
    }
}
