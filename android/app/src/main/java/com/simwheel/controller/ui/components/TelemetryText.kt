package com.simwheel.controller.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.simwheel.controller.ui.theme.SimWheelType

/**
 * Teks untuk angka live. Gaya default sudah memakai "tnum". Satu baris, tidak dibungkus.
 * Pasangkan dengan fungsi format lebar-tetap di bawah supaya teks tidak bergeser saat angka berubah.
 */
@Composable
fun TelemetryText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = SimWheelType.TelemetryMedium,
    color: Color = Color.Unspecified,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        style = style,
        maxLines = 1,
        softWrap = false,
    )
}
