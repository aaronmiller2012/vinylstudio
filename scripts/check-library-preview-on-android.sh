#!/usr/bin/env bash
# Fail closed: a real Android test must execute and pass before a release can publish.
set -Eeuo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"
export ANDROID_HOME="$SDK"
export ANDROID_SDK_ROOT="$SDK"
SDKMGR="$(command -v sdkmanager || find "$SDK/cmdline-tools" -type f -name sdkmanager -print -quit)"
AVDMGR="$(command -v avdmanager || find "$SDK/cmdline-tools" -type f -name avdmanager -print -quit)"
[[ -x "$SDKMGR" && -x "$AVDMGR" && -e /dev/kvm ]] || { echo 'Android emulator SDK/KVM unavailable; cannot qualify library preview' >&2; exit 2; }
if [[ ! -r /dev/kvm || ! -w /dev/kvm ]]; then sudo chmod a+rw /dev/kvm; fi
IMAGE='system-images;android-35;google_apis;x86_64'
"$SDKMGR" --sdk_root="$SDK" 'platform-tools' 'emulator' "$IMAGE"
echo no | "$AVDMGR" create avd --force --name vinyl-preview-ci --package "$IMAGE" --device pixel_6
export PATH="$SDK/platform-tools:$SDK/emulator:$PATH"
emulator -avd vinyl-preview-ci -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 3072 > "$RUNNER_TEMP/vinyl-emulator.log" 2>&1 &
EMU_PID=$!
trap 'adb emu kill >/dev/null 2>&1 || true; kill "$EMU_PID" 2>/dev/null || true' EXIT
./gradlew --no-daemon --max-workers=2 -PvinylTestBuildType=perf :app:assemblePerf :app:assemblePerfAndroidTest
timeout 240 adb wait-for-device
for ((i=0;i<90;i++)); do
    [[ "$(adb shell getprop sys.boot_completed | tr -d '\r')" == 1 ]] && break
    sleep 2
done
[[ "$(adb shell getprop sys.boot_completed | tr -d '\r')" == 1 ]] || { echo 'Emulator boot failed'; exit 2; }
adb shell input keyevent 82
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
APP=app/build/outputs/apk/perf/app-perf.apk
TEST="$(find app/build/outputs/apk/androidTest/perf -type f -name '*.apk' -print -quit)"
test -s "$APP"; test -s "$TEST"
adb install -r "$APP"
adb install -r "$TEST"
INSTRUMENT="$(adb shell pm list instrumentation | tr -d '\r' | awk '/target=com.halftonestudio.perf\)/{sub(/^instrumentation:/,"",$1); print $1; exit}')"
[[ -n "$INSTRUMENT" ]] || { echo 'Perf instrumentation target missing'; exit 2; }
timeout 420 adb shell am instrument -w -r -e only library_styled_preview_save_reopen_repair "$INSTRUMENT" | tee "$RUNNER_TEMP/vinyl-library-preview-device.txt"
grep -Fq 'case.library_styled_preview_save_reopen_repair=PASS' "$RUNNER_TEMP/vinyl-library-preview-device.txt"
grep -Fq 'stage1=PASS: 1 on-device cases' "$RUNNER_TEMP/vinyl-library-preview-device.txt"
