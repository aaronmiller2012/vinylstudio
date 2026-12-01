# Next-release development: preview fidelity and gallery reliability

Base: 579 canvas-preview candidate at b805697f72262d94818de2970024af4da93e76a3. This is an integration branch, not a public APK release. Keep the version unchanged until 579 qualifies and these changes are merged into a later release.

- Fix independent 320-pixel minimums in standard and continuous-line raster previews. Use one uniform coordinate scale with a bounded long edge and subpixel centering.
- Preserve all cutter coordinates, source photos, style IDs, project archives, and registration geometry.
- Retain bounded gallery decode capacity. Retry attached cards on saturation, remove detached work, reject stale view bindings, and refresh active cards after preview repair.
- Recycle privately owned temporary composites on export or failed rendering; never recycle a shared source or an already-published render result.
- Add a JVM geometry test and host source-wiring checks to the existing mandatory audit gate. Device qualification remains required.

Next integration: rebase on qualified 579 (including any CI fixes); review remaining bitmap ownership and test large-library scrolling on Android. Do not publish from this development branch.

## Project integrity follow-up

- Corrupt Java properties (including malformed Unicode escapes) no longer break library listing or archive opening. The original damaged metadata is retained rather than overwritten by the digest cache.
- Flat legacy rollback files are retired only when two usable committed bundles exist; a corrupt bundle no longer counts as a rollback.
- Extended the existing JVM library regression test with corrupted metadata, malformed rename labels, digest preservation and legacy fallback cases. No archive-format changes.

## Render cancellation and dependency resilience

- Explicit resource ownership for queued UI bitmap deliveries: rejected posts and lifecycle shutdown dispose of unpublished private bitmaps, while valid callbacks take ownership.
- Release temporary scaled stipple and tonal source bitmaps immediately after extracting pixel arrays. Preserve cached prepared source bitmaps.
- Host regression tests cover 1,000 dispatch/close races, rejected posts, successful deliveries and duplicate cleanup prevention.
- JTS bootstrap tries the exact pinned cached JAR or multiple Maven Central endpoints, accepting only the existing SHA-256. HTTP 429 no longer makes a single endpoint the only option.
