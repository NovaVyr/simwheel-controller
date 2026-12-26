namespace SimWheel.Server;

/// <summary>Semua konstanta konfigurasi di satu tempat.</summary>
public static class AppConfig
{
    // Port (bebas diganti, tapi HP harus memakai port yang sama)
    public const int TcpPort = 38400;   // handshake PIN
    public const int UdpPort = 38401;   // paket input 20-byte

    // Keamanan PIN
    public const int PinMaxAttempts = 3;        // maksimal salah berturut-turut
    public const int PinCooldownSeconds = 30;   // kunci setelah 3x salah
    public const int SessionTokenBytes = 32;    // panjang token sesi

    // Batas handshake TCP
    public const int AuthTimeoutMs = 5_000;          // HP harus kirim "AUTH <pin>" dalam 5 detik
    public const int MaxPendingAuthConnections = 4;  // koneksi autentikasi bersamaan
    public const int MaxHandshakeLineBytes = 64;     // anti-spam baris panjang

    // Failsafe & sesi
    public const int FailsafeMs = 500;          // tanpa paket valid > 500 ms -> reset netral
    public const int SessionIdleMs = 15_000;    // tanpa paket valid > 15 dtk -> sesi dilepas
}
