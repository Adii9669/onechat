#!/usr/bin/env bash
set -euo pipefail

# Builds the latest debug APK, starts the emulator if needed, installs, and launches.
# Usage:
#   ./run-emulator.sh
#   ./run-emulator.sh -PonechatGroupInvites=true
#   ./run-emulator.sh --skip-build
# Env overrides:
#   AVD_NAME=pixel35 ANDROID_SERIAL=emulator-5554 ANDROID_HOME=$HOME/Android/Sdk

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"
AVD="${AVD_NAME:-pixel35}"
SERIAL="${ANDROID_SERIAL:-emulator-5554}"
PKG="com.onechat.app.debug"
ACT="com.onechat.app.MainActivity"
APK="$ROOT/app/build/outputs/apk/debug/app-debug.apk"

SKIP_BUILD=0
GRADLE_ARGS=()
for arg in "$@"; do
  case "$arg" in
    --skip-build) SKIP_BUILD=1 ;;
    -h|--help)
      sed -n '1,20p' "$0"
      exit 0
      ;;
    *) GRADLE_ARGS+=("$arg") ;;
  esac
done

export ANDROID_HOME="$SDK"
export ANDROID_SDK_ROOT="$SDK"
export PATH="$SDK/platform-tools:$SDK/emulator:$SDK/cmdline-tools/latest/bin:$PATH"

mkdir -p /tmp/opencode

if [[ ! -d "$SDK" ]]; then
  echo "Android SDK not found at $SDK" >&2
  exit 1
fi

if [[ ! -f "$ROOT/local.properties" ]]; then
  echo "sdk.dir=$SDK" > "$ROOT/local.properties"
  echo "==> Created local.properties"
fi

if [[ "$SKIP_BUILD" -eq 0 ]]; then
  echo "==> Building latest debug APK"
  (
    cd "$ROOT"
    ./gradlew testDebugUnitTest assembleDebug --console=plain --no-daemon \
      -Dorg.gradle.jvmargs="-Xmx3g -XX:MaxMetaspaceSize=1g" \
      -Dorg.gradle.workers.max=1 \
      "${GRADLE_ARGS[@]}"
  )
fi

if [[ ! -f "$APK" ]]; then
  echo "APK not found: $APK" >&2
  exit 1
fi

echo "==> Ensuring emulator is running ($AVD / $SERIAL)"
if ! adb -s "$SERIAL" get-state >/dev/null 2>&1; then
  if ! command -v emulator >/dev/null 2>&1; then
    echo "emulator command not found in PATH" >&2
    exit 1
  fi
  emulator -avd "$AVD" -no-snapshot-save > /tmp/opencode/onechat-emulator.log 2>&1 &
  adb start-server >/dev/null
  adb -s "$SERIAL" wait-for-device
fi

echo "==> Waiting for Android boot"
booted=0
for _ in $(seq 1 150); do
  if [[ "$(adb -s "$SERIAL" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == "1" ]]; then
    booted=1
    break
  fi
  sleep 2
done
if [[ "$booted" -ne 1 ]]; then
  echo "Emulator did not finish booting in time" >&2
  exit 1
fi

adb -s "$SERIAL" shell input keyevent 82 >/dev/null 2>&1 || true

echo "==> Installing APK"
adb -s "$SERIAL" install -r "$APK"

echo "==> Launching app"
adb -s "$SERIAL" shell am force-stop "$PKG"
adb -s "$SERIAL" shell am start -W -n "$PKG/$ACT"

echo "==> Current activity"
adb -s "$SERIAL" shell dumpsys activity activities | grep -m1 mResumedActivity || true
