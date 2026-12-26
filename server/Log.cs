using System.Text;

namespace SimWheel.Server;

public static class Log
{
    private static readonly object Gate = new();

    public static void Info(string message) => Write(ConsoleColor.Gray, "INFO ", message);
    public static void Ok(string message) => Write(ConsoleColor.Green, "OK   ", message);
    public static void Warn(string message) => Write(ConsoleColor.Yellow, "WARN ", message);
    public static void Error(string message) => Write(ConsoleColor.Red, "ERROR", message);

    private static void Write(ConsoleColor color, string level, string message)
    {
        lock (Gate)
        {
            var previous = Console.ForegroundColor;
            Console.ForegroundColor = color;
            Console.WriteLine($"[{DateTime.Now:HH:mm:ss}] {level} {message}");
            Console.ForegroundColor = previous;
        }
    }
}

public static class ConsoleUi
{
    public static void Init()
    {
        try { Console.OutputEncoding = Encoding.UTF8; } catch { /* abaikan */ }
        SetTitle("SimWheel Server");
    }

    public static void SetTitle(string title)
    {
        try { Console.Title = title; } catch { /* terminal tidak mendukung */ }
    }

    public static void PrintBanner(string pin)
    {
        lock (typeof(ConsoleUi))
        {
            Console.ForegroundColor = ConsoleColor.Cyan;
            Console.WriteLine();
            Console.WriteLine("==================================================");
            Console.WriteLine("   SimWheel Server  -  Virtual Xbox 360 Controller");
            Console.WriteLine("==================================================");
            Console.ForegroundColor = ConsoleColor.Yellow;
            Console.WriteLine($"   PAIRING PIN : {pin}");
            Console.ForegroundColor = ConsoleColor.Cyan;
            Console.WriteLine("--------------------------------------------------");
            Console.WriteLine("   Enter this laptop IP in the phone app:");

            var subnets = NetworkGuard.GetLocalSubnets();
            if (subnets.Count == 0)
                Console.WriteLine("     (no active network - connect Wi-Fi, hotspot, or USB first)");
            foreach (var s in subnets)
                Console.WriteLine($"     {s.Address,-16} ({s.InterfaceName})");

            Console.WriteLine($"   Port: TCP {AppConfig.TcpPort} (handshake)  |  UDP {AppConfig.UdpPort} (input)");
            Console.WriteLine("   Press Ctrl+C to stop.");
            Console.WriteLine("==================================================");
            Console.ResetColor();
            Console.WriteLine();
        }
    }
}
