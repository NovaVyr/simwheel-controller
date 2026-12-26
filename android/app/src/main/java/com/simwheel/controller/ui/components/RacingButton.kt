package com.simwheel.controller.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simwheel.controller.ui.theme.PanelShape
import com.simwheel.controller.ui.theme.SimWheelColors
import com.simwheel.controller.ui.theme.SimWheelType

/**
 * Tombol sentuh multi-touch (bisa ditahan sembari menarik slider pedal). Saat ditekan warnanya terbalik
 * jadi terang, supaya terlihat dari sudut mata.
 */
@Composable
fun RacingButton(
    label: String,
    onPressedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subLabel: String? = null,
    isPressedExternal: Boolean = false,
    fontSize: TextUnit = 16.sp,
) {
    var isPressedLocal by remember { mutableStateOf(false) }
    val active = isPressedLocal || isPressedExternal

    Column(
        modifier = modifier
            .semantics {
                contentDescription = if (subLabel != null) "$label $subLabel" else label
                role = Role.Button
            }
            .multiTouchPress(
                onPressedChange = onPressedChange,
                onLocalPressedChange = { isPressedLocal = it },
            )
            .instrumentSurface(
                fill = if (active) SimWheelColors.Accent else SimWheelColors.Panel,
                shape = PanelShape,
            )
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        TelemetryText(
            text = label,
            style = SimWheelType.Button.copy(fontSize = fontSize),
            color = if (active) SimWheelColors.Background else SimWheelColors.TextPrimary,
        )
        if (subLabel != null) {
            TelemetryText(
                text = subLabel,
                style = SimWheelType.Label,
                color = if (active) SimWheelColors.Background else SimWheelColors.TextSecondary,
            )
        }
    }
}
