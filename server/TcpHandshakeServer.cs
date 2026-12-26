using System.Net;
using System.Net.Sockets;
using System.Text;

namespace SimWheel.Server;

/// <summary>
/// Handshake TCP (teks, 1 baris per pesan, diakhiri '\n'):
///   HP  -> PC : AUTH 123456
///   PC  -> HP : OK &lt;token 64 hex = 32 byte&gt; &lt;portUdp&gt;
///               FAIL BAD_PIN &lt;sisaPercobaan&gt; | FAIL COOLDOWN &lt;detik&gt; | FAIL BUSY | FAIL BAD_REQUEST
/// Setelah OK koneksi TCP dibiarkan terbuka sebagai "penanda sesi" (satu baris per pesan, diakhiri '\n'):
///   HP -> PC : PING &lt;id&gt;   (id = angka 1..19 digit)   PC -> HP : PONG &lt;id&gt;   (untuk mengukur ping di HP)
///   HP -> PC : BYE
/// TCP ditutup / HP kirim "BYE" -> sesi berakhir. Baris lain diabaikan.
/// </summary>
public sealed class TcpHandshakeServer
{
    private readonly TcpListener _listener = new(IPAddress.Any, AppConfig.TcpPort);
    private readonly PinAuthenticator _auth;
    private readonly SessionManager _sessions;
    private readonly SemaphoreSlim _authSlots = new(AppConfig.MaxPendingAuthConnections);

    public TcpHandshakeServer(PinAuthenticator auth, SessionManager sessions)
    {
        _auth = auth;
        _sessions = sessions;
    }

    public void Start() => _listener.Start(16);

    public async Task RunAsync(CancellationToken ct)
    {
        try
        {
            while (!ct.IsCancellationRequested)
            {
                TcpClient client;
                try
                {
                    client = await _listener.AcceptTcpClientAsync(ct);
                }
                catch (SocketException ex) when (!ct.IsCancellationRequested)
                {
                    Log.Warn($"Accept failed: {ex.SocketErrorCode}");
                    await Task.Delay(100, ct);
                    continue;
                }

                _ = HandleClientAsync(client, ct);   // fire-and-forget; semua exception ditangani di dalam
            }
        }
        catch (OperationCanceledException) { /* berhenti normal */ }
        finally
        {
            _listener.Stop();
        }
    }

    private async Task HandleClientAsync(TcpClient client, CancellationToken ct)
    {
        Session? session = null;
        try
        {
            using (client)
            {
                if (client.Client.RemoteEndPoint is not IPEndPoint remote) return;
                IPAddress ip = remote.Address.IsIPv4MappedToIPv6 ? remote.Address.MapToIPv4() : remote.Address;

                if (!NetworkGuard.IsAllowed(ip))
                {
                    Log.Warn($"Connection from {ip} rejected: not on the local network.");
                    return;
                }

                client.NoDelay = true;
                NetworkStream stream = client.GetStream();

                session = await AuthenticateAsync(client, stream, ip, ct);
                if (session is null) return;

                await HoldSessionOpenAsync(stream, ct);
            }
        }
        catch (OperationCanceledException) { /* server berhenti */ }
        catch (Exception ex) when (ex is IOException or SocketException or ObjectDisposedException)
        {
            /* HP putus mendadak */
        }
        catch (Exception ex)
        {
            Log.Error($"Unexpected handshake error: {ex.Message}");
        }
        finally
        {
            if (session is not null) _sessions.End(session, "TCP connection closed");
        }
    }

