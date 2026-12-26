package com.simwheel.controller.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.simwheel.controller.ui.theme.SimWheelColors

/** Slider horizontal untuk Sensitivitas / Deadzone (panel pengaturan dan Pause Overlay). */
@Composable
fun InstrumentSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    label: String,
    modifier: Modifier = Modifier,
) {
    val onChange by rememberUpdatedState(onValueChange)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .semantics { contentDescription = label }
            .pointerInput(valueRange) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val width = size.width.coerceAtLeast(1).toFloat()
                    onChange(valueRange.start + (down.position.x / width).coerceIn(0f, 1f) * span)
                    down.consume()
                    drag(down.id) { change ->
                        onChange(valueRange.start + (change.position.x / width).coerceIn(0f, 1f) * span)
                        change.consume()
                    }
                }
            },
    ) {
        val centerY = size.height / 2f
        val trackH = 6.dp.toPx()
        val radius = 11.dp.toPx()
        val thumbX = radius + fraction * (size.width - radius * 2f)
        val corner = CornerRadius(trackH / 2f)

        drawRoundRect(SimWheelColors.HairlineStrong, Offset(0f, centerY - trackH / 2f), Size(size.width, trackH), corner)
        drawRoundRect(SimWheelColors.Accent, Offset(0f, centerY - trackH / 2f), Size(thumbX, trackH), corner)
        drawCircle(SimWheelColors.Accent, radius, Offset(thumbX, centerY))
    }
}
