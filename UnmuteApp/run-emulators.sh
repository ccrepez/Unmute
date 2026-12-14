#!/usr/bin/env bash
# Boots two emulators, builds the debug APK, installs it on both and launches the app.
# Usage: ./run-emulators.sh [AVD_1] [AVD_2]   (defaults: Pixel_7 Pixel_7_Dosen)
set -euo pipefail

AVD_1="${1:-Pixel_7}"
AVD_2="${2:-Pixel_7_Dosen}"
PACKAGE="com.unmute.app"
ACTIVITY="com.unmute.app.MainActivity"

cd "$(dirname "$0")"

ANDROID_SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
EMULATOR="$ANDROID_SDK/emulator/emulator"
ADB="$ANDROID_SDK/platform-tools/adb"

# Use Android Studio's bundled JDK so Gradle builds the same way the IDE does.
if [[ -z "${JAVA_HOME:-}" && -d "/Applications/Android Studio.app/Contents/jbr/Contents/Home" ]]; then
  export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
fi

# Prints the serial (emulator-XXXX) of the running emulator with the given AVD name, if any.
serial_for_avd() {
  local avd="$1" serial
  for serial in $("$ADB" devices | awk '/^emulator-/{print $1}'); do
    if [[ "$("$ADB" -s "$serial" emu avd name 2>/dev/null | head -n1 | tr -d '\r')" == "$avd" ]]; then
      echo "$serial"
      return
    fi
  done
}

# Window positions (macOS points, top-left) so the two emulators sit side by side.
AVD_1_POS=(150 80)
AVD_2_POS=(600 80)

# The emulator restores its window from emulator-user.ini, so write the position there before launch.
set_window_pos() {
  local avd="$1" x="$2" y="$3"
  local ini="$HOME/.android/avd/$avd.avd/emulator-user.ini"
  touch "$ini"
  for key in x y; do
    local value; [[ "$key" == x ]] && value="$x" || value="$y"
    if grep -q "^window\.$key *=" "$ini"; then
      sed -i '' "s/^window\.$key *=.*/window.$key = $value/" "$ini"
    else
      echo "window.$key = $value" >> "$ini"
    fi
  done
}

start_avd() {
  local avd="$1" x="$2" y="$3"
  if [[ -n "$(serial_for_avd "$avd")" ]]; then
    echo "==> $avd is already running"
  else
    echo "==> Starting $avd"
    set_window_pos "$avd" "$x" "$y"
    nohup "$EMULATOR" -avd "$avd" >/dev/null 2>&1 &
  fi
}

wait_for_boot() {
  local avd="$1" serial=""
  echo "==> Waiting for $avd to boot..." >&2
  until [[ -n "$serial" ]]; do
    sleep 2
    serial="$(serial_for_avd "$avd")"
  done
  "$ADB" -s "$serial" wait-for-device
  until [[ "$("$ADB" -s "$serial" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == "1" ]]; do
    sleep 2
  done
  echo "$serial"
}

"$ADB" start-server >/dev/null

start_avd "$AVD_1" "${AVD_1_POS[@]}"
start_avd "$AVD_2" "${AVD_2_POS[@]}"

# Build while the emulators boot.
echo "==> Building debug APK"
./gradlew :app:assembleDebug

APK="$(ls -t app/build/outputs/apk/debug/*.apk | head -n1)"

for avd in "$AVD_1" "$AVD_2"; do
  serial="$(wait_for_boot "$avd")"
  echo "==> Installing on $avd ($serial)"
  "$ADB" -s "$serial" install -r "$APK"
  "$ADB" -s "$serial" shell am force-stop "$PACKAGE"
  "$ADB" -s "$serial" shell am start -n "$PACKAGE/$ACTIVITY"
done

echo "==> App running on $AVD_1 and $AVD_2"
