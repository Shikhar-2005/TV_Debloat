# TV_Debloat: Mi TV 4A 32 (Android TV 9) stripped to the minimum

A no-root debloat of a **Xiaomi Mi LED TV 4A 32"** running Android TV 9 with PatchWall,
done over Wi-Fi with adb. Goal: keep only what is needed to use the TV as a screen for
**AV (satellite box), Fire TV, PS5 and a PC over HDMI**, and remove everything else.

## Device

| | |
|---|---|
| Model | MiTV4I, board "magnolia" |
| Chip | Amlogic TXL, 32-bit ARMv7, 4 cores |
| RAM | 1 GB |
| Android | 9 (firmware PI.3698, security patch 2022-01-05) |
| Build | `user` / release-keys, verified boot green, bootloader locked |
| Inputs | HDMI 1, HDMI 2, HDMI 3, AV (all run by `com.droidlogic.tvinput`) |
| Remote | Infrared (no Bluetooth needed) |

## Results

| | Before | After |
|---|---|---|
| Apps installed (user 0) | ~110 | 38 (+ inputs launcher, − Google home) |
| `/data` used | 1.9 GB | 374 MB |
| Free RAM after boot | ~338 MB | ~548 MB |

Removed: PatchWall and its feeds, Mi Video, Xiaomi updater, analytics and tracking, Sensy,
MiLink, Xiaomi gallery/music/media apps, Google Play Services, Play Store, Assistant and
voice, Chromecast, YouTube, Play Movies/Games, Google backup/feedback/sync, home-screen
recommendations, preinstalled streaming apps, and unused Android extras.

Kept: Android core, TV Settings, the Amlogic input/picture/sound apps, Xiaomi TV service,
Live TV, Wi-Fi/network helpers, WebView and keyboard. The Google TV home is replaced by the inputs launcher below.

Full keep and remove lists, with reasons: [docs/debloat-plan.md](docs/debloat-plan.md).
What was actually run on the TV: [logs/removed.log](logs/removed.log).
Package scan before the debloat: [scan/](scan/).

## Two apps that must stay

Removing these was tried and broke something, so they were restored:

| Package | What breaks without it |
|---|---|
| `com.google.android.tungsten.setupwraith` | Amlogic picture/sound settings app crashes at every boot (its Bluetooth auto-pair receiver opens a setup screen that does not exist on this TV) |
| `com.xiaomi.android.tvsetup.partnercustomizer` | The **Inputs** button disappears from the Google TV home screen |

## How to run it

1. On the TV: Settings → Device Preferences → About → click **Build** 7 times.
   Then Developer options → turn on **USB debugging** (on Android 9 this also enables adb over Wi-Fi).
2. Note the TV's IP (Settings → Network & Internet → your Wi-Fi).
3. On the computer: install Google's SDK Platform Tools so `adb` is on PATH.
   On Windows, run the scripts from Git Bash.
4. Run:

   ```bash
   cd scripts
   ./debloat.sh <TV-IP>          # all batches
   ./debloat.sh <TV-IP> 1 2      # or only some batches
   ```

   Accept **Allow USB debugging?** on the TV the first time.
5. Reboot (`adb -s <TV-IP>:5555 reboot`) and check AV, every HDMI input, the remote and Settings.

Batches: 1 streaming/Google media · 2 PatchWall + Xiaomi content/tracking ·
3 Google services + feeds · 4 unused Android extras · 5 Xiaomi system extras.
Do one batch at a time and test in between if you are trying this on a different firmware.

## Undo

```bash
./restore.sh <TV-IP> com.mitv.tvhome.atv     # one app
./restore.sh <TV-IP> --batch 3               # a whole batch
./restore.sh <TV-IP> --all                   # everything
```

Or by hand: `adb shell cmd package install-existing <package>`.
A factory reset brings every system app back. User-installed apps (Hotstar, SonyLIV, VLC)
were fully uninstalled and must be reinstalled from a store.

## How it works, and its limits

- `pm uninstall <pkg>` first reverts an updated system app to its factory version, deleting
  the update from `/data`. `pm uninstall --user 0 <pkg>` then removes it for the TV's only user:
  it never runs again and its data is gone.
- The factory APKs stay in the read-only `/system` partition. They take no RAM or CPU, and that
  space can't be reused anyway. Deleting them needs root.
- Removing the Play Services update can make Android soft-reboot once. The script waits for it.

## Inputs launcher (home screen)

[`inputs-launcher/`](inputs-launcher/) is a 16 KB home-screen app that replaces the Google TV home.
At power-on (and on Home) the TV shows only its inputs as big tiles filling the screen,
plus Settings:

![Inputs launcher](inputs-launcher/screenshot.png)

- Every hardware input the TV reports is shown: AV, HDMI 1/2/3, Antenna TV, and any others.
  More than 6 tiles wrap into two rows.
- Each input shows its live state, from the TV's input framework: **Connected** (signal present),
  **No signal** (the TV reports "standby": device plugged in but off, or no picture), or
  **Not connected**. Connected inputs move to the left automatically; the screen re-checks
  every 2 seconds while it is showing. Antenna TV has no status (the tuner can't detect an antenna).
- OK on a tile switches to that input through Live TV. The last used input is pre-selected.
- Names follow Settings → Inputs: rename an input there (e.g. "PS5") or hide it to remove its tile.
- The remote's ☰ button also opens Settings. Back does nothing (it is the home screen).

Build (needs a JDK plus Google's build-tools r34 and platform 28 unzipped into `../tools`,
see the top of `build.ps1`):

```powershell
powershell -ExecutionPolicy Bypass -File inputs-launcher\build.ps1
```

Install and make it the home screen. The Google TV home declares a higher HOME priority than
any normal app, so it has to be removed for the user or it always wins:

```bash
adb install -r inputs-launcher/inputs-launcher.apk
adb shell pm uninstall --user 0 com.google.android.tvlauncher
adb shell cmd package set-home-activity tv.debloat.inputs/.MainActivity
```

Undo (Google home back):

```bash
adb shell cmd package install-existing com.google.android.tvlauncher
adb uninstall tv.debloat.inputs
```

Build note: d8 from build-tools r34 crashes on anonymous/inner classes compiled by JDK 23,
so `MainActivity` uses only lambdas and static nested classes.

## Not done (yet)

- **Root:** `adb root` is blocked (user build, `ro.debuggable=0`, dm-verity enforcing).
  The next thing to try is Amlogic USB burning mode (`adb reboot update`) over a USB A-to-A
  cable, first only to back up all partitions.
- **Custom boot animation / boot logo:** `/system/media/bootanimation.zip` and the `logo`
  partition are read-only without root.
- **HDMI-CEC** is off on this TV (`hdmi_control_enabled=0`); turn it on in Settings if you want
  the PS5/Fire TV to power the TV on and control volume.

## Disclaimer

Tested only on the device above. Other firmware may differ. You do this at your own risk.
