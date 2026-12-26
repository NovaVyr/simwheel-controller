package com.simwheel.controller.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.simwheel.controller.ui.theme.SimWheelColors

@Composable
fun InstrumentSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(width = 56.dp, height = 32.dp)
            .instrumentSurface(
                fill = if (checked) SimWheelColors.Accent else SimWheelColors.Background,
                borderColor = if (checked) SimWheelColors.Accent else SimWheelColors.HairlineStrong,
                shape = CircleShape,
            )
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .semantics { contentDescription = label }
            .padding(5.dp),
    ) {
        Box(
            modifier = Modifier
                .align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
                .size(22.dp)
                .background(if (checked) SimWheelColors.Background else SimWheelColors.TextDim, CircleShape),
        )
    }
}
