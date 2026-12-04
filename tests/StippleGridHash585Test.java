package com.halftonestudio;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.HashSet;

/**
 * Build 585 (M5): Weighted Stipple's dot grid hashes its cells.
 *
 * {@code MultiColorStippleEngine.Grid.key(x, y)} was {@code (x << 32) ^ y}, whose Long.hashCode is
 * x ^ y: every cell on one XOR diagonal shared a HashMap bucket and the bins degraded to trees.
 * After the 585 same-sheet gap floor (B3) widened each neighbour search, this was most of the
 * Stipple render (JFR, host: HashMap.compareComparables + TreeNode.find under Grid.free); the tablet
 * bench went from 10.8 s (584) to 21.1 s. The key is now mixed with an odd 64-bit multiplier: still
 * unique per cell (a bijection), and hashed across buckets.
 *
 * Checks, on a 256 x 256 block of cells (a 0.5 mm-cell grid covers about 5 x 5 in): every key is
 * distinct, and the keys' hash codes are at least 99 % distinct. On 584, 256 x 256 cells share 504
 * hash codes (0.8 %): fails. Output identity of the change is checked separately (same SVG SHA-256
 * on the astronaut fixture, see the 585 performance report).
 */
public final class StippleGridHash585Test {
    public static void main(String[] a) throws Exception {
        Class<?> grid = Class.forName(MultiColorStippleEngine.class.getName() + "$Grid");
        Constructor<?> make = grid.getDeclaredConstructor(float.class);
        make.setAccessible(true);
        Object g = make.newInstance(1f);
        Method key = grid.getDeclaredMethod("key", int.class, int.class);
        key.setAccessible(true);
        final int n = 256;
        HashSet<Long> keys = new HashSet<>();
        HashSet<Integer> hashes = new HashSet<>();
        for (int y = -8; y < n - 8; y++) for (int x = -8; x < n - 8; x++) {
            long k = (Long) key.invoke(g, x, y);
            keys.add(k);
            hashes.add(Long.hashCode(k));
        }
        int cells = n * n;
        System.out.println(String.format(java.util.Locale.US, "cells=%d distinct keys=%d distinct hash codes=%d (%.1f%%)",
            cells, keys.size(), hashes.size(), 100.0 * hashes.size() / cells));
        if (keys.size() != cells) throw new AssertionError("grid keys are not unique per cell");
        if (hashes.size() < cells * .99) throw new AssertionError("grid keys collide in HashMap buckets: " + hashes.size() + " hash codes for " + cells + " cells");
        System.out.println("PASS 585 Weighted Stipple grid keys are unique and hashed across buckets");
    }
}
