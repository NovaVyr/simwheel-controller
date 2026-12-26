using System.Net;
using System.Net.NetworkInformation;
using System.Net.Sockets;

namespace SimWheel.Server;

/// <summary>
/// Whitelist jaringan: hanya IPv4 privat yang satu subnet dengan salah satu
/// adapter laptop (Wi-Fi / Hotspot / USB tethering), plus loopback untuk tes lokal.
/// Alamat internet publik selalu ditolak.
/// </summary>
public static class NetworkGuard
{
    public readonly record struct LocalSubnet(string InterfaceName, IPAddress Address, IPAddress Mask);

    public static List<LocalSubnet> GetLocalSubnets()
    {
        var result = new List<LocalSubnet>();
        foreach (var nic in NetworkInterface.GetAllNetworkInterfaces())
        {
            if (nic.OperationalStatus != OperationalStatus.Up) continue;
            if (nic.NetworkInterfaceType is NetworkInterfaceType.Loopback or NetworkInterfaceType.Tunnel) continue;

            foreach (var ua in nic.GetIPProperties().UnicastAddresses)
            {
                if (ua.Address.AddressFamily != AddressFamily.InterNetwork) continue;
                if (ua.IPv4Mask is null) continue;
                result.Add(new LocalSubnet(nic.Name, ua.Address, ua.IPv4Mask));
            }
        }
        return result;
    }

    public static bool IsAllowed(IPAddress ip)
    {
        if (ip.IsIPv4MappedToIPv6) ip = ip.MapToIPv4();
        if (ip.AddressFamily != AddressFamily.InterNetwork) return false;
        if (IPAddress.IsLoopback(ip)) return true;
        if (!IsPrivateOrLinkLocal(ip)) return false;

        foreach (var subnet in GetLocalSubnets())
        {
            if (SameSubnet(ip, subnet.Address, subnet.Mask)) return true;
        }
        return false;
    }

    private static bool IsPrivateOrLinkLocal(IPAddress ip)
    {
        Span<byte> b = stackalloc byte[4];
        if (!ip.TryWriteBytes(b, out int written) || written != 4) return false;

        return b[0] == 10                                   // 10.0.0.0/8
            || (b[0] == 172 && b[1] >= 16 && b[1] <= 31)    // 172.16.0.0/12
            || (b[0] == 192 && b[1] == 168)                 // 192.168.0.0/16
            || (b[0] == 169 && b[1] == 254);                // 169.254.0.0/16
    }

    private static bool SameSubnet(IPAddress a, IPAddress b, IPAddress mask)
    {
        Span<byte> x = stackalloc byte[4];
        Span<byte> y = stackalloc byte[4];
        Span<byte> m = stackalloc byte[4];
        if (!a.TryWriteBytes(x, out _) || !b.TryWriteBytes(y, out _) || !mask.TryWriteBytes(m, out _))
            return false;

        bool hasMask = false;
        for (int i = 0; i < 4; i++)
        {
            if (m[i] != 0) hasMask = true;
            if ((x[i] & m[i]) != (y[i] & m[i])) return false;
        }
        return hasMask;   // mask 0.0.0.0 tidak boleh dianggap "semua subnet"
    }
}
