package com.simwheel.controller.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simwheel.controller.data.LayoutConfig
import com.simwheel.controller.data.LayoutElementId
import com.simwheel.controller.data.LayoutItem
import com.simwheel.controller.data.LayoutMath
import com.simwheel.controller.data.LayoutPreset
import com.simwheel.controller.data.LayoutRect
import com.simwheel.controller.ui.theme.PanelShape
import com.simwheel.controller.ui.theme.SimWheelColors
import com.simwheel.controller.ui.theme.SimWheelType

/**
 * Grid snap-to-grid 40 x 40 (langkah 2.5%) yang ditampilkan saat mode edit.
 * Garis tiap 10% lebih tegas + garis tengah terang sebagai sumbu simetri.
 */
@Composable
fun LayoutGridOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val divisions = LayoutMath.GRID_DIVISIONS
        for (i in 1 until divisions) {
            val major = i % 4 == 0
            val color = if (major) {
                SimWheelColors.HairlineStrong.copy(alpha = 0.45f)
            } else {
                SimWheelColors.Hairline.copy(alpha = 0.55f)
            }
            val x = size.width * i / divisions
            val y = size.height * i / divisions
            drawLine(color, Offset(x, 0f), Offset(x, size.height), 1f)
            drawLine(color, Offset(0f, y), Offset(size.width, y), 1f)
        }
        val guide = SimWheelColors.Accent.copy(alpha = 0.30f)
        drawLine(guide, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), 1f)
        drawLine(guide, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 1f)
    }
}

/**
 * Bingkai edit untuk satu elemen:
 * - tarik di mana saja di dalam elemen = pindah (snap grid),
 * - tarik kotak kanan-bawah = ubah ukuran (snap grid).
 *
 * Bingkai digambar DI ATAS isi kontrol, jadi tidak ada sentuhan yang tembus ke pedal/tombol
 * selama mode edit. Saat mode balapan, bingkai ini tidak ada sehingga PointerId masing-masing
 * kontrol kembali sepenuhnya independen.
 */
@Composable
fun LayoutEditFrame(
    item: LayoutItem,
    arenaWidthPx: Float,
    arenaHeightPx: Float,
    onRectChange: (LayoutRect) -> Unit,
    onCommit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentRect by rememberUpdatedState(item.rect)
    val currentOnRectChange by rememberUpdatedState(onRectChange)
    val currentOnCommit by rememberUpdatedState(onCommit)
    val minWidth = item.id.minWidth
    val minHeight = item.id.minHeight
    var isDragging by remember { mutableStateOf(false) }
    var isResizing by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .border(
                if (isDragging || isResizing) 2.dp else 1.dp,
                if (isDragging || isResizing) SimWheelColors.Accent else SimWheelColors.HairlineStrong,
                PanelShape,
            )
            .pointerInput(item.id, arenaWidthPx, arenaHeightPx) {
                awaitPointerEventScope {
                    val handlePx = RESIZE_HANDLE_SIZE.toPx()
                    var activePointerId: PointerId? = null
                    var startX = 0f
                    var startY = 0f
                    var startRect: LayoutRect? = null
                    var resizing = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val changes = event.changes

                        if (activePointerId == null) {
                            for (i in 0 until changes.size) {
                                val c = changes[i]
                                if (c.pressed && !c.previousPressed && !c.isConsumed) {
                                    val handleAreaAvailable =
                                        size.width > handlePx * 1.2f && size.height > handlePx * 1.2f
                                    resizing = handleAreaAvailable &&
                                        c.position.x >= size.width - handlePx &&
                                        c.position.y >= size.height - handlePx
                                    activePointerId = c.id
                                    startX = c.position.x
                                    startY = c.position.y
                                    startRect = currentRect
                                    isDragging = !resizing
                                    isResizing = resizing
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
                                        isDragging = false
                                        isResizing = false
                                        c.consume()
                                        currentOnCommit()
                                    } else if (!c.isConsumed) {
                                        val base = startRect
                                        if (base != null) {
                                            if (resizing) {
                                                // Top-left tetap, jadi posisi lokal relatif terhadapnya stabil.
                                                currentOnRectChange(
                                                    LayoutMath.resize(
                                                        start = base,
                                                        dw = (c.position.x - startX) / arenaWidthPx,
                                                        dh = (c.position.y - startY) / arenaHeightPx,
                                                        minWidth = minWidth,
                                                        minHeight = minHeight,
                                                    )
                                                )
                                            } else {
                                                // Elemen ikut bergeser saat drag; posisi lokal jari berubah karena node
                                                // bergerak. Pakai koordinat arena (posisi elemen + posisi lokal) supaya
                                                // elemen tetap menempel tepat di jari.
                                                val fingerArenaX = currentRect.x * arenaWidthPx + c.position.x
                                                val fingerArenaY = currentRect.y * arenaHeightPx + c.position.y
                                                val startArenaX = base.x * arenaWidthPx + startX
                                                val startArenaY = base.y * arenaHeightPx + startY
                                                currentOnRectChange(
                                                    LayoutMath.move(
                                                        start = base,
                                                        dx = (fingerArenaX - startArenaX) / arenaWidthPx,
                                                        dy = (fingerArenaY - startArenaY) / arenaHeightPx,
                                                        minWidth = minWidth,
                                                        minHeight = minHeight,
                                                    )
                                                )
                                            }
                                        }
                                        c.consume()
                                    }
                                    break
                                }
                            }
                        }
                    }
                }
            },
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .background(SimWheelColors.PanelRaised.copy(alpha = 0.92f))
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TelemetryText(
                text = item.id.displayLabel,
                style = SimWheelType.TelemetrySmall.copy(fontSize = 12.sp),
            )
        }

        ResizeHandle(
            item = item,
            isActive = isResizing,
            modifier = Modifier.align(Alignment.BottomEnd),
        )
    }
}

