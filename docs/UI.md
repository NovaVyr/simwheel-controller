UI & DESIGN SYSTEM

1. TAMPILAN
HP hanya alat kendali (setir + pedal); yang dilihat pemain adalah layar laptop. Jadi tampilan HP gelap, tenang, dan terbaca sekilas.
Orientasi: landscape TETAP (android:screenOrientation="landscape" + requestedOrientation LANDSCAPE / REVERSE_LANDSCAPE), sensor orientasi diabaikan. Immersive Sticky Mode (status bar & navigation bar disembunyikan).
Bahasa: semua teks di aplikasi HP bahasa Inggris, huruf biasa (bukan kapital semua).
Bentuk: bidang polos bersudut lembut (ControlShape 10dp, PanelShape 12dp di ui/theme/Theme.kt), tanpa garis tepi, gradient, atau efek menyala.
Palet (token di ui/theme/Color.kt):
- Background: #000000 (hitam penuh)   Panel (pedal, paddle, tombol): #1C1D1F   PanelRaised (drawer/toolbar): #242628
- Hairline (garis pemisah halus): #2E3033   HairlineStrong (garis yang harus terlihat): #6E7175
- Brake #B8433A = REM (juga latar pesan error di layar Connect)   Gas #437F4E = GAS
- Accent #F0EFEC = kontrol yang sedang ditekan / dipilih dan bar setir; teks di atasnya hitam
- Warning #E0A83A = peringatan (Hz turun, ping tinggi, gyro tidak ada)
- Teks: TextPrimary #F0EFEC, TextSecondary #B3B2AE, TextDim #8A8A87

Tipografi (ui/theme/Type.kt): huruf bawaan sistem, minimal 13sp (kecuali petunjuk "hold" 11sp dan label bingkai editor 12sp).
- Angka live (persentase pedal, Hz, ping) memakai SimWheelType.* dengan fontFeatureSettings "tnum" dan format LEBAR-TETAP dari ui/components/TelemetryFormat.kt (pengisi kosong FIGURE SPACE, selebar digit), supaya tidak bergeser saat nilai berubah.

Komponen dasar (ui/components): instrumentSurface(), HairlineDivider, TelemetryText, InstrumentSwitch, InstrumentSlider, RacingButton, PaddleShifter, SteeringBar, VerticalPedalSlider.

2. ORIENTASI & FLIP LAYAR
- Layar TIDAK PERNAH auto-rotate/terbalik saat HP diputar 90 derajat atau lebih untuk menyetir. (Penyebab lama: sensorLandscape di manifest.)
- Opsi "Flip Layar 180°" (Connect screen dan Quick Calibration Drawer, tersimpan di DataStore): LANDSCAPE <-> REVERSE_LANDSCAPE, untuk menyesuaikan sisi port charger sebelum bermain.
- Sudut setir dihitung dari vektor "atas dunia" pada koordinat perangkat (sensor/SteeringMath.kt), dikurangi titik tengah (Recenter). Hasilnya tidak bergantung rotasi layar, jadi Flip tidak membalik arah setir dan putaran > 90 derajat tetap kontinu. Memutar HP searah jarum jam = belok kanan di kedua orientasi.

3. TATA LETAK LAYAR UTAMA (COCKPIT LAYOUT)
Inset dari tepi layar: 28dp kiri/kanan (atau selebar poni kamera bila lebih lebar), 14dp atas/bawah (menjauhkan jempol dari gestur Android & bezel).
Sejak Langkah 5, isi cockpit TIDAK lagi memakai baris/weight tetap: setiap elemen punya rect ternormalisasi
(0..1 terhadap area setelah inset) yang bisa digeser/diubah ukurannya lewat Layout Customizer (bagian 7).
Susunan default preset GT dari kiri ke kanan:
[Pedal REM] [Paddle SHIFT DOWN (LB)] [Area Tengah] [Paddle SHIFT UP (RB)] [Pedal GAS].
Paddle menempel di sisi DALAM pedal, tinggi penuh, dalam jangkauan ibu jari.
Area Tengah (GT), dari atas:
- HUD: mode Pro/Pure, Center (luruskan gyro), Layout, Settings, Disconnect. Disconnect harus diketuk dua kali ("Quit?" muncul 3 detik).
- Baris koneksi (Pro): IP PC, Hz, ping.
- Panel setir: sudut besar + bar dari titik tengah. Di mode Gyro panel ini memakai juga tempat tombol Left/Right yang tersembunyi (LayoutMath.steeringRectInGyro), selama tempat itu tidak dipakai elemen lain.
- Mode Buttons: tombol Left dan Right di bawah panel setir.
- Bawah: DRS, ERS, Camera, Pause.

4. PEDAL (ANTI-SLIP BEZEL)
- 100% tercapai pada 82% tinggi visual track; satu garis menandai batasnya. 18% teratas = zona overtravel (angka pedal ditampilkan di sini).
- Isi warna naik dari bawah sampai garis; saat terkunci 100% seluruh pedal terisi. Ukuran angka mengikuti lebar pedal supaya "100%" tidak terpotong.
- Sticky Edge-Lock (histeresis): jari melewati garis 82% -> terkunci 100% selama jari masih menempel, sampai ke ujung bezel atas. Kunci lepas jika jari turun di bawah 76%. Jari diangkat = langsung lepas (spring-return ke 0), tanpa penahanan tambahan.
- Haptic bertingkat saat nilai NAIK melewati 25% / 50% / 75% (tick makin tegas) dan thud kuat di 100%; histeresis 4% mencegah getar berulang saat jari bergetar di ambang. Bisa dimatikan di Quick Calibration (Vibrate on pedals).
- Logika ada di input/PedalMath.kt (diuji unit test); VibrationEffect dibuat sekali di haptics/HapticEngine.kt.

