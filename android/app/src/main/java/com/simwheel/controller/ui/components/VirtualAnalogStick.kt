package com.simwheel.controller.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.simwheel.controller.ui.theme.PanelShape
import com.simwheel.controller.ui.theme.SimWheelColors
import com.simwheel.controller.ui.theme.SimWheelType
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Stick analog virtual untuk preset Casual Gamepad.
 *
 * - Satu jari "dimiliki" stick sampai diangkat (PointerId independen), jadi tetap bisa dipakai
 *   bersamaan dengan pedal/paddle/tombol lain.
 * - Nilai keluaran x,y = -1.0f..1.0f, y positif = ke atas. Saat dilepas langsung (0,0).
 *
 * Pemetaan ke protokol dilakukan di ViewModel: X -> Right Stick X (kamera),
 * Y -> Left Stick Y (maju/mundur).
 */
@Composable
fun VirtualAnalogStick(
    x: Float,
    y: Float,
    onValueChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
    onTouchActiveChange: (Boolean) -> Unit = {},
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnTouchActiveChange by rememberUpdatedState(onTouchActiveChange)
    var isTouched by remember { mutableStateOf(false) }

    // Kalau elemen stick dihapus/disembunyikan saat jari masih menempel, event "lepas" tidak
    // pernah datang. Netralkan saat dispose supaya sumbu stick tidak nyangkut di PC.
    DisposableEffect(Unit) {
        onDispose {
            currentOnTouchActiveChange(false)
            currentOnValueChange(0f, 0f)
        }
    }

    val knobX = x.coerceIn(-1f, 1f)
    val knobY = y.coerceIn(-1f, 1f)

    Box(
        modifier = modifier
            .semantics {
                contentDescription = "Virtual analog stick"
                stateDescription = "X ${(knobX * 100).roundToInt()} percent, Y ${(knobY * 100).roundToInt()} percent"
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    var activePointerId: PointerId? = null
                    while (true) {
                        val event = awaitPointerEvent()
                        val changes = event.changes
                        val widthPx = size.width.coerceAtLeast(1).toFloat()
                        val heightPx = size.height.coerceAtLeast(1).toFloat()

                        if (activePointerId == null) {
                            for (i in 0 until changes.size) {
                                val c = changes[i]
                                if (c.pressed && !c.previousPressed) {
                                    activePointerId = c.id
                                    isTouched = true
                                    currentOnTouchActiveChange(true)
                                    applyStick(c.position.x, c.position.y, widthPx, heightPx, currentOnValueChange)
                                    c.consume()
                                    break
                                }
                            }
                        } else {
                            for (i in 0 until changes.size) {
                                val c = changes[i]
                                if (c.id == activePointerId) {
                                    if (!c.pressed) {
                                        activePointerId = null
                                        isTouched = false
                                        c.consume()
                                        currentOnValueChange(0f, 0f)
                                        currentOnTouchActiveChange(false)
                                    } else {
                                        applyStick(c.position.x, c.position.y, widthPx, heightPx, currentOnValueChange)
                                        c.consume()
                                    }
                                    break
                                }
                            }
                        }
                    }
                }
            }
            .instrumentSurface(shape = PanelShape),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val radius = min(size.width, size.height) * 0.20f

            drawLine(SimWheelColors.Hairline, Offset(0f, cy), Offset(size.width, cy), 1.dp.toPx())
            drawLine(SimWheelColors.Hairline, Offset(cx, 0f), Offset(cx, size.height), 1.dp.toPx())
            // Knob mengikuti nilai x/y dengan sisa ruang di tepi
            drawCircle(
                color = if (isTouched) SimWheelColors.Accent else SimWheelColors.HairlineStrong,
                radius = radius,
                center = Offset(cx + knobX * (cx - radius), cy - knobY * (cy - radius)),
            )
        }

        TelemetryText(
            text = "Stick",
            style = SimWheelType.Label,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 12.dp, top = 8.dp),
        )
    }
}

/**
 * Konversi posisi jari ke nilai -1..1 dengan pembatas lingkaran (tanpa alokasi).
 * y dibalik supaya "atas" = positif sesuai sumbu stick Xbox.
 */
private fun applyStick(
    positionX: Float,
    positionY: Float,
    widthPx: Float,
    heightPx: Float,
    onValueChange: (Float, Float) -> Unit,
) {
    val cx = widthPx * 0.5f
    val cy = heightPx * 0.5f
    var nx = (positionX - cx) / (cx.coerceAtLeast(1f))
    var ny = -((positionY - cy) / (cy.coerceAtLeast(1f)))
    nx = nx.coerceIn(-1f, 1f)
    ny = ny.coerceIn(-1f, 1f)
    val length = sqrt(nx * nx + ny * ny)
    if (length > 1f) {
        nx /= length
        ny /= length
    }
    onValueChange(nx, ny)
}
