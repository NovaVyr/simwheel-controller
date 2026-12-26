package com.simwheel.controller.network

import com.simwheel.controller.data.AtomicControlInput
import com.simwheel.controller.data.Btn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.DatagramChannel
import java.nio.charset.StandardCharsets
import java.util.concurrent.locks.LockSupport

/**
 * Mengelola koneksi sesi TCP 38400 (penanda sesi + PING/PONG untuk ping) dan pengirim UDP 38401 pada ~83 Hz (12 ms).
 */
class SimWheelClient(
    private val input: AtomicControlInput,
) {
    companion object {
        private const val PACKET_INTERVAL_NS = 12_000_000L // 12 ms (~83.3 Hz)
        private const val TCP_CONNECT_TIMEOUT_MS = 4_000
        private const val TCP_AUTH_TIMEOUT_MS = 5_000
        private const val PING_INTERVAL_MS = 1_000L
        private const val ZERO_SHORT: Short = 0
    }

    @Volatile
    private var running = false

    @Volatile
    private var tcpSocket: Socket? = null

    @Volatile
    private var udpChannel: DatagramChannel? = null

    /** Jumlah paket UDP terkirim sejak sesi mulai. ViewModel mengambil selisih per detik = Hz nyata. */
    @Volatile
    var packetsSent: Long = 0L
        private set

    /** Ping rata-rata halus (ms) dari PING/PONG lewat TCP; negatif = belum ada pengukuran. */
    @Volatile
    var pingMs: Float = -1f
        private set

    private val tcpWriteLock = Any()

    private var udpThread: Thread? = null
    private var tcpWatchThread: Thread? = null
    private var pingThread: Thread? = null
    private var activeToken32: Int = 0
    private var seqCounter: Long = 1L

    suspend fun connect(
        hostIp: String,
        pin: String,
        onRemoteDisconnected: (String) -> Unit,
    ): HandshakeReply = withContext(Dispatchers.IO) {
        disconnectInternal(sendReset = false)

        val cleanIp = hostIp.trim()
        val cleanPin = pin.trim()

        if (!ProtocolPacket.isLocalLanIp(cleanIp)) {
            return@withContext HandshakeReply.Error(
                "Enter a local network IP, such as 192.168.x.x or 10.x.x.x."
            )
        }
        if (cleanPin.length != 6 || cleanPin.any { !it.isDigit() }) {
            return@withContext HandshakeReply.Error("The PIN must be exactly 6 digits.")
        }

        val socket = Socket()
        try {
            socket.tcpNoDelay = true
            socket.connect(InetSocketAddress(cleanIp, ProtocolPacket.DEFAULT_TCP_PORT), TCP_CONNECT_TIMEOUT_MS)
            socket.soTimeout = TCP_AUTH_TIMEOUT_MS

            val out = socket.getOutputStream()
            out.write("AUTH $cleanPin\n".toByteArray(StandardCharsets.US_ASCII))
            out.flush()

            val reader = BufferedReader(InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII))
            val replyLine = reader.readLine()
            val reply = ProtocolPacket.parseHandshakeReply(replyLine)

            if (reply !is HandshakeReply.Ok) {
                runCatching { socket.close() }
                return@withContext reply
            }

            // Setelah autentikasi sukses, buang read timeout agar TCP tetap terbuka selama sesi aktif.
            socket.soTimeout = 0

            val channel = DatagramChannel.open()
            channel.configureBlocking(false)
            channel.connect(InetSocketAddress(cleanIp, reply.udpPort))

            tcpSocket = socket
            udpChannel = channel
            activeToken32 = reply.token32
            seqCounter = 1L
            packetsSent = 0L
            pingMs = -1f
            running = true

            startUdpLoop(channel, reply.token32)
            startTcpWatcher(socket, onRemoteDisconnected)
            startPingLoop(socket)

            reply
        } catch (ex: Exception) {
            runCatching { socket.close() }
            HandshakeReply.Error("Could not connect to $cleanIp. Check that the server is running and both devices are on the same network.")
        }
    }

    private fun startUdpLoop(channel: DatagramChannel, token32: Int) {
        val thread = Thread({
            // Satu ByteBuffer dialokasikan sekali untuk seluruh sesi (zero-allocation hot loop)
            val buffer = ByteBuffer.allocateDirect(ProtocolPacket.PACKET_SIZE).order(ByteOrder.LITTLE_ENDIAN)
            var seq = 1L
            var nextSendNs = System.nanoTime()

            while (running) {
                // Pause Overlay terbuka: semua sumbu dikirim netral, tombol tetap lewat (navigasi menu game)
                val neutral = input.axesSuspended
                ProtocolPacket.encodeInto(
                    buffer = buffer,
                    token32 = token32,
                    seqNum = seq,
                    steerAxis = if (neutral) ZERO_SHORT else input.steerAxis,
                    gasPedal = if (neutral) 0 else input.gasPedal,
                    brakePedal = if (neutral) 0 else input.brakePedal,
                    buttonsMask = input.getButtonsMask(),
                    buttonsExt = input.getButtonsExtMask(),
                    leftStickY = if (neutral) 0 else input.leftStickY,
                    rightStickX = if (neutral) 0 else input.rightStickX,
                    rightStickY = if (neutral) 0 else input.rightStickY,
                )
                seq++
                seqCounter = seq

                try {
                    channel.write(buffer)
                    packetsSent++
                } catch (_: Exception) {
                    if (!running) break
                }

                nextSendNs += PACKET_INTERVAL_NS
                val remainingNs = nextSendNs - System.nanoTime()
                if (remainingNs > 500_000L) {
                    LockSupport.parkNanos(remainingNs)
                } else if (remainingNs < -PACKET_INTERVAL_NS * 4) {
                    // Cegah drift akumulatif jika thread tertahan scheduler OS
                    nextSendNs = System.nanoTime()
                }
            }
        }, "simwheel-udp-tx").apply {
            isDaemon = true
            priority = Thread.MAX_PRIORITY
        }
        udpThread = thread
        thread.start()
    }

    private fun startTcpWatcher(socket: Socket, onRemoteDisconnected: (String) -> Unit) {
        val thread = Thread({
            try {
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII))
                while (running) {
                    val line = reader.readLine() ?: break
                    val id = ProtocolPacket.parsePongId(line) ?: continue
                    // id = cap waktu (mikrodetik, System.nanoTime) saat PING dikirim
                    val rttMs = (System.nanoTime() / 1_000L - id) / 1_000f
                    if (rttMs >= 0f) {
                        val previous = pingMs
                        pingMs = if (previous < 0f) rttMs else previous * 0.7f + rttMs * 0.3f
                    }
                }
                if (running) {
                    running = false
                    onRemoteDisconnected("The PC server closed the connection.")
                }
            } catch (_: Exception) {
                if (running) {
                    running = false
                    onRemoteDisconnected("Lost connection to the PC.")
                }
            }
        }, "simwheel-tcp-watch").apply {
            isDaemon = true
        }
        tcpWatchThread = thread
        thread.start()
    }

    /** Kirim "PING <id>" lewat TCP tiap detik; balasan PONG dibaca di startTcpWatcher. Tidak menyentuh jalur UDP. */
    private fun startPingLoop(socket: Socket) {
        val thread = Thread({
            try {
                while (running) {
                    Thread.sleep(PING_INTERVAL_MS)
                    if (!running) break
                    sendTcpLine(socket, ProtocolPacket.pingLine(System.nanoTime() / 1_000L))
                }
            } catch (_: Exception) {
                // soket tertutup / thread dihentikan: watcher yang melaporkan putus
            }
        }, "simwheel-ping").apply {
            isDaemon = true
        }
        pingThread = thread
        thread.start()
    }

    private fun sendTcpLine(socket: Socket, line: String) {
        synchronized(tcpWriteLock) {
            val out = socket.getOutputStream()
            out.write(line.toByteArray(StandardCharsets.US_ASCII))
            out.flush()
        }
    }

    suspend fun disconnect() = withContext(Dispatchers.IO) {
        disconnectInternal(sendReset = true)
    }

    /** Untuk ViewModel.onCleared: tanpa coroutine (scope sudah batal) dan tidak di main thread (ada I/O jaringan). */
    fun shutdown() {
        Thread({ disconnectInternal(sendReset = true) }, "simwheel-shutdown").start()
    }

    @Synchronized
    private fun disconnectInternal(sendReset: Boolean) {
        val wasRunning = running
        running = false

        pingThread?.interrupt()
        pingThread = null

        udpThread?.join(200)
        udpThread = null

        val channel = udpChannel
        udpChannel = null
        if (sendReset && wasRunning && channel != null && channel.isOpen) {
            runCatching {
                val resetBuf = ByteBuffer.allocateDirect(ProtocolPacket.PACKET_SIZE).order(ByteOrder.LITTLE_ENDIAN)
                repeat(3) { offset ->
                    ProtocolPacket.encodeInto(
                        buffer = resetBuf,
                        token32 = activeToken32,
                        seqNum = seqCounter + offset + 1,
                        steerAxis = 0,
                        gasPedal = 0,
                        brakePedal = 0,
                        buttonsMask = Btn.RESET_ALL,
                    )
                    channel.write(resetBuf)
                }
            }
        }
        runCatching { channel?.close() }

        val socket = tcpSocket
        tcpSocket = null
        if (sendReset && socket != null && !socket.isClosed) {
            runCatching { sendTcpLine(socket, "BYE\n") }
        }
        runCatching { socket?.close() }

        tcpWatchThread = null
        input.resetAll()
    }
}
