package com.simwheel.controller.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.simwheel.controller.input.PedalEdgeLock
import com.simwheel.controller.input.PedalLevelDetector
import com.simwheel.controller.input.PedalMath
import com.simwheel.controller.ui.theme.PanelShape
import com.simwheel.controller.ui.theme.SimWheelColors
import com.simwheel.controller.ui.theme.SimWheelType
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Slider pedal vertikal multi-touch (0.0f..1.0f), PointerId independen (trail braking: gas + rem bersamaan),
 * spring-return ke 0.0f saat jari diangkat.
 *
 * Ergonomi anti-slip bezel (matematikanya ada di input/PedalMath.kt dan diuji unit test):
 *  - 100% tercapai pada 82% tinggi track, ditandai satu garis. 18% teratas = zona overtravel.
 *  - Sticky Edge-Lock (histeresis): sekali melewati garis 82%, nilai TETAP 100% selama jari masih menempel,
 *    sampai ke ujung bezel atas; baru lepas jika jari turun di bawah 76%. Jari diangkat = langsung lepas.
 *    Selama terkunci seluruh pedal terisi warna.
 * showReadout=false (mode Pure Cockpit) menyembunyikan angka persentase; isi dan garis MAX tetap tampil.
 *  - Haptic bertingkat di 25% / 50% / 75% dan thud kuat di 100% lewat [onLevelReached] (level 1..4).
 * Inset dari tepi layar diatur oleh pemanggil (padding di CockpitScreen).
 */
@Composable
fun VerticalPedalSlider(
    label: String,
    value: Float,
    accentColor: Color,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onLevelReached: (Int) -> Unit = {},
    showReadout: Boolean = true,
) {
    val clamped = value.coerceIn(0f, 1f)
    val percent = (clamped * 100f).roundToInt()

    val currentValue by rememberUpdatedState(clamped)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnLevelReached by rememberUpdatedState(onLevelReached)
    val scope = rememberCoroutineScope()
    val springAnim = remember { Animatable(0f) }
    var springJob by remember { mutableStateOf<Job?>(null) }
    var isEdgeLocked by remember { mutableStateOf(false) }

    // Dibuat sekali, dipakai ulang di loop sentuh (tanpa alokasi)
    val edgeLock = remember { PedalEdgeLock() }
    val levelDetector = remember { PedalLevelDetector() }

    BoxWithConstraints(
        modifier = modifier
            .semantics {
                contentDescription = "$label pedal"
                stateDescription = "$percent percent"
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    var activePointerId: PointerId? = null
                    while (true) {
                        val event = awaitPointerEvent()
                        val changes = event.changes
                        val heightPx = size.height.coerceAtLeast(1).toFloat()

                        if (activePointerId == null) {
                            for (i in 0 until changes.size) {
                                val c = changes[i]
                                if (c.pressed && !c.previousPressed) {
                                    activePointerId = c.id
                                    springJob?.cancel()
                                    edgeLock.reset()
                                    levelDetector.reset()
                                    val v = edgeLock.update(PedalMath.rawFraction(c.position.y, heightPx))
                                    if (edgeLock.locked != isEdgeLocked) isEdgeLocked = edgeLock.locked
                                    val reached = levelDetector.update(v)
                                    c.consume()
                                    currentOnValueChange(v)
                                    if (reached > 0) currentOnLevelReached(reached)
                                    break
                                }
                            }
                        } else {
                            for (i in 0 until changes.size) {
                                val c = changes[i]
                                if (c.id == activePointerId) {
                                    if (!c.pressed) {
                                        // Jari diangkat: kunci lepas, pedal langsung kembali ke 0 (spring)
                                        activePointerId = null
                                        isEdgeLocked = false
                                        edgeLock.reset()
                                        levelDetector.reset()
                                        c.consume()
                                        val startVal = currentValue
                                        springJob?.cancel()
                                        springJob = scope.launch {
                                            springAnim.snapTo(startVal)
                                            springAnim.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessMedium,
                                                ),
                                            ) {
                                                currentOnValueChange(this.value)
                                            }
                                        }
                                    } else {
                                        // Posisi bisa di luar batas (jari di atas bezel): tetap dipakai, tidak jatuh ke 0
                                        val v = edgeLock.update(PedalMath.rawFraction(c.position.y, heightPx))
                                        if (edgeLock.locked != isEdgeLocked) isEdgeLocked = edgeLock.locked
                                        val reached = levelDetector.update(v)
                                        c.consume()
                                        currentOnValueChange(v)
                                        if (reached > 0) currentOnLevelReached(reached)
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
        // Pedal sempit (preset Rally/Casual): angka mengecil supaya "100%" tetap muat
        val readoutSize = with(LocalDensity.current) { ((maxWidth - 8.dp) / 2.7f).coerceAtMost(36.dp).toSp() }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxLineY = size.height * (1f - PedalMath.MAX_AT_FRACTION)   // garis 100%
            val fillTop = if (isEdgeLocked) 0f else size.height - (size.height - maxLineY) * clamped

            drawRect(accentColor, Offset(0f, fillTop), Size(size.width, size.height - fillTop))
            drawRect(
                color = if (isEdgeLocked) SimWheelColors.TextPrimary else SimWheelColors.HairlineStrong,
                topLeft = Offset(0f, maxLineY - 1.dp.toPx()),
                size = Size(size.width, 2.dp.toPx()),
            )
        }

        if (showReadout) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(1f - PedalMath.MAX_AT_FRACTION),
                contentAlignment = Alignment.Center,
            ) {
                TelemetryText(
                    text = formatPercent3(percent),
                    style = SimWheelType.TelemetryHero.copy(fontSize = readoutSize),
                )
            }
        }
        TelemetryText(
            text = label,
            style = SimWheelType.TelemetryMedium,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
        )
    }
}
