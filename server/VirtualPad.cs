using Nefarius.ViGEm.Client;
using Nefarius.ViGEm.Client.Targets;
using Nefarius.ViGEm.Client.Targets.Xbox360;

namespace SimWheel.Server;

/// <summary>Satu "foto" kondisi pad Xbox 360. record struct = bandingannya murah dan tanpa alokasi.</summary>
public readonly record struct PadReport(
    short LeftX, short LeftY,
    short RightX, short RightY,
    byte LeftTrigger, byte RightTrigger,
    ushort Buttons, ushort Ext)
{
    public bool IsNeutral => Equals(default(PadReport));
}

/// <summary>
/// Pembungkus controller Xbox 360 virtual (ViGEmBus).
/// Steer -> Left Stick X, Gas -> Right Trigger, Brake -> Left Trigger, plus stick/D-Pad/Back/L3/R3 dari protokol v1.1.
/// Thread-safe: dipanggil dari thread UDP dan thread TCP.
/// </summary>
public sealed class VirtualPad : IDisposable
{
    public const ushort MappedButtons = Btn.RB | Btn.LB | Btn.A | Btn.B | Btn.X | Btn.Y | Btn.Start;

    // QuickReset sengaja tidak ada: itu tombol utilitas khusus keyboard.
    public const ushort MappedExt = BtnExt.DPadUp | BtnExt.DPadDown | BtnExt.DPadLeft | BtnExt.DPadRight
                                    | BtnExt.Back | BtnExt.L3 | BtnExt.R3;

    private readonly object _gate = new();
    private readonly ViGEmClient _client;
    private readonly IXbox360Controller _pad;

    private bool _hasLast;
    private PadReport _last;
    private volatile bool _active;
    private bool _disposed;

    public VirtualPad()
    {
        _client = new ViGEmClient();   // melempar exception jika ViGEmBus belum terpasang
        try
        {
            _pad = _client.CreateXbox360Controller();
            _pad.AutoSubmitReport = false;   // kita kirim 1 report per paket (SubmitReport)
            _pad.Connect();
        }
        catch
        {
            _client.Dispose();
            throw;
        }

        Neutral();
    }

    /// <summary>True jika ada input yang sedang "ditekan" (bukan netral).</summary>
    public bool IsActive => _active;

    /// <summary>Report terakhir yang dikirim ke driver (untuk tampilan/diagnostik).</summary>
    public PadReport Last => _last;

    public void Apply(in PadReport report)
    {
        // Pengaman: hanya bit yang memang punya padanan di Xbox 360 yang lolos.
        PadReport r = report with
        {
            Buttons = (ushort)(report.Buttons & MappedButtons),
            Ext = (ushort)(report.Ext & MappedExt),
        };

        lock (_gate)
        {
            if (_disposed) return;

            // Tidak ada perubahan -> tidak perlu kirim report ke driver
            if (_hasLast && r == _last) return;

            _pad.SetAxisValue(Xbox360Axis.LeftThumbX, r.LeftX);
            _pad.SetAxisValue(Xbox360Axis.LeftThumbY, r.LeftY);
            _pad.SetAxisValue(Xbox360Axis.RightThumbX, r.RightX);
            _pad.SetAxisValue(Xbox360Axis.RightThumbY, r.RightY);
            _pad.SetSliderValue(Xbox360Slider.LeftTrigger, r.LeftTrigger);
            _pad.SetSliderValue(Xbox360Slider.RightTrigger, r.RightTrigger);

            _pad.SetButtonState(Xbox360Button.RightShoulder, (r.Buttons & Btn.RB) != 0);
            _pad.SetButtonState(Xbox360Button.LeftShoulder, (r.Buttons & Btn.LB) != 0);
            _pad.SetButtonState(Xbox360Button.A, (r.Buttons & Btn.A) != 0);
            _pad.SetButtonState(Xbox360Button.B, (r.Buttons & Btn.B) != 0);
            _pad.SetButtonState(Xbox360Button.X, (r.Buttons & Btn.X) != 0);
            _pad.SetButtonState(Xbox360Button.Y, (r.Buttons & Btn.Y) != 0);
            _pad.SetButtonState(Xbox360Button.Start, (r.Buttons & Btn.Start) != 0);

            _pad.SetButtonState(Xbox360Button.Up, (r.Ext & BtnExt.DPadUp) != 0);
            _pad.SetButtonState(Xbox360Button.Down, (r.Ext & BtnExt.DPadDown) != 0);
            _pad.SetButtonState(Xbox360Button.Left, (r.Ext & BtnExt.DPadLeft) != 0);
            _pad.SetButtonState(Xbox360Button.Right, (r.Ext & BtnExt.DPadRight) != 0);
            _pad.SetButtonState(Xbox360Button.Back, (r.Ext & BtnExt.Back) != 0);
            _pad.SetButtonState(Xbox360Button.LeftThumb, (r.Ext & BtnExt.L3) != 0);
            _pad.SetButtonState(Xbox360Button.RightThumb, (r.Ext & BtnExt.R3) != 0);

            _pad.SubmitReport();

            _last = r;
            _hasLast = true;
            _active = !r.IsNeutral;
        }
    }

    /// <summary>Semua stick di tengah, trigger 0, semua tombol dilepas.</summary>
    public void Neutral() => Apply(default(PadReport));

    public void Dispose()
    {
        lock (_gate)
        {
            if (_disposed) return;
            Neutral();
            _disposed = true;
            try { _pad.Disconnect(); } catch { /* abaikan */ }
            _client.Dispose();
        }
    }
}
