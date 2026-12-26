package com.simwheel.controller.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simwheel.controller.data.SteeringMode
import com.simwheel.controller.ui.components.InstrumentSwitch
import com.simwheel.controller.ui.components.instrumentSurface
import com.simwheel.controller.ui.theme.ControlShape
import com.simwheel.controller.ui.theme.SimWheelColors
import com.simwheel.controller.ui.theme.SimWheelType

data class ConnectUiState(
    val ipAddress: String = "192.168.1.",
    val pin: String = "",
    val isConnecting: Boolean = false,
    val errorMessage: String? = null,
    val gyroAvailable: Boolean = true,
    val steeringMode: SteeringMode = SteeringMode.GYROSCOPE,
    val flipScreen: Boolean = false,
)

@Composable
fun ConnectScreen(
    state: ConnectUiState,
    onIpChange: (String) -> Unit,
    onPinChange: (String) -> Unit,
    onConnectClick: () -> Unit,
    onFlipScreenChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val canSubmit = !state.isConnecting &&
        state.ipAddress.isNotBlank() &&
        state.pin.length == 6

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SimWheelColors.Background)
            .imePadding()
            .displayCutoutPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(40.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Kiri: petunjuk, status sensor, pengaturan layar
            Column(
                modifier = Modifier.weight(0.46f),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(text = "Connect to PC", style = SimWheelType.TelemetryHero.copy(fontSize = 30.sp))
                Text(
                    text = "Run SimWheel Server on your laptop, join the same Wi-Fi, hotspot, or USB tethering, then enter the IP and PIN it shows.",
                    style = SimWheelType.Caption.copy(fontSize = 15.sp, lineHeight = 22.sp),
                )
                Text(
                    text = if (state.gyroAvailable) "Gyroscope ready" else "No gyroscope. Steering uses buttons.",
                    style = SimWheelType.TelemetrySmall,
                    color = if (state.gyroAvailable) SimWheelColors.TextPrimary else SimWheelColors.Warning,
                )
                // Flip layar sebelum bermain (posisi port charger kiri/kanan)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Flip screen 180°", style = SimWheelType.TelemetrySmall)
                        Text(text = "Moves the charging port to the other side.", style = SimWheelType.Caption)
                    }
                    InstrumentSwitch(
                        checked = state.flipScreen,
                        onCheckedChange = onFlipScreenChange,
                        label = "Flip screen 180°",
                    )
                }
            }

            // Kanan: form IP & PIN
            Column(
                modifier = Modifier.weight(0.54f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = state.ipAddress,
                    onValueChange = onIpChange,
                    label = { Text("Laptop IP") },
                    placeholder = { Text("192.168.1.100") },
                    singleLine = true,
                    enabled = !state.isConnecting,
                    textStyle = SimWheelType.TelemetryMedium.copy(fontSize = 18.sp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next,
                    ),
                    colors = textFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = state.pin,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() }.take(6)
                        onPinChange(filtered)
                    },
                    label = { Text("6-digit PIN") },
                    singleLine = true,
                    enabled = !state.isConnecting,
                    textStyle = SimWheelType.TelemetryLarge.copy(letterSpacing = 6.sp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { if (canSubmit) onConnectClick() },
                    ),
                    colors = textFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (state.errorMessage != null) {
                    Text(
                        text = state.errorMessage,
                        style = SimWheelType.Caption.copy(fontSize = 14.sp, color = SimWheelColors.TextPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .instrumentSurface(fill = SimWheelColors.Brake)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }

                Button(
                    onClick = onConnectClick,
                    enabled = canSubmit,
                    shape = ControlShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SimWheelColors.Accent,
                        contentColor = SimWheelColors.Background,
                        disabledContainerColor = SimWheelColors.Panel,
                        disabledContentColor = SimWheelColors.TextDim,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    if (state.isConnecting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = SimWheelColors.TextPrimary,
                        )
                    } else {
                        Text(text = "Connect", style = SimWheelType.Button.copy(color = Color.Unspecified))
                    }
                }
            }
        }
    }
}

@Composable
private fun textFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = SimWheelColors.Accent,
    unfocusedBorderColor = SimWheelColors.HairlineStrong,
    focusedLabelColor = SimWheelColors.Accent,
    unfocusedLabelColor = SimWheelColors.TextSecondary,
    cursorColor = SimWheelColors.Accent,
    focusedContainerColor = SimWheelColors.Background,
    unfocusedContainerColor = SimWheelColors.Background,
)
