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

## Slider and render scheduling follow-up

- Coalesce Prepare lighting requests during touch gestures (60 ms trailing-edge debounce). Use existing bounded draft dimensions and pixel cache, then full-resolution lighting on release. Neutral settings immediately restore the unmodified photo.
- Preserve the last Prepare lighting frame during a drag only when its photo revision matches. Reject stale draft callbacks by photo revision, editor generation, workspace and drag state.
- Cancel deferred lighting on workspace transitions, project close and destruction. Cancel superseded specialty cut-preparation and layer-preview jobs immediately when slider changes invalidate their generation.
- Add deterministic 1,000-update latest-only scheduler test and source-wiring guards to the existing render-speed gate. Physical cut geometry and style algorithms are unchanged. Measure latency and memory on the physical device before claiming a performance improvement.

## Exact render cache and memory trimming

- Replace the rolling-hash standard lighting cache with a shared Prepare/standard cache keyed by immutable source identity, revision, dimensions, quality, all effective lighting values and exact Snip coordinates. Keep draft and final entries distinct and bound retained pixel arrays to 16 MiB.
- Reuse identical prepared pixels across unchanged lighting and geometry-only slider edits. Neutral lighting directly uses the source array. The tiled lighting implementation retains the established pixel arithmetic.
- Give preparation caches invalidation epochs: work that began before clear() cannot repopulate the cache after photo replacement, memory trim or shutdown. Apply this to specialty crop/lighting insertion as well.
- Add a host regression test for exact reuse, pixel parity, changed inputs, independent quality, cancellation, memory budget and in-flight trim. Physical-device timing is still required.

## Mounting surface and physical layer independence

- A mounting surface change is now a durable document edit, including when a save of an older revision is still running. Invalidate the cached Colors panel and schedule autosave without rerendering or reordering vinyl geometry.
- Stop mutating the published standard render's settings from the UI. Use the current surface in the live canvas and library composite. Capture the surface by value for artwork PNG/PDF, assembly guide, ZIP preview, serialized settings and production summary.
- Include the presentation surface in the prepared export key so a previously prepared bundle cannot contain an obsolete preview or substrate description. Physical layer settings, selection and cut geometry remain unchanged.
- Extend the existing color-pipeline gate with dirty-revision and immutable production-report regressions plus Android source-wiring checks. Physical-device save/reopen and all-style palette qualification remain required.
