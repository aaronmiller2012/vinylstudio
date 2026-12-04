package com.halftonestudio;

import java.util.Locale;
import java.util.Random;

/**
 * Build 585 (M9 finding): Tonal Stencil cut conditioning at the snip edge of a cut-out subject.
 *
 * Snipped (transparent) pixels never receive vinyl, so the first B2 conditioner could not close a
 * sub-gap transparent speck, notch or diagonal pinch, and on a cut-out portrait every remaining Tonal
 * finding lay within 0.6 mm of the snip edge (4 / 8 / 10.37 in: 144 / 149 / 145 narrow findings,
 * three sheets stopped at the finding cap). Clearing a gap in one lower stacked sheet was also undone
 * when the sheet above was merged into it. 585 clears vinyl around such pixels once on the whole
 * subject and never fills them.
 *
 * This renders Tonal Stencil with the app's default options on a synthetic cut-out (a shaded head
 * shape with a ragged, hair-like transparent fringe, transparent specks and one-pixel slits; no
 * personal image) at 4, 8 and 10.37 in, inspects every physical sheet with FinalCutSheetSafety at the
 * export minimum and weed gap, and requires: no finding, nested sheets, no vinyl on a transparent
 * pixel, and a bounded change (at most 5 % of the subject: the fixture is a stress case with 260
 * transparent specks and 90 slits, and each sub-gap speck becomes one weed-gap window, about 3.3 % at 4 in).
 * Fails on 585 before this fix (16 narrow + 4 critical at 4 in, 194 narrow at 8 in, 20 critical at 10.37 in).
 */
public final class TonalSnipEdge585Test {
    static final float MIN = .254f, BRIDGE = .5f;

