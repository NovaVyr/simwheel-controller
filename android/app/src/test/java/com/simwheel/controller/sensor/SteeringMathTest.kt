package com.simwheel.controller.sensor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class SteeringMathTest {

    private val eps = 1e-4f

    private fun deg(d: Int): Float = (d * PI / 180.0).toFloat()

    /**
     * Vektor "atas dunia" dalam koordinat perangkat jika HP diputar searah jarum jam sebesar theta
     * dari pose netral.
     *  - Landscape biasa : netral up = (+1, 0)  -> up = ( cos t,  sin t)
     *  - Landscape Flip  : netral up = (-1, 0)  -> up = (-cos t, -sin t)
     * (diturunkan dari rotasi sumbu Z perangkat; lihat penjelasan di SteeringMath)
     */
    private fun upNormal(theta: Float) = floatArrayOf(cos(theta), sin(theta))
    private fun upFlipped(theta: Float) = floatArrayOf(-cos(theta), -sin(theta))

    private fun steer(up: FloatArray, center: FloatArray): Float =
        SteeringMath.deltaFromCenter(
            SteeringMath.planarAngle(up[0], up[1]),
            SteeringMath.planarAngle(center[0], center[1]),
        )

    @Test
    fun `clockwise turn is positive in normal landscape`() {
        val center = upNormal(0f)
        assertEquals(deg(30), steer(upNormal(deg(30)), center), eps)
        assertEquals(-deg(30), steer(upNormal(-deg(30)), center), eps)
    }

    @Test
    fun `flip 180 gives the same steering sign and value`() {
        val center = upFlipped(0f)
        assertEquals(deg(30), steer(upFlipped(deg(30)), center), eps)
        assertEquals(-deg(30), steer(upFlipped(-deg(30)), center), eps)
    }

    @Test
    fun `angle stays continuous and monotonic through 90 degrees and beyond`() {
        for (center in listOf(upNormal(0f), upFlipped(0f))) {
            var previous = -1f
            for (d in 0..170) {
                val theta = deg(d)
                val up = if (center[0] > 0f) upNormal(theta) else upFlipped(theta)
                val value = steer(up, center)
                assertEquals("d=$d", theta, value, eps)
                assertTrue("harus naik terus pada d=$d", value > previous)
                previous = value
            }
        }
    }

    @Test
    fun `wrapPi keeps angles inside minus pi to pi`() {
        assertEquals(deg(10), SteeringMath.wrapPi(deg(370)), eps)
        assertEquals(-deg(10), SteeringMath.wrapPi(-deg(370)), eps)
        assertEquals(-deg(170), SteeringMath.wrapPi(deg(190)), eps)
        assertEquals(deg(170), SteeringMath.wrapPi(-deg(190)), eps)
    }

    @Test
    fun `nearly flat phone is rejected as unreliable`() {
        assertFalse(SteeringMath.isOrientationReliable(0.05f, 0.05f))
        assertTrue(SteeringMath.isOrientationReliable(0.9f, 0.1f))
    }

    @Test
    fun `shape applies sensitivity and clamps to full lock`() {
        // 22.5 derajat = setengah lock pada sensitivitas 1.0x
        assertEquals(0.5f, SteeringMath.shape(deg(45) / 2f, 1f, 0f), eps)
        // melewati 45 derajat tetap 1.0 (tidak berbalik)
        assertEquals(1f, SteeringMath.shape(deg(100), 1f, 0f), eps)
        assertEquals(-1f, SteeringMath.shape(-deg(100), 1f, 0f), eps)
        // sensitivitas 2.0x: 22.5 derajat sudah full lock
        assertEquals(1f, SteeringMath.shape(deg(45) / 2f, 2f, 0f), eps)
    }

    @Test
    fun `shape deadzone is silent inside and continuous outside`() {
        assertEquals(0f, SteeringMath.shape(deg(1), 1f, 10f), eps)   // 1 derajat = 2.2%, di dalam deadzone 10%
        // tepat di tepi deadzone -> 0, di lock penuh -> 1
        assertEquals(0f, SteeringMath.shape(SteeringMath.FULL_LOCK_RAD * 0.10f, 1f, 10f), eps)
        assertEquals(1f, SteeringMath.shape(SteeringMath.FULL_LOCK_RAD, 1f, 10f), eps)
        // titik tengah antara tepi deadzone (10%) dan lock penuh (100%) = 55% raw -> 0.5 setelah diskalakan
        assertEquals(0.5f, SteeringMath.shape(SteeringMath.FULL_LOCK_RAD * 0.55f, 1f, 10f), eps)
    }
}
