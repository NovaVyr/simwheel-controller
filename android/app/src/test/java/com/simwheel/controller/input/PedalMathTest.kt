package com.simwheel.controller.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PedalMathTest {

    private val eps = 1e-4f

    @Test
    fun `raw fraction is 0 at bottom 1 at top and above 1 over the bezel`() {
        assertEquals(0f, PedalMath.rawFraction(300f, 300f), eps)
        assertEquals(1f, PedalMath.rawFraction(0f, 300f), eps)
        assertTrue(PedalMath.rawFraction(-40f, 300f) > 1f)
        assertTrue(PedalMath.rawFraction(340f, 300f) < 0f)
    }

    @Test
    fun `100 percent is reached at 82 percent of track height`() {
        assertEquals(0f, PedalMath.linearValue(0f), eps)
        assertEquals(0.5f, PedalMath.linearValue(0.41f), eps)
        assertEquals(1f, PedalMath.linearValue(0.82f), eps)
        assertEquals(1f, PedalMath.linearValue(1.30f), eps)
        assertEquals(0f, PedalMath.linearValue(-0.2f), eps)
    }

    @Test
    fun `edge lock engages past the line and holds up to the bezel`() {
        val lock = PedalEdgeLock()
        assertEquals(0.5f, lock.update(0.41f), eps)
        assertFalse(lock.locked)
        assertEquals(1f, lock.update(0.83f), eps)
        assertTrue(lock.locked)
        // jari naik terus melewati track sampai bezel atas: tetap 100%, tidak jatuh
        assertEquals(1f, lock.update(1.05f), eps)
        assertEquals(1f, lock.update(1.40f), eps)
    }

    @Test
    fun `edge lock has hysteresis band between 76 and 82 percent`() {
        val lock = PedalEdgeLock()
        lock.update(0.90f)
        assertEquals(1f, lock.update(0.80f), eps)   // di antara 76% dan 82%: masih terkunci
        assertEquals(1f, lock.update(0.77f), eps)
        assertTrue(lock.locked)
        // turun di bawah 76%: lepas, nilai kembali linear
        assertEquals(0.75f / 0.82f, lock.update(0.75f), eps)
        assertFalse(lock.locked)
        // setelah lepas, naik lagi di bawah 82% belum mengunci
        assertEquals(0.81f / 0.82f, lock.update(0.81f), eps)
        assertFalse(lock.locked)
        assertEquals(1f, lock.update(0.82f), eps)
        assertTrue(lock.locked)
    }

    @Test
    fun `finger that starts above the line locks immediately and reset releases`() {
        val lock = PedalEdgeLock()
        assertEquals(1f, lock.update(1.30f), eps)
        assertTrue(lock.locked)
        lock.reset()
        assertFalse(lock.locked)
        assertEquals(0.5f, lock.update(0.41f), eps)
    }

    @Test
    fun `level detector fires once per upward crossing`() {
        val d = PedalLevelDetector()
        assertEquals(0, d.update(0.10f))
        assertEquals(1, d.update(0.26f))
        assertEquals(0, d.update(0.30f))     // masih level 1
        assertEquals(2, d.update(0.51f))
        assertEquals(3, d.update(0.76f))
        assertEquals(4, d.update(1.00f))
        assertEquals(0, d.update(1.00f))     // sudah di level 4, tidak ulang
    }

    @Test
    fun `level detector has hysteresis so jitter at a threshold does not retrigger`() {
        val d = PedalLevelDetector()
        assertEquals(2, d.update(0.52f))     // loncat 0 -> 52%: hanya level tertinggi (2) yang dilaporkan
        // jari bergetar di sekitar 50%
        assertEquals(0, d.update(0.49f))     // turun sedikit, di atas 46%: tetap level 2
        assertEquals(0, d.update(0.51f))     // naik lagi: TIDAK memicu ulang
        assertEquals(0, d.update(0.45f))     // turun di bawah 46%: turun ke level 1 (tanpa getar)
        assertEquals(2, d.update(0.51f))     // naik lagi melewati 50%: memicu
    }

    @Test
    fun `level detector reports only the highest level on a big jump and thud re-arms after unlock`() {
        val d = PedalLevelDetector()
        assertEquals(3, d.update(0.80f))
        assertEquals(4, d.update(1.00f))
        // edge-lock lepas: nilai jatuh ke ~0.927 -> level 3 (tanpa getar)
        assertEquals(0, d.update(0.75f / 0.82f))
        assertEquals(4, d.update(1.00f))     // kunci lagi -> thud lagi
    }
}
