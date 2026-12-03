#!/usr/bin/env bash
set -Eeuo pipefail
cd "$(dirname "$0")/.."
TEMP="$(mktemp -d)"
trap 'rm -rf -- "$TEMP"' EXIT
javac -J-Xmx700m -sourcepath app/src/main/java:tests -d "$TEMP" tests/V3ShapeAreaToneTest.java tests/AsciiToneCoverageTest.java tests/AsciiScreenFootprintTest.java tests/AsciiWeedabilityTest.java tests/AsciiPhysicalSettingsTest.java tests/AsciiSliderLimitsTest.java tests/AsciiBudgetAdviceTest.java tests/ShapesBudgetFit582Test.java
java -Xmx700m -ea -cp "$TEMP" com.halftonestudio.V3ShapeAreaToneTest
java -Xmx700m -ea -cp "$TEMP" com.halftonestudio.AsciiToneCoverageTest
java -ea -cp "$TEMP" com.halftonestudio.AsciiScreenFootprintTest
java -ea -cp "$TEMP" com.halftonestudio.AsciiWeedabilityTest
java -ea -cp "$TEMP" com.halftonestudio.AsciiPhysicalSettingsTest
java -ea -cp "$TEMP" com.halftonestudio.AsciiSliderLimitsTest
python3 tests/check-ascii-slider-limits.py
java -ea -cp "$TEMP" com.halftonestudio.AsciiBudgetAdviceTest
java -Xmx900m -ea -cp "$TEMP" com.halftonestudio.ShapesBudgetFit582Test
