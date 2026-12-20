<div align="center">

# Wendougee LITA

Control a Wendougee LITA espresso machine from your iPad.

<img src="docs/review/wendougee-demo.gif" alt="Start a manual shot, turn the dial to change the pressure target, and open the recipe save dialog" width="1050">

<sub>Manual brewing preview with demo data</sub>

**iPadOS 18.2+ · Landscape · Bluetooth LE**

[Screen gallery](docs/UI-CATALOG.md) · [iPad build](https://github.com/iismn/PR-Wendougee/actions/workflows/ipad-design.yml)

</div>

## Features

- **Brewing** — Manual pressure and flow control, editable profiles, live graphs, and shot history.
- **Machine controls** — Brew and steam boiler temperatures, cleaning cycles, and scale pairing.
- **Screensaver** — Analog or dot-matrix clock, weather, optional machine status, and time-based colors.

## Build for iPad

Requires a Mac with Xcode 26 or later, JDK 21, and the Android SDK.

```sh
git clone https://github.com/iismn/PR-Wendougee.git
cd PR-Wendougee
open iosApp/iosApp.xcodeproj
```

Run the **iosApp** scheme on an iPad simulator. For a physical iPad, enable Developer Mode and select your signing team in Xcode. [Setup and signing guide](docs/MAC_HANDOFF.md)

---

Based on [GeeFlow](https://github.com/drobekk/GeeFlow). [GPL-3.0](LICENSE) · [Wendougee logo](docs/brand/README.md) · [Pretendard OFL](docs/licenses/Pretendard-OFL.txt)
