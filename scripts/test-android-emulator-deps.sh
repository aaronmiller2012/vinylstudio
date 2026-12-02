#!/usr/bin/env bash
set -Eeuo pipefail
source "$(dirname "$0")/android-emulator-deps.sh"
D=$(mktemp -d)
trap 'rm -rf -- "$D"' EXIT
export TRACE="$D/trace"
# Mock privileged operations; do not access network or modify host apt configuration.
sudo(){
    if [[ "$1" == rm ]]; then shift; command rm "$@"; return; fi
    [[ "$1" == apt-get ]] || return 99
    shift
    printf '%s\n' "$*" >> "$TRACE"
    local arg list='' lists='' action=''
    for arg in "$@"; do
        case "$arg" in
            Dir::Etc::sourcelist=*) list=${arg#*=} ;;
            Dir::State::lists=*) lists=${arg#*=} ;;
            update|install) action=$arg ;;
        esac
    done
    if [[ -n "$list" ]]; then
        [[ -r "$list" && -d "$lists" ]] || return 98
        [[ $(grep -c 'signed-by=/usr/share/keyrings/ubuntu-archive-keyring.gpg' "$list") == 3 ]] || return 97
        [[ $(grep -c '^deb .*https://' "$list") == 3 ]] || return 96
        if [[ "$action" == update && "${FAIL_UPDATE:-0}" == 1 ]]; then return 100; fi
        if [[ "$action" == install && "${FAIL_INSTALL:-0}" == 1 ]]; then return 100; fi
    fi
    return 0
}
install_android_emulator_deps libpulse0 libegl1
[[ $(wc -l < "$TRACE") == 2 ]]
! grep -q 'sourcelist=' "$TRACE"
: > "$TRACE"
install_emulator_deps_from_ubuntu libpulse0 libegl1
[[ $(wc -l < "$TRACE") == 2 ]]
grep -q 'APT::Update::Error-Mode=any update' "$TRACE"
grep -q 'install -y --no-install-recommends libpulse0 libegl1' "$TRACE"
[[ ! -e $(sed -n 's/.*Dir::Etc::sourcelist=\([^ ]*\).*/\1/p' "$TRACE" | head -1) ]]
: > "$TRACE"
if FAIL_UPDATE=1 install_emulator_deps_from_ubuntu libpulse0; then exit 1; fi
[[ $(wc -l < "$TRACE") == 1 ]]
: > "$TRACE"
if FAIL_INSTALL=1 install_emulator_deps_from_ubuntu libpulse0; then exit 1; fi
[[ $(wc -l < "$TRACE") == 2 ]]
echo 'PASS configured sources, signed fallback, cleanup, fail-closed update and install (mocked apt)'
