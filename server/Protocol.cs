using System.Buffers.Binary;

namespace SimWheel.Server;

/// <summary>
/// Layout paket UDP 20 byte, protokol v1.1 (SEMUA angka LITTLE-ENDIAN).
///  0..3   session_token   (uint32)  = 4 byte pertama dari token 32-byte hasil handshake
///  4..7   seq_num         (uint32)  naik terus; paket dengan seq lama/duplikat ditolak
///  8..9   steer_axis      (int16)   -32768..32767, 0 = lurus          -> Left Stick X
///  10     gas_pedal       (uint8)   0..255                            -> Right Trigger
///  11     brake_pedal     (uint8)   0..255                            -> Left Trigger
///  12..13 buttons_bitmask (uint16)  lihat kelas Btn
///  14..15 buttons_ext     (uint16)  lihat kelas BtnExt                (BARU v1.1)
///  16     left_stick_y    (int8)    -127..127, + = atas               -> Left Stick Y   (BARU)
///  17     right_stick_x   (int8)    -127..127, + = kanan              -> Right Stick X  (BARU)
///  18     right_stick_y   (int8)    -127..127, + = atas               -> Right Stick Y  (BARU)
///  19     flags           (uint8)   CADANGAN (isi 0, diabaikan server)
///
/// Kompatibel mundur: HP lama mengisi byte 14..19 dengan 0, artinya semua field baru netral.
/// </summary>
public static class PacketLayout
{
    public const int Size = 20;
}

/// <summary>Bit pada buttons_bitmask (byte 12..13). HP dan PC HARUS memakai tabel yang sama.</summary>
public static class Btn
{
    public const ushort RB = 1 << 0;        // Shift Up
    public const ushort LB = 1 << 1;        // Shift Down
    public const ushort A = 1 << 2;
    public const ushort B = 1 << 3;
    public const ushort X = 1 << 4;
    public const ushort Y = 1 << 5;         // DRS / Nitro
    public const ushort Start = 1 << 6;     // Pause
    public const ushort ResetAll = 1 << 15; // RESET_ALL: HP menutup sesi (tombol Disconnect)
}

/// <summary>Bit pada buttons_ext (byte 14..15). Tabel yang sama dipakai di Android (BtnExt).</summary>
public static class BtnExt
{
    public const ushort DPadUp = 1 << 0;
    public const ushort DPadDown = 1 << 1;
    public const ushort DPadLeft = 1 << 2;
    public const ushort DPadRight = 1 << 3;
    public const ushort Back = 1 << 4;
    public const ushort L3 = 1 << 5;          // klik Left Stick
    public const ushort R3 = 1 << 6;          // klik Right Stick
    public const ushort QuickReset = 1 << 7;  // tombol utilitas: TIDAK dikirim ke Xbox, hanya bisa jadi tombol keyboard
}

public static class StickScale
{
    /// <summary>int8 (-127..127) -> int16 XInput. -128 dianggap -127 supaya simetris. 127 * 258 = 32766.</summary>
    public static short ToAxis16(sbyte value)
    {
        int v = value < -127 ? -127 : value;
        return (short)(v * 258);
    }
}

/// <summary>Hasil parsing paket. struct = tanpa alokasi heap.</summary>
public readonly struct InputPacket
{
    public uint Token { get; init; }
    public uint Seq { get; init; }
    public short Steer { get; init; }
    public byte Gas { get; init; }
    public byte Brake { get; init; }
    public ushort Buttons { get; init; }
    public ushort ButtonsExt { get; init; }
    public sbyte LeftY { get; init; }
    public sbyte RightX { get; init; }
    public sbyte RightY { get; init; }
    public byte Flags { get; init; }

    public static bool TryParse(ReadOnlySpan<byte> data, out InputPacket packet)
    {
        if (data.Length != PacketLayout.Size)
        {
            packet = default;
            return false;
        }

        packet = new InputPacket
        {
            Token = BinaryPrimitives.ReadUInt32LittleEndian(data.Slice(0, 4)),
            Seq = BinaryPrimitives.ReadUInt32LittleEndian(data.Slice(4, 4)),
            Steer = BinaryPrimitives.ReadInt16LittleEndian(data.Slice(8, 2)),
            Gas = data[10],
            Brake = data[11],
            Buttons = BinaryPrimitives.ReadUInt16LittleEndian(data.Slice(12, 2)),
            ButtonsExt = BinaryPrimitives.ReadUInt16LittleEndian(data.Slice(14, 2)),
            LeftY = (sbyte)data[16],
            RightX = (sbyte)data[17],
            RightY = (sbyte)data[18],
            Flags = data[19],
        };
        return true;
    }
}
