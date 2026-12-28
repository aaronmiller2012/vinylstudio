# VinylStudio

**Current build:** versionName 3.20.0, versionCode 597, APK `VinylHalftoneStudio-v3.20.0-Product597.apk`.

[![Latest release](https://img.shields.io/github/v/release/aaronmiller2012/vinylstudio?label=latest%20release)](https://github.com/aaronmiller2012/vinylstudio/releases/latest)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B%20(minSdk%2026)-3DDC84)
[![APK signing: Android Debug key](https://img.shields.io/badge/APK%20signing-Android%20Debug%20key%2C%20not%20Play%20Store-orange)](#download)

VinylStudio is an Android app that turns photos into stacked, opaque vinyl cut sheets. Each color becomes one physical layer, exported as per-color SVG/DXF cut files (plus PNG/PDF artwork and an assembly guide) for cutting machines such as the Cricut Explore Air 2 on a 12 × 12 in mat.

> **Status:** build 597 (3.20.0) adds 90 pattern styles in 30 groups, from world textiles and tile to candy, carnival, kaleidoscope and disco. Build 596 added 30 pattern styles in ten groups, from needlepoint and glass to origami and resist dye. Build 595 added 30 pattern styles, from tile and quilts to Celtic knotwork. Build 594 added 45 styles: optical illusions, mandalas, Bauhaus and textiles from ten traditions. Build 593 added next and previous style buttons in full screen, retired nine of the 592 styles and took the drawn animals and game icons out of the others. Build 592 added thirty styles, redrew Stained Glass, sharpened the tessellations (22 layouts remain) and opens every multilayer style with all of its layers, high Detail and its own color theme. It is checked on the host and on an Android emulator, not on a physical device or cutter. The last physical tablet census (SM-T510, build 588, 8 in) qualified 104 of 108 styles. Fishnet, the Text Portrait and the Prismatic styles can leave cut findings at full Detail; Cut Check lists them before export.

## Download

- **Latest stable release:** [github.com/aaronmiller2012/vinylstudio/releases/latest](https://github.com/aaronmiller2012/vinylstudio/releases/latest).
- **Build 597** (these links work once 3.20.0 is published): [APK](https://github.com/aaronmiller2012/vinylstudio/releases/download/v3.20.0-build597/VinylHalftoneStudio-v3.20.0-Product597.apk), [SHA256SUMS.txt](https://github.com/aaronmiller2012/vinylstudio/releases/download/v3.20.0-build597/SHA256SUMS.txt), [source ZIP](https://github.com/aaronmiller2012/vinylstudio/releases/download/v3.20.0-build597/VinylStudio-V3-Product597-source.zip), [qualification report](https://github.com/aaronmiller2012/vinylstudio/releases/download/v3.20.0-build597/QUALIFICATION-REPORT.md).
- **Signing.** The APK is **debug-signed** with the development Android Debug key (certificate SHA-256 `b997a84ca1d3f363ea848cdc28c88658e63de06a8780df331d4d6d22b161d2c0`). It is not a production or Play Store build.
  - It updates in place the APKs of releases 565, 569–573 and 584–597, which have the same key.
  - It cannot update the CI-built prereleases 577, 578, 580 and 581, each of which has its own key.
  - Uninstalling deletes the project library, so back up in the app first. The release notes give the details.
- **Other builds.** Prereleases on the [Releases](https://github.com/aaronmiller2012/vinylstudio/releases) page are development builds; they are never marked Latest.

## Features

- Import from the photo picker, Share or "Open with"; crop and Snip (polygon cut-out).
- Full-screen canvas with previous and next style buttons.
- A guided tour on a built-in demo photo, illustrated Tips & Tricks and one-time hints.
- 300+ style tiles, including eight portrait maze styles that generate inside crops, circles and Snips, each a verified perfect maze: CMYK/spot halftones, line art, engraving, linocut, tessellations, layered cells, Prismatic ribbons, organic flow and more.
- Comic Ink, Pop Art Comic, Brush Strokes, Palette Knife, Swirl Strokes, Meadow Botanical and Blossom Botanical.
- Wash & Bloom, Rainbow Splash, Plumage, Peacock, Sunshine Stripes, Groovy Echo, Supergraphic Sunburst, Drip Piece, Stencil & Spray and Papel Picado.
- Dragon Scale, Leopard, Snakeskin, Sea Turtle, Honeycomb, Macaw, Hummingbird, Jewel Beetle, Coral Reef, Water Ripples, Sunflower Spiral, Tree Rings, Byzantine Mosaic, Talavera Tile, Mandala, Paisley, Bauhaus Blocks, Op Art Bulge, Wildfire, Lava Flow and Pixel Arcade.
- Optical: Twisted Cord, Moire Rings, Whirling Squares, Impossible Triangles, Billowing Folds. Mandala: Lotus Mandala, Star Lattice, Temple Mandala, Whirl Mandala, Dream Web. Bauhaus: Circle Overlap, Half Circles, Diagonal Beams, Textile Blocks, Bauhaus Poster.
- Textiles: Kente, Kente Diamonds, Kente Zigzag, Ikat, Ikat Bands, Patola, Andean Steps, Andean Stripes, Andean Waves, Suzani Rounds, Suzani Vines, Suzani Moons, Persian Carpet, Turkish Kilim, Garden Carpet, Batik Clouds, Batik Crackle, Batik Dots, Kuba Cloth, Kuba Maze, Kuba Patches, Phulkari, Phulkari Stars, Phulkari Waves, Tartan, Bias Plaid, Argyle, Eye Dazzler, Star Quilt, Patchwork Bands.
- Tile: Zellige, Star Cross Tile, Iznik Tile. Japanese pattern: Sashiko, Seigaiha, Kumiko. Quilts: Log Cabin, Wedding Ring, Flying Geese. Inlay: Herringbone, Cube Parquet, Stone Inlay. Baskets and beads: Coiled Basket, Twill Basket, Beadwork. Mosaics: Pebble Mosaic, Broken Tile, Micro Mosaic. Dots: Dot Rings, Dot Rivers, Dot Hills. Psychedelic: Melting Poster, Liquid Swirl, Acid Bloom. Celtic knotwork: Celtic Plait, Celtic Rings, Celtic Waves. Iridescent nature: Abalone, Mermaid Scales, Dragonfly Wing.
- Needlepoint: Flame Stitch, Florentine Waves, Needlepoint Diamonds. Enamel and glass: Cloisonne, Millefiori, Glass Ribbons. Art Nouveau: Whiplash Curves, Iron Scrolls, Nouveau Arches. Vienna Secession: Secession Squares, Gold Spirals, Vienna Checks. Mathematical tilings: Penrose, Shrinking Circles, Curved Space. Folded paper and cloth: Miura Fold, Origami Stars, Knife Pleats. Resist dye: Storm Stripes, Spider Web Dye, Spiral Tie Dye. African pattern: Ndebele Walls, Mud Cloth, Adire Indigo. Woven and stitched: Sadu Bands, Hmong Squares, Nordic Knit. Natural pattern: Living Stripes, Frost Crystals, Cracked Earth.
- Kente variations: Kente Checks, Kente Ladders, Kente Hourglass. Quilt blocks: Drunkard's Path, Pinwheel, Bear Paw. Bargello: Bargello Ribbons, Bargello Medallion, Bargello Steps. Woven bands: Serape Stripes, Baltic Stars, Finnish Bands. Folded cloth: Twist Fold, Accordion Fold, Box Pleats. Japanese pattern: Asanoha, Shippo Circles, Arrow Feather. Tile floors: Azulejo, Victorian Floor, Moorish Star. Celtic pattern: Key Pattern, Triple Spiral, Celtic Lattice. Glass and enamel: Fused Glass, Murano Twist, Enamel Scrolls. Psychedelic: Lava Lamp, Wavy Checker, Echo Bloom.
- China: Ruyi Clouds, Silk Medallion, Silk Waves. Korea: Jogakbo, Dancheong, Saekdong. Ancient Egypt: Lotus Border, Faience Collar, Nile Borders. Greece: Greek Meander, Wave Scroll, Greek Palmette. Ukraine: Pysanka Stars, Vyshyvanka, Pysanka Bands. Palestine: Tatreez Cypress, Tatreez Stars, Tatreez Tents. Rajasthan: Leheriya, Ajrakh, Mirror Work. Guatemala: Huipil Bands, Huipil Diamonds, Corte Stripes. Philippines: Binakul, Yakan Diamonds, Banig Mat. East and southern Africa: Maasai Collar, Zulu Triangles, Shweshwe.
- Rangoli: Rangoli Petals, Rangoli Stars, Kolam Loops. Candy shop: Lollipop Swirl, Ribbon Candy, Candy Sticks. Carnival: Harlequin, Big Top, Pinata Fringe. Bright skies: Firework Bursts, Aurora Curtains, Sunset Dunes. Tropical leaves: Fan Palm, Croton Leaves, Banana Leaf. Friendship bracelets: Bracelet Chevrons, Bracelet Diamonds, Bracelet Waves. Kaleidoscope: Kaleidoscope Glass, Kaleidoscope Stars, Kaleidoscope Bloom. Splashed paint: Paint Pour, Spin Art, Squeegee Pull. Disco: Disco Floor, Disco Ball, Roller Rink. Playground: Stacked Arches, Rainbow Tracks, Tangram.
- Photo-derived palettes (OKLab analysis) mapped to physical vinyl colors.
- Cut-safety preflight against the material's minimum cut width and weed gap; unverified sheets need explicit review.
- One verified export bundle: Send to Cricut, Save SVGs / Save DXFs (one file per layer, read back and checksum-checked), cut ZIP (SVG and DXF R13) and Share, all from the same bytes; registration marks, and mat-fit checks that refuse exports that do not fit.
- No network access, no analytics, no accounts. Projects stay on the device.

## Requirements

- JDK 17+ (CI uses 21)
- Android SDK with platform 36 (`ANDROID_HOME` set)
- Python 3 for the gate scripts

## Build

```bash
./gradlew --no-daemon :app:assembleDebug
```

Release builds (`assembleRelease` / `bundleRelease`) are deliberately fail-closed. They need a public `VINYL_PRIVACY_URL` and the `VINYL_RELEASE_*` signing variables.

## Test

```bash
python3 -I tests/check-gate-manifest.py              # gate list consistency
bash tests/run-v3-host-gate.sh                       # one host gate
./gradlew --no-daemon :app:testDebugUnitTest :app:lintDebug
```

The full list of mandatory gates is in `tests/gates.manifest`, and CI (`.github/workflows/verify.yml`) runs all of them. Host gates compile engines directly against JTS 1.20.0. Set `VINYL_JTS_JAR`, or let the scripts find it in the Gradle cache.

## GitHub releases

**Development prereleases (automatic).**
- Push a new build (increment versionCode and versionName together) to `main` or a `release/build-*` branch.
- After the full qualification job and the emulator library-preview test pass, CI does the following:
  - verifies the debug APK's identity and signature;
  - creates the exact-commit source ZIP and a verified TransferKit;
  - publishes a **prerelease** with SHA256SUMS.txt and release notes.
- CI never marks a prerelease as Latest.
- Pull requests, other branches, tags and failed builds never publish.
- A published version is never overwritten.
- A later commit at the same version that changes only `README.md`, `docs/` or `.github/` is not republished. Any other change needs a new versionCode.

**Stable releases (manual only).**
- The Latest release is reserved for a build qualified beyond CI: device qualification, with `QUALIFICATION-REPORT.md` attached to its release.
- To promote one:
  - publish its release with the qualified APK, source ZIP, TransferKit, `SHA256SUMS.txt`, `RELEASE-NOTES.md`, `APK-SIGNING.txt` and `QUALIFICATION-REPORT.md`;
  - then run **Actions → Promote qualified stable release** with its tag, or `GH_REPO=aaronmiller2012/vinylstudio bash .github/scripts/promote-stable-release.sh <tag>` with an authenticated `gh`.
- The promotion refuses any of the following:
  - a draft or missing release;
  - a tag commit without a passing `verify` + `android_preview` run;
  - a missing asset, an asset not covered by `SHA256SUMS.txt`, or a checksum mismatch;
  - an APK whose package, versionCode or versionName does not match the tag;
  - release notes that do not state the signing certificate;
  - a build older than the current Latest;
  - a certificate different from the current Latest's APK, unless `allow_signing_change` is set.
- Only that manual promotion changes Latest. `dry_run` verifies without changing anything.

**Signing.** Configure the optional repository Actions secret `VINYL_CI_DEBUG_KEYSTORE_BASE64` with the base64 of the development debug.keystore (standard androiddebugkey alias and password). Never commit signing keys.
- With it, CI-built APKs update earlier installs in place.
- Without it, every CI build gets a one-time runner key (577, 578, 580 and 581 did), so those APKs cannot update each other or the stable releases in place. Back up projects before uninstalling an incompatible APK.
- None of these downloads are production-signed Play Store builds.

## Documentation

- `docs/ARCHITECTURE.md`: code map
- `docs/RENDER_PIPELINE.md`: render pipeline
- `docs/CUT_SAFETY.md`: cut-safety rules
- `docs/QUALITY_GATES.md`: test gates
- `docs/ROADMAP.md`: plan
- `docs/DECISIONS/`: architecture decision records
- `docs/RELEASE-NOTES.md`: historical per-build notes
- `CHANGELOG.md`

## Third-party

Uses the LocationTech JTS Topology Suite 1.20.0 (EPL-2.0 / EDL-1.0). See `legal/JTS-NOTICE.md`.
