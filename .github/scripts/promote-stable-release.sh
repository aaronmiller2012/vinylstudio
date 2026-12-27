#!/usr/bin/env bash
# Promote one already-published VinylStudio build release to the stable "Latest" release.
#
# Manual only. Run it from the "Promote qualified stable release" workflow, or locally with an
# authenticated gh and the Android build-tools:  GH_REPO=owner/repo bash .github/scripts/promote-stable-release.sh vX.Y.Z-buildN
# Nothing calls it automatically: CI publishes development prereleases, never stable ones.
#
# It never builds, re-signs or replaces assets. It verifies the release as published, then sets
# prerelease=false and make_latest=true, then checks that releases/latest serves this build.
#
# Environment:
#   GH_REPO               owner/repo (required)
#   ALLOW_SIGNING_CHANGE  true to accept an APK certificate that differs from the current Latest
#   DRY_RUN               true to verify only
set -Eeuo pipefail

fail() { echo "REFUSED: $*" >&2; exit 1; }
(( $# == 1 )) || { echo "Usage: GH_REPO=owner/repo $0 vX.Y.Z-buildN" >&2; exit 2; }
tag="$1"
repo="${GH_REPO:?set GH_REPO=owner/repo}"
allow_signing_change="${ALLOW_SIGNING_CHANGE:-false}"
dry_run="${DRY_RUN:-false}"

[[ "$tag" =~ ^v(3\.[0-9]+\.[0-9]+)-build([0-9]+)$ ]] || fail "not a build tag: $tag"
version="${BASH_REMATCH[1]}"; code="${BASH_REMATCH[2]}"
apk="VinylHalftoneStudio-v$version-Product$code.apk"
# QUALIFICATION-REPORT.md is what separates a qualified build from a CI development prerelease:
# the CI publish job never attaches one, so an unqualified build cannot be promoted by accident.
required=("$apk" "VinylStudio-V3-Product$code-source.zip" "VinylStudio-V3-Product$code-TransferKit.zip"
          SHA256SUMS.txt RELEASE-NOTES.md APK-SIGNING.txt QUALIFICATION-REPORT.md)

sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"
tool() { find "$sdk/build-tools" -type f -name "$1" 2>/dev/null | sort -V | tail -1; }
aapt="$(tool aapt)"; apksigner="$(tool apksigner)"
[[ -x "$aapt" && -x "$apksigner" ]] || fail "aapt and apksigner not found under $sdk/build-tools"
# One signer, one certificate digest, whatever apksigner version prints it.
cert_of() {
    local certs
    certs="$("$apksigner" verify --print-certs "$1" | sed -n 's/^.*certificate SHA-256 digest: \([0-9a-f]\{64\}\)$/\1/p' | sort -u)"
    [[ "$certs" =~ ^[0-9a-f]{64}$ ]] || fail "$(basename "$1"): expected exactly one signing certificate"
    printf '%s\n' "$certs"
}

work="$(mktemp -d)"
trap 'rm -rf -- "$work"' EXIT

# 1. A published (non-draft) release exists for the tag. This endpoint does not return drafts.
release="$(gh api "repos/$repo/releases/tags/$tag" 2>/dev/null)" || fail "$tag has no published release (missing or still a draft)"
[[ "$(jq -r .draft <<< "$release")" == false ]] || fail "$tag is a draft"
release_id="$(jq -r .id <<< "$release")"
commit="$(gh api "repos/$repo/commits/$tag" --jq .sha)"
echo "Release $tag (id $release_id), commit $commit"

# 2. The qualification workflow passed on that exact commit: host gates (verify) and emulator preview.
qualified_run=""
for id in $(gh api "repos/$repo/actions/workflows/verify.yml/runs?head_sha=$commit&status=success&per_page=50" --jq '.workflow_runs[].id'); do
    passed="$(gh api "repos/$repo/actions/runs/$id/jobs" --jq '[.jobs[] | select((.name == "verify" or .name == "android_preview") and .conclusion == "success")] | length')"
    if [[ "$passed" == 2 ]]; then qualified_run="$id"; break; fi
done
[[ -n "$qualified_run" ]] || fail "no successful verify + android_preview run of .github/workflows/verify.yml for $commit"
echo "Qualification run: https://github.com/$repo/actions/runs/$qualified_run"

# 3. The source at the tag declares this exact version and APK name.
gh api "repos/$repo/contents/tests/release-info.json?ref=$commit" --jq .content | base64 -d > "$work/release-info.json"
python3 -I - "$work/release-info.json" "$version" "$code" "$apk" <<'PY' || fail "tests/release-info.json at the tag does not match $tag"
import json, sys
d = json.load(open(sys.argv[1]))
assert d["versionName"] == sys.argv[2] and d["versionCode"] == int(sys.argv[3]) and d["apk"] == sys.argv[4], d
PY

# 4. Every required asset is attached, and every asset is covered by SHA256SUMS.txt and matches it.
names="$(jq -r '.assets[].name' <<< "$release")"
for f in "${required[@]}"; do
    grep -Fxq -- "$f" <<< "$names" || fail "missing release asset $f"
done
mkdir "$work/assets"
gh release download "$tag" -R "$repo" -D "$work/assets"
while IFS= read -r f; do
    [[ "$f" == SHA256SUMS.txt ]] && continue
    awk -v f="$f" '$2 == f { found = 1 } END { exit !found }' "$work/assets/SHA256SUMS.txt" || fail "$f is not listed in SHA256SUMS.txt"
done <<< "$names"
(cd "$work/assets" && sha256sum --strict -c SHA256SUMS.txt) || fail "checksum mismatch"

# 5. APK identity, and the release notes state how it is signed.
# Capture whole outputs first: a pipe into head or grep -q can SIGPIPE the producer under pipefail.
badging="$("$aapt" dump badging "$work/assets/$apk")"
[[ "${badging%%$'\n'*}" == "package: name='com.halftonestudio' versionCode='$code' versionName='$version' "* ]] \
    || fail "$apk does not identify as com.halftonestudio $code / $version"
cert="$(cert_of "$work/assets/$apk")"
signing="$("$apksigner" verify --print-certs "$work/assets/$apk")"
body="$(jq -r .body <<< "$release")"
grep -Fq "$cert" <<< "$body" || fail "the release notes do not state the APK signing certificate $cert"
if grep -Fq 'CN=Android Debug' <<< "$signing"; then
    grep -Eqi 'debug' <<< "$body" || fail "the APK is debug-signed and the release notes do not say so"
fi
echo "APK $apk: com.halftonestudio $code / $version, certificate $cert"

# 5b. Physical qualification. A release without a verdict makes no cutter claim; one that carries a verdict must
# be for these exact bytes and complete for every cutter it claims.
verdict="$work/assets/QUALIFICATION-VERDICT.json"
if [[ -f "$verdict" ]]; then
    apk_sha="$(sha256sum "$work/assets/$apk" | cut -d' ' -f1)"
    jq -e --argjson code "$code" --arg commit "$commit" --arg sha "$apk_sha" \
        '.ready == true and .versionCode == $code and .commit == $commit and .apkSha256 == $sha and (.problems | length) == 0 and (.claimedTargets | length) > 0' \
        "$verdict" >/dev/null || fail "QUALIFICATION-VERDICT.json is not a complete verdict for this APK"
    echo "Physically qualified for: $(jq -r '.claimedTargets | join(", ")' "$verdict")"
else
    echo "Note: no QUALIFICATION-VERDICT.json; this release must not claim physical cutter qualification."
fi

# 6. Never move Latest backwards, and keep in-place updates working unless explicitly allowed.
latest="$(gh api "repos/$repo/releases/latest" 2>/dev/null)" || latest='{}'
latest_tag="$(jq -r '.tag_name // empty' <<< "$latest")"
if [[ "$latest_tag" == "$tag" ]]; then
    echo "$tag is already the Latest release."
else
    if [[ "$latest_tag" =~ ^v[0-9]+\.[0-9]+\.[0-9]+-build([0-9]+)$ ]]; then
        (( 10#$code > 10#${BASH_REMATCH[1]} )) || fail "$tag is not newer than the current Latest $latest_tag"
    elif [[ -n "$latest_tag" ]]; then
        fail "current Latest $latest_tag is not a build tag; resolve it by hand first"
    fi
    latest_apk="$(jq -r '[.assets[]?.name | select(test("^VinylHalftoneStudio-v.*\\.apk$"))][0] // empty' <<< "$latest")"
    if [[ -n "$latest_apk" ]]; then
        mkdir "$work/latest"
        gh release download "$latest_tag" -R "$repo" -p "$latest_apk" -D "$work/latest"
        latest_cert="$(cert_of "$work/latest/$latest_apk")"
        if [[ "$latest_cert" != "$cert" ]]; then
            [[ "$allow_signing_change" == true ]] \
                || fail "signing certificate $cert differs from the current Latest $latest_tag ($latest_cert); installs of it cannot update in place. Rerun with allow_signing_change only if the notes explain it."
            echo "WARNING: signing certificate changes from $latest_cert ($latest_tag) to $cert; allowed explicitly."
        fi
    elif [[ -n "$latest_tag" ]]; then
        echo "Note: current Latest $latest_tag has no APK asset; signing continuity not compared."
    fi
fi

if [[ "$dry_run" == true ]]; then
    echo "DRY RUN: $tag passes every check; nothing was changed."
    exit 0
fi

# 7. Promote and verify what the public endpoints now serve.
gh api -X PATCH "repos/$repo/releases/$release_id" -F draft=false -F prerelease=false -f make_latest=true --jq '{tag_name, prerelease, draft}'
[[ "$(gh api "repos/$repo/releases/latest" --jq .tag_name)" == "$tag" ]] || fail "releases/latest does not return $tag after promotion"
curl -fsSL --retry 3 -o "$work/served.apk" "https://github.com/$repo/releases/latest/download/$apk" || fail "latest/download does not serve $apk"
cmp -s "$work/served.apk" "$work/assets/$apk" || fail "latest/download served different bytes for $apk"
echo "PASS: $tag is the Latest release; https://github.com/$repo/releases/latest/download/$apk matches SHA256SUMS.txt."
