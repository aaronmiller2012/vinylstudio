#!/usr/bin/env bash
set -Eeuo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
T="$(mktemp -d)"
trap 'rm -rf "$T"' EXIT
printf '\n===== M3 EDITOR STATE (build 558) =====\n'
python3 tests/check-m3-editor-state.py
python3 tests/check-shelf-refresh-routing.py
python3 tests/check-slider-edit-session.py
python3 tests/check-cmyk-accent-bank-582.py
python3 tests/check-style-hue-memory-582.py
python3 tests/check-named-palette-582.py
python3 tests/check-project-load-transaction-582.py
python3 tests/check-palette-history-582.py
python3 tests/check-cut-width-policy-582.py
python3 tests/check-named-palette-hue-582.py
python3 tests/check-layer-count-panel-refresh-582.py
javac -J-Xmx700m -nowarn -sourcepath app/src/main/java:tests/android-host-stubs -d "$T" \
    tests/{V3M3StyleSelectionTest,V3M3LiveColorPreviewTest,V3M3LibraryIdHandoffTest,SliderEndpoint582Test,SliderRangeRC157Test,SliderEditSession582Test,CmykAccentBank582Test,StyleHueMemory582Test,NamedPaletteSnapshot582Test,TonalSavedHue582Test,TessellationDiagnostics582Test,ProjectLoadTransaction582Test,CutWidthPolicy582Test,NamedPaletteHue582Test}.java
java -ea -Xmx512m -cp "$T" com.halftonestudio.V3M3StyleSelectionTest
java -ea -Xmx512m -cp "$T" com.halftonestudio.V3M3LiveColorPreviewTest
java -ea -Xmx512m -cp "$T" com.halftonestudio.V3M3LibraryIdHandoffTest
java -ea -Xmx512m -cp "$T" com.halftonestudio.SliderRangeRC157Test
java -ea -Xmx512m -cp "$T" com.halftonestudio.SliderEndpoint582Test
java -ea -Xmx512m -cp "$T" com.halftonestudio.SliderEditSession582Test
java -ea -Xmx512m -cp "$T" com.halftonestudio.CmykAccentBank582Test
java -ea -Xmx512m -cp "$T" com.halftonestudio.StyleHueMemory582Test
java -ea -Xmx512m -cp "$T" com.halftonestudio.NamedPaletteSnapshot582Test
java -ea -Xmx512m -cp "$T" com.halftonestudio.TonalSavedHue582Test
java -ea -Xmx512m -cp "$T" com.halftonestudio.TessellationDiagnostics582Test
java -ea -Xmx512m -cp "$T" com.halftonestudio.ProjectLoadTransaction582Test
java -ea -Xmx512m -cp "$T" com.halftonestudio.CutWidthPolicy582Test
java -ea -Xmx512m -cp "$T" com.halftonestudio.NamedPaletteHue582Test
printf '\nPASS M3 editor state gate\n'
