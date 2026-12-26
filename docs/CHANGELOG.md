CHANGELOG

[v0.4.0-dev] - Tampilan Baru (latar hitam, teks Inggris)
Changed:
- Tema "cyber" (cyan/neon, monospace, garis 1 piksel, tick-mark) diganti: latar hitam penuh, bidang abu polos bersudut lembut, huruf sistem, merah = rem, hijau = gas. Token warna Cyan/Crimson/Amber menjadi Accent/Brake/Gas.
- Semua teks aplikasi HP memakai bahasa Inggris, termasuk pesan error.
- Semua teks jendela server di laptop (banner, log, judul jendela) juga bahasa Inggris. Protokol tidak berubah.
- Keempat preset disusun ulang: tombol bawah lebih tinggi, satu baris koneksi (IP, Hz, ping), panel setir dengan sudut besar yang di mode Gyro mengisi tempat tombol Left/Right.
- HUD Pro dan Pure memakai satu komponen; ikon lebih besar dan sama lebar.
- Inset kiri/kanan mengikuti poni kamera bila lebih lebar dari 28dp; Pause Overlay, Settings, dan Connect juga menghindarinya.
- Layout yang sudah pernah diubah pengguna tidak disentuh. Susunan baru muncul setelah Reset di Layout Editor.
Fixed:
- "100%" terpotong di pedal sempit (Rally, Casual) dan label PAUSE terpotong di F1.
- Disconnect langsung memutus saat tersenggol; kini perlu dua ketukan.
- Sudut setir tampil dua kali.
Removed:
- drawTickScale (TickScale.kt), tidak dipakai lagi.

[v0.4.0-dev] - Perbaikan Bug (sebelum desain ulang tampilan)
Fixed:
- Tombol nyangkut di PC bila kontrolnya hilang dari layar saat masih ditekan (mis. DRS ditahan lalu pindah ke mode Pure, atau RESTART ditahan saat overlay ditutup). Modifier.multiTouchPress kini mengirim "lepas" saat kontrol dibuang.
- Gestur Back saat balapan menutup aplikasi dan memutus koneksi. Kini Back hanya menutup panel yang terbuka (kalibrasi, pause, layout editor).
- Keyboard HP menutupi kolom PIN dan tombol CONNECT di layar Connect (imePadding).
- Slider Sensitivity/Deadzone tersendat karena menunggu tulis DataStore di setiap gerakan. Nilai kini langsung berlaku, disimpan 250 ms setelah jari berhenti.
- Right Stick X (kamera) tertahan di kemiringan terakhir saat pindah dari Gyroscope ke Buttons dengan opsi GYRO -> R-STICK aktif.
- Sesi UDP bisa terus berjalan bila aplikasi ditutup saat disconnect belum sempat jalan; soket juga kini ditutup saat PC yang memutus.
- Ping tidak tampil bila HP sudah menyala lebih dari 11,5 hari: server kini menerima id PING sampai 19 digit.

