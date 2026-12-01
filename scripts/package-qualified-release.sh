#!/usr/bin/env bash
# Package only the qualified commit and its verified APK. No credentials in archives.
set -Eeuo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
(( $# == 3 )) || { echo "Usage: $0 COMMIT APK OUTPUT_DIR" >&2; exit 2; }
commit="$(git rev-parse --verify "$1^{commit}")"
[[ "$(git rev-parse HEAD)" == "$commit" ]] || { echo 'Checkout differs from qualified commit' >&2; exit 2; }
apk="$(realpath "$2")"
out="$(realpath -m "$3")"
[[ -s "$apk" && ! -e "$out" ]] || { echo 'Missing APK or output directory already exists' >&2; exit 2; }
readarray -t meta < <(git show "$commit:tests/release-info.json" | python3 -c '
import json,re,sys
d=json.load(sys.stdin); v=d["versionName"]; c=d["versionCode"]; a=d["apk"]
if not (isinstance(c,int) and c>0 and re.fullmatch(r"3\.\d+\.\d+",v) and
        a==f"VinylHalftoneStudio-v{v}-Product{c}.apk"):
    sys.exit("Invalid release metadata")
print(v,c,a,sep="\n")')
(( ${#meta[@]} == 3 )) || exit 2
version="${meta[0]}"; code="${meta[1]}"; apk_name="${meta[2]}"
stem="VinylStudio-V3-Product$code"
source_name="$stem-source.zip"; kit_name="$stem-TransferKit.zip"
scratch="$(mktemp -d)"
trap 'rm -rf -- "$scratch"' EXIT
mkdir -p "$scratch/assets" "$scratch/kit/$stem"
assets="$scratch/assets"; kit="$scratch/kit/$stem"
# git archive is independent of untracked files, signing keys and the build workspace.
git archive --format=zip --prefix=VinylStudio-V3-source/ -o "$assets/$source_name" "$commit"
cp -- "$apk" "$assets/$apk_name"
unzip -tq "$assets/$apk_name" >/dev/null
unzip -tq "$assets/$source_name" >/dev/null
cp -- "$assets/$source_name" "$kit/$source_name"
for file in PHONE_COMMON.sh PHONE_BUILD_AND_RECEIVE.sh PHONE_RECEIVE_ONLY.sh NAS_STAGE_BUILD.sh VERIFY_PACKAGE.sh README-FIRST.txt; do
    git show "$commit:transfer/$file" > "$kit/$file"
done
chmod 755 "$kit/"*.sh
(cd "$kit" && sha256sum "$source_name" > SOURCE_SHA256.txt)
bash "$kit/VERIFY_PACKAGE.sh"
(cd "$scratch/kit" && zip -q -r "$assets/$kit_name" "$stem")
unzip -tq "$assets/$kit_name" >/dev/null
{
    printf '# VinylStudio %s (Build %s)\n\n' "$version" "$code"
    printf 'Qualified source commit: `%s`\n\n' "$commit"
    printf 'All mandatory host gates, debug unit tests, Android lint and APK compilation completed before packaging in CI.\n\n'
    printf 'This is a debug-signed development APK, not a Play Store production release. Publication requires the Android emulator library preview test. Physical device and cutter qualification are separate.\n\n'
    if [[ "${VINYL_CI_STABLE_SIGNING:-false}" == true ]]; then
        printf 'CI used the configured development signing key. Upgrades require the installed app to use the same key.\n\n'
    else
        printf 'CI used a runner-generated development signing key. It may not update an installed APK signed with another key. Back up projects before any uninstall.\n\n'
    fi
    printf '## Recent changes\n\n'
    git log -5 --format='- %s (%h)' "$commit"
} > "$assets/RELEASE-NOTES.md"
if [[ -n "${VINYL_APK_SIGNING_REPORT:-}" ]]; then
    cp -- "$VINYL_APK_SIGNING_REPORT" "$assets/APK-SIGNING.txt"
fi
(cd "$assets" && sha256sum "$apk_name" "$source_name" "$kit_name" RELEASE-NOTES.md > SHA256SUMS.txt
 if [[ -f APK-SIGNING.txt ]]; then sha256sum APK-SIGNING.txt >> SHA256SUMS.txt; fi
 sha256sum -c SHA256SUMS.txt)
mkdir -p "$(dirname "$out")"
mv -- "$assets" "$out"
printf 'PASS release packaging: v%s build %s from %s\n' "$version" "$code" "$commit"
