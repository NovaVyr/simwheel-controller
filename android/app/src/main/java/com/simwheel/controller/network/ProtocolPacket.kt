package com.simwheel.controller.network

import java.nio.ByteBuffer
import java.nio.ByteOrder

sealed interface HandshakeReply {
    data class Ok(val token32: Int, val udpPort: Int) : HandshakeReply
    data class BadPin(val attemptsLeft: Int) : HandshakeReply
    data class Cooldown(val seconds: Int) : HandshakeReply
    data object Busy : HandshakeReply
    data class Error(val message: String) : HandshakeReply
}

/**
 * Encoder paket UDP 20-byte Little-Endian & parser handshake TCP sesuai kontrak Server Fase 1.
 */
object ProtocolPacket {
    const val PACKET_SIZE = 20
    const val DEFAULT_TCP_PORT = 38400
    const val DEFAULT_UDP_PORT = 38401

    /**
     * Mengambil 4 byte pertama dari 64-hex token (32 byte) sebagai uint32 little-endian.
     * Identik dengan BinaryPrimitives.ReadUInt32LittleEndian(TokenFull) pada server C#.
     */
    fun parseSessionToken32LE(tokenHex: String): Int {
        val clean = tokenHex.trim()
        require(clean.length == 64) { "Token harus 64 karakter hex (32 byte), diterima ${clean.length}" }
        val b0 = parseHexByte(clean, 0)
        val b1 = parseHexByte(clean, 2)
        val b2 = parseHexByte(clean, 4)
        val b3 = parseHexByte(clean, 6)
        return b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
    }

    private fun parseHexByte(hex: String, index: Int): Int {
        val hi = Character.digit(hex[index], 16)
        val lo = Character.digit(hex[index + 1], 16)
        require(hi >= 0 && lo >= 0) { "Karakter hex tidak valid pada indeks $index" }
        return (hi shl 4) or lo
    }

    /** Baris ping TCP: "PING <id>\n". id = angka bukan-negatif (dipakai HP sebagai cap waktu). */
    fun pingLine(id: Long): String = "PING $id\n"

    /**
     * Mengurai balasan server "PONG <id>". Mengembalikan id, atau null jika bukan PONG yang valid.
     * Baris lain dari server (mis. ucapan penutup) diabaikan oleh pemanggil.
     */
    fun parsePongId(line: String?): Long? {
        if (line == null) return null
        val parts = line.trim().split(' ').filter { it.isNotEmpty() }
        if (parts.size != 2 || parts[0] != "PONG") return null
        val id = parts[1].toLongOrNull() ?: return null
        return if (id >= 0) id else null
    }

    /**
     * Menulis tepat 20 byte Little-Endian ke buffer yang sudah dialokasikan sebelumnya (zero-alloc).
     * Protokol v1.1: byte 14..19 sekarang dipakai (buttons_ext, left stick Y, right stick X/Y, flags).
     * Semua parameter baru default 0 = netral, jadi pemanggil lama tetap valid.
     * leftStickY / rightStickX / rightStickY: -127..127 (+ = atas untuk Y, + = kanan untuk X).
     */
    fun encodeInto(
        buffer: ByteBuffer,
        token32: Int,
        seqNum: Long,
        steerAxis: Short,
        gasPedal: Int,
        brakePedal: Int,
        buttonsMask: Int,
        buttonsExt: Int = 0,
        leftStickY: Int = 0,
        rightStickX: Int = 0,
        rightStickY: Int = 0,
        flags: Int = 0,
    ) {
        buffer.clear()
        if (buffer.order() != ByteOrder.LITTLE_ENDIAN) {
            buffer.order(ByteOrder.LITTLE_ENDIAN)
        }
        buffer.putInt(token32)                                  // 0..3   session_token (uint32)
        buffer.putInt(seqNum.toInt())                           // 4..7   seq_num (uint32)
        buffer.putShort(steerAxis)                              // 8..9   steer_axis (int16)
        buffer.put(gasPedal.coerceIn(0, 255).toByte())          // 10     gas_pedal (uint8)
        buffer.put(brakePedal.coerceIn(0, 255).toByte())        // 11     brake_pedal (uint8)
        buffer.putShort((buttonsMask and 0xFFFF).toShort())     // 12..13 buttons_bitmask (uint16)
        buffer.putShort((buttonsExt and 0xFFFF).toShort())      // 14..15 buttons_ext (uint16)
        buffer.put(leftStickY.coerceIn(-127, 127).toByte())     // 16     left_stick_y (int8)
        buffer.put(rightStickX.coerceIn(-127, 127).toByte())    // 17     right_stick_x (int8)
        buffer.put(rightStickY.coerceIn(-127, 127).toByte())    // 18     right_stick_y (int8)
        buffer.put((flags and 0xFF).toByte())                   // 19     flags (cadangan, isi 0)
        buffer.flip()
    }

    fun parseHandshakeReply(line: String?): HandshakeReply {
        if (line.isNullOrBlank()) {
            return HandshakeReply.Error("The server closed the connection without a reply.")
        }
        val parts = line.trim().split(' ').filter { it.isNotEmpty() }
        return when (parts.firstOrNull()) {
            "OK" -> {
                if (parts.size < 3) {
                    HandshakeReply.Error("Incomplete reply from the server.")
                } else {
                    val token32 = runCatching { parseSessionToken32LE(parts[1]) }.getOrNull()
                        ?: return HandshakeReply.Error("Invalid session token from the server.")
                    val port = parts[2].toIntOrNull()
                        ?: return HandshakeReply.Error("Invalid UDP port from the server.")
                    HandshakeReply.Ok(token32, port)
                }
            }
            "FAIL" -> when (parts.getOrNull(1)) {
                "BAD_PIN" -> HandshakeReply.BadPin(parts.getOrNull(2)?.toIntOrNull() ?: 0)
                "COOLDOWN" -> HandshakeReply.Cooldown(parts.getOrNull(2)?.toIntOrNull() ?: 30)
                "BUSY" -> HandshakeReply.Busy
                "BAD_REQUEST" -> HandshakeReply.Error("The server rejected the sign-in request.")
                else -> HandshakeReply.Error("Sign-in failed: ${line.trim()}")
            }
            else -> HandshakeReply.Error("Unknown reply from the server: ${line.trim()}")
        }
    }

    /**
     * Memastikan target IP hanya berada pada subnet lokal/LAN/USB tethering (bukan IP publik).
     */
    fun isLocalLanIp(ip: String): Boolean {
        val trimmed = ip.trim()
        val segments = trimmed.split('.')
        if (segments.size != 4) return false
        val octets = IntArray(4)
        for (i in 0..3) {
            val s = segments[i]
            if (s.isEmpty() || s.length > 3) return false
            val v = s.toIntOrNull() ?: return false
            if (v !in 0..255) return false
            octets[i] = v
        }
        val a = octets[0]
        val b = octets[1]
        return when {
            a == 10 -> true                         // 10.0.0.0/8
            a == 172 && b in 16..31 -> true         // 172.16.0.0/12
            a == 192 && b == 168 -> true            // 192.168.0.0/16 (Wi-Fi/Hotspot/USB Tether)
            a == 169 && b == 254 -> true            // 169.254.0.0/16 (Link-local)
            a == 127 -> true                        // 127.0.0.0/8 (Loopback test)
            a == 100 && b in 64..127 -> true        // 100.64.0.0/10 (Carrier/USB tether)
            else -> false
        }
    }
}
