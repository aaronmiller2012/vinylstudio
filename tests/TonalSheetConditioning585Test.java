package com.halftonestudio;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Locale;
import javax.imageio.ImageIO;

/**
 * Build 585 (B2): Tonal Stencil cut sheets are conditioned to the cut floor.
 *
 * Build 584 never used the minimum cut width or the weed gap as a Tonal render input (only an
 * island AREA rule), so diagonal-pixel joins were traced into touching contours and sub-floor
 * necks/gaps reached every overlay sheet. This renders Tonal Stencil with the app's default
 * options (5 colours, source-colour mode, stacked vinyl, registration marks) on the public
 * astronaut fixture at 4 and 8 in and inspects every physical sheet with FinalCutSheetSafety at
 * the export minimum (0.254 mm) and weed gap. It requires no critical or narrow finding, keeps the
 * stacked sheets nested, and reports how much of each sheet the conditioning changed.
 * Usage: TonalSheetConditioning585Test [photo] [--report] [--legacy]
 *   --legacy renders without conditioning (the 584 behaviour) for comparison; it is expected to fail.
 */
public final class TonalSheetConditioning585Test {
    static final float MIN = .254f, BRIDGE = .5f;

    public static void main(String[] a) throws Exception {
        File photo = new File(a.length > 0 && !a[0].startsWith("--") ? a[0] : "tests/m4/photos/astronaut.png");
        boolean report = false, legacy = false;
        for (String s : a) { report |= s.equals("--report"); legacy |= s.equals("--legacy"); }
        BufferedImage in = ImageIO.read(photo);
        int w = in.getWidth(), h = in.getHeight();
        double ratio = Math.min(1.0, Math.sqrt((double) MultilayerStencilEngine.MAX_PIXELS / ((double) w * h)));
        int sw = Math.max(1, (int) Math.floor(w * ratio)), sh = Math.max(1, (int) Math.floor(h * ratio));
        BufferedImage small = new BufferedImage(sw, sh, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = small.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(in, 0, 0, sw, sh, null);
        g.dispose();
        int[] px = small.getRGB(0, 0, sw, sh, null, 0, sw);
        float gap = StyleCutGeometryPreflight.exportGapMm(BRIDGE, MIN);
        int failures = 0;
        for (float inches : new float[]{4f, 8f}) {
            float width = inches * 25.4f;
            MultilayerStencilEngine.Options o = new MultilayerStencilEngine.Options();
            o.layerCount = 5; o.blurRadius = 1; o.edgeStrength = .65f; o.detail = .52f; o.sourceColorMode = true;
            o.baseLayer = -1; o.autoWhiteBackground = true; o.backgroundReference = px;
            o.widthMm = width; o.cutInsetMm = 0f; o.outerSpacingMm = 8f; o.registration = true;
            o.markStyle = RegistrationMarks.CIRCLE; o.markDiameterMm = 6f; o.registrationClearanceMm = 2f; o.minimumCutMm = MIN;
            o.colors = new int[8]; o.paletteHueDegrees = 0; o.matchVinylPalette = false; o.bridgeMode = false;
            o.minimumIslandPixels = PhysicalFeatureRules.minimumIslandPixels(0.10f, sw, sh, width, width * sh / (float) sw);
            if (!legacy) { o.conditionForCut = true; o.cutGapMm = PhysicalSliderFloor.gapMm(BRIDGE, MIN); }
            long t0 = System.nanoTime();
            MultilayerStencilEngine.Result r = MultilayerStencilEngine.generate(px, sw, sh, o);
            long renderMs = (System.nanoTime() - t0) / 1_000_000;
            String mode = r.contourMode(); // forces the (lazy) cut-path preparation, including any local repair
            long pathsMs = (System.nanoTime() - t0) / 1_000_000 - renderMs;
            int narrow = 0, critical = 0, unverified = 0, contours = 0;
            for (int i = 0; i < r.layers.size(); i++) {
                if (r.isEmpty(i)) continue;
                FinalCutSheetSafety.Report rep = FinalCutSheetSafety.inspect("L" + (i + 1), r.svg(i), MIN, gap);
                narrow += rep.narrow; critical += rep.critical; unverified += rep.unverified; contours += r.cutContourCount(i);
                if (report) System.out.println(String.format(Locale.US, "  %.0fin L%d contours=%d narrow=%d critical=%d unverified=%d %s",
                    inches, i + 1, r.cutContourCount(i), rep.narrow, rep.critical, rep.unverified,
                    rep.detail.length() > 120 ? rep.detail.substring(0, 120) : rep.detail));
            }
            boolean nested = true;
            for (int i = 1; i < r.layers.size(); i++) {
                boolean[] lo = r.cutRasterForInspection(i - 1), hi = r.cutRasterForInspection(i);
                for (int p = 0; p < hi.length; p++) if (hi[p] && !lo[p]) { nested = false; break; }
            }
            String line = String.format(Locale.US, "TONAL %.0fin grid=%dx%d pitch=%.3fmm mode=%s contours=%d narrow=%d critical=%d unverified=%d nested=%s renderMs=%d pathsMs=%d %s",
                inches, sw, sh, width / sw, mode, contours, narrow, critical, unverified, nested, renderMs, pathsMs, r.conditioningSummary());
            System.out.println(line);
            if (!nested) { System.out.println("FAIL stacked sheets not nested"); failures++; }
            if (!r.contourMode().startsWith("shared-interfaces")) { System.out.println("FAIL lost shared interfaces: " + r.contourMode()); failures++; }
            if (narrow + critical > 0) { System.out.println("FAIL sub-floor Tonal geometry: " + line); failures++; }
        }
        if (failures > 0) throw new AssertionError(failures + " Tonal conditioning failure(s)");
        System.out.println("PASS 585 Tonal Stencil sheets conditioned to the cut floor (4 and 8 in)");
    }
}
