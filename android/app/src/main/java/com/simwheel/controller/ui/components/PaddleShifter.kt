package com.simwheel.controller.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.simwheel.controller.ui.theme.PanelShape
import com.simwheel.controller.ui.theme.SimWheelColors
import com.simwheel.controller.ui.theme.SimWheelType

enum class ShiftDirection { UP, DOWN }

/**
 * Paddle shift tinggi di sisi DALAM pedal (antara kolom pedal dan area tengah), dalam jangkauan ibu jari.
 *  - DOWN (LB, turun gigi) di sebelah pedal rem (kiri).
 *  - UP   (RB, naik gigi)  di sebelah pedal gas (kanan).
 * Memakai multiTouchPress, jadi bisa ditekan sambil pedal ditarik.
 */
@Composable
fun PaddleShifter(
    direction: ShiftDirection,
    isPressedExternal: Boolean,
    onPressedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isPressedLocal by remember { mutableStateOf(false) }
    val active = isPressedLocal || isPressedExternal

    val isUp = direction == ShiftDirection.UP
    val title = if (isUp) "Up" else "Down"
    val bind = if (isUp) "RB" else "LB"
    val contentColor = if (active) SimWheelColors.Background else SimWheelColors.TextPrimary

    Box(
        modifier = modifier
            .semantics {
                contentDescription = "Shift $title $bind"
                role = Role.Button
            }
            .multiTouchPress(
                onPressedChange = onPressedChange,
                onLocalPressedChange = { isPressedLocal = it },
            )
            .instrumentSurface(
                fill = if (active) SimWheelColors.Accent else SimWheelColors.Panel,
                shape = PanelShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val half = minOf(14.dp.toPx(), size.width * 0.28f)   // setengah lebar chevron
            val rise = half * 0.75f
            val dir = if (isUp) -1f else 1f                      // UP: ujung chevron ke atas
            val tip = Offset(cx, cy + dir * rise / 2f)
            val baseY = cy - dir * rise / 2f
            drawLine(contentColor, Offset(cx - half, baseY), tip, 5.dp.toPx(), StrokeCap.Round)
            drawLine(contentColor, Offset(cx + half, baseY), tip, 5.dp.toPx(), StrokeCap.Round)
        }

        TelemetryText(
            text = title,
            style = SimWheelType.TelemetryMedium,
            color = contentColor,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp),
        )
        TelemetryText(
            text = bind,
            style = SimWheelType.Label,
            color = if (active) SimWheelColors.Background else SimWheelColors.TextSecondary,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
        )
    }
}
