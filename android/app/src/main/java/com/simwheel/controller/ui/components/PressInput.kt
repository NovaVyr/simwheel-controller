package com.simwheel.controller.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Deteksi tekan multi-touch untuk SATU kontrol, dengan PointerId independen (aturan AGENTS.md no. 4):
 * satu jari "dimiliki" kontrol ini dari awal sampai angkat, jari lain di kontrol lain tidak saling ganggu,
 * sehingga tombol bisa ditahan sambil menarik pedal (trail braking, shift sambil gas).
 *
 * Tidak ada alokasi di dalam loop sentuh.
 *
 * @param onPressedChange dipanggil true saat ditekan, false saat dilepas (ke ViewModel / protokol).
 * @param onLocalPressedChange untuk state visual lokal kontrol (mis. warna saat ditekan).
 */
@Composable
fun Modifier.multiTouchPress(
    onPressedChange: (Boolean) -> Unit,
    onLocalPressedChange: (Boolean) -> Unit = {},
): Modifier {
    val currentOnPressedChange by rememberUpdatedState(onPressedChange)
    val currentOnLocalPressedChange by rememberUpdatedState(onLocalPressedChange)

    return this.pointerInput(Unit) {
        awaitPointerEventScope {
            var activePointerId: PointerId? = null
            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val changes = event.changes
                    if (activePointerId == null) {
                        for (i in 0 until changes.size) {
                            val c = changes[i]
                            if (c.pressed && !c.previousPressed) {
                                activePointerId = c.id
                                currentOnLocalPressedChange(true)
                                c.consume()
                                currentOnPressedChange(true)
                                break
                            }
                        }
                    } else {
                        for (i in 0 until changes.size) {
                            val c = changes[i]
                            if (c.id == activePointerId) {
                                if (!c.pressed) {
                                    activePointerId = null
                                    currentOnLocalPressedChange(false)
                                    c.consume()
                                    currentOnPressedChange(false)
                                } else {
                                    c.consume()
                                }
                                break
                            }
                        }
                    }
                }
            } finally {
                // Kontrol hilang dari layar saat masih ditekan (mis. DRS ditahan lalu pindah ke mode Pure):
                // event "lepas" tidak pernah datang, jadi lepaskan di sini agar tombol tidak nyangkut di PC.
                if (activePointerId != null) {
                    currentOnLocalPressedChange(false)
                    currentOnPressedChange(false)
                }
            }
        }
    }
}
