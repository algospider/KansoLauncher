#!/usr/bin/env bash
set -euo pipefail

REPO_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SERIAL="${1:-$(adb devices | awk 'NR>1 && $2=="device" && $1 !~ /:/ {print $1; exit}')}"
APK_PATH="$REPO_DIR/app/build/outputs/apk/release/app-release.apk"

cd "$REPO_DIR"
./gradlew test assembleRelease --offline

if [[ -n "$SERIAL" ]]; then
  adb -s "$SERIAL" install -r -g "$APK_PATH"
  adb -s "$SERIAL" shell "cmd role add-role-holder android.app.role.HOME com.algospider.kansolauncher; cmd package set-home-activity com.algospider.kansolauncher/.MainActivity; cmd package compile -m speed-profile -f com.algospider.kansolauncher; input keyevent 3"
  echo "Deployed KansoLauncher to $SERIAL"
else
  echo "No USB ADB device detected; built APK at $APK_PATH"
fi
