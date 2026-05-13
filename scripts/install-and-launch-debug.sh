#!/usr/bin/env bash
# Install debug APK with the correct package and start the launcher.
# Use this if the IDE reports: Activity class {com.gravityshift.android/...} does not exist (stale run config).

set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

# Old package ID from before the rename; harmless if absent.
adb uninstall com.gravityshift.android 2>/dev/null || true

./gradlew :android:installDebug
adb shell am start -n com.kiwigamez.grvitypulse/com.kiwigamez.grvitypulse.AndroidLauncher
