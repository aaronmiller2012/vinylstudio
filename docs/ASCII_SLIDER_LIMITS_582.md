# 582 side development: ASCII spacing control bounds

Parent is the build 581 release candidate with its isolated Android qualification fixtures. This development branch deliberately retains 581 metadata until consolidation.

The master spacing floor is the greatest geometric minimum across enabled ASCII sheets, respecting overrides, automatic angle presets and the canonical CMYK stack. Individual layer spacing uses its own floor. Non-ASCII controls remain unchanged. Existing values outside the legal slider range are displayed explicitly and not silently rewritten; an explicit minimum-spacing action repairs a too-small value. When there is no valid slider range, explain the required spacing instead of constructing an inverted range. Rebuild the active shelf after shape-size or relevant angle adjustment settles, preserving scroll and canvas identity.

Scope: this is a spacing UI safeguard, not a dynamic floor for Shape Size or screen angle, nor a complete-sheet path-budget guarantee. The render engine still refuses impossible settings; a change to another control can make an existing spacing invalid and require explicit recovery. No render geometry or frozen hashes changed.

Local helper test: 12,008 assertions. Android UI compilation, actual interaction and full gate execution are pending. Continue budget research and the UI audit; reserve cross-exporter and Snip architecture for Claude.