    static int[] cutout(int w, int h, long seed) {
        Random rnd = new Random(seed);
        int[] px = new int[w * h];
        double cx = w * .5, cy = h * .52;
        double[] fringe = new double[720];
        for (int k = 0; k < fringe.length; k++) fringe[k] = rnd.nextDouble() < .35 ? rnd.nextDouble() * 9 : 0;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            double dx = x + .5 - cx, dy = y + .5 - cy;
            double ang = Math.atan2(dy, dx), r = Math.hypot(dx / .82, dy);
            int a = (int) Math.floor((ang + Math.PI) / (2 * Math.PI) * fringe.length) % fringe.length;
            double edge = h * .44 + 5 * Math.sin(ang * 23) - fringe[a];
            if (r > edge) continue;                       // outside the subject: transparent
            double t = Math.max(0, Math.min(1, .25 + .5 * (r / edge) + .22 * Math.sin(x * .11) * Math.cos(y * .07)
                + .12 * Math.sin((x + 2 * y) * .045)));
            int k = (int) (255 * t);
            px[y * w + x] = 0xff000000 | (k << 16) | ((k * 9 / 10) << 8) | (k * 8 / 10);
        }
        // Transparent specks (matting noise) and one-pixel slits into the fringe (hair gaps).
        for (int s = 0; s < 260; s++) {
            int x = rnd.nextInt(w), y = rnd.nextInt(h), size = 1 + rnd.nextInt(2);
            for (int yy = y; yy < Math.min(h, y + size); yy++) for (int xx = x; xx < Math.min(w, x + size); xx++) px[yy * w + xx] = 0;
        }
        for (int s = 0; s < 90; s++) {
            double ang = rnd.nextDouble() * 2 * Math.PI, len = 6 + rnd.nextInt(14);
            double r0 = h * .44 + 6;
            for (double t = 0; t < len; t += .5) {
                int x = (int) (cx + Math.cos(ang) * (r0 - t) * .82), y = (int) (cy + Math.sin(ang) * (r0 - t));
                if (x >= 0 && y >= 0 && x < w && y < h) px[y * w + x] = 0;
            }
        }
        return px;
    }

    public static void main(String[] a) throws Exception {
        final int w = 420, h = 460;
        int[] px = cutout(w, h, 585L);
        boolean[] transparent = new boolean[w * h];
        int subject = 0;
        for (int i = 0; i < px.length; i++) { transparent[i] = (px[i] >>> 24) == 0; if (!transparent[i]) subject++; }
        float gap = StyleCutGeometryPreflight.exportGapMm(BRIDGE, MIN);
        int failures = 0;
        for (float inches : new float[]{4f, 8f, 10.37f}) {
            float width = inches * 25.4f;
            MultilayerStencilEngine.Options o = new MultilayerStencilEngine.Options();
            o.layerCount = 5; o.blurRadius = 1; o.edgeStrength = .65f; o.detail = .52f; o.sourceColorMode = true;
            o.baseLayer = -1; o.autoWhiteBackground = true; o.backgroundReference = px;
            o.widthMm = width; o.cutInsetMm = 0f; o.outerSpacingMm = 8f; o.registration = true;
            o.markStyle = RegistrationMarks.CIRCLE; o.markDiameterMm = 6f; o.registrationClearanceMm = 2f; o.minimumCutMm = MIN;
            o.colors = new int[8]; o.paletteHueDegrees = 0; o.matchVinylPalette = false; o.bridgeMode = false;
            o.minimumIslandPixels = PhysicalFeatureRules.minimumIslandPixels(0.10f, w, h, width, width * h / (float) w);
            o.conditionForCut = true; o.cutGapMm = PhysicalSliderFloor.gapMm(BRIDGE, MIN);
            MultilayerStencilEngine.Result r = MultilayerStencilEngine.generate(px, w, h, o);
            String mode = r.contourMode();
            int narrow = 0, critical = 0, unverified = 0, contours = 0, onTransparent = 0;
            for (int i = 0; i < r.layers.size(); i++) {
                if (r.isEmpty(i)) continue;
                FinalCutSheetSafety.Report rep = FinalCutSheetSafety.inspect("L" + (i + 1), r.svg(i), MIN, gap);
                narrow += rep.narrow; critical += rep.critical; unverified += rep.unverified; contours += r.cutContourCount(i);
                boolean[] m = r.layers.get(i).mask;
                for (int p = 0; p < m.length; p++) if (m[p] && transparent[p]) onTransparent++;
            }
            boolean nested = true;
            for (int i = 1; i < r.layers.size(); i++) {
                boolean[] lo = r.cutRasterForInspection(i - 1), hi = r.cutRasterForInspection(i);
                for (int p = 0; p < hi.length; p++) if (hi[p] && !lo[p]) { nested = false; break; }
            }
            int changed = 0;
            java.util.regex.Matcher cm = java.util.regex.Pattern.compile("cut-conditioned (\\d+) px").matcher(r.conditioningSummary());
            if (cm.find()) changed = Integer.parseInt(cm.group(1));
            String line = String.format(Locale.US, "TONAL-SNIP %.2fin pitch=%.3fmm contours=%d narrow=%d critical=%d unverified=%d nested=%s onTransparent=%d changed=%d (%.2f%% of subject) mode=%s",
                inches, width / w, contours, narrow, critical, unverified, nested, onTransparent, changed, 100.0 * changed / subject, mode);
            System.out.println(line);
            if (narrow + critical + unverified > 0) { System.out.println("FAIL sub-floor geometry at the snip edge"); failures++; }
            if (!nested) { System.out.println("FAIL stacked sheets not nested"); failures++; }
            if (onTransparent > 0) { System.out.println("FAIL vinyl on transparent (snipped) pixels"); failures++; }
            if (changed > subject * .05) { System.out.println("FAIL conditioning changed more than 5% of the subject"); failures++; }
            if (!mode.startsWith("shared-interfaces")) { System.out.println("FAIL lost shared interfaces: " + mode); failures++; }
        }
        if (failures > 0) throw new AssertionError(failures + " Tonal snip-edge failure(s)");
        System.out.println("PASS 585 Tonal Stencil snip edge: no findings, no vinyl on transparent pixels (4, 8, 10.37 in)");
    }
}
