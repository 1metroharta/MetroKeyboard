#!/usr/bin/env bash
# Build and test the Android app, then copy the APK into dist/.
# Requires JAVA_HOME (JDK 17) and ANDROID_HOME/ANDROID_SDK_ROOT (Android SDK 35).
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT/android"

./gradlew --no-daemon testDebugUnitTest assembleDebug
mkdir -p "$ROOT/dist"
cp app/build/outputs/apk/debug/app-debug.apk "$ROOT/dist/MetroKeyboard-android.apk"
echo "APK: $ROOT/dist/MetroKeyboard-android.apk"
