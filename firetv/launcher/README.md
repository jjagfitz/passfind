# Omni Home — lightweight launcher for Fire TV Omni (Fire OS 7)

Dark, ad-free home screen: big 12-hour clock, your apps in your order, input switcher,
Settings shortcut. ~45 KB APK, no libraries beyond the Kotlin standard library.

Default order: Netflix, HBO Max, Paramount+, Prime Video, YouTube, Crunchyroll.
Up to 6 apps show as 3 big columns; 7–8 switch to 4 columns; more scroll.

![Omni Home](docs/preview.png)

Tested on an Android TV 9 (API 28) emulator: layout, D-pad focus, reordering, All apps,
Inputs, Home redirect, Amazon Home pause, and clean uninstall. Idle memory ~23 MB PSS.
Not yet tested on the Fire TV itself.

## Using it (remote only)
| Do | How |
|---|---|
| Open an app | Select its tile |
| Reorder | Highlight a tile, press **≡ (Menu)**, move with the arrows, press **Select** |
| Add / remove apps | **All apps**, highlight an app, press **≡** (★ = on home) |
| Switch HDMI | **Inputs** |
| Stock Amazon screen | **Amazon Home** (Home button goes to Amazon for 5 minutes) |

## How Home works on Fire OS 7
Fire OS hard-wires the Home button to Amazon's launcher. Omni Home includes a tiny
accessibility service that sees Amazon's home screen appear and opens Omni Home instead.
Tradeoffs: a brief flash of the Amazon screen on Home; long-press Home (quick settings)
still works; a Fire OS update can switch the service off (re-run `install-launcher.bat`).
`check-default-launcher.bat` tests whether your build allows a true default launcher.

## Install / remove (Windows)
```
scripts\install-launcher.bat 192.168.x.x
scripts\uninstall-launcher.bat 192.168.x.x
```
Install saves your TV's accessibility settings to `scripts\backup\` first; uninstall puts
them back and removes the app. Without a PC: Settings > Applications > Manage Installed
Applications > Omni Home > Uninstall also fully restores stock.

## Build
`gradle assembleRelease` (Android SDK 34, JDK 17+). Output: `app/build/outputs/apk/release/`.
