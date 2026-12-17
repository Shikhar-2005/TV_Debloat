#!/usr/bin/env bash
# Bring removed apps back (factory version) on the Mi TV 4A 32.
#
# Usage:  ./restore.sh <TV-IP> <package> [package...]   restore specific apps
#         ./restore.sh <TV-IP> --batch 3                 restore a whole batch
#         ./restore.sh <TV-IP> --all                     restore every batch
#
# User-installed apps (Hotstar, SonyLIV, VLC, ...) were fully uninstalled and
# must be reinstalled from a store. A factory reset restores all system apps.
set -u
cd "$(dirname "$0")"
. ./packages.sh

IP="${1:?usage: $0 <TV-IP> <package...> | --batch N | --all}"; shift
ADB="adb -s $IP:5555"
adb connect "$IP:5555"

case "${1:-}" in
  --all)   PKGS="$BATCH1 $BATCH2 $BATCH3 $BATCH4 $BATCH5" ;;
  --batch) eval "PKGS=\$BATCH${2:?batch number}" ;;
  "")      echo "nothing to restore" >&2; exit 1 ;;
  *)       PKGS="$*" ;;
esac

for p in $PKGS; do
  echo "$p: $($ADB shell cmd package install-existing "$p" 2>&1 | tr -d '\r')"
done
echo "Reboot the TV to finish: $ADB reboot"
