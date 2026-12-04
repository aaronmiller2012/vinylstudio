package com.halftonestudio;

import java.io.File;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Locale;

/**
 * Build 585 performance A/B harness (host). Renders public fixtures through the same
 * editor-equivalent path as {@link ArtworkBench584} (render plus cut-ready preparation),
 * with warm-up runs, and reports the MEDIAN of the timed runs, GC activity, peak heap and an
 * exact SHA-256 of every physical sheet's cut geometry. A speed change is only accepted when
 * the geometry hash is unchanged, or when the geometry change is measured separately.
 *
 * Usage: java ... PerfAB585 photo.png warmups runs case@sizeIn [case@sizeIn ...]
 *   case = tess:N | grid | suite:N   (same keys as ArtworkBench584)
 * Output, one line per case:
 *   PERF case size medianMs minMs maxMs gcCount gcMs peakMb contours vertices cutM sha
 */
public final class PerfAB585 {
    public static void main(String[] a) throws Exception {
        try { VectorBooleanEngine.install(new JtsVectorBooleanBackend()); }
        catch (Throwable t) { System.out.println("JTS unavailable: " + t); }
        File photo = new File(a[0]);
        int warm = Integer.parseInt(a[1]), runs = Integer.parseInt(a[2]);
        ArtworkBench584.Photo p = ArtworkBench584.load(photo, 850, "none");
        for (int i = 3; i < a.length; i++) {
            String[] cs = a[i].split("@");
            String k = cs[0];
            float inches = Float.parseFloat(cs[1]);
            for (int w = 0; w < warm; w++) ArtworkBench584.render(k, p, inches * 25.4f, "app", 8, "default");
            long[] ms = new long[runs];
            long gcN0 = gcCount(), gcT0 = gcMs();
            long peak = 0;
            ArtworkBench584.Render last = null;
            for (int r = 0; r < runs; r++) {
                System.gc();
                long t0 = System.nanoTime();
                last = ArtworkBench584.render(k, p, inches * 25.4f, "app", 8, "default");
                ms[r] = (System.nanoTime() - t0) / 1_000_000L;
                peak = Math.max(peak, last.peakMb);
            }
            long gcN = (gcCount() - gcN0) - runs, gcT = gcMs() - gcT0; // minus the explicit System.gc() per run
            long[] sorted = ms.clone();
            Arrays.sort(sorted);
            int contours = 0;
            long vertices = 0;
            double cut = 0;
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            ByteBuffer bb = ByteBuffer.allocate(8);
            for (ArtworkBench584.Sheet sh : last.sheets) {
                bb.clear(); bb.putInt(sh.color); bb.putInt(sh.loops.size()); md.update(bb.array(), 0, 8);
                for (float[] l : sh.loops) {
                    contours++;
                    vertices += l.length / 2;
                    cut += M4ArtBench.perimeter(l, true);
                    ByteBuffer lb = ByteBuffer.allocate(4 + l.length * 4);
                    lb.putInt(l.length);
                    for (float v : l) lb.putFloat(v);
                    md.update(lb.array());
                }
            }
            byte[] d = md.digest();
            StringBuilder hex = new StringBuilder();
            for (int j = 0; j < 8; j++) hex.append(String.format(Locale.US, "%02x", d[j]));
            System.out.println(String.format(Locale.US,
                "PERF\t%s\t%.2f\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%.2f\t%s",
                k, inches, sorted[runs / 2], sorted[0], sorted[runs - 1], Math.max(0, gcN), gcT, peak,
                contours, vertices, cut / 1000.0, hex));
        }
    }

    static long gcCount() {
        long n = 0;
        for (GarbageCollectorMXBean b : ManagementFactory.getGarbageCollectorMXBeans()) n += Math.max(0, b.getCollectionCount());
        return n;
    }

    static long gcMs() {
        long n = 0;
        for (GarbageCollectorMXBean b : ManagementFactory.getGarbageCollectorMXBeans()) n += Math.max(0, b.getCollectionTime());
        return n;
    }
}