[v0.4.0-dev] - Fase 4 Langkah 5: Layout Customizer + Preset GT/F1/Rally/Casual
Added:
- Layout Customizer di layar Cockpit: ikon GRID di HUD (Pro maupun Pure) membuka mode edit. Elemen bisa digeser bebas dengan snap-to-grid 40x40 (langkah 2,5%), diubah ukurannya lewat handle kanan-bawah (ukuran minimum per elemen), dan tombol bantuan bisa di-toggle visibility. Panel edit bisa dilipat (OPSI) dan menyusut jadi pil di tengah bawah agar handle di sudut layar tetap terjangkau.
- Empat preset siap pakai: GT (pedal + paddle + DRS/ERS/CAM/PAUSE standar), F1 (paddle lebar, DRS/ERS besar, telemetri ringkas), Rally (paddle lebar + HANDBRAKE/B besar), Casual Gamepad (stick analog virtual + opsi GYRO -> RIGHT STICK).
- data/LayoutModel.kt: LayoutElementId, LayoutPreset, LayoutRect, LayoutItem, LayoutConfig, LayoutMath (snap/move/resize/normalize, murni Kotlin).
- data/LayoutPresets.kt: posisi preset ternormalisasi terhadap area kokpit, simetris kiri/kanan; elemen inti (pedal, paddle, HUD, steering, PAUSE) tidak bisa disembunyikan agar Customizer selalu bisa dibuka.
- data/LayoutJson.kt: serializer JSON tanpa dependensi (nama preset termasuk digit seperti F1), decode aman untuk file rusak/kosong (fallback GT), clamp nilai keluar batas, elemen inti dipaksa terlihat.
- ui/components/LayoutEditor.kt: grid overlay, bingkai drag + handle resize, toolbar preset/visibility/RESET/SELESAI, chip instrumen persegi.
- ui/components/VirtualAnalogStick.kt: stick analog multi-touch (PointerId sendiri, tanpa alokasi di loop sentuh), tampilan kotak tajam + crosshair Cyan.
- SettingsStore: key string `layout_json` (Jetpack DataStore) + flow layout; ViewModel menyimpan draft, commit saat drag selesai/preset/toggle/SELESAI.
- Unit test LayoutMathTest dan LayoutJsonTest (round-trip 4 preset, fallback, clamp, simetri GT, visibility).
Changed:
- CockpitScreen: tata letak Row/weight diganti koordinat absolut ternormalisasi (BoxWithConstraints + offset/size) sehingga posisi & ukuran elemen bisa diatur bebas. Setiap elemen memakai `key(id)` agar state lokal tidak berpindah slot saat visibility berubah. Saat mode balapan tidak ada overlay edit, jadi PointerId pedal/paddle/tombol tetap independen (trail braking aman).
- ProHudBar menambah ikon Grid (buka Layout Customizer) dan menjadi setinggi slot HUD; HUD Pure juga mendapat ikon Grid kecil agar Customizer tetap bisa dibuka tanpa pindah mode. Preset memakai ukuran HUD 11% tinggi area.
- Casual Gamepad: stick X -> Right Stick X (kamera), stick Y -> Left Stick Y (maju/mundur). Opsi GYRO -> R-STICK memakai kemiringan gyro untuk Right Stick X saat stick TIDAK disentuh (menempel di tengah pun tetap dianggap memegang stick, jadi kamera tidak direbut gyro); saat Pause Overlay dibuka stick dinetralkan. Stick juga menetralkan sumbu saat elemennya dihapus/disembunyikan di tengah sentuhan.
- docs/UI.md dan docs/UX_FLOW.md diperbarui untuk Layout Customizer dan empat preset.

[v0.4.0-dev] - Fase 4 Langkah 4: Mode Pure/Pro, Pause Overlay, Hz & Ping Nyata
Added:
- Mode balap Pure Cockpit / Pro Telemetry (DriveModeToggle: tahan 0,5 detik, disimpan di DataStore). Pro: panel telemetri STEER / UDP Hz / PING / IP PC + tombol DRS/ERS/CAM; Pure: HUD minimalis.
- PauseOverlay: tombol dual-legend A/✕ B/○ X/□ Y/△ (simbol digambar), D-Pad, RESTART (QuickReset), slider live Sensitivity & Deadzone, RE-CENTER, RESUME (Start lagi), CLOSE.
- AtomicControlInput.axesSuspended: selama overlay terbuka setir/gas/rem/stick dikirim netral.
- Hz nyata (hitung paket UDP terkirim per detik) dan ping nyata: server membalas "PING id" dengan "PONG id" lewat kanal TCP (TcpHandshakeServer), klien mengukur RTT.
- formatPing (lebar tetap), ProtocolPacket.pingLine/parsePongId + unit test; HapticEngine.confirm().
- tools/fake_phone.py mencetak ping tiap detik.
Changed:
- CockpitScreen: tombol PAUSE kini mengirim Start DAN membuka overlay (onPausePressedChange); bar atas dipecah ProHudBar / PureHudBar.
- VerticalPedalSlider.showReadout dan SteeringBar.compact untuk mode Pure.
- Server: koneksi TCP pasca-handshake kini membaca baris PING/BYE (sebelumnya hanya BYE).

[v0.4.0-dev] - Fase 4 Langkah 3: Pedal Anti-Slip Bezel + Paddle Shift
Added:
- input/PedalMath.kt: pemetaan 100% di 82% tinggi track, PedalEdgeLock (Sticky Edge-Lock, histeresis 76%/82%), PedalLevelDetector (ambang haptic 25/50/75/100% dengan histeresis 4%) + PedalMathTest.
- haptics/HapticEngine.kt: semua VibrationEffect dibuat sekali (tanpa alokasi saat getar); haptic pedal bertingkat + thud 100%.
- ui/components/PaddleShifter.kt: paddle Shift Down (LB) dan Shift Up (RB) di sisi dalam pedal.
- ui/components/PressInput.kt: Modifier.multiTouchPress (PointerId independen) dipakai RacingButton dan PaddleShifter.
- Setting "HAPTIC PEDAL" (DataStore + Quick Calibration Drawer).
Changed:
- VerticalPedalSlider: garis "100% MAX" di 82% tinggi, zona overtravel 18% (angka pedal di sini), tick hanya 0..100%, edge-lock saat jari menempel, jari diangkat langsung lepas.
- CockpitScreen: inset 28dp kiri/kanan dan 14dp atas/bawah; tombol SHIFT -/+ besar di tengah dihapus; status koneksi diringkas ("LINK • 83Hz") karena kolom tengah menyempit.
- SimWheelViewModel memakai HapticEngine (haptic shift tidak lagi membuat objek baru tiap getaran).

