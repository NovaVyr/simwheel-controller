using System.Text.Json;

namespace SimWheel.Server;

/// <summary>Nama tombol HP yang boleh dipakai di file profil -> bit di paket.</summary>
public static class ButtonCatalog
{
    private static readonly Dictionary<string, (bool IsExt, ushort Mask)> Map =
        new(StringComparer.OrdinalIgnoreCase)
        {
            ["RB"] = (false, Btn.RB),
            ["LB"] = (false, Btn.LB),
            ["A"] = (false, Btn.A),
            ["B"] = (false, Btn.B),
            ["X"] = (false, Btn.X),
            ["Y"] = (false, Btn.Y),
            ["Start"] = (false, Btn.Start),
            ["Back"] = (true, BtnExt.Back),
            ["DPadUp"] = (true, BtnExt.DPadUp),
            ["DPadDown"] = (true, BtnExt.DPadDown),
            ["DPadLeft"] = (true, BtnExt.DPadLeft),
            ["DPadRight"] = (true, BtnExt.DPadRight),
            ["L3"] = (true, BtnExt.L3),
            ["R3"] = (true, BtnExt.R3),
            ["QuickReset"] = (true, BtnExt.QuickReset),
        };

    public static bool TryGet(string name, out bool isExt, out ushort mask)
    {
        if (Map.TryGetValue(name, out var v))
        {
            isExt = v.IsExt;
            mask = v.Mask;
            return true;
        }
        isExt = false;
        mask = 0;
        return false;
    }
}

/// <summary>
/// Profil output keyboard, dibaca dari keyboard-profile.json di samping SimWheel.Server.exe.
/// Jika file belum ada, dibuat otomatis dengan isi bawaan (Start -> Esc, QuickReset -> R).
/// Perubahan file berlaku setelah server dijalankan ulang.
/// </summary>
public sealed class KeyboardProfile
{
    public const string FileName = "keyboard-profile.json";
    private const int MaxBindings = 16;

    private const string DefaultJson = """
        {
          // true  = the server also presses Windows keyboard keys (through SendInput)
          // false = virtual Xbox 360 pad only
          "keyboardEnabled": true,
          "bindings": [
            // button   : button name on the phone (RB LB A B X Y Start Back DPadUp DPadDown DPadLeft DPadRight L3 R3 QuickReset)
            // key      : keyboard key (Esc Enter Tab Space Backspace Up Down Left Right A-Z 0-9 F1-F12)
            // alsoXbox : true  = the Xbox pad also receives this button
            //            false = this button is keyboard ONLY (QuickReset is always keyboard only)
            // If the game pauses twice (opens, then closes), set alsoXbox to false on Start.
            { "button": "Start", "key": "Esc", "alsoXbox": true },
            { "button": "QuickReset", "key": "R", "alsoXbox": false }
          ]
        }
        """;

    public bool Enabled { get; }
    public ResolvedBinding[] Bindings { get; }

    /// <summary>Bit yang HANYA jadi keyboard (tidak boleh sampai ke pad Xbox).</summary>
    public ushort KeyboardOnlyMain { get; }
    public ushort KeyboardOnlyExt { get; }

    private KeyboardProfile(bool enabled, ResolvedBinding[] bindings)
    {
        Enabled = enabled;
        Bindings = bindings;

        ushort main = 0, ext = 0;
        foreach (var b in bindings)
        {
            if (b.AlsoXbox) continue;
            if (b.IsExt) ext |= b.Mask; else main |= b.Mask;
        }
        KeyboardOnlyMain = main;
        KeyboardOnlyExt = ext;
    }

    public static KeyboardProfile Disabled { get; } = new(false, Array.Empty<ResolvedBinding>());

    public static KeyboardProfile LoadOrCreate()
    {
        string path = Path.Combine(AppContext.BaseDirectory, FileName);
        try
        {
            if (!File.Exists(path))
            {
                File.WriteAllText(path, DefaultJson);
                Log.Info($"Default keyboard profile created: {path}");
            }
            return Parse(File.ReadAllText(path), path);
        }
        catch (Exception ex)
        {
            Log.Warn($"Could not read the keyboard profile ({ex.Message}). Keyboard output is off.");
            return Disabled;
        }
    }

    private static KeyboardProfile Parse(string json, string path)
    {
        var options = new JsonSerializerOptions
        {
            PropertyNameCaseInsensitive = true,
            ReadCommentHandling = JsonCommentHandling.Skip,
            AllowTrailingCommas = true,
        };

        KeyboardProfileFile? file = JsonSerializer.Deserialize<KeyboardProfileFile>(json, options);
        if (file is null || !file.KeyboardEnabled)
        {
            Log.Info("Keyboard output: OFF (keyboardEnabled = false).");
            return Disabled;
        }

        var list = new List<ResolvedBinding>();
        foreach (KeyboardBindingEntry e in file.Bindings ?? new List<KeyboardBindingEntry>())
        {
            if (list.Count >= MaxBindings) { Log.Warn($"Only {MaxBindings} bindings are allowed. The rest are ignored."); break; }

            if (e.Button is null || !ButtonCatalog.TryGet(e.Button, out bool isExt, out ushort mask))
            {
                Log.Warn($"Binding skipped: unknown phone button '{e.Button}' (see {path}).");
                continue;
            }
            if (e.Key is null || !KeyWhitelist.TryGet(e.Key, out ushort scan, out bool extended))
            {
                Log.Warn($"Binding skipped: keyboard key '{e.Key}' is not allowed.");
                continue;
            }

            // QuickReset tidak punya padanan di Xbox -> selalu keyboard saja.
            bool alsoXbox = e.AlsoXbox && !(isExt && mask == BtnExt.QuickReset);
            list.Add(new ResolvedBinding(isExt, mask, scan, extended, alsoXbox));
        }

        var profile = new KeyboardProfile(true, list.ToArray());
        Log.Ok($"Keyboard output: ON, bindings: {list.Count} ({path}).");
        return profile;
    }
}

// DTO untuk JSON (internal supaya aman dipakai System.Text.Json)
internal sealed class KeyboardProfileFile
{
    public bool KeyboardEnabled { get; set; } = true;
    public List<KeyboardBindingEntry>? Bindings { get; set; }
}

internal sealed class KeyboardBindingEntry
{
    public string? Button { get; set; }
    public string? Key { get; set; }
    public bool AlsoXbox { get; set; }
}
