ARCHITECTURE & TECH STACK

1. TECH STACK
Android Client (APK): Kotlin, Jetpack Compose, Android SensorManager (TYPE_GAME_ROTATION_VECTOR), Jetpack DataStore (simpan setting), Java NIO DatagramChannel (UDP).
Windows Server (PC): C# (.NET 8 Self-Contained Single-File), Nefarius.ViGEm.Client (Xbox 360 Virtual Controller), System.Net.Sockets (UDP/TCP).
Driver Virtual: ViGEmBus Driver (Open-source, WHQL-signed).

2. ALUR DATA (DATA FLOW)
1) HP -> PC: TCP Handshake + PIN 6-Digit.
2) PC -> HP: Kirim Session Token (32-byte) + Kunci IP HP.
3) Loop setiap 12ms (~83Hz): HP -> PC kirim UDP Packet [Token | Seq | Steer | Gas | Brake | Buttons].
4) PC: Validasi Token, IP & Seq > LastSeq -> Update XInput Axis & Triggers ke ViGEmBus.

3. SPESIFIKASI PAKET UDP (20 BYTES)
Bytes 0..3 (4B): session_token (Truncated HMAC/Token dari handshake)
Bytes 4..7 (4B): seq_num (uint32 incrementing, menolak paket duplikat/replay)
Bytes 8..9 (2B): steer_axis (int16: -32768 s/d 32767)
Byte 10 (1B): gas_pedal (uint8: 0 s/d 255)
Byte 11 (1B): brake_pedal (uint8: 0 s/d 255)
Bytes 12..13 (2B): buttons_bitmask (uint16: RB, LB, A, B, X, Y, Start, ResetAll)
Bytes 14..15 (2B): buttons_ext (uint16: DPad U/D/L/R, Back, L3, R3, QuickReset)  [v1.1]
Byte 16 (1B): left_stick_y (int8: -127..127, + = atas)  [v1.1]
Byte 17 (1B): right_stick_x (int8: -127..127, + = kanan)  [v1.1]
Byte 18 (1B): right_stick_y (int8: -127..127, + = atas)  [v1.1]
Byte 19 (1B): flags (uint8: CADANGAN, isi 0)  [v1.1]
Kompatibel mundur: paket lama (byte 14..19 = 0) = semua field v1.1 netral.

4. MEKANISME KEAMANAN (ANTI-HIJACK)
- Server hanya menerima koneksi pada interface jaringan lokal (Hotspot/LAN/USB Tethering).
- Setelah PIN 6-digit cocok (maksimal 3x salah lalu cooldown 30 detik), server mengunci sesi hanya untuk 1 IP klien tersebut.
- Failsafe: Jika tidak ada paket masuk selama >500ms (koneksi terputus), server otomatis mereset gas, rem, dan setir ke posisi netral (0).

5. KONTRAK FINAL SERVER FASE 1 (WAJIB DIIKUTI ANDROID)
- Port: TCP 38400 (Handshake), UDP 38401 (Input Stream).
- Byte Order: Little-Endian (ByteBuffer.order(ByteOrder.LITTLE_ENDIAN)).
- TCP Handshake (teks per baris):
  Kirim: AUTH <6-digit PIN>\n
  Terima: OK <64-hex token 32-byte> 38401\n
  Token UDP (Bytes 0..3): Ambil 4 byte pertama dari token 32-byte hasil handshake sebagai uint32 little-endian.
- Bitmask Tombol (uint16 little-endian, Bytes 12..13):
  RB (Shift Up) = 1 << 0
  LB (Shift Down) = 1 << 1
  A = 1 << 2
  B = 1 << 3
  X = 1 << 4
  Y (DRS/Nitro) = 1 << 5
  Start (Pause) = 1 << 6
  ResetAll (Disconnect) = 1 << 15 (0x8000)
- Bitmask buttons_ext (uint16 little-endian, Bytes 14..15):
  DPadUp = 1 << 0, DPadDown = 1 << 1, DPadLeft = 1 << 2, DPadRight = 1 << 3
  Back = 1 << 4, L3 = 1 << 5, R3 = 1 << 6
  QuickReset = 1 << 7 (utilitas: TIDAK dikirim ke Xbox, hanya bisa jadi tombol keyboard)