[v0.4.0-dev] - Fase 4 Langkah 2: Tema Industrial + Kunci Orientasi
Added:
- Tema: palet baru (Carbon #090A0C, Hairline #1F242D, Crimson=rem, Amber=gas, Cyan=telemetri), semua bentuk persegi, garis 1 piksel (Dp.Hairline), tipografi monospace + "tnum" (SimWheelType) dan format angka lebar-tetap (formatPercent3/formatAngle/formatHz).
- Komponen dasar: instrumentSurface, HairlineDivider, drawTickScale, TelemetryText, InstrumentSwitch, InstrumentSlider.
- Opsi "Flip Layar 180°" (Connect screen + Quick Calibration Drawer), tersimpan di DataStore.
- sensor/SteeringMath.kt (matematika sudut setir murni) + SteeringMathTest + TelemetryFormatTest.
Changed:
- Orientasi: manifest sensorLandscape -> landscape tetap; MainActivity memakai requestedOrientation LANDSCAPE / REVERSE_LANDSCAPE sesuai Flip. Layar tidak lagi terbalik saat HP diputar 90 derajat atau lebih.
- SteeringSensorManager memakai SteeringMath; hack invertLandscapeSign dihapus (selisih terhadap titik tengah sudah setara). Perilaku setir sama.
- RacingButton, SteeringBar, VerticalPedalSlider (visual saja), CalibrationDrawer, ConnectScreen, CockpitScreen memakai gaya baru. Disconnect memakai Warning (Crimson khusus rem).

[v0.4.0-dev] - Fase 4 Langkah 1: Protokol v1.1 & Output Keyboard
Added:
- Paket UDP tetap 20 byte; byte 14..19 dipakai: buttons_ext (D-Pad, Back, L3, R3, QuickReset), left_stick_y, right_stick_x, right_stick_y, flags (cadangan). Kompatibel mundur dengan paket lama.
- Server: `IInputSink` + `OutputRouter` (pad Xbox 360 virtual + keyboard), `KeyboardOutput` (SendInput scancode, whitelist tombol, ReleaseAll saat failsafe/sesi berakhir), `KeyboardProfile` (keyboard-profile.json, bawaan Start->Esc & QuickReset->R).
- `VirtualPad` kini mengisi Left Stick Y, Right Stick X/Y, D-Pad, Back, L3, R3.
- Android: `ProtocolPacket.encodeInto` + `AtomicControlInput` + `BtnExt` untuk field v1.1 (default netral); 2 unit test baru.
- `tools/fake_phone.py` mengirim paket v1.1 (opsi `keys` untuk menguji Esc/R).

[v0.3.0] - Fase 2: Android APK Core (Sensor, Multi-Touch & Protokol Klien)
Added:
- Proyek Android Kotlin + Jetpack Compose di /android (compileSdk 35, minSdk 26, landscape lock, Immersive Sticky Mode, FLAG_KEEP_SCREEN_ON).
- Klien TCP 38400 (`AUTH <PIN>`) & UDP 38401 (~83 Hz, paket 20-byte Little-Endian, zero-allocation ByteBuffer, `RESET_ALL` & `BYE` saat disconnect).
- Pembaca sensor `TYPE_GAME_ROTATION_VECTOR` zero-allocation dengan low-pass filter, kalibrasi Center Reset, sensitivitas, dan deadzone.
- Komponen multi-touch `VerticalPedalSlider` (Gas/Rem independen per `PointerId` + spring-return), `RacingButton`, `SteeringBar`, `ConnectScreen`, `CockpitScreen`, dan `CalibrationDrawer` (disimpan ke Jetpack DataStore).
- Unit test `ProtocolPacketTest` (4 test lulus), `lint` (0 error), dan build `app-debug.apk`.

[v0.2.0] - Fase 1: Windows Receiver & Virtual Gamepad
Added:
- Server .NET 8 di /server (SimWheel.Server) dengan Nefarius.ViGEm.Client 1.21.256.
- PIN 6-digit acak + TCP handshake (port 38400) & UDP listener 20-byte little-endian (port 38401) dengan failsafe 500ms.

\[v0.1.0\] - Initial Blueprint
Added:

* Struktur dokumentasi proyek (AGENTS.md, TASKS.md, PRD.md, ARCHITECTURE.md, UI.md, UX_FLOW.md).

* Spesifikasi protokol UDP 20-byte dengan autentikasi PIN 6-digit dan failsafe netral otomatis.