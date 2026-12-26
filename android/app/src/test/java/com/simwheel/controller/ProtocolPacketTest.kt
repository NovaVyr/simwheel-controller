package com.simwheel.controller.network

import com.simwheel.controller.data.Btn
import com.simwheel.controller.data.BtnExt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class ProtocolPacketTest {

    @Test
    fun `parseSessionToken32LE reads first 4 bytes in little endian`() {
        // 01 02 03 04 ... -> little-endian uint32 = 0x04030201
        val hex = "01020304" + "00".repeat(28)
        assertEquals(0x04030201, ProtocolPacket.parseSessionToken32LE(hex))
    }

    @Test
    fun `encodeInto writes 20-byte little-endian layout matching Phase 1 server`() {
        val buf = ByteBuffer.allocate(ProtocolPacket.PACKET_SIZE).order(ByteOrder.LITTLE_ENDIAN)
        val tokenHex = "AABBCCDD" + "11".repeat(28)
        val token32 = ProtocolPacket.parseSessionToken32LE(tokenHex)

        ProtocolPacket.encodeInto(
            buffer = buf,
            token32 = token32,
            seqNum = 42L,
            steerAxis = (-16384).toShort(),
            gasPedal = 255,
            brakePedal = 128,
            buttonsMask = Btn.RB or Btn.Y or Btn.RESET_ALL,
        )

        assertEquals(20, buf.remaining())
        val bytes = ByteArray(20)
        buf.get(bytes)

        // Bytes 0..3: token 0xAA, 0xBB, 0xCC, 0xDD
        assertEquals(0xAA.toByte(), bytes[0])
        assertEquals(0xBB.toByte(), bytes[1])
        assertEquals(0xCC.toByte(), bytes[2])
        assertEquals(0xDD.toByte(), bytes[3])

        // Bytes 4..7: seq_num = 42 LE
        assertEquals(42.toByte(), bytes[4])
        assertEquals(0.toByte(), bytes[5])
        assertEquals(0.toByte(), bytes[6])
        assertEquals(0.toByte(), bytes[7])

        // Bytes 8..9: steer_axis = -16384 (0xC000 -> 0x00, 0xC0 LE)
        assertEquals(0x00.toByte(), bytes[8])
        assertEquals(0xC0.toByte(), bytes[9])

        // Byte 10: gas = 255
        assertEquals(0xFF.toByte(), bytes[10])
        // Byte 11: brake = 128
        assertEquals(0x80.toByte(), bytes[11])

        // Bytes 12..13: RB (0x0001) | Y (0x0020) | RESET_ALL (0x8000) = 0x8021 -> 0x21, 0x80 LE
        assertEquals(0x21.toByte(), bytes[12])
        assertEquals(0x80.toByte(), bytes[13])

        // Bytes 14..19: field v1.1 tidak diisi pemanggil -> semua netral (0)
        for (i in 14..19) {
            assertEquals(0.toByte(), bytes[i])
        }
    }

    @Test
    fun `encodeInto writes protocol v1_1 extension fields in bytes 14 to 19`() {
        val buf = ByteBuffer.allocate(ProtocolPacket.PACKET_SIZE).order(ByteOrder.LITTLE_ENDIAN)

        ProtocolPacket.encodeInto(
            buffer = buf,
            token32 = 0,
            seqNum = 1L,
            steerAxis = 0,
            gasPedal = 0,
            brakePedal = 0,
            buttonsMask = 0,
            buttonsExt = BtnExt.DPAD_UP or BtnExt.QUICK_RESET,   // 0x0081
            leftStickY = -127,
            rightStickX = 127,
            rightStickY = 0,
        )

        val bytes = ByteArray(20)
        buf.get(bytes)

        assertEquals(0x81.toByte(), bytes[14])   // buttons_ext low byte
        assertEquals(0x00.toByte(), bytes[15])   // buttons_ext high byte
        assertEquals(0x81.toByte(), bytes[16])   // left_stick_y = -127
        assertEquals(0x7F.toByte(), bytes[17])   // right_stick_x = 127
        assertEquals(0x00.toByte(), bytes[18])   // right_stick_y = 0
        assertEquals(0x00.toByte(), bytes[19])   // flags (cadangan)
    }

    @Test
    fun `encodeInto clamps extra sticks to symmetric int8 range`() {
        val buf = ByteBuffer.allocate(ProtocolPacket.PACKET_SIZE).order(ByteOrder.LITTLE_ENDIAN)

        ProtocolPacket.encodeInto(
            buffer = buf,
            token32 = 0,
            seqNum = 1L,
            steerAxis = 0,
            gasPedal = 0,
            brakePedal = 0,
            buttonsMask = 0,
            leftStickY = -200,
            rightStickX = 500,
            rightStickY = -128,
        )

        val bytes = ByteArray(20)
        buf.get(bytes)

        assertEquals(0x81.toByte(), bytes[16])   // -200 -> -127
        assertEquals(0x7F.toByte(), bytes[17])   // 500  -> 127
        assertEquals(0x81.toByte(), bytes[18])   // -128 -> -127
    }

    @Test
    fun `parseHandshakeReply parses OK and FAIL responses`() {
        val tokenHex = "0A0B0C0D" + "FF".repeat(28)
        val ok = ProtocolPacket.parseHandshakeReply("OK $tokenHex 38401")
        assertTrue(ok is HandshakeReply.Ok)
        ok as HandshakeReply.Ok
        assertEquals(0x0D0C0B0A, ok.token32)
        assertEquals(38401, ok.udpPort)

        val badPin = ProtocolPacket.parseHandshakeReply("FAIL BAD_PIN 2")
        assertEquals(HandshakeReply.BadPin(2), badPin)

        val cooldown = ProtocolPacket.parseHandshakeReply("FAIL COOLDOWN 27")
        assertEquals(HandshakeReply.Cooldown(27), cooldown)

        val busy = ProtocolPacket.parseHandshakeReply("FAIL BUSY")
        assertEquals(HandshakeReply.Busy, busy)
    }

    @Test
    fun `isLocalLanIp allows private networks and rejects public internet IPs`() {
        assertTrue(ProtocolPacket.isLocalLanIp("192.168.1.15"))
        assertTrue(ProtocolPacket.isLocalLanIp("10.0.0.5"))
        assertTrue(ProtocolPacket.isLocalLanIp("172.16.42.10"))
        assertTrue(ProtocolPacket.isLocalLanIp("127.0.0.1"))
        assertTrue(ProtocolPacket.isLocalLanIp("169.254.10.20"))

        assertFalse(ProtocolPacket.isLocalLanIp("8.8.8.8"))
        assertFalse(ProtocolPacket.isLocalLanIp("1.1.1.1"))
        assertFalse(ProtocolPacket.isLocalLanIp("172.32.0.1"))
        assertFalse(ProtocolPacket.isLocalLanIp("not-an-ip"))
    }

    @Test
    fun `ping line and pong parsing round trip`() {
        assertEquals("PING 123456\n", ProtocolPacket.pingLine(123456L))
        assertEquals(123456L, ProtocolPacket.parsePongId("PONG 123456"))
        assertEquals(7L, ProtocolPacket.parsePongId("  PONG   7 \r"))
        assertEquals(null, ProtocolPacket.parsePongId("PONG abc"))
        assertEquals(null, ProtocolPacket.parsePongId("PONG -5"))
        assertEquals(null, ProtocolPacket.parsePongId("BYE"))
        assertEquals(null, ProtocolPacket.parsePongId(null))
    }
}
