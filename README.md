# SimWheel Controller

Use an Android phone as a racing wheel and pedals for PC games. Tilt the phone to steer, slide your thumbs for gas and brake. The game stays on your laptop or PC screen.

The project has two parts:

| Folder | Runs on | What it does |
|---|---|---|
| `android/` | Phone | The controller app: steering, pedals, shifters, buttons |
| `server/` | Laptop or PC | Receives the input and shows up in Windows as an Xbox 360 controller |

## Requirements

**Phone**
- Android 8.0 or newer
- A gyroscope for tilt steering. Without one, steer with the Left and Right buttons.

**Laptop or PC**
- Windows 10 or 11
- [ViGEmBus driver](https://github.com/nefarius/ViGEmBus/releases)
- [.NET 8 SDK](https://dotnet.microsoft.com/download/dotnet/8.0)

Both devices must be on the same network: the same Wi-Fi, a hotspot, or USB tethering.

To build the phone app you also need JDK 17 and the Android SDK (Android Studio includes both).

## Set up the laptop or PC

You only do steps 1 to 3 once.

1. Install the ViGEmBus driver, then restart Windows if the installer asks.
2. Install the .NET 8 SDK.
3. Download this repository: **Code > Download ZIP**, then extract it. Or clone it with `git clone`.
4. Open a terminal in the project folder and start the server:

   ```
   cd server
   dotnet run -c Release
   ```

5. If Windows Firewall asks, allow access on **Private networks**.
6. Leave the window open. It shows the laptop IP and a 6-digit pairing PIN. The PIN changes every time the server starts.

If the window lists several IPs, use the one for your Wi-Fi, hotspot, or USB connection. Ignore entries from VMware, VirtualBox, or similar.

Press `Ctrl+C` to stop the server.

## Install the app on the phone

1. Open the `android` folder in Android Studio once, so it can set up the SDK.
2. Build the APK:

   ```
   cd android
   .\gradlew.bat assembleDebug
   ```

3. Copy `android/app/build/outputs/apk/debug/app-debug.apk` to the phone.
4. Open the file on the phone. If Android asks, allow installs from this source.

## Connect and play

1. Start the server on the laptop.
2. Open the app on the phone. If the charging port is on the wrong side, turn on **Flip screen 180°**.
3. Enter the laptop IP and the PIN, then tap **Connect**.
4. Hold the phone the way you want to drive and tap **Center**. This position is now straight ahead.
5. Start the game and choose the Xbox controller in its input settings.

To test without a game, press `Win+R`, run `joy.cpl`, and open the properties of the Xbox 360 controller. The axes should move when you tilt the phone and slide the pedals.

## Controls

| On the phone | In the game |
|---|---|
| Tilt, or Left / Right buttons | Left stick, left and right |
| Gas (right side) | Right trigger |
| Brake (left side) | Left trigger |
| Up / Down shifters | RB / LB |
| DRS, ERS, Camera, Handbrake | Y, A, X, B |
| Pause | Start and the `Esc` key |
| Restart race (in the pause screen) | `R` key |

- **Pedals:** the line near the top marks 100%. You can press gas and brake at the same time.
- **Pro / Pure:** hold this button for half a second to switch. Pure hides the extra buttons and numbers.
- **Grid icon:** move, resize, or hide controls, and choose a preset (GT, F1, Rally, Casual).
- **Gear icon:** steering mode, sensitivity, center deadzone, and vibration.
- **Power icon:** tap twice to disconnect.

Pause also opens a menu on the phone with A/B/X/Y and a D-pad for the game menus. Steering and pedals stay off until you tap **Resume** or **Close**.

The keyboard keys can be changed in `keyboard-profile.json`. The server creates it next to `SimWheel.Server.exe` on first start.

## Troubleshooting

| Problem | What to do |
|---|---|
| "Could not create the virtual controller" | Install the ViGEmBus driver, then start the server again. |
| "Could not connect" on the phone | Check the IP, use the same network on both devices, and allow the server in Windows Firewall on private networks. Guest Wi-Fi often blocks devices from seeing each other. |
| Wrong PIN three times | Wait 30 seconds, then try again. |
| "Port ... cannot be used" | Close the other SimWheel Server window. |
| The car drifts to one side | Hold the phone straight and tap **Center**. |
| The game pauses, then resumes at once | Set `alsoXbox` to `false` for `Start` in `keyboard-profile.json`. |
| Keyboard keys do nothing in the game | If the game runs as Administrator, run the server as Administrator too. |

## Security

The server only accepts devices on your local network that paired with the PIN. Do not forward its ports (TCP 38400, UDP 38401) to the internet.

## Status

This is an early version. The server is tested with a simulated phone, and the app passes its unit tests. The latest app design has not been checked on a real phone yet.

More detail, in Indonesian: [architecture](docs/ARCHITECTURE.md), [UI](docs/UI.md), [changelog](docs/CHANGELOG.md).

## License

MIT License. See [LICENSE](LICENSE).
