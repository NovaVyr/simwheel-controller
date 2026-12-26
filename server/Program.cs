using System.Net.Sockets;
using SimWheel.Server;

ConsoleUi.Init();

using var cts = new CancellationTokenSource();
Console.CancelKeyPress += (_, e) =>
{
    e.Cancel = true;   // biarkan kita menutup dengan rapi
    cts.Cancel();
};

// 1) Controller Xbox 360 virtual (butuh driver ViGEmBus)
VirtualPad pad;
try
{
    pad = new VirtualPad();
}
catch (Exception ex)
{
    Log.Error($"Could not create the virtual controller: {ex.Message}");
    Log.Error("Install the ViGEmBus driver (https://github.com/nefarius/ViGEmBus/releases), then restart the server.");
    return 1;
}

// 1b) Output keyboard (SendInput) sesuai keyboard-profile.json, digabung dengan pad lewat OutputRouter
var router = new OutputRouter(pad, KeyboardProfile.LoadOrCreate());

// 2) PIN + sesi + server TCP/UDP
var auth = new PinAuthenticator();
var sessions = new SessionManager(router);
var tcp = new TcpHandshakeServer(auth, sessions);

UdpInputServer udp;
try
{
    udp = new UdpInputServer(router, sessions);
    tcp.Start();
}
catch (SocketException ex)
{
    Log.Error($"Port {AppConfig.TcpPort}/{AppConfig.UdpPort} cannot be used ({ex.SocketErrorCode}). Close any other SimWheel.Server that is still running.");
    router.Dispose();
    return 1;
}

ConsoleUi.PrintBanner(auth.Pin);
udp.Start();
Task tcpTask = tcp.RunAsync(cts.Token);
Log.Ok("Server ready. Waiting for the phone to pair...");

// 3) Tampilkan status ringkas di judul jendela (tanpa spam di console)
long lastAccepted = 0;
while (!cts.IsCancellationRequested)
{
    try { await Task.Delay(1000, cts.Token); }
    catch (OperationCanceledException) { break; }

    long accepted = udp.Accepted;
    Session? s = sessions.Current;
    ConsoleUi.SetTitle(s is null
        ? "SimWheel Server | waiting to pair"
        : $"SimWheel Server | ACTIVE {s.ClientAddress} | {accepted - lastAccepted} pkt/s | dropped {udp.Dropped}");
    lastAccepted = accepted;
}

// 4) Shutdown rapi
Log.Info("Stopping server...");
udp.Dispose();
sessions.Shutdown();
try { await tcpTask; } catch { /* abaikan */ }
router.Dispose();   // melepas semua tombol keyboard + menutup pad virtual
return 0;
