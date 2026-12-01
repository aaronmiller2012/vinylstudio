#!/usr/bin/env bash
# Only the exact pinned JTS bytes may enter the host gates.
set -Eeuo pipefail
[[ $# == 1 ]] || { echo 'Usage: fetch-pinned-jts.sh OUTPUT_JAR' >&2; exit 2; }
jar="$1"
sha=6a783d8f9dba3d3cf7265435f134402f63c05838aa6cbcc4297ad3a5b2842baf
verify(){ printf '%s  %s\n' "$sha" "$1" | sha256sum -c -; }
mkdir -p "$(dirname "$jar")"
if [[ -s "$jar" ]] && verify "$jar"; then exit 0; fi
tmp="$(mktemp "${jar}.part.XXXXXXXX")"
trap 'rm -f -- "$tmp"' EXIT
artifact=org/locationtech/jts/jts-core/1.20.0/jts-core-1.20.0.jar
# A valid Gradle-cached copy is equally safe, regardless of where it was fetched.
cache="${GRADLE_USER_HOME:-$HOME/.gradle}/caches/modules-2/files-2.1/org.locationtech.jts/jts-core/1.20.0"
if [[ -d "$cache" ]]; then
    while IFS= read -r -d '' candidate; do
        if verify "$candidate"; then cp "$candidate" "$tmp";verify "$tmp";mv "$tmp" "$jar";exit 0;fi
    done < <(find "$cache" -type f -name 'jts-core-1.20.0.jar' -print0)
fi
for base in https://repo.maven.apache.org/maven2 https://repo1.maven.org/maven2 https://maven-central.storage-download.googleapis.com/maven2; do
    echo "Fetching pinned JTS from $base"
    if curl -fsSL --retry 2 --retry-delay 2 --connect-timeout 15 --max-time 90 "$base/$artifact" -o "$tmp" && verify "$tmp"; then
        mv "$tmp" "$jar"
        echo 'PASS pinned JTS 1.20.0'
        exit 0
    fi
done
echo 'Unable to retrieve SHA-256 verified JTS 1.20.0; qualification blocked.' >&2
exit 4
