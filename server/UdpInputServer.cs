using System.Diagnostics;
using System.Net;
using System.Net.Sockets;

namespace SimWheel.Server;

/// <summary>
/// Penerima paket input 20-byte. Thread khusus, tanpa alokasi di jalur paket (hot path).
/// Urutan validasi: panjang -> ada sesi -> IP cocok -> token cocok -> seq lebih baru.
/// Failsafe: tidak ada paket valid > 500 ms -> gas/rem/setir/tombol direset netral.
/// </summary>
public sealed class UdpInputServer : IDisposable
{
    private readonly Socket _socket;
    private readonly IInputSink _sink;
    private readonly SessionManager _sessions;

    private Thread? _thread;
    private volatile bool _running;
    private long _lastValidTicks;
    private long _accepted;
    private long _dropped;

    public long Accepted => Interlocked.Read(ref _accepted);
    public long Dropped => Interlocked.Read(ref _dropped);

    public UdpInputServer(IInputSink sink, SessionManager sessions)
    {
        _sink = sink;
        _sessions = sessions;
        _socket = new Socket(AddressFamily.InterNetwork, SocketType.Dgram, ProtocolType.Udp);
        _socket.Bind(new IPEndPoint(IPAddress.Any, AppConfig.UdpPort));
    }

    public void Start()
    {
        _running = true;
        _thread = new Thread(Loop)
        {
            Name = "udp-input",
            IsBackground = true,
            Priority = ThreadPriority.AboveNormal,
        };
        _thread.Start();
    }

    private void Loop()
    {
        var buffer = new byte[2048];                                   // dialokasi sekali
        var from = new SocketAddress(AddressFamily.InterNetwork);     // dipakai ulang tiap paket
        _lastValidTicks = Stopwatch.GetTimestamp();

        while (_running)
        {
            try
            {
                Housekeeping(Stopwatch.GetTimestamp());

                // Tunggu data maks 20 ms supaya failsafe tetap dicek walau HP diam
                if (!_socket.Poll(20_000, SelectMode.SelectRead)) continue;

                int len = _socket.ReceiveFrom(buffer, SocketFlags.None, from);
                HandleDatagram(buffer.AsSpan(0, len), from);
            }
            catch (ObjectDisposedException)
            {
                break;
            }
            catch (SocketException)
            {
                if (!_running) break;
                Interlocked.Increment(ref _dropped);
                Thread.Sleep(1);
            }
        }
    }

    private void HandleDatagram(ReadOnlySpan<byte> data, SocketAddress from)
    {
        if (!InputPacket.TryParse(data, out InputPacket p)) { Drop(); return; }

        Session? s = _sessions.Current;
        if (s is null) { Drop(); return; }

        // IP pengirim harus sama dengan IP yang dikunci saat handshake
        if (from.Size < 8 || IpPacker.Pack(from[4], from[5], from[6], from[7]) != s.ClientIpRaw) { Drop(); return; }

        if (p.Token != s.Token) { Drop(); return; }

        // Anti-replay: seq harus lebih besar dari yang terakhir diterima
        if (s.HasSeq && p.Seq <= s.LastSeq) { Drop(); return; }
        s.HasSeq = true;
        s.LastSeq = p.Seq;

        long now = Stopwatch.GetTimestamp();
        _lastValidTicks = now;
        s.LastPacketTicks = now;

        if ((p.Buttons & Btn.ResetAll) != 0)
        {
            _sessions.End(s, "RESET_ALL from the phone");
            return;
        }

        _sink.Apply(in p);
        Interlocked.Increment(ref _accepted);
    }

    private void Housekeeping(long now)
    {
        // Failsafe 500 ms
        if (_sink.IsActive && ElapsedMs(_lastValidTicks, now) > AppConfig.FailsafeMs)
        {
            _sink.Neutral();
            Log.Warn($"FAILSAFE: no valid packet for {AppConfig.FailsafeMs} ms -> gas, brake, and steering reset to neutral.");
        }

        // Sesi yang sudah "mati" (HP hilang tanpa menutup TCP) dilepas supaya HP lain bisa pairing
        Session? s = _sessions.Current;
        if (s is not null && ElapsedMs(s.LastPacketTicks, now) > AppConfig.SessionIdleMs)
        {
            _sessions.End(s, $"no UDP packets for {AppConfig.SessionIdleMs / 1000} seconds");
        }
    }

    private void Drop() => Interlocked.Increment(ref _dropped);

    private static long ElapsedMs(long fromTicks, long toTicks) => (toTicks - fromTicks) * 1000 / Stopwatch.Frequency;

    public void Dispose()
    {
        _running = false;
        try { _socket.Close(); } catch { /* abaikan */ }
        _thread?.Join(500);
    }
}
