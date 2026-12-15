# Fire TV HDMI Switcher (`net.rjpc.hdmiswitcher`)

Lightweight, zero-dependency Android TV / Fire TV Omni HDMI input switcher built for use with **Projectivy Launcher** on Fire OS 8.

## Why
Projectivy Launcher's built-in Inputs row does not populate on Fire OS, and pressing Fire TV's native Settings/Inputs button gets intercepted by Projectivy's accessibility service. Handing off `TvContract.buildChannelUriForPassthroughInput(...)` to `com.amazon.tv.livetv` also lands on Live TV instead of HDMI.

This app embeds Android's native `TvView` directly and tunes MediaTek's `HdmiInputService` hardware inputs (`HW2`–`HW5`) full-screen:
- **HDMI 1:** `com.mediatek.tis/.HdmiInputService/HW2`
- **HDMI 2:** `com.mediatek.tis/.HdmiInputService/HW3`
- **HDMI 3:** `com.mediatek.tis/.HdmiInputService/HW4`
- **HDMI 4 (eARC):** `com.mediatek.tis/.HdmiInputService/HW5`

## Usage
- Select an HDMI port with the D-pad (or press `1`–`4` on the remote). Active ports show a green **`● Active`** badge and are auto-focused.
- Press **Back** or **Menu** while watching HDMI to return to the port picker; press **Back** on the picker to return to Projectivy.

## Build & Sideload
```bash
./build.sh            # builds hdmi-switcher.apk using ghcr.io/cirruslabs/android-sdk:35
./build.sh --install  # builds and sideloads to Fire TV Omni (default 192.168.12.15:5555)
```
