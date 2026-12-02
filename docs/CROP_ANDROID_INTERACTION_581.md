# Android crop interaction reliability (581 development)

Two Android runs of the same crop behavior failed differently:
- 46882811173: targeted input injection did not land in a window owned by the application UID.
- 46883391651: locked orientation cycle assertion failed.
- Both library preview tests passed; earlier crop interaction runs passed.

The failing logs do not prove whether the second failure is a missed tap or a production rotation bug. The new visible orientation readout reflects the actual crop view state. The Android test waits for dialog focus and stable target screen coordinates, uses real touchscreen event timing, observes the orientation after each of the four individual taps, and awaits dismissal before inspecting the applied bitmap. A missed tap or bad orientation remains a failure; there is no behavioral retry, test bypass, or relaxation of pixel comparisons.

No crop math or source-pixel mapping has changed. New Android execution is required before declaring the regression fixed. Build 580 remains unchanged.
