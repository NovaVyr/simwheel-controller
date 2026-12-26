namespace SimWheel.Server;

/// <summary>
/// Tujuan akhir input dari HP (pad Xbox virtual, keyboard, dst).
/// UdpInputServer dan SessionManager hanya tahu antarmuka ini, bukan detail ViGEm/SendInput.
/// </summary>
public interface IInputSink
{
    /// <summary>True jika ada input yang sedang "ditekan" (bukan netral). Dipakai failsafe.</summary>
    bool IsActive { get; }

    /// <summary>Terapkan satu paket valid. Dipanggil dari thread UDP (hot path, tanpa alokasi).</summary>
    void Apply(in InputPacket packet);

    /// <summary>Setir lurus, gas/rem 0, SEMUA tombol (pad dan keyboard) dilepas.</summary>
    void Neutral();
}
