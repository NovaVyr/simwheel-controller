using System.Buffers.Binary;
using System.Diagnostics;
using System.Net;
using System.Net.Sockets;
using System.Security.Cryptography;

namespace SimWheel.Server;

/// <summary>Satu sesi = satu HP yang sudah lolos PIN. IP-nya "dikunci" ke sesi ini.</summary>
public sealed class Session
{
    public IPAddress ClientAddress { get; }
    public uint ClientIpRaw { get; }     // 4 byte IP, dikemas lewat IpPacker (tanpa alokasi saat dibandingkan)
    public byte[] TokenFull { get; }     // 32 byte, dikirim ke HP lewat TCP
    public uint Token { get; }           // 4 byte pertama TokenFull, dipakai di paket UDP
    public TcpClient Tcp { get; }

    // Field di bawah hanya disentuh thread UDP
    public bool HasSeq;
    public uint LastSeq;
    public long LastPacketTicks;

    private int _ended;

    public Session(IPAddress clientAddress, TcpClient tcp)
    {
        ClientAddress = clientAddress;
        Tcp = tcp;
        TokenFull = RandomNumberGenerator.GetBytes(AppConfig.SessionTokenBytes);
        Token = BinaryPrimitives.ReadUInt32LittleEndian(TokenFull);

        byte[] ip = clientAddress.GetAddressBytes();
        ClientIpRaw = IpPacker.Pack(ip[0], ip[1], ip[2], ip[3]);
        LastPacketTicks = Stopwatch.GetTimestamp();
    }

    /// <summary>True hanya untuk pemanggil pertama (supaya penutupan sesi idempoten).</summary>
    public bool TryMarkEnded() => Interlocked.Exchange(ref _ended, 1) == 0;
}

public static class IpPacker
{
    public static uint Pack(byte a, byte b, byte c, byte d) => (uint)(a | (b << 8) | (c << 16) | (d << 24));
}

/// <summary>Maksimal 1 sesi aktif. Sesi berakhir -> controller dinetralkan -> IP dibebaskan.</summary>
public sealed class SessionManager
{
    private readonly object _gate = new();
    private readonly IInputSink _sink;
    private volatile Session? _current;

    public SessionManager(IInputSink sink) => _sink = sink;

    public Session? Current => _current;

    /// <summary>
    /// Mulai sesi baru setelah PIN benar.
    /// IP lain saat sesi aktif -> ditolak (BUSY). IP yang sama (app HP di-restart) -> sesi lama diganti.
    /// </summary>
    public bool TryStart(IPAddress remoteIp, TcpClient tcp, out Session? session)
    {
        lock (_gate)
        {
            Session? existing = _current;
            if (existing is not null)
            {
                if (!existing.ClientAddress.Equals(remoteIp))
                {
                    Log.Warn($"Correct PIN from {remoteIp}, but session {existing.ClientAddress} is still active -> BUSY.");
                    session = null;
                    return false;
                }
                EndLocked(existing, "replaced by a new session from the same IP");
            }

            session = new Session(remoteIp, tcp);
            _current = session;
            Log.Ok($"Session started. Phone IP locked: {remoteIp}");
            return true;
        }
    }

    public void End(Session session, string reason)
    {
        lock (_gate) EndLocked(session, reason);
    }

    public void Shutdown()
    {
        lock (_gate)
        {
            Session? s = _current;
            if (s is not null) EndLocked(s, "server stopped");
            _sink.Neutral();
        }
    }

    private void EndLocked(Session session, string reason)
    {
        if (!session.TryMarkEnded()) return;

        if (ReferenceEquals(_current, session)) _current = null;
        _sink.Neutral();
        try { session.Tcp.Close(); } catch { /* sudah tertutup */ }

        Log.Info($"Session {session.ClientAddress} ended: {reason}. Controller reset to neutral.");
    }
}
