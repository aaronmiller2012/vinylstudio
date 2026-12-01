#!/usr/bin/env bash
# Fail closed: real Android save/display instrumentation must pass before release publication.
set -Eeuo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"
export ANDROID_HOME="$SDK" ANDROID_SDK_ROOT="$SDK"
SDKMGR="$(command -v sdkmanager || find "$SDK/cmdline-tools" -type f -name sdkmanager -print -quit)"
AVDMGR="$(command -v avdmanager || find "$SDK/cmdline-tools" -type f -name avdmanager -print -quit)"
LOG_DIR="${RUNNER_TEMP:-${TMPDIR:-/tmp}}/vinyl-preview-diagnostics"
mkdir -p "$LOG_DIR"
EMU_PID=""
SERIAL=emulator-5554
ADB="$SDK/platform-tools/adb"
EMU="$SDK/emulator/emulator"
cleanup_emulator(){
    if [[ -x "$ADB" ]]; then timeout 10 "$ADB" -s "$SERIAL" emu kill >/dev/null 2>&1 || true; fi
    if [[ -n "$EMU_PID" ]]; then
        kill "$EMU_PID" 2>/dev/null || true
        for ((j=0;j<10;j++)); do
            kill -0 "$EMU_PID" 2>/dev/null || break
            sleep 1
        done
        kill -KILL "$EMU_PID" 2>/dev/null || true
        wait "$EMU_PID" 2>/dev/null || true
        EMU_PID=""
    fi
}
finish(){
    local rc=$?
    trap - EXIT
    set +e
    if ((rc!=0)); then
        echo "::error::Android library preview qualification failed (exit $rc)."
        if [[ -x "$ADB" ]]; then
            timeout 10 "$ADB" devices -l > "$LOG_DIR/adb-devices-final.txt" 2>&1
            timeout 15 "$ADB" -s "$SERIAL" logcat -d -t 1500 > "$LOG_DIR/logcat.txt" 2>&1
        fi
        for log in "$LOG_DIR"/emulator-*.log; do
            [[ -f "$log" ]] || continue
            echo "===== $log (last 120 lines) ====="
            tail -n 120 "$log"
        done
    fi
    cleanup_emulator
    exit "$rc"
}
trap finish EXIT
[[ -x "$SDKMGR" && -x "$AVDMGR" && -e /dev/kvm ]] || { echo 'Android emulator SDK/KVM unavailable; cannot qualify library preview' >&2; exit 2; }
if [[ ! -r /dev/kvm || ! -w /dev/kvm ]]; then sudo chmod a+rw /dev/kvm; fi
IMAGE='system-images;android-35;google_apis;x86_64'
"$SDKMGR" --sdk_root="$SDK" 'platform-tools' 'emulator' "$IMAGE"
export PATH="$SDK/platform-tools:$SDK/emulator:$PATH"
[[ -x "$ADB" && -x "$EMU" ]]
{
    uname -a
    df -h
    ls -l /dev/kvm
    "$EMU" -version
    "$ADB" version
    "$EMU" -accel-check
} > "$LOG_DIR/environment.txt" 2>&1
cat "$LOG_DIR/environment.txt"
# Compile first: do not contend with Gradle for RAM/CPU during Android boot.
./gradlew --no-daemon --max-workers=2 -PvinylTestBuildType=perf :app:assemblePerf :app:assemblePerfAndroidTest
APP=app/build/outputs/apk/perf/app-perf.apk
TEST="$(find app/build/outputs/apk/androidTest/perf -type f -name '*.apk' -print -quit)"
test -s "$APP"; test -s "$TEST"
# The ADB server must be listening before launching the emulator.
"$ADB" kill-server || true
"$ADB" start-server
boot_emulator(){
    local attempt="$1" gpu="$2" avd="vinyl-preview-ci-$1" state boot
    echo "Emulator startup attempt $attempt (GPU=$gpu)"
    # Fresh AVD and cold boot on each attempt, with no shared snapshot or userdata.
    printf 'no\n' | "$AVDMGR" create avd --force --name "$avd" --package "$IMAGE" --device pixel_6
    "$EMU" -avd "$avd" -port 5554 -no-window -no-audio -no-boot-anim \
        -no-snapshot -no-metrics -gpu "$gpu" -accel on -cores 2 -memory 2048 \
        -camera-front none -camera-back none -verbose > "$LOG_DIR/emulator-$attempt.log" 2>&1 &
    EMU_PID=$!
    local deadline=$((SECONDS+360))
    while ((SECONDS<deadline)); do
        if ! kill -0 "$EMU_PID" 2>/dev/null; then
            echo "Emulator process exited before boot completed."
            tail -n 100 "$LOG_DIR/emulator-$attempt.log" || true
            return 1
        fi
        state="$(timeout 8 "$ADB" -s "$SERIAL" get-state 2>/dev/null || true)"
        if [[ "$state" == device ]]; then
            boot="$(timeout 8 "$ADB" -s "$SERIAL" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
            if [[ "$boot" == 1 ]] && timeout 10 "$ADB" -s "$SERIAL" shell pm path android >/dev/null 2>&1; then
                echo "Android boot and package manager ready (attempt $attempt)."
                return 0
            fi
        fi
        sleep 3
    done
    echo "Android startup timed out on attempt $attempt."
    timeout 10 "$ADB" devices -l || true
    tail -n 100 "$LOG_DIR/emulator-$attempt.log" || true
    return 1
}
if ! boot_emulator 1 software; then
    cleanup_emulator
    "$ADB" kill-server || true
    "$ADB" start-server
    if ! boot_emulator 2 swiftshader; then
        echo 'Both emulator startup attempts failed; publication blocked.' >&2
        exit 2
    fi
fi
"$ADB" -s "$SERIAL" shell input keyevent 82
"$ADB" -s "$SERIAL" shell settings put global window_animation_scale 0
"$ADB" -s "$SERIAL" shell settings put global transition_animation_scale 0
"$ADB" -s "$SERIAL" shell settings put global animator_duration_scale 0
timeout 90 "$ADB" -s "$SERIAL" install -r "$APP"
timeout 90 "$ADB" -s "$SERIAL" install -r "$TEST"
INSTRUMENT="$("$ADB" -s "$SERIAL" shell pm list instrumentation | tr -d '\r' | awk '/target=com.halftonestudio.perf\)/{sub(/^instrumentation:/,"",$1); print $1; exit}')"
[[ -n "$INSTRUMENT" ]] || { echo 'Perf instrumentation target missing'; exit 2; }
# Only startup failures are retried. A failed behavioral assertion must block release.
timeout 650 "$ADB" -s "$SERIAL" shell am instrument -w -r -e only library_styled_preview_save_reopen_repair "$INSTRUMENT" | tee "$LOG_DIR/device-result.txt"
grep -Fq 'case.library_styled_preview_save_reopen_repair=PASS' "$LOG_DIR/device-result.txt"
grep -Fq 'stage1=PASS: 1 on-device cases' "$LOG_DIR/device-result.txt"
