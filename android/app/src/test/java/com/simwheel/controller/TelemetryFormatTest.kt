package com.simwheel.controller

import com.simwheel.controller.ui.components.formatAngle
import com.simwheel.controller.ui.components.formatHz
import com.simwheel.controller.ui.components.formatPercent3
import com.simwheel.controller.ui.components.formatPing
import org.junit.Assert.assertEquals
import org.junit.Test

/** Teks telemetri harus selalu sama lebarnya supaya tidak bergeser saat angka berubah. */
class TelemetryFormatTest {

    /** Pengisi kosong adalah FIGURE SPACE (selebar digit); diganti spasi biasa agar tes mudah dibaca. */
    private fun String.plain() = replace('\u2007', ' ')

    @Test
    fun `percent is always 4 characters`() {
        for (p in listOf(-5, 0, 7, 42, 99, 100, 250)) {
            assertEquals("p=$p", 4, formatPercent3(p).length)
        }
        assertEquals("  0%", formatPercent3(0).plain())
        assertEquals("100%", formatPercent3(100))
        assertEquals("padding harus selebar digit", '\u2007', formatPercent3(0).first())
    }

    @Test
    fun `angle is rounded and never shows negative zero`() {
        assertEquals("\u221217°", formatAngle(-16.6f))
        assertEquals("4°", formatAngle(4.2f))
        assertEquals("0°", formatAngle(-0.3f))
        assertEquals("180°", formatAngle(180f))
    }

    @Test
    fun `hz is always 6 characters`() {
        for (hz in listOf(0, 9, 83, 100)) {
            assertEquals("hz=$hz", 6, formatHz(hz).length)
        }
    }

    @Test
    fun `ping is always 6 characters and unknown is dashes`() {
        for (ms in listOf(-1, 0, 6, 24, 120, 999, 5000)) {
            assertEquals("ms=$ms", 6, formatPing(ms).length)
        }
        assertEquals(" -- ms", formatPing(-1).plain())
        assertEquals("  6 ms", formatPing(6).plain())
    }
}
