# Cutter qualification protocol

Software tests prove the files are internally consistent. Only this protocol proves a
stranger's cut comes out right. Do it once per release that changes geometry, and before
the Play listing claims Cricut or Silhouette compatibility.

**Never type expected values into "observed" cells, and never mark PASS without the cut in hand.**
`python3 tests/check-qualification-status.py` summarizes all three evidence files.

## Before you start → `release-record.json`

Fill in the build being tested: `versionCode`, the full `commit` and the SHA-256 of the installed APK
(`sha256sum app.apk`). In `claimedTargets` keep only the cutters you will test; with one Cricut, use `["Cricut"]`
and leave the Silhouette rows blank. Write the same build number in `app_build` on every row. Records from another
build are refused.

## Equipment

- A Cricut with current Design Space, a Silhouette with Silhouette Studio, or both (see `claimedTargets`).
- Scrap permanent adhesive vinyl in at least two colors, transfer tape, weeding hook.
- Digital calipers (0.01 mm) or a steel rule (0.5 mm).

## 1. Import scale and registration (≈20 min) → `cutter-measurements.csv`

1. In VinylStudio export the *Scrap calibration* ZIP as SVG, and as DXF for a Silhouette. Use the file named
   `scale-reference-v1`. The other drawing tests small features and has different dimensions.
2. Use the new **Share sheets** prompt (or the saved file) to open the SVG in Design Space and the DXF in
   Silhouette Studio. Do **not** resize on import.
3. The whole drawing must read 269.4 × 193.2 mm. Measure the reference square (25.4 mm) and the distance between
   matching edges of two marks (263.4 mm across, 187.2 mm down) **in the cutter app's own
   dimension readout**, then again on the cut vinyl with calipers. Record the cut-vinyl value.
4. Fill `observed_mm`, `cutter_software` (with version), `device` and `app_build`. Tolerance is ±0.30 mm.
5. `python3 tests/qualify-cutter-import.py qualification/cutter-measurements.csv`

## 2. Physical cut and weed (≈2 h) → `physical-cut-log.csv`

Use one real portrait photo for every row. For each row:

1. Set the style and layer count shown. `width_in` is the longest side of the artwork; 10 in leaves room for the
   marks inside the 11 × 11 in sheet limit. Export the verified cut ZIP and share the sheets to the cutter app.
2. Cut every sheet. Record blade, pressure/force preset, material and the cutter software version.
3. `cut_clean` = PASS only if every sheet cut through without tearing, dragging or missed paths.
4. `weed_clean` = PASS only if small islands and narrow gaps weeded without lifting or tearing.
5. Layer the sheets using the registration marks. Measure the worst visible misalignment between any two
   layers in mm and record it in `registration_offset_mm` (0 to 0.5 mm).
   Write every sheet you cut in `sheets_cut`; it must equal `layers`. Dates are YYYY-MM-DD.
6. Note anything that needed a workaround. A FAIL row is useful evidence: keep it, file the defect, and add
   a new row for the same case with the next `attempt` number. The last attempt decides.

## 3. Portrait quality (≈1 h) → `portrait-quality-results.csv`

Follow the *Milestone B* section of `qualification/README.md`, comparing an earlier build (baseline) with the
build being tested (candidate), then run `python3 qualification/check-portrait-quality.py qualification/portrait-quality-results.csv`.

## Release decision

- `tests/check-qualification-status.py` exits 0 → cutter compatibility may be claimed for the recorded
  cutters/software versions only.
- `tests/check-qualification-status.py --json QUALIFICATION-VERDICT.json` writes the result for the release. If that
  file is attached, promotion to Latest refuses it unless it is complete and matches the published APK and commit.
- Set `VINYL_REQUIRE_QUALIFICATION=1` for the Play bundle build to make missing evidence block the AAB.