- Byte 16..18: left_stick_y, right_stick_x, right_stick_y = int8 -127..127 (-128 dianggap -127). Server: nilai * 258 -> int16 XInput.
- Byte 19: flags, isi 0 (cadangan).

6. OUTPUT KEYBOARD WINDOWS (SendInput) - v1.1
- Server menekan tombol keyboard lewat SendInput memakai SCANCODE, ditahan selama tombol di HP ditahan.
- Aturan "tombol HP -> tombol keyboard" ada di keyboard-profile.json (di samping SimWheel.Server.exe; dibuat otomatis jika belum ada).
  Bawaan: Start -> Esc (alsoXbox: true), QuickReset -> R (keyboard saja). Edit lalu jalankan ulang server.
- Keamanan: HP hanya mengirim BIT tombol, bukan kode tombol. Tombol keyboard yang boleh dipicu dibatasi whitelist
  (Esc, Enter, Tab, Space, Backspace, panah, A-Z, 0-9, F1-F12). Tidak ada Ctrl / Alt / Shift / Win / Del.
- Failsafe: tanpa paket valid > 500 ms, RESET_ALL, sesi berakhir, atau server berhenti -> pad dinetralkan DAN semua tombol keyboard dilepas.
- Jika game berjalan sebagai Administrator, server juga harus dijalankan sebagai Administrator (UIPI Windows).
- Jika pause di game terpanggil 2x (Start Xbox + Esc bersamaan), set alsoXbox = false pada binding Start.

7. PING / LATENCY (KANAL TCP, BUKAN UDP)
- Setelah handshake OK, koneksi TCP tetap terbuka sebagai penanda sesi dan dipakai untuk ukur ping (jalur UDP tidak disentuh).
- HP -> PC tiap 1 detik: "PING <id>\n" (id = angka 1..19 digit, cap waktu mikrodetik milik HP). PC -> HP: "PONG <id>\n".
- HP menghitung RTT dari id, lalu menghaluskannya (rata-rata bergerak) untuk ditampilkan di Pro Telemetry. Baris lain diabaikan; "BYE\n" menutup sesi.
- Hz yang tampil = jumlah paket UDP yang BENAR-BENAR terkirim per detik (bukan angka tetap).

8. PAUSE OVERLAY & SUMBU NETRAL
- Saat Pause Overlay di HP terbuka, HP mengirim setir/gas/rem/stick = NETRAL (0) di setiap paket; hanya bit tombol yang tetap dikirim.
  Alasannya: menggerakkan HP tidak boleh menggerakkan kursor menu game (Left Stick X).
- RESUME mengirim Start sekali lagi (80 ms) lalu menutup overlay; CLOSE menutup overlay tanpa mengirim apa pun.

9. LAYOUT CUSTOMIZER (ANDROID)
- `LayoutConfig` (preset, list `LayoutItem{ id, rect x/y/w/h ternormalisasi, visible }`, flag `gyroRightStick`)
  disimpan sebagai satu string JSON di DataStore (`layout_json`). Decoder menolak nilai di luar 0..1,
  memaksa elemen inti tetap terlihat, dan fallback ke preset GT bila JSON kosong/rusak.
- Posisi/ukuran dirender absolut dengan `BoxWithConstraints` + `offset/size` (bukan Row weight), sehingga
  drag bebas dan resize bekerja tanpa mengubah jalur input. Bingkai edit hanya ada saat mode edit, jadi
  PointerId pedal/paddle/tombol/stick tetap independen di mode balapan.
- Stick analog virtual: X -> `right_stick_x` (kamera), Y -> `left_stick_y` (maju/mundur). Opsi
  `gyroRightStick` memakai sudut kemudi untuk `right_stick_x` hanya selama stick TIDAK disentuh
  (jari menempel di tengah tetap dihitung memegang stick); Pause Overlay dan pelepasan elemen stick
  menetralkan semua sumbu di jalur UDP. Tiap elemen dirender dengan `key(id)` agar state lokal tidak
  berpindah slot saat visibility berubah.