private val RESIZE_HANDLE_SIZE = 24.dp

@Composable
private fun ResizeHandle(
    item: LayoutItem,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(RESIZE_HANDLE_SIZE)
            .instrumentSurface(
                fill = if (isActive) SimWheelColors.HairlineStrong else SimWheelColors.PanelRaised,
                borderColor = SimWheelColors.HairlineStrong,
            )
            .semantics {
                contentDescription = "Resize ${item.id.displayLabel}"
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 1.5.dp.toPx()
            val color = SimWheelColors.Accent
            drawLine(
                color,
                Offset(size.width * 0.30f, size.height * 0.80f),
                Offset(size.width * 0.80f, size.height * 0.30f),
                stroke,
            )
            drawLine(
                color,
                Offset(size.width * 0.55f, size.height * 0.80f),
                Offset(size.width * 0.80f, size.height * 0.55f),
                stroke,
            )
        }
    }
}

/**
 * Toolbar mode edit. Sengaja bisa dilipat (Hide options): saat terbuka panel menutupi elemen di tepi
 * bawah layar; lipat panel untuk menjangkau handle resize pedal.
 */
@Composable
fun LayoutEditorBar(
    layout: LayoutConfig,
    onPresetChange: (LayoutPreset) -> Unit,
    onVisibilityToggle: (LayoutElementId) -> Unit,
    onReset: () -> Unit,
    onGyroRightStickChange: (Boolean) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(true) }

    Column(
        modifier = modifier
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .instrumentSurface(
                fill = SimWheelColors.PanelRaised,
                borderColor = SimWheelColors.HairlineStrong,
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TelemetryText(text = "Edit layout", style = SimWheelType.TelemetryMedium)
            TelemetryText(text = layout.preset.label, style = SimWheelType.Label)
            ToolbarButton(label = "Reset", onClick = onReset)
            ToolbarButton(
                label = if (expanded) "Hide options" else "Options",
                onClick = { expanded = !expanded },
            )
            ToolbarButton(
                label = "Done",
                onClick = onDone,
                filled = true,
            )
        }

        if (expanded) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (preset in LayoutPreset.entries) {
                    InstrumentChip(
                        label = preset.label,
                        selected = layout.preset == preset,
                        onClick = { onPresetChange(preset) },
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                TelemetryText(text = "Show", style = SimWheelType.Label)
                for (id in LayoutElementId.entries) {
                    if (id.optional) {
                        InstrumentChip(
                            label = id.displayLabel,
                            selected = layout.isVisible(id),
                            onClick = { onVisibilityToggle(id) },
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                TelemetryText(
                    text = "Gyro moves camera",
                    style = SimWheelType.Label,
                )
                InstrumentSwitch(
                    checked = layout.gyroRightStick,
                    onCheckedChange = onGyroRightStickChange,
                    label = "Gyro moves camera",
                )
                Spacer(modifier = Modifier.width(10.dp))
                TelemetryText(
                    text = "Drag to move. Drag the bottom-right corner to resize.",
                    style = SimWheelType.Caption,
                )
            }
        }
    }
}

@Composable
private fun ToolbarButton(
    label: String,
    onClick: () -> Unit,
    filled: Boolean = false,
) {
    Box(
        modifier = Modifier
            .instrumentSurface(
                fill = if (filled) SimWheelColors.Accent else SimWheelColors.Hairline,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        TelemetryText(
            text = label,
            style = SimWheelType.TelemetrySmall,
            color = if (filled) SimWheelColors.Background else SimWheelColors.TextPrimary,
        )
    }
}

@Composable
private fun InstrumentChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .instrumentSurface(
                fill = if (selected) SimWheelColors.Accent else SimWheelColors.Hairline,
            )
            .selectable(selected = selected, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        TelemetryText(
            text = label,
            style = SimWheelType.TelemetrySmall,
            color = if (selected) SimWheelColors.Background else SimWheelColors.TextPrimary,
        )
    }
}
