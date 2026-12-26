AGENTS.md - Rules for Claude / OpenCode / Hermes Agent / Antigravity

PROJECT OVERVIEW
Aplikasi controller setir balap (Android APK + Windows 11 Desktop Receiver) dengan pedal slider vertikal (gas/rem) serta kemudi mode Gyroscope dan Tombol.

MANDATORY COMMANDS
Android Build: cd android && ./gradlew assembleDebug
Android Lint: cd android && ./gradlew lint
Windows Server Build: cd server && dotnet build -c Release
Windows Server Run: cd server && dotnet run

STRICT CODING & SECURITY RULES
1. Zero Bloat & No Suspicious Packers: Jangan gunakan UPX atau obfuscator pihak ketiga pada binary .exe agar tidak memicu false-positive Windows Defender. Gunakan driver resmi ViGEmBus (WHQL-signed).
2. Low Latency Loop: Pengiriman paket input Android ke PC wajib memakai UDP interval tetap (60Hz-100Hz / 10-16ms). Dilarang membuat alokasi objek baru di dalam loop sensor/touch (onSensorChanged / pointerInput).
3. Security First: Server PC wajib menolak semua paket UDP tanpa session_token valid dan IP yang cocok setelah handshake PIN 6-digit. Jangan pernah membuka port ke internet publik (bind hanya ke local LAN/USB subnet).
4. Multi-Touch Isolation: Pedal Gas (kanan) dan Pedal Rem (kiri) wajib menangani PointerId secara independen agar mendukung trail braking (injak gas dan rem bersamaan).
5. Workflow: Baca TASKS.md sebelum mulai, kerjakan satu task berurutan, centang [x], dan catat perubahan di docs/CHANGELOG.md.