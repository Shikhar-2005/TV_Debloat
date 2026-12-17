# Mi TV 4A 32 (MiTV4I / "magnolia") debloat plan

TV: Xiaomi MiTV4I, Amlogic TXL (32-bit ARMv7, 4 cores), 1 GB RAM, Android 9,
firmware PI.3698, security patch 2022-01-05, `user` build, release-keys,
verified boot green / verity enforcing, ro.debuggable=0. IR remote (Bluetooth never used).
Inputs: HDMI1, HDMI2, HDMI3, AV (all owned by com.droidlogic.tvinput).
HDMI-CEC: currently OFF (hdmi_control_enabled=0).

Method: `adb shell pm uninstall --user 0 <pkg>` (no root).
Undo one app: `adb shell cmd package install-existing <pkg>`. Factory reset undoes all.

## KEEP (minimum to work)
| Package | Why |
|---|---|
| android, com.android.systemui, com.android.providers.settings | Android core |
| com.android.shell | adb itself |
| com.android.tv.settings | Settings menu (Wi-Fi, picture, inputs) |
| com.droidlogic.tvinput | HDMI 1/2/3 and AV inputs |
| com.android.tv, com.android.providers.tv | Plays the inputs, input picker, TV key handler |
| com.droidlogic.droidlivetv, com.droidlogic, com.droidlogic.overlay, com.droidlogic.ble | Amlogic TV layer |
| com.droidlogic.tv.settings, com.droidlogic.tv.soundeffectsettings | Picture / sound / CEC settings |
| com.droidlogic.SubTitleService | Amlogic subtitle service (tiny) |
| mitv.service, com.xiaomi.mitv.res | Xiaomi TV server (panel/picture), shared resources |
| com.android.inputdevices, com.android.bluetooth | Remote / keyboard input, Bluetooth |
| com.android.captiveportallogin, com.android.pacprocessor, com.android.proxyhandler, com.android.keychain, com.android.certinstaller, com.android.vpndialogs, com.android.se | Wi-Fi / network |
| com.google.android.webview | Needed by Wi-Fi login pages and Settings |
| com.google.android.inputmethod.latin | Keyboard (Wi-Fi passwords) |
| com.android.providers.media, com.android.externalstorage, com.android.providers.downloads, com.android.defcontainer, com.google.android.packageinstaller | Storage / installing |
| com.google.android.ext.services, com.google.android.ext.shared | Core helper libraries |
| com.google.android.tungsten.setupwraith | Setup wizard: removing it makes Amlogic picture/sound settings crash at boot |
| com.xiaomi.android.tvsetup.partnercustomizer | Configures the Google home screen; without it the Inputs button disappears |
| Launcher: com.google.android.tvlauncher (Google home, feeds removed; has Inputs button) | leanbacklauncher on this TV is an empty stub |

## REMOVE
### Batch 1: streaming and Google media apps (safe)
com.amazon.amazonvideo.livingroom, com.sonyliv, in.startv.hotstar, org.videolan.vlc,
com.google.android.youtube.tv, com.google.android.youtube.tvmusic, com.google.android.videos,
com.google.android.play.games, com.google.android.apps.mediashell (Chromecast),
com.google.android.backdrop, com.google.android.marvin.talkback

### Batch 2: Xiaomi PatchWall, content, ads, tracking
com.mitv.tvhome.atv (PatchWall), com.mitv.tvhome.mitvplus, com.mitv.videoplayer, com.xm.webcontent,
com.miui.tv.analytics, com.xiaomi.statistic, com.xiaomi.mitv.updateservice, com.xiaomo.tv.milegal,
co.sensara.tv.mitv, co.sensara.tv.mitv.res, com.mitv.milinkservice, com.mitv.gallery,
com.xiaomi.mitv.mediaexplorer, com.xiaomi.mimusic2,
android.autoinstalls.config.xioami.dangal, android.autoinstalls.config.xiaomi.amelie

### Batch 3: Google services + Google TV home (switch to leanback launcher first)
com.google.android.tvlauncher, com.google.android.tvrecommendations,
com.google.android.leanbacklauncher.recommendations,
com.google.android.gms, com.google.android.gsf, com.android.vending,
com.google.android.katniss, com.google.android.speech.pumpkin, com.google.android.tts,
com.google.android.tv.remote.service, com.google.android.syncadapters.calendar,
com.google.android.backuptransport, com.google.android.feedback, com.google.android.partnersetup,
com.google.android.onetimeinitializer, com.google.android.sss.authbridge,
com.google.android.tv.bugreportsender, com.google.android.tv.frameworkpackagestubs

### Batch 4: unused Android extras
com.android.dreams.basic, org.chromium.webview_shell, com.android.camera2, com.android.gallery3d,
com.android.htmlviewer, com.android.printspooler, com.android.wallpaperbackup, com.android.wallpapercropper,
com.android.smspush, com.android.cts.ctsshim, com.android.cts.priv.ctsshim,
com.android.companiondevicemanager, com.android.providers.calendar, com.android.providers.contacts,
com.android.providers.userdictionary, com.android.location.fused, com.android.backupconfirm,
com.android.sharedstoragebackup, com.android.statementservice, com.android.settings.intelligence,
com.android.onetimeinitializer

### Batch 5: Xiaomi system extras (one at a time, test after each)
com.xiaomi.mitv.tvmanager (cleaner/booster), com.mitv.tvlock (parental lock),
com.xiaomi.android.TV.audio (audio debug tool), com.xiaomi.android.tvsetup.partnercustomizer
(maps remote buttons). Setup wizard was tried here and restored (see KEEP).

## After every batch
Reboot, then check: AV (satellite), HDMI (Fire TV, PS5, PC), switching inputs,
volume/power on the remote, Settings opens, Wi-Fi connects.

## Root (system-area deletion)
`adb root` not possible: user build, ro.debuggable=0, verity enforcing.
Exploit / reflash routes are high brick risk for this board; not recommended.
