package com.simwheel.controller.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutJsonTest {

    private val eps = 1e-4f

    @Test
    fun `encode decode round trip keeps all presets intact`() {
        for (preset in LayoutPreset.entries) {
            val original = LayoutPresets.create(preset)
            val decoded = LayoutJson.decode(LayoutJson.encode(original))

            assertEquals(original.preset, decoded.preset)
            assertEquals(original.gyroRightStick, decoded.gyroRightStick)
            assertEquals(original.items.size, decoded.items.size)

            for (item in original.items) {
                val back = decoded.item(item.id)
                assertTrue("elemen ${item.id} hilang", back != null)
                assertEquals(item.visible, back!!.visible)
                assertEquals(item.rect.x, back.rect.x, eps)
                assertEquals(item.rect.y, back.rect.y, eps)
                assertEquals(item.rect.width, back.rect.width, eps)
                assertEquals(item.rect.height, back.rect.height, eps)
            }
        }
    }

    @Test
    fun `null blank or broken json falls back to full gt preset`() {
        for (text in listOf(null, "", "   ", "{bukan json", "{\"preset\":\"TIDAK ADA\"}")) {
            val decoded = LayoutJson.decode(text)
            assertEquals(LayoutPreset.GT, decoded.preset)
            assertEquals(LayoutElementId.entries.size, decoded.items.size)
            assertTrue(decoded.isVisible(LayoutElementId.BRAKE))
        }
    }

    @Test
    fun `out of range values are clamped and other elements are preserved`() {
        val text = """
            {"version":1,"preset":"F1","gyroRightStick":true,"elements":[
              {"id":"BRAKE","x":-3,"y":2,"w":9,"h":0,"v":true},
              {"id":"DRS","x":0.4,"y":0.4,"w":0.1,"h":0.1,"v":false}
            ]}
        """.trimIndent()

        val decoded = LayoutJson.decode(text)
        assertEquals(LayoutPreset.F1, decoded.preset)
        assertTrue(decoded.gyroRightStick)

        val brake = decoded.item(LayoutElementId.BRAKE)!!.rect
        assertEquals(0f, brake.x, eps)
        assertEquals(1f, brake.width, eps)
        assertEquals(LayoutElementId.BRAKE.minHeight, brake.height, eps)
        assertEquals(0.70f, brake.y, eps)

        assertFalse(decoded.isVisible(LayoutElementId.DRS))

        // Elemen yang tidak ada di JSON memakai preset F1 utuh.
        assertEquals(
            LayoutPresets.f1().item(LayoutElementId.GAS)!!.rect,
            decoded.item(LayoutElementId.GAS)!!.rect,
        )
    }

    @Test
    fun `core elements cannot be hidden through json`() {
        val text = """
            {"version":1,"preset":"RALLY","elements":[
              {"id":"BRAKE","x":0,"y":0,"w":0.1,"h":1,"v":false},
              {"id":"PAUSE","x":0.3,"y":0.8,"w":0.1,"h":0.1,"v":false},
              {"id":"STICK","x":0.1,"y":0.5,"w":0.2,"h":0.4,"v":false}
            ]}
        """.trimIndent()

        val decoded = LayoutJson.decode(text)
        assertTrue(decoded.isVisible(LayoutElementId.BRAKE))
        assertTrue(decoded.isVisible(LayoutElementId.PAUSE))
        assertFalse(decoded.isVisible(LayoutElementId.STICK))
    }

    @Test
    fun `unknown element ids are ignored`() {
        val text = """
            {"version":1,"preset":"GT","elements":[
              {"id":"TIDAK_DIKENAL","x":0.1,"y":0.1,"w":0.1,"h":0.1,"v":true},
              {"id":"CAM","x":0.5,"y":0.85,"w":0.09,"h":0.15,"v":false}
            ]}
        """.trimIndent()

        val decoded = LayoutJson.decode(text)
        assertEquals(LayoutPreset.GT, decoded.preset)
        assertFalse(decoded.isVisible(LayoutElementId.CAM))
        assertEquals(LayoutElementId.entries.size, decoded.items.size)
    }

    @Test
    fun `encoded json carries the version marker`() {
        val encoded = LayoutJson.encode(LayoutPresets.create(LayoutPreset.CASUAL))
        assertTrue(encoded.contains("\"version\":${LayoutJson.VERSION}"))
        assertTrue(encoded.contains("\"preset\":\"CASUAL\""))
        assertTrue(encoded.contains("\"gyroRightStick\":true"))
    }
}
