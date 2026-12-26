TASKS.md - Execution Roadmap

FASE 1: WINDOWS RECEIVER & VIRTUAL GAMEPAD
[x] Inisialisasi project console/tray .NET 8 di folder /server.
[x] Integrasi library Nefarius.ViGEm.Client untuk emulasi stik Xbox 360 (XInput).
[x] Buat generator PIN 6-digit acak saat server dijalankan + endpoint autentikasi sesi.
[x] Buat UDP listener dengan filter IP whitelist, validasi session_token, dan anti-replay seq_num.

FASE 2: ANDROID APK CORE (SENSOR & MULTI-TOUCH)
[x] Inisialisasi project Kotlin + Jetpack Compose (Landscape lock, Fullscreen Immersive) di /android.
[x] Implementasi pembacaan sensor TYPE_GAME_ROTATION_VECTOR dengan low-pass filter & kalibrasi titik tengah (Center Reset).
[x] Buat komponen VerticalPedalSlider multi-touch (sumbu Y 0.0f..1.0f dengan spring-return ke 0.0f saat dilepas).
[x] Buat toggle mode kemudi: Gyro Tilt vs Touch Steer Buttons (Kiri/Kanan).

FASE 3: KOMUNIKASI, TUNING & STABILITAS
[ ] Implementasi pengirim paket UDP (83Hz) + indikator ping/latency real-time di layar HP.
[ ] Tambahkan pengaturan sensitivitas gyro, deadzone, dan kurva linearitas pedal/setir (disimpan di DataStore).
[ ] Uji coba di joy.cpl Windows dan game balap (F1 / Assetto Corsa / GT), lalu build APK rilis (assembleRelease dengan keystore lokal).

FASE 4: REFACTOR UI/UX INDUSTRIAL + PROTOKOL V1.1
[x] Langkah 1 - Protokol v1.1 (tetap 20 byte, field stick/D-Pad baru) + output keyboard SendInput di server (keyboard-profile.json).
[x] Langkah 2 - Tema industrial: palet baru, monospace + tnum, bentuk tajam, garis Hairline, hapus gaya rounded-card. Termasuk: kunci landscape tetap + opsi Flip Layar 180° + SteeringMath (uji unit).
[x] Langkah 3 - Pedal: inset, 100% di 82% tinggi track + garis "100% MAX", Sticky Edge-Lock (histeresis), haptic bertingkat 25/50/75/100%; paddle shift di sisi dalam pedal.
[x] Langkah 4 - Mode Pure Cockpit / Pro Telemetry (tahan 0,5 dtk), Pause Overlay (dual-legend PS/Xbox, sumbu netral), Hz nyata + ping (PING/PONG lewat TCP).
[x] Langkah 5 - Layout Customizer (drag, resize, toggle visibility, JSON lokal) + preset GT / F1 / Rally / Casual Gamepad.
[x] Langkah 6 - Tampilan baru: latar hitam, tanpa gaya cyber (menggantikan tema Langkah 2), teks Inggris, preset disusun ulang.
[ ] Langkah 7 - Cek tampilan dan sentuhan di HP asli.

