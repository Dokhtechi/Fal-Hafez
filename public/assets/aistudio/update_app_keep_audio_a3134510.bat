@echo off
setlocal enabledelayedexpansion
set "PKG=com.aistudio.falhafez.krmzpq"
set "APK=%~1"
if "%APK%"=="" set "APK=app-debug.apk"

if not exist "%APK%" (
  echo APK file not found: %APK%
  echo Usage: update_app_keep_audio.bat path\to\app-debug.apk
  exit /b 1
)

adb get-state >nul 2>&1
if errorlevel 1 (
  echo No Android device detected via ADB. Connect phone with USB debugging enabled.
  exit /b 1
)

echo Trying direct update...
adb install -r -d "%APK%"
if not errorlevel 1 (
  echo Updated cleanly without uninstalling.
  exit /b 0
)

echo Direct update failed ^(likely signature mismatch^). Backing up audio and app data...
adb shell "run-as %PKG% sh -c 'mkdir -p files/hafez_audio_offline files/datastore && tar -cf - -C files hafez_audio_offline datastore' > /data/local/tmp/hafez_backup.tar"
if errorlevel 1 (
  echo Backup via run-as failed. Aborting uninstall so existing audio files are NOT lost.
  exit /b 1
)

adb uninstall %PKG%
if errorlevel 1 (
  echo Failed to uninstall existing app. Backup remains at /data/local/tmp/hafez_backup.tar
  exit /b 1
)

adb install "%APK%"
if errorlevel 1 (
  echo Failed to install new APK. Backup remains at /data/local/tmp/hafez_backup.tar
  exit /b 1
)

echo Restoring audio files and favorites...
adb shell "run-as %PKG% sh -c 'mkdir -p files && tar -xf - -C files' < /data/local/tmp/hafez_backup.tar && rm -f /data/local/tmp/hafez_backup.tar"
if errorlevel 1 (
  echo Warning: failed to restore backup from /data/local/tmp/hafez_backup.tar
  exit /b 1
)

echo Update complete with all audio files and favorites preserved!
