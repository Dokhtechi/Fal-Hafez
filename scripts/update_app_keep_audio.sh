#!/usr/bin/env bash
set -euo pipefail

PKG="com.aistudio.falhafez.krmzpq"
APK="${1:-app-debug.apk}"

if [[ ! -f "$APK" ]]; then
  echo "APK file not found: $APK"
  echo "Usage: $0 path/to/app-debug.apk"
  exit 1
fi

adb get-state >/dev/null 2>&1 || {
  echo "No Android device detected via ADB. Connect phone with USB debugging enabled."
  exit 1
}

echo "Trying direct update..."
if adb install -r -d "$APK"; then
  echo "Updated cleanly without uninstalling."
  exit 0
fi

echo "Direct update failed (likely signature mismatch). Backing up audio and app data..."
if ! adb shell "run-as $PKG sh -c 'mkdir -p files/hafez_audio_offline files/datastore && tar -cf - -C files hafez_audio_offline datastore' > /data/local/tmp/hafez_backup.tar"; then
  echo "Backup via run-as failed. Aborting uninstall so existing audio files are NOT lost."
  exit 1
fi

adb uninstall "$PKG"
adb install "$APK"

echo "Restoring audio files and favorites..."
adb shell "run-as $PKG sh -c 'mkdir -p files && tar -xf - -C files' < /data/local/tmp/hafez_backup.tar && rm -f /data/local/tmp/hafez_backup.tar"

echo "Update complete with all audio files and favorites preserved!"
