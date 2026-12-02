# 581 Android focus investigation — preference namespace correction

Evidence: run 46887445323, android_preview job 143482223181, diagnostic artifact 15606288079. The crop test failed before opening its dialog; logcat at test teardown shows the perf activity's task was focused and visible with two app windows, then killed at instrumentation completion. The final launcher focus is therefore post-teardown evidence, not proof that the launcher caused the timeout. The 1,500-line log tail largely contains unrelated system background traffic.

Concrete fixture defect: the Gradle applicationIdSuffix is '.perf' while namespace and activity class are com.halftonestudio. Android Activity.getPreferences uses getLocalClassName (removes the package prefix only if the class belongs to that package). The previous fixture seeded StudioActivity.class.getSimpleName(), which is not the file used by the perf activity. This could leave the first-run guide visible and block the host focus. This establishes a real initialization bug, not conclusive proof of every prior focus failure.

References:
- https://android.googlesource.com/platform/frameworks/base/+/master/core/java/android/app/Activity.java (getLocalClassName and getPreferences)
- https://developer.android.com/reference/android/app/Instrumentation (sendPointerSync targets instrumented app windows)
- https://android.googlesource.com/platform/frameworks/support/+/2730fb58c3c92c2bbe5f4ee5c9bdab735eecad76/camera/camera-testing/src/main/java/androidx/camera/testing/CoreAppTestUtil.java (device wake, dismiss keyguard, stay awake before foreground test)

Fix: seed the resolved activity preference namespace before launch; verify a unique token via the launched activity's own getPreferences and getLocalClassName, then remove it. On dedicated emulator, keep awake, wake, dismiss keyguard before each isolated case. Expand failure log history and record interactive/keyguard/activity state at the actual host timeout. Do not change production onboarding, crop geometry, app preferences, physical cut behavior, or the required behavioral tests. Retain one real touch per step, exact pixel comparisons, and fail-closed publication.

Validation: source contracts checked; full Android/host qualification remains pending. If failures persist, preserve the diagnostic artifact and investigate actual focus ownership before further changes. Build 580 remains the published fallback. The correction applies to both 581 release and 582 handoff branches without merging new artwork work into the release.
