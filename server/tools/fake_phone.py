#!/usr/bin/env python3
"""
HP palsu untuk tes server (tanpa Android): handshake PIN, lalu kirim paket UDP 83 Hz (protokol v1.1).
Pakai:  python fake_phone.py <IP_LAPTOP> <PIN> [detik] [keys]
Contoh: python fake_phone.py 127.0.0.1 482917 20
        python fake_phone.py 127.0.0.1 482917 20 keys     <- ikut menekan Start (Esc) & QuickReset (R)

Lihat hasilnya di Windows: Win+R -> joy.cpl -> Properties pada "Controller (XBOX 360 For Windows)".
Setir bergoyang kiri-kanan, Gas naik-turun, Rem naik-turun (berlawanan), RB/LB berkedip,
Left Stick Y dan Right Stick bergerak melingkar, D-Pad berputar Atas->Kanan->Bawah->Kiri.
Ping (TCP PING/PONG) dicetak tiap detik.
Mode "keys": tiap 5 detik Start ditahan 0.3 dtk (Esc) dan 2.5 dtk kemudian QuickReset (R) -- BUKA Notepad dulu
supaya terlihat huruf R / tidak mengganggu game.
"""
import math, socket, struct, sys, time

ip, pin = sys.argv[1], sys.argv[2]
duration = float(sys.argv[3]) if len(sys.argv) > 3 else 20.0
send_keys = len(sys.argv) > 4 and sys.argv[4] == "keys"
TCP_PORT = 38400

# Bit tombol (harus sama dengan server/Protocol.cs)
RB, LB, A, B, X, Y, START, RESET_ALL = 1 << 0, 1 << 1, 1 << 2, 1 << 3, 1 << 4, 1 << 5, 1 << 6, 1 << 15
DPAD_UP, DPAD_DOWN, DPAD_LEFT, DPAD_RIGHT = 1 << 0, 1 << 1, 1 << 2, 1 << 3
BACK, L3, R3, QUICK_RESET = 1 << 4, 1 << 5, 1 << 6, 1 << 7

tcp = socket.create_connection((ip, TCP_PORT), timeout=5)
tcp.sendall(f"AUTH {pin}\n".encode())
reply = tcp.recv(256).decode().strip()
print("Server:", reply)
if not reply.startswith("OK"):
    sys.exit(1)

_, token_hex, udp_port = reply.split()
token = struct.unpack("<I", bytes.fromhex(token_hex)[:4])[0]   # 4 byte pertama, little-endian

tcp.setblocking(False)   # untuk membaca PONG tanpa menghambat loop UDP
last_ping = 0.0

udp = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
seq, t0, interval = 1, time.perf_counter(), 0.012               # 12 ms ~ 83 Hz

# token(4) seq(4) steer(2) gas(1) brake(1) buttons(2) buttons_ext(2) ly(1) rx(1) ry(1) flags(1) = 20 byte
FMT = "<IIhBBHHbbbB"
assert struct.calcsize(FMT) == 20

def packet(seq, steer, gas, brake, buttons, ext=0, ly=0, rx=0, ry=0):
    return struct.pack(FMT, token, seq, steer, gas, brake, buttons, ext, ly, rx, ry, 0)

try:
    while (t := time.perf_counter() - t0) < duration:
        steer = int(32767 * math.sin(t * 1.5))
        gas = int(127.5 + 127.5 * math.sin(t * 0.8))
        brake = 255 - gas
        buttons = RB if int(t * 2) % 2 == 0 else LB            # RB / LB bergantian

        ly = int(127 * math.sin(t * 1.1))
        rx = int(127 * math.cos(t * 0.9))
        ry = int(127 * math.sin(t * 0.9))
        ext = (DPAD_UP, DPAD_RIGHT, DPAD_DOWN, DPAD_LEFT)[int(t) % 4]

        if send_keys:
            phase = t % 5.0
            if phase < 0.3:
                buttons |= START                               # -> Esc (dan Start Xbox jika alsoXbox = true)
            elif 2.5 <= phase < 2.8:
                ext |= QUICK_RESET                             # -> R (keyboard saja)

        udp.sendto(packet(seq, steer, gas, brake, buttons, ext, ly, rx, ry), (ip, int(udp_port)))
        seq += 1

        # Ping lewat TCP: PING <id> -> PONG <id>, tampilkan RTT tiap detik
        now = time.perf_counter()
        if now - last_ping >= 1.0:
            last_ping = now
            try:
                tcp.send(f"PING {int(now * 1_000_000) % 10**12}\n".encode())
            except OSError:
                pass
        try:
            data = tcp.recv(256).decode(errors="ignore")
            for line in data.splitlines():
                if line.startswith("PONG "):
                    rtt_ms = (time.perf_counter() * 1_000_000 % 10**12 - int(line.split()[1])) / 1000
                    print(f"ping {rtt_ms:.1f} ms")
        except (BlockingIOError, OSError):
            pass

        time.sleep(interval)
finally:
    udp.sendto(packet(seq, 0, 0, 0, RESET_ALL), (ip, int(udp_port)))  # RESET_ALL (seperti tombol Disconnect)
    tcp.close()
    print("Done, RESET_ALL sent.")
