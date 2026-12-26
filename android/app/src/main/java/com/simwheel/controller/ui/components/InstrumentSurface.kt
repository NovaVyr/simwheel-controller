package com.simwheel.controller.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.simwheel.controller.ui.theme.ControlShape
import com.simwheel.controller.ui.theme.SimWheelColors

/** Permukaan kontrol: bidang polos bersudut lembut. Garis tepi hanya jika [borderColor] diisi. */
fun Modifier.instrumentSurface(
    fill: Color = SimWheelColors.Panel,
    borderColor: Color = Color.Unspecified,
    shape: Shape = ControlShape,
): Modifier {
    val filled = this.clip(shape).background(fill)
    return if (borderColor == Color.Unspecified) filled else filled.border(1.dp, borderColor, shape)
}

/** Garis pemisah horizontal. */
@Composable
fun HairlineDivider(
    modifier: Modifier = Modifier,
    color: Color = SimWheelColors.Hairline,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(color),
    )
}
