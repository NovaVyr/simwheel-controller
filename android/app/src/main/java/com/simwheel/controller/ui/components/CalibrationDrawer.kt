package com.simwheel.controller.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.simwheel.controller.data.CalibrationSettings
import com.simwheel.controller.data.SteeringMode
import com.simwheel.controller.ui.theme.SimWheelColors
import com.simwheel.controller.ui.theme.SimWheelType
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Panel overlay kalibrasi cepat tanpa memutus koneksi UDP ke PC.
 * Berisi juga "Flip Layar 180°" (pengaturan posisi port charger) yang tersimpan di DataStore.
 */
@Composable
fun CalibrationDrawer(
    settings: CalibrationSettings,
    gyroAvailable: Boolean,
    onSteeringModeChange: (SteeringMode) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onDeadzoneChange: (Float) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onHapticPedalChange: (Boolean) -> Unit,
    onFlipScreenChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.70f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Column(
            modifier = Modifier
                .width(340.dp)
                .fillMaxHeight()
                .background(SimWheelColors.PanelRaised)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.End))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TelemetryText(
                    text = "Settings",
                    style = SimWheelType.TelemetryLarge,
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close settings",
                        tint = SimWheelColors.TextSecondary,
                    )
                }
            }

            HairlineDivider()

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TelemetryText(text = "Steering mode", style = SimWheelType.Label)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ModeChip(
                        label = "Gyroscope",
                        selected = settings.steeringMode == SteeringMode.GYROSCOPE,
                        enabled = gyroAvailable,
                        onClick = { onSteeringModeChange(SteeringMode.GYROSCOPE) },
                        modifier = Modifier.weight(1f),
                    )
                    ModeChip(
                        label = "Buttons",
                        selected = settings.steeringMode == SteeringMode.BUTTONS,
                        enabled = true,
                        onClick = { onSteeringModeChange(SteeringMode.BUTTONS) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (!gyroAvailable) {
                    TelemetryText(
                        text = "No gyroscope on this phone. Use Buttons.",
                        style = SimWheelType.TelemetrySmall,
                        color = SimWheelColors.Warning,
                    )
                }
            }

            SliderRow(
                title = "Sensitivity",
                valueText = String.format(Locale.US, "%.2fx", settings.sensitivity),
                value = settings.sensitivity,
                range = 0.5f..2.5f,
                onValueChange = onSensitivityChange,
            )

            SliderRow(
                title = "Center deadzone",
                valueText = "${settings.deadzonePercent.roundToInt()}%",
                value = settings.deadzonePercent,
                range = 0f..15f,
                onValueChange = onDeadzoneChange,
            )

            HairlineDivider()

            ToggleRow(
                title = "Vibrate on gear shift",
                subtitle = "Short buzz on every shift.",
                checked = settings.hapticOnShift,
                onCheckedChange = onHapticChange,
            )

            ToggleRow(
                title = "Vibrate on pedals",
                subtitle = "Light at 25, 50 and 75%. Strong at 100%.",
                checked = settings.hapticOnPedal,
                onCheckedChange = onHapticPedalChange,
            )

            ToggleRow(
                title = "Flip screen 180°",
                subtitle = "Moves the charging port to the other side. Steering stays the same.",
                checked = settings.flipScreen,
                onCheckedChange = onFlipScreenChange,
            )
        }
    }
}

@Composable
private fun SliderRow(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TelemetryText(text = title, style = SimWheelType.Label)
            TelemetryText(
                text = valueText,
                style = SimWheelType.TelemetryMedium,
            )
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
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            TelemetryText(text = title, style = SimWheelType.TelemetrySmall)
            Text(text = subtitle, style = SimWheelType.Caption)
        }
        InstrumentSwitch(checked = checked, onCheckedChange = onCheckedChange, label = title)
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor = when {
        !enabled -> SimWheelColors.TextDim
        selected -> SimWheelColors.Background
        else -> SimWheelColors.TextSecondary
    }
    Box(
        modifier = modifier
            .instrumentSurface(
                fill = if (selected) SimWheelColors.Accent else SimWheelColors.Hairline,
            )
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        TelemetryText(text = label, style = SimWheelType.TelemetrySmall, color = contentColor)
    }
}
