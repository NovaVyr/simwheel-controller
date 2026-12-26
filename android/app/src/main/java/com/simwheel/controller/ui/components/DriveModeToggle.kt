package com.simwheel.controller.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import com.simwheel.controller.ui.theme.SimWheelColors
import com.simwheel.controller.ui.theme.SimWheelType

/** Lama menahan untuk berpindah mode. 0,5 detik: cukup lama agar tidak tersenggol saat balapan. */
const val DRIVE_MODE_HOLD_MS = 500

/**
 * Toggle mode balap: PURE (HUD minimalis) <-> PRO (telemetri lengkap).
 * Harus DITAHAN 0,5 detik; pita terang mengisi dari kiri sebagai umpan balik, sehingga sentuhan singkat
 * (tersenggol) tidak mengubah apa pun.
 */
@Composable
fun DriveModeToggle(
    isPro: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnToggle by rememberUpdatedState(onToggle)
    var holding by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(holding) {
        if (holding) {
            progress.animateTo(1f, tween(DRIVE_MODE_HOLD_MS, easing = LinearEasing))
        } else {
            progress.snapTo(0f)
        }
    }

    val modeName = if (isPro) "Pro" else "Pure"

    Box(
        modifier = modifier
            .instrumentSurface()
            .semantics { contentDescription = "$modeName mode. Hold for half a second to switch." }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    holding = true
                    var released = false
                    withTimeoutOrNull(DRIVE_MODE_HOLD_MS.toLong()) {
                        waitForUpOrCancellation()
                        released = true
                    }
                    holding = false
                    if (!released) {
                        currentOnToggle()
                        // Tunggu jari diangkat supaya satu tahanan = satu perpindahan
                        waitForUpOrCancellation()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            if (progress.value > 0f) {
                drawRect(
                    color = SimWheelColors.HairlineStrong,
                    topLeft = Offset.Zero,
                    size = Size(size.width * progress.value, size.height),
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            TelemetryText(
                text = modeName,
                style = SimWheelType.TelemetrySmall.copy(lineHeight = 15.sp),
            )
            TelemetryText(
                text = "hold",
                style = SimWheelType.Label.copy(fontSize = 11.sp, lineHeight = 13.sp),
            )
        }
    }
}
