using System.Runtime.InteropServices;

namespace SimWheel.Server;

/// <summary>Satu aturan "tombol HP -> tombol keyboard" yang sudah divalidasi (hasil KeyboardProfile).</summary>
public readonly record struct ResolvedBinding(
    bool IsExt,        // true: bit ada di buttons_ext, false: di buttons_bitmask
    ushort Mask,       // satu bit tombol HP
    ushort ScanCode,   // scancode hardware (set 1)
    bool Extended,     // tombol berawalan E0 (panah)
    bool AlsoXbox);    // true: Xbox 360 virtual tetap menerima tombol ini

/// <summary>
/// Daftar tombol keyboard yang BOLEH dipicu dari HP.
/// Sengaja TIDAK ada Ctrl / Alt / Shift / Win / Del: perangkat di jaringan tidak bisa menyuruh server
/// menekan Win+R atau Alt+F4 walaupun sesi dibajak. HP hanya mengirim bit tombol; tombol keyboard-nya
/// ditentukan oleh file profil di PC, bukan oleh paket jaringan.
/// </summary>
public static class KeyWhitelist
{
    private static readonly Dictionary<string, (ushort Scan, bool Extended)> Keys = Build();

    public static bool TryGet(string name, out ushort scan, out bool extended)
    {
        if (Keys.TryGetValue(name, out var k))
        {
            scan = k.Scan;
            extended = k.Extended;
            return true;
        }
        scan = 0;
        extended = false;
        return false;
    }

    private static Dictionary<string, (ushort, bool)> Build()
    {
        var d = new Dictionary<string, (ushort, bool)>(StringComparer.OrdinalIgnoreCase)
        {
            ["Esc"] = (0x01, false),
            ["Escape"] = (0x01, false),
            ["Backspace"] = (0x0E, false),
            ["Tab"] = (0x0F, false),
            ["Enter"] = (0x1C, false),
            ["Space"] = (0x39, false),
            ["Up"] = (0x48, true),
            ["Left"] = (0x4B, true),
            ["Right"] = (0x4D, true),
            ["Down"] = (0x50, true),
            ["F11"] = (0x57, false),
            ["F12"] = (0x58, false),
        };

        AddRow(d, "1234567890", 0x02);
        AddRow(d, "QWERTYUIOP", 0x10);
        AddRow(d, "ASDFGHJKL", 0x1E);
        AddRow(d, "ZXCVBNM", 0x2C);
        for (int i = 0; i < 10; i++) d[$"F{i + 1}"] = ((ushort)(0x3B + i), false);   // F1..F10

        return d;
    }

    private static void AddRow(Dictionary<string, (ushort, bool)> d, string keys, int firstScan)
    {
        for (int i = 0; i < keys.Length; i++)
            d[keys[i].ToString()] = ((ushort)(firstScan + i), false);
    }
}

/// <summary>
/// Menekan/melepas tombol keyboard Windows lewat SendInput memakai SCANCODE
/// (game DirectInput/RawInput sering mengabaikan virtual-key).
/// Tombol ditahan selama tombol di HP ditahan, dilepas saat HP melepas, dan WAJIB dilepas semua
/// lewat ReleaseAll() saat failsafe / sesi berakhir / server berhenti (tidak boleh ada tombol nyangkut).
/// BUKAN thread-safe sendiri: OutputRouter yang mengunci.
/// Catatan UIPI: jika game berjalan sebagai Administrator, server juga harus dijalankan sebagai Administrator.
/// </summary>
public sealed class KeyboardOutput
{
    private readonly ResolvedBinding[] _bindings;
    private readonly bool[] _down;
    private readonly INPUT[] _buf = new INPUT[1];      // dipakai ulang, tanpa alokasi per tombol
    private readonly int _cbSize = Marshal.SizeOf<INPUT>();
    private volatile bool _anyDown;
    private bool _warnedFailure;

    public KeyboardOutput(ResolvedBinding[] bindings)
    {
        _bindings = bindings;
        _down = new bool[bindings.Length];
    }

    /// <summary>True jika ada tombol keyboard yang sedang ditahan.</summary>
    public bool AnyDown => _anyDown;

    public void Update(ushort buttons, ushort ext)
    {
        bool any = false;
        for (int i = 0; i < _bindings.Length; i++)
        {
            ref readonly ResolvedBinding b = ref _bindings[i];
            bool want = ((b.IsExt ? ext : buttons) & b.Mask) != 0;
            if (want != _down[i])
            {
                Send(in b, want);
                _down[i] = want;
            }
            any |= _down[i];
        }
        _anyDown = any;
    }

    public void ReleaseAll()
    {
        for (int i = 0; i < _bindings.Length; i++)
        {
            if (!_down[i]) continue;
            Send(in _bindings[i], false);
            _down[i] = false;
        }
        _anyDown = false;
    }

    private void Send(in ResolvedBinding b, bool down)
    {
        uint flags = Native.KEYEVENTF_SCANCODE;
        if (b.Extended) flags |= Native.KEYEVENTF_EXTENDEDKEY;
        if (!down) flags |= Native.KEYEVENTF_KEYUP;

        _buf[0] = new INPUT
        {
            type = Native.INPUT_KEYBOARD,
            u = new InputUnion { ki = new KEYBDINPUT { wVk = 0, wScan = b.ScanCode, dwFlags = flags } },
        };

        uint sent = Native.SendInput(1, _buf, _cbSize);
        if (sent == 0 && !_warnedFailure)
        {
            _warnedFailure = true;
            Log.Warn("SendInput failed (keyboard key not sent). If the game runs as Administrator, run the server as Administrator too.");
        }
    }

    // ---- P/Invoke ----

    private static class Native
    {
        public const uint INPUT_KEYBOARD = 1;
        public const uint KEYEVENTF_EXTENDEDKEY = 0x0001;
        public const uint KEYEVENTF_KEYUP = 0x0002;
        public const uint KEYEVENTF_SCANCODE = 0x0008;

        [DllImport("user32.dll", SetLastError = true)]
        public static extern uint SendInput(uint nInputs, INPUT[] pInputs, int cbSize);
    }

    [StructLayout(LayoutKind.Sequential)]
    private struct INPUT
    {
        public uint type;
        public InputUnion u;
    }

    // Union harus memuat MOUSEINPUT (anggota terbesar) supaya ukuran INPUT benar (40 byte di x64).
    [StructLayout(LayoutKind.Explicit)]
    private struct InputUnion
    {
        [FieldOffset(0)] public MOUSEINPUT mi;
        [FieldOffset(0)] public KEYBDINPUT ki;
    }

    [StructLayout(LayoutKind.Sequential)]
    private struct MOUSEINPUT
    {
        public int dx;
        public int dy;
        public uint mouseData;
        public uint dwFlags;
        public uint time;
        public IntPtr dwExtraInfo;
    }

    [StructLayout(LayoutKind.Sequential)]
    private struct KEYBDINPUT
    {
        public ushort wVk;
        public ushort wScan;
        public uint dwFlags;
        public uint time;
        public IntPtr dwExtraInfo;
    }
}