    private async Task<Session?> AuthenticateAsync(TcpClient client, NetworkStream stream, IPAddress ip, CancellationToken ct)
    {
        if (!await _authSlots.WaitAsync(0, ct))
        {
            Log.Warn($"Too many sign-in connections at once. {ip} rejected.");
            return null;
        }

        try
        {
            using var timeout = CancellationTokenSource.CreateLinkedTokenSource(ct);
            timeout.CancelAfter(AppConfig.AuthTimeoutMs);

            string? line;
            try
            {
                line = await ReadLineAsync(stream, timeout.Token);
            }
            catch (OperationCanceledException) when (!ct.IsCancellationRequested)
            {
                Log.Warn($"{ip}: timed out waiting for the AUTH command.");
                return null;
            }

            if (line is null) return null;

            if (!TryParseAuth(line, out string pin))
            {
                await ReplyAsync(stream, "FAIL BAD_REQUEST", ct);
                return null;
            }

            AuthResult result = _auth.Verify(pin);
            switch (result.Status)
            {
                case AuthStatus.Cooldown:
                    Log.Warn($"Sign-in locked for {result.CooldownSeconds} s (attempt from {ip}).");
                    await ReplyAsync(stream, $"FAIL COOLDOWN {result.CooldownSeconds}", ct);
                    return null;

                case AuthStatus.WrongPin:
                    Log.Warn($"Wrong PIN from {ip} (attempts left before lockout: {result.AttemptsLeft}).");
                    await ReplyAsync(stream, $"FAIL BAD_PIN {result.AttemptsLeft}", ct);
                    return null;
            }

            if (!_sessions.TryStart(ip, client, out Session? session) || session is null)
            {
                await ReplyAsync(stream, "FAIL BUSY", ct);
                return null;
            }

            try
            {
                await ReplyAsync(stream, $"OK {Convert.ToHexString(session.TokenFull)} {AppConfig.UdpPort}", ct);
            }
            catch
            {
                _sessions.End(session, "could not send the token to the phone");
                throw;
            }

            return session;
        }
        finally
        {
            _authSlots.Release();
        }
    }

    private static bool TryParseAuth(string line, out string pin)
    {
        pin = string.Empty;
        string[] parts = line.Trim().Split(' ', StringSplitOptions.RemoveEmptyEntries);
        if (parts.Length != 2 || parts[0] != "AUTH") return false;
        if (parts[1].Length != 6) return false;
        foreach (char c in parts[1])
        {
            if (c < '0' || c > '9') return false;
        }
        pin = parts[1];
        return true;
    }

    /// <summary>
    /// Selama sesi: balas "PING id" dengan "PONG id" (HP mengukur ping dari selisih waktu),
    /// berhenti jika HP menutup koneksi atau mengirim "BYE". Baris lain diabaikan.
    /// </summary>
    private static async Task HoldSessionOpenAsync(NetworkStream stream, CancellationToken ct)
    {
        var buf = new byte[128];
        int len = 0;
        while (true)
        {
            int n = await stream.ReadAsync(buf.AsMemory(len, buf.Length - len), ct);
            if (n == 0) return;
            len += n;

            int start = 0;
            while (true)
            {
                int newline = Array.IndexOf(buf, (byte)'\n', start, len - start);
                if (newline < 0) break;

                string line = Encoding.ASCII.GetString(buf, start, newline - start).TrimEnd('\r');
                start = newline + 1;

                if (line == "BYE") return;
                if (TryParsePing(line, out string id)) await ReplyAsync(stream, "PONG " + id, ct);
            }

            if (start > 0)
            {
                Buffer.BlockCopy(buf, start, buf, 0, len - start);
                len -= start;
            }
            if (len == buf.Length) len = 0;   // baris terlalu panjang tanpa '\n' -> buang, jangan macet
        }
    }

    private static bool TryParsePing(string line, out string id)
    {
        id = string.Empty;
        string[] parts = line.Split(' ', StringSplitOptions.RemoveEmptyEntries);
        if (parts.Length != 2 || parts[0] != "PING") return false;
        if (parts[1].Length is < 1 or > 19) return false;   // 19 digit = Long maksimum di HP
        foreach (char c in parts[1])
        {
            if (c < '0' || c > '9') return false;
        }
        id = parts[1];
        return true;
    }

    private static async Task<string?> ReadLineAsync(NetworkStream stream, CancellationToken ct)
    {
        var buf = new byte[AppConfig.MaxHandshakeLineBytes];
        int len = 0;
        while (len < buf.Length)
        {
            int n = await stream.ReadAsync(buf.AsMemory(len, buf.Length - len), ct);
            if (n == 0) return null;

            int start = len;
            len += n;
            int newline = Array.IndexOf(buf, (byte)'\n', start, n);
            if (newline >= 0) return Encoding.ASCII.GetString(buf, 0, newline).TrimEnd('\r');
        }
        return null;   // baris terlalu panjang -> tolak
    }

    private static async Task ReplyAsync(NetworkStream stream, string line, CancellationToken ct)
    {
        byte[] data = Encoding.ASCII.GetBytes(line + "\n");
        await stream.WriteAsync(data, ct);
    }
}
