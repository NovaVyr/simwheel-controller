using System.Globalization;
using System.Security.Cryptography;
using System.Text;

namespace SimWheel.Server;

public enum AuthStatus { Ok, WrongPin, Cooldown }

public readonly record struct AuthResult(AuthStatus Status, int AttemptsLeft, int CooldownSeconds);

/// <summary>
/// PIN 6 digit acak (CSPRNG) dibuat sekali saat server jalan.
/// Salah 3x berturut-turut -> semua percobaan dikunci 30 detik.
/// </summary>
public sealed class PinAuthenticator
{
    private readonly object _gate = new();
    private readonly byte[] _pinBytes;
    private int _failedAttempts;
    private long _lockedUntilMs;

    public string Pin { get; }

    public PinAuthenticator()
    {
        Pin = RandomNumberGenerator.GetInt32(0, 1_000_000).ToString("D6", CultureInfo.InvariantCulture);
        _pinBytes = Encoding.ASCII.GetBytes(Pin);
    }

    public AuthResult Verify(string candidate)
    {
        lock (_gate)
        {
            long now = Environment.TickCount64;

            if (now < _lockedUntilMs)
                return new AuthResult(AuthStatus.Cooldown, 0, (int)Math.Ceiling((_lockedUntilMs - now) / 1000.0));

            byte[] candidateBytes = Encoding.ASCII.GetBytes(candidate);
            if (CryptographicOperations.FixedTimeEquals(candidateBytes, _pinBytes))
            {
                _failedAttempts = 0;
                return new AuthResult(AuthStatus.Ok, AppConfig.PinMaxAttempts, 0);
            }

            _failedAttempts++;
            if (_failedAttempts >= AppConfig.PinMaxAttempts)
            {
                _failedAttempts = 0;
                _lockedUntilMs = now + AppConfig.PinCooldownSeconds * 1000L;
                return new AuthResult(AuthStatus.Cooldown, 0, AppConfig.PinCooldownSeconds);
            }

            return new AuthResult(AuthStatus.WrongPin, AppConfig.PinMaxAttempts - _failedAttempts, 0);
        }
    }
}
