CHANGELOG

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