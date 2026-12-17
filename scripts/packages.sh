# Package lists for the Mi TV 4A 32 (MiTV4I / "magnolia", Android 9) debloat.
# Sourced by debloat.sh and restore.sh.

# Batch 1: streaming and Google media apps
BATCH1="
com.amazon.amazonvideo.livingroom
com.sonyliv
in.startv.hotstar
org.videolan.vlc
com.google.android.youtube.tv
com.google.android.youtube.tvmusic
com.google.android.videos
com.google.android.play.games
com.google.android.apps.mediashell
com.google.android.backdrop
com.google.android.marvin.talkback
"

# Batch 2: Xiaomi PatchWall, content, ads, tracking, updater
BATCH2="
com.mitv.tvhome.atv
com.mitv.tvhome.mitvplus
com.mitv.videoplayer
com.xm.webcontent
com.miui.tv.analytics
com.xiaomi.statistic
com.xiaomi.mitv.updateservice
com.xiaomo.tv.milegal
co.sensara.tv.mitv
co.sensara.tv.mitv.res
com.mitv.milinkservice
com.mitv.gallery
com.xiaomi.mitv.mediaexplorer
com.xiaomi.mimusic2
android.autoinstalls.config.xioami.dangal
android.autoinstalls.config.xiaomi.amelie
"

# Batch 3: Google services and home-screen feeds
# (Google TV home itself is kept: it provides the Inputs button.)
BATCH3="
com.google.android.gms
com.google.android.gsf
com.android.vending
com.google.android.katniss
com.google.android.speech.pumpkin
com.google.android.tts
com.google.android.tv.remote.service
com.google.android.syncadapters.calendar
com.google.android.backuptransport
com.google.android.feedback
com.google.android.partnersetup
com.google.android.onetimeinitializer
com.google.android.sss.authbridge
com.google.android.tv.bugreportsender
com.google.android.tv.frameworkpackagestubs
com.google.android.tvrecommendations
com.google.android.leanbacklauncher.recommendations
"

# Batch 4: unused Android extras
BATCH4="
com.android.dreams.basic
org.chromium.webview_shell
com.android.camera2
com.android.gallery3d
com.android.htmlviewer
com.android.printspooler
com.android.wallpaperbackup
com.android.wallpapercropper
com.android.smspush
com.android.cts.ctsshim
com.android.cts.priv.ctsshim
com.android.companiondevicemanager
com.android.providers.calendar
com.android.providers.contacts
com.android.providers.userdictionary
com.android.location.fused
com.android.backupconfirm
com.android.sharedstoragebackup
com.android.statementservice
com.android.settings.intelligence
com.android.onetimeinitializer
com.google.android.leanbacklauncher
"

# Batch 5: Xiaomi system extras
BATCH5="
com.mitv.tvlock
com.xiaomi.android.TV.audio
com.xiaomi.mitv.tvmanager
"

# Do NOT remove these. Removing them was tried and broke something:
#   com.google.android.tungsten.setupwraith        -> Amlogic picture/sound settings crash at every boot
#   com.xiaomi.android.tvsetup.partnercustomizer   -> Inputs button disappears from the home screen
