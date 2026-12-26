namespace SimWheel.Server;

/// <summary>
/// Membagi satu paket HP ke dua tujuan: pad Xbox 360 virtual (ViGEmBus) dan keyboard Windows (SendInput).
/// Satu kunci (lock) untuk keduanya, jadi Neutral() dari thread TCP tidak bisa bentrok dengan Apply() thread UDP.
/// </summary>
public sealed class OutputRouter : IInputSink, IDisposable
{
    private readonly object _gate = new();
    private readonly VirtualPad _pad;
    private readonly KeyboardOutput? _keys;
    private readonly ushort _xboxMainMask;   // tombol yang BOLEH sampai ke pad Xbox
    private readonly ushort _xboxExtMask;
    private bool _disposed;

    public OutputRouter(VirtualPad pad, KeyboardProfile profile)
    {
        _pad = pad;
        _xboxMainMask = (ushort)(VirtualPad.MappedButtons & ~profile.KeyboardOnlyMain);
        _xboxExtMask = (ushort)(VirtualPad.MappedExt & ~profile.KeyboardOnlyExt);
        _keys = profile.Enabled && profile.Bindings.Length > 0 ? new KeyboardOutput(profile.Bindings) : null;
    }

    public bool IsActive => _pad.IsActive || (_keys?.AnyDown ?? false);

    public void Apply(in InputPacket p)
    {
        lock (_gate)
        {
            if (_disposed) return;

            _pad.Apply(new PadReport(
                LeftX: p.Steer,
                LeftY: StickScale.ToAxis16(p.LeftY),
                RightX: StickScale.ToAxis16(p.RightX),
                RightY: StickScale.ToAxis16(p.RightY),
                LeftTrigger: p.Brake,
                RightTrigger: p.Gas,
                Buttons: (ushort)(p.Buttons & _xboxMainMask),
                Ext: (ushort)(p.ButtonsExt & _xboxExtMask)));

            _keys?.Update(p.Buttons, p.ButtonsExt);
        }
    }

    public void Neutral()
    {
        lock (_gate)
        {
            if (_disposed) return;
            _pad.Neutral();
            _keys?.ReleaseAll();
        }
    }

    public void Dispose()
    {
        lock (_gate)
        {
            if (_disposed) return;
            _keys?.ReleaseAll();
            _disposed = true;
            _pad.Dispose();
        }
    }
}
