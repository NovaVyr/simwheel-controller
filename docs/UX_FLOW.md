UX FLOW

1. LAUNCH & PERMISSION CHECK
Buka APK -> Cek sensor gyroscope -> Masuk ke layar Connect.

2. PAIRING SCREEN (CONNECT)
Input IP Laptop (atau auto-discovery UDP broadcast lokal) + PIN 6-Digit yang tampil di layar CMD/Tray laptop -> Klik Connect.

3. ACTIVE COCKPIT (DRIVING STATE)
- Layar dikunci landscape TETAP (tidak auto-rotate, tidak terbalik walau HP diputar 90 derajat atau lebih) dan mencegah layar mati (FLAG_KEEP_SCREEN_ON).
- Pengguna meletakkan jempol di slider Gas/Rem dan memiringkan HP untuk belok.
- Ketuk Recenter kapan saja untuk menetapkan posisi HP saat ini sebagai titik lurus (0 derajat).

4. QUICK CALIBRATION DRAWER (OVERLAY)
Ketuk ikon gerigi -> Muncul panel geser tanpa memutus koneksi untuk mengatur:
- Switch Mode Kemudi (Gyroscope / Buttons)
- Steering Sensitivity (0.5x - 2.5x) & Center Deadzone (0% - 15%)
- Haptic Vibration saat pindah gigi (Shift Up/Down).
- Flip Layar 180° (juga ada di layar Connect) untuk menyesuaikan posisi port charger kiri/kanan sebelum bermain.

4b. MODE BALAP & PAUSE
- Tahan kapsul mode 0,5 detik: Pure Cockpit <-> Pro Telemetry (Pro memuat Hz/ping nyata dan tombol bantuan balap).
- Ketuk PAUSE: Start terkirim ke PC dan Pause Overlay terbuka (setir/gas/rem dikirim netral). Navigasi menu dengan A/B/X/Y + D-Pad, atur sensitivitas/deadzone/re-center langsung, lalu Resume.

4c. LAYOUT CUSTOMIZER
- Ketuk ikon Grid di HUD (Pro maupun Pure) untuk masuk mode edit (pengiriman input tetap berjalan).
- Tarik elemen untuk memindah (snap ke grid 40x40 / 2,5%); tarik handle kanan-bawah untuk mengubah ukuran.
- Toolbar: pilih preset GT / F1 / RALLY / CASUAL, toggle tombol opsional (TELEMETRI, DRS, ERS, CAM, HANDBRAKE, STEER L/R, STICK), aktifkan "Gyro moves camera", Reset ke preset, lalu Done. Hide options / Options melipat toolbar jadi pil kecil di tengah bawah.
- Preset Casual Gamepad menampilkan stick analog virtual: X menggerakkan Right Stick (kamera), Y menggerakkan Left Stick (maju/mundur).
- Konfigurasi disimpan otomatis sebagai JSON di DataStore; buka aplikasi lagi dan layout terakhir tetap dipakai.

5. DISCONNECT / FAILSAFE
Ketuk Disconnect atau tutup aplikasi -> Kirim paket RESET_ALL ke PC -> Kembali ke layar Connect.