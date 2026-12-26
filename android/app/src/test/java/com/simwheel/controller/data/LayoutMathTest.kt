package com.simwheel.controller.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutMathTest {

    private val eps = 1e-5f

    @Test
    fun `snap rounds to 2_5 percent grid and clamps`() {
        assertEquals(0.05f, LayoutMath.snap(0.061f), eps)
        assertEquals(0.075f, LayoutMath.snap(0.07f), eps)
        assertEquals(0.5f, LayoutMath.snap(0.5f), eps)
        assertEquals(0f, LayoutMath.snap(-0.2f), eps)
        assertEquals(1f, LayoutMath.snap(1.4f), eps)
    }

    @Test
    fun `move snaps position and never leaves the arena`() {
        val start = LayoutRect(x = 0.5f, y = 0.5f, width = 0.2f, height = 0.2f)
        val moved = LayoutMath.move(start, dx = 0.11f, dy = -0.09f, minWidth = 0.05f, minHeight = 0.05f)
        assertEquals(0.6f, moved.x, eps)
        assertEquals(0.4f, moved.y, eps)
        assertEquals(0.2f, moved.width, eps)
        assertEquals(0.2f, moved.height, eps)

        val clamped = LayoutMath.move(
            LayoutRect(0.8f, 0.8f, 0.2f, 0.2f),
            dx = 1f,
            dy = 1f,
            minWidth = 0.05f,
            minHeight = 0.05f,
        )
        assertEquals(0.8f, clamped.x, eps)
        assertEquals(0.8f, clamped.y, eps)
    }

    @Test
    fun `resize snaps, respects minimum size and arena edge`() {
        val bigger = LayoutMath.resize(
            LayoutRect(0.1f, 0.1f, 0.2f, 0.2f),
            dw = 0.5f,
            dh = 0.5f,
            minWidth = 0.05f,
            minHeight = 0.05f,
        )
        assertEquals(0.7f, bigger.width, eps)
        assertEquals(0.7f, bigger.height, eps)
        assertEquals(0.1f, bigger.x, eps)
        assertEquals(0.1f, bigger.y, eps)

        val smaller = LayoutMath.resize(
            LayoutRect(0.1f, 0.1f, 0.2f, 0.2f),
            dw = -1f,
            dh = -1f,
            minWidth = 0.10f,
            minHeight = 0.12f,
        )
        assertEquals(0.10f, smaller.width, eps)
        assertEquals(0.12f, smaller.height, eps)

        val atEdge = LayoutMath.resize(
            LayoutRect(0.5f, 0.5f, 0.4f, 0.4f),
            dw = 1f,
            dh = 1f,
            minWidth = 0.05f,
            minHeight = 0.05f,
        )
        assertEquals(0.5f, atEdge.width, eps)
        assertEquals(0.5f, atEdge.height, eps)
    }

    @Test
    fun `normalize keeps rect inside the arena`() {
        val rect = LayoutMath.normalize(
            LayoutRect(-1f, 2f, 9f, 0f),
            minWidth = 0.10f,
            minHeight = 0.20f,
        )
        assertEquals(1f, rect.width, eps)
        assertEquals(0.20f, rect.height, eps)
        assertEquals(0f, rect.x, eps)
        assertEquals(0.80f, rect.y, eps)
    }

    @Test
    fun `all presets contain every element inside the arena`() {
        for (preset in LayoutPreset.entries) {
            val config = LayoutPresets.create(preset)
            assertEquals(LayoutElementId.entries.size, config.items.size)
            for (id in LayoutElementId.entries) {
                val item = config.item(id)
                assertTrue("preset $preset kehilangan $id", item != null)
                val rect = item!!.rect
                assertTrue("$preset/$id x", rect.x >= 0f && rect.right <= 1f + eps)
                assertTrue("$preset/$id y", rect.y >= 0f && rect.bottom <= 1f + eps)
                assertTrue("$preset/$id min width", rect.width >= id.minWidth - eps)
                assertTrue("$preset/$id min height", rect.height >= id.minHeight - eps)
                if (!id.optional) {
                    assertTrue("$preset/$id inti harus terlihat", item.visible)
                }
            }
        }
    }

    @Test
    fun `gt preset is mirror symmetric`() {
        val gt = LayoutPresets.gt()
        val brake = gt.item(LayoutElementId.BRAKE)!!.rect
        val gas = gt.item(LayoutElementId.GAS)!!.rect
        assertEquals(0f, brake.x, eps)
        assertEquals(1f, gas.right, eps)
        assertEquals(brake.width, gas.width, eps)

        val down = gt.item(LayoutElementId.PADDLE_DOWN)!!.rect
        val up = gt.item(LayoutElementId.PADDLE_UP)!!.rect
        assertEquals(1f, down.x + up.right, eps)
        assertEquals(down.width, up.width, eps)

        val leftSteer = gt.item(LayoutElementId.STEER_LEFT)!!.rect
        val rightSteer = gt.item(LayoutElementId.STEER_RIGHT)!!.rect
        assertEquals(1f, leftSteer.x + rightSteer.right, eps)
        assertEquals(leftSteer.width, rightSteer.width, eps)
    }

    @Test
    fun `only optional elements can be toggled`() {
        val gt = LayoutPresets.gt()
        assertFalse(gt.isVisible(LayoutElementId.STICK))

        val withStick = gt.toggleVisibility(LayoutElementId.STICK)
        assertTrue(withStick.isVisible(LayoutElementId.STICK))

        val withDrs = gt.toggleVisibility(LayoutElementId.DRS)
        assertFalse(withDrs.isVisible(LayoutElementId.DRS))

        val withBrake = gt.toggleVisibility(LayoutElementId.BRAKE)
        assertTrue(withBrake.isVisible(LayoutElementId.BRAKE))
    }

    @Test
    fun `visible elements do not overlap in any preset`() {
        for (preset in LayoutPreset.entries) {
            val visible = LayoutPresets.create(preset).items.filter { it.visible }
            for (i in visible.indices) {
                for (j in i + 1 until visible.size) {
                    val a = visible[i]
                    val b = visible[j]
                    val overlapX = minOf(a.rect.right, b.rect.right) - maxOf(a.rect.x, b.rect.x)
                    val overlapY = minOf(a.rect.bottom, b.rect.bottom) - maxOf(a.rect.y, b.rect.y)
                    assertTrue(
                        "preset $preset: ${a.id} dan ${b.id} saling menimpa",
                        overlapX <= eps || overlapY <= eps,
                    )
                }
            }
        }
    }

    @Test
    fun `steering panel takes over hidden steer buttons only when the space is free`() {
        for (preset in LayoutPreset.entries) {
            val layout = LayoutPresets.create(preset)
            val steerBottom = layout.item(LayoutElementId.STEER_LEFT)!!.rect.bottom
            assertEquals("$preset", steerBottom, LayoutMath.steeringRectInGyro(layout).bottom, eps)
        }

        val gt = LayoutPresets.gt()
        val bar = gt.item(LayoutElementId.STEERING)!!.rect
        assertEquals(bar, LayoutMath.steeringRectInGyro(gt.toggleVisibility(LayoutElementId.HANDBRAKE)))

        // Tombol belok sudah dipindah jauh oleh pengguna: panel setir tidak ikut berubah
        val moved = gt.withRect(LayoutElementId.STEER_LEFT, LayoutRect(0.30f, 0.80f, 0.195f, 0.10f))
            .withRect(LayoutElementId.STEER_RIGHT, LayoutRect(0.505f, 0.80f, 0.195f, 0.10f))
        assertEquals(bar, LayoutMath.steeringRectInGyro(moved))
    }

    @Test
    fun `withRect only replaces the requested element`() {
        val gt = LayoutPresets.gt()
        val newRect = LayoutRect(0.1f, 0.2f, 0.3f, 0.4f)
        val updated = gt.withRect(LayoutElementId.PAUSE, newRect)
        assertEquals(newRect, updated.item(LayoutElementId.PAUSE)!!.rect)
        assertEquals(gt.item(LayoutElementId.DRS)!!.rect, updated.item(LayoutElementId.DRS)!!.rect)
        assertEquals(gt.items.size, updated.items.size)
    }
}
