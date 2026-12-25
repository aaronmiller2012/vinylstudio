# Build 589 — guided tour, Tips & Tricks, one-time hints

Starting point: build 588 (3.11.11, tag `v3.11.11-build588`, main 45fe0f4). Only help, onboarding and version identity change. No engine, geometry, palette, cut check or export class is touched.

## Problems in 588

- The New User Guide was five text pages over an empty editor. "Try the sample" left the user in a collapsed Prepare panel with no next step.
- Tips were toasts that covered the controls they described and disappeared on a timer.
- Some advice was out of date, for example importing every Cricut layer file by hand.

## Design

| Class | Role |
|---|---|
| `GuidedTourPlan` | Pure script: steps, cue for the live editor state, navigation, card placement. No Android types, tested on the host. |
| `GuidedTour` | Reads the editor every 120 ms through a `Host` interface and shows the cue. It holds no copy of editor state, so it follows the user wherever they go. |
| `CoachOverlay` | Dimmed layer with a spotlight, gesture animation and card. Touches reach the editor only inside the spotlight, and only when the cue is live. Moves into the style picker's window while that is open. |
| `GuideArt` | 15 looping illustrations drawn in code. |
| `VinylGuidePolicy` | Topics, context routing and one-time hint selection. |
| `VinylQuickStartGuide` | Tips & Tricks dialog, hint cards, first-run detection. |

Rules the tests hold:
- Every step can be passed with the card's main button alone.
- Snip is never live: a stray point would leave a pending outline, which locks Styles.
- Export and Cut Check are never live: practice writes no files and opens no other app.
- Looking around an open project changes nothing in it (editor snapshot compared before and after).
- Leaving the Layers step brings back the complete artwork.
- The preference keys from 2.49.4 are kept, so nobody is onboarded twice.
- Recreating the activity mid-tour resumes at the same step and does not count as having seen it.
- Control names quoted in the guides must exist in the app (`tests/check-v25449-guide.py`).

## Checked on an emulator (Android 14, 1080 × 2400, x86-64)

- Whole tour by touch and by the card buttons, from a fresh install.
- Landscape (2400 × 1080), text at 160 % with animations off, a font change mid-tour, Back, Skip, replay from the menu, and an update from the published 588 APK (tour not shown).

Not checked: a physical device, TalkBack, and tablet-size windows.

On a phone held sideways the card covers part of the artwork, because the window is too short to clear it.