5. MODE BALAP: PURE COCKPIT vs PRO TELEMETRY
Pindah mode dengan MENAHAN kapsul mode 0,5 detik (pita terang mengisi sebagai umpan balik, getar singkat saat berpindah). Sentuhan singkat tidak berbuat apa-apa. Pilihan disimpan.
- Mode 1, PURE COCKPIT (bebas distraksi): pedal tanpa angka persentase (isi + garis 100% tetap), bar setir tanpa teks, tanpa baris koneksi dan DRS/ERS/Camera, HUD hanya mode, Center, dan Layout.
- Mode 2, PRO TELEMETRY: angka pedal, panel setir dengan sudut, baris koneksi (IP PC, Hz nyata, ping nyata), tombol DRS / ERS / Camera / Pause, HUD lengkap.
- Warna koneksi: putih = sehat (Hz >= 70, ping <= 30 ms), Warning kuning = melambat.

6. PAUSE OVERLAY
Tombol PAUSE mengirim Start ke PC dan membuka overlay. Kokpit tetap tersusun di bawah overlay supaya "lepas" dari tombol PAUSE tetap terkirim.
- Selama overlay terbuka, setir/gas/rem/stick dikirim NETRAL; hanya tombol overlay yang menggerakkan menu game.
- Navigasi dual-legend: A/✕, B/○, X/□, Y/△ (huruf Xbox + simbol PlayStation digambar, bukan font), D-Pad (panah digambar).
- Restart race (QUICK RESET, bit buttons_ext QuickReset; di PC jadi tombol keyboard sesuai keyboard-profile.json, bawaan R).
- Slider live Steering Sensitivity dan Center Deadzone; tombol Center steering (menyimpan pose HP saat ditekan sebagai titik lurus: luruskan HP dulu).
- Resume = kirim Start lagi lalu tutup. Close = tutup tanpa mengirim apa pun.

7. LAYOUT CUSTOMIZER & PRESET (LANGKAH 5)
Masuk: ikon Grid di HUD (Pro: di sebelah Settings; Pure: ikon grid kecil di kanan, agar Customizer selalu bisa dibuka).
Mode edit hanya mengubah tampilan; pengiriman UDP tetap berjalan.
- Drag: tarik badan elemen untuk memindah. Posisi di-snap ke grid 40x40 (langkah 2,5% area) agar lurus/simetris; garis grid tiap 10% lebih tegas dan garis tengah terang sebagai sumbu simetri.
- Resize: tarik handle 24dp di sudut kanan-bawah elemen. Ukuran minimum per elemen (mis. pedal 5% x 30%) mencegah kontrol tak bisa dipakai.
- Visibility: chip di toolbar untuk menyembunyikan/menampilkan elemen opsional (TELEMETRI, DRS, ERS, CAM, HANDBRAKE, STEER L/R, STICK). Pedal, paddle, HUD, Steering Bar, dan PAUSE adalah elemen inti dan selalu terlihat agar Customizer tidak pernah terkunci.
- Reset mengembalikan posisi/ukuran/visibility ke preset aktif. Done menutup editor dan menyimpan. Hide options / Options melipat toolbar; saat dilipat toolbar menyusut jadi pil di tengah bawah sehingga handle resize pedal di sudut layar tetap terjangkau.
- Penyimpanan: satu string JSON di DataStore (`layout_json`) berisi preset, rect semua elemen, visibility, dan flag gyro->right stick. File rusak/kosong otomatis kembali ke preset GT.

Preset (posisi default, bisa diubah lalu disimpan sebagai layout aktif):
- GT: pedal + paddle + HUD + Steering Bar + telemetri + DRS/ERS/CAM/PAUSE standar.
- F1: paddle lebih lebar (fokus shift), DRS/ERS besar, telemetri ringkas; tombol lain disembunyikan.
- Rally: paddle shift paling lebar + tombol HANDBRAKE (B) besar dan rendah, mudah dijangkau jempol.
- Casual Gamepad: menambah STICK analog virtual (kiri bawah) dan mengaktifkan opsi "Gyro moves camera" (gyro -> Right Stick).
  Stick: X -> Right Stick X (kamera), Y -> Left Stick Y (maju/mundur). Bila opsi gyro aktif dan stick tidak
  disentuh, kemiringan HP menggerakkan Right Stick X; selama jari masih menempel stick (walau tepat di tengah),
  stick yang menang dan gyro tidak merebut kamera. Saat Pause Overlay terbuka semua stick dikirim netral.

Multi-touch: bingkai edit hanya ada saat mode edit. Di mode balapan tidak ada lapisan penangkap sentuhan,
sehingga pedal/paddle/tombol/stick tetap memiliki PointerId independen (trail braking dan shift sambil gas aman).
