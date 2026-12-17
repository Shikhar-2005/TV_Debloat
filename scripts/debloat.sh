#!/usr/bin/env bash
# Debloat a Mi TV 4A 32 (MiTV4I / "magnolia", Android 9) over adb, without root.
#
# Usage:  ./debloat.sh <TV-IP> [batch...]
#   e.g.  ./debloat.sh 192.168.1.50          (all batches)
#         ./debloat.sh 192.168.1.50 1 2      (only batches 1 and 2)
#
# Needs: adb on PATH (Google SDK Platform Tools), USB debugging on in the TV's
# Developer options, TV and computer on the same network.
# Each app is first reverted to its factory version (frees its updates in /data),
# then uninstalled for user 0. Undo with restore.sh or a factory reset.
set -u
cd "$(dirname "$0")"
. ./packages.sh

IP="${1:?usage: $0 <TV-IP> [batch...]}"; shift
BATCHES="${*:-1 2 3 4 5}"
ADB="adb -s $IP:5555"
LOG="removed-$(date +%Y%m%d-%H%M%S).log"

adb connect "$IP:5555"
echo "Accept 'Allow USB debugging?' on the TV if asked."

wait_boot() {
  for _ in $(seq 1 60); do
    adb connect "$IP:5555" >/dev/null 2>&1
    [ "$($ADB shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ] && return 0
    sleep 3
  done
  echo "TV did not come back; check it." >&2; exit 1
}

wait_boot
for b in $BATCHES; do
  eval "LIST=\$BATCH$b"
  echo "=== Batch $b"
  for p in $LIST; do
    wait_boot   # removing the Play Services update can make Android soft-reboot
    r1=$($ADB shell pm uninstall "$p" 2>&1 | tr -d '\r')
    r2=$($ADB shell pm uninstall --user 0 "$p" 2>&1 | tr -d '\r')
    echo "$p | updates:$r1 | user0:$r2" | tee -a "$LOG"
  done
done

echo "Done. Reboot the TV ($ADB reboot) and check AV, HDMI, remote and Settings."
echo "Log: $LOG"
