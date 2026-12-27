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
# Both SDK tools must resolve the AVD registry to the same absolute path.
# Runner images can supply conflicting legacy ANDROID_SDK_HOME settings.
if [[ "${GITHUB_ACTIONS:-false}" == true ]]; then
    export ANDROID_USER_HOME="$RUNNER_TEMP/vinyl-android-user"
    export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
    export ANDROID_EMULATOR_HOME="$ANDROID_USER_HOME"
    unset ANDROID_SDK_HOME
else
    export ANDROID_USER_HOME="${ANDROID_USER_HOME:-$HOME/.android}"
    export ANDROID_AVD_HOME="${ANDROID_AVD_HOME:-$ANDROID_USER_HOME/avd}"
fi
mkdir -p "$ANDROID_USER_HOME" "$ANDROID_AVD_HOME"
printf 'ANDROID_USER_HOME=%s\nANDROID_AVD_HOME=%s\n' "$ANDROID_USER_HOME" "$ANDROID_AVD_HOME" | tee "$LOG_DIR/avd-paths.txt"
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
    trap - EXIT ERR
    set +e
    if ((rc!=0)); then
        echo "::error::Android library preview qualification failed (exit $rc)."
        for file in environment.txt qemu-dependencies.txt; do
            if [[ -f "$LOG_DIR/$file" ]]; then cat "$LOG_DIR/$file"; fi
        done
        if [[ -x "$ADB" ]]; then
            timeout 10 "$ADB" devices -l > "$LOG_DIR/adb-devices-final.txt" 2>&1
            # Capture a larger history: the old 1,500-line tail often contained
            # only background Settings traffic and missed the actual launch.
            timeout 20 "$ADB" -s "$SERIAL" exec-out screencap -p > "$LOG_DIR/screen-final.png" 2>/dev/null
            timeout 20 "$ADB" -s "$SERIAL" logcat -d -t 15000 > "$LOG_DIR/logcat.txt" 2>&1
            timeout 15 "$ADB" -s "$SERIAL" shell dumpsys window windows > "$LOG_DIR/windows-final.txt" 2>&1
            timeout 15 "$ADB" -s "$SERIAL" shell dumpsys activity activities > "$LOG_DIR/activities-final.txt" 2>&1
            grep -E 'mCurrentFocus|mFocusedApp|topResumedActivity' "$LOG_DIR/windows-final.txt" "$LOG_DIR/activities-final.txt" || true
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
trap 'printf "Android preview failed at line %s (exit %s)\n" "$LINENO" "$?" >&2' ERR
[[ -x "$SDKMGR" && -x "$AVDMGR" && -e /dev/kvm ]] || { echo 'Android emulator SDK/KVM unavailable; cannot qualify library preview' >&2; exit 2; }
if [[ ! -r /dev/kvm || ! -w /dev/kvm ]]; then sudo chmod a+rw /dev/kvm; fi
IMAGE='system-images;android-35;google_apis;x86_64'
# Ubuntu 24.04 runner images omit some of QEMU/Qt's native runtime libraries.
# Install them BEFORE even invoking emulator -version; -no-audio is not a link-time workaround.
if [[ "${GITHUB_ACTIONS:-false}" == true ]]; then
    bash scripts/test-android-emulator-deps.sh
    source scripts/android-emulator-deps.sh
    install_android_emulator_deps \
        libpulse0 libnss3 libasound2t64 libdbus-1-3 libfontconfig1 libgl1 libegl1 \
        libglu1-mesa libgbm1 libdrm2 libx11-6 libx11-xcb1 libxcb1 libxcb-cursor0 \
        libxkbcommon-x11-0 libxcomposite1 libxcursor1 libxi6 libxrandr2 libxtst6 \
        libxrender1 libxext6 libxfixes3 libxdamage1
fi
"$SDKMGR" --sdk_root="$SDK" 'platforms;android-36' 'platform-tools' 'emulator' "$IMAGE"
export PATH="$SDK/platform-tools:$SDK/emulator:$PATH"
[[ -x "$ADB" && -x "$EMU" ]]
# Verify the actual QEMU executable's dynamic dependencies, including bundled Qt libs.
QEMU="$SDK/emulator/qemu/linux-x86_64/qemu-system-x86_64"
[[ -x "$QEMU" ]]
LD_LIBRARY_PATH="$SDK/emulator/lib64:$SDK/emulator/lib64/qt/lib:${LD_LIBRARY_PATH:-}" \
    ldd "$QEMU" | tee "$LOG_DIR/qemu-dependencies.txt"
if grep -Fq 'not found' "$LOG_DIR/qemu-dependencies.txt"; then
    echo 'QEMU has unresolved native libraries; cannot qualify Android.' >&2
    exit 127
fi
{
    uname -a
    df -h
    ls -l /dev/kvm
    "$EMU" -version
    "$ADB" version
    "$EMU" -accel-check
} 2>&1 | tee "$LOG_DIR/environment.txt"
echo 'PASS Android native runtime and acceleration preflight'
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
    local avd_dir="$ANDROID_AVD_HOME/$avd.avd"
    local avd_ini="$ANDROID_AVD_HOME/$avd.ini"
    printf 'no\n' | "$AVDMGR" create avd --force --name "$avd" --package "$IMAGE" --device pixel_6 --path "$avd_dir" || return 1
    # An actual hardware config must be created by avdmanager. Do not invent it.
    if [[ ! -s "$avd_dir/config.ini" ]]; then
        echo "AVD hardware configuration missing: $avd_dir/config.ini" >&2
        find "$ANDROID_USER_HOME" -maxdepth 3 -type f -print || true
        return 1
    fi
    # Some versions of avdmanager use a legacy registry directory even with
    # an explicit --path. Register the verified hardware config in the exact
    # directory searched by the emulator, using an absolute path.
    printf 'avd.ini.encoding=UTF-8\npath=%s\ntarget=android-35\n' "$avd_dir" > "$avd_ini" || return 1
    cat "$avd_ini" | tee "$LOG_DIR/avd-$attempt.ini"
    "$EMU" -list-avds > "$LOG_DIR/avd-list-$attempt.txt" 2>&1 || return 1
    cat "$LOG_DIR/avd-list-$attempt.txt"
    grep -Fxq "$avd" "$LOG_DIR/avd-list-$attempt.txt" || {
        echo "Emulator cannot discover the AVD registry entry: $avd_ini" >&2
        return 1
    }
    echo "PASS AVD discovery: $avd"
    "$EMU" -avd "$avd" -port 5554 -no-window -no-audio -no-boot-anim \
        -no-snapshot -no-metrics -gpu "$gpu" -accel on -cores 2 -memory 3072 \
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
if ! boot_emulator 1 swiftshader; then
    cleanup_emulator
    "$ADB" kill-server || true
    "$ADB" start-server
    if ! boot_emulator 2 software; then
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
# Each case gets its own process and fresh perf-only app state. Crop testing must
# not race teardown/autosave from the library case. Never clear a production app.
# Only startup failures are retried; behavioral assertions fail closed.
[[ "$SERIAL" == emulator-5554 && "$INSTRUMENT" == com.halftonestudio.perf*/* ]] || {
    echo 'Refusing to reset non-perf test target' >&2; exit 2;
}
run_isolated_case(){
    local case_name="$1"
    "$ADB" -s "$SERIAL" shell am force-stop com.halftonestudio.perf
    local cleared
    cleared="$(timeout 45 "$ADB" -s "$SERIAL" shell pm clear com.halftonestudio.perf | tr -d '\r')"
    [[ "$cleared" == Success ]] || { echo "Cannot establish isolated perf state: $cleared" >&2; return 2; }
    # Dedicated CI emulator only. Wake before unlocking, keep the screen on.
    timeout 15 "$ADB" -s "$SERIAL" shell svc power stayon true
    timeout 15 "$ADB" -s "$SERIAL" shell input keyevent KEYCODE_WAKEUP
    timeout 15 "$ADB" -s "$SERIAL" shell wm dismiss-keyguard
    # On this dedicated AVD, a launcher ANR can steal input focus from the
    # instrumentation Activity. Archive the actual preflight window state;
    # only recover the specifically identified launcher, never suppress app ANRs.
    local focus_dump="$LOG_DIR/$case_name-preflight-window.txt"
    timeout 15 "$ADB" -s "$SERIAL" shell dumpsys window > "$focus_dump"
    if grep -E 'mCurrentFocus=.*Application Not Responding: com\.google\.android\.apps\.nexuslauncher' "$focus_dump"; then
        echo 'Recovering Nexus Launcher ANR before starting isolated test.'
        timeout 15 "$ADB" -s "$SERIAL" shell am force-stop com.google.android.apps.nexuslauncher
    fi
    timeout 2100 "$ADB" -s "$SERIAL" shell am instrument -w -r -e only "$case_name" "$INSTRUMENT" | tee "$LOG_DIR/$case_name.txt"
    grep -Fq "case.$case_name=PASS" "$LOG_DIR/$case_name.txt"
    grep -Fq 'stage1=PASS: 1 on-device cases' "$LOG_DIR/$case_name.txt"
}
run_isolated_case crop_rotation_dialog_pixels_and_cancel
run_isolated_case library_styled_preview_save_reopen_repair
run_isolated_case guided_tour_589_demo_end_to_end
run_isolated_case m590_signature_styles_render_export_reopen
run_isolated_case m596_show_all_layers
run_isolated_case m596_export_page_and_first_previews
run_isolated_case m596_colors_page_follows_artwork
cat "$LOG_DIR/crop_rotation_dialog_pixels_and_cancel.txt" "$LOG_DIR/library_styled_preview_save_reopen_repair.txt" "$LOG_DIR/guided_tour_589_demo_end_to_end.txt" "$LOG_DIR/m590_signature_styles_render_export_reopen.txt" "$LOG_DIR/m596_show_all_layers.txt" "$LOG_DIR/m596_export_page_and_first_previews.txt" "$LOG_DIR/m596_colors_page_follows_artwork.txt" > "$LOG_DIR/device-result.txt"
echo 'PASS all seven isolated Android behavioral cases'
