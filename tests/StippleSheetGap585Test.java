package com.halftonestudio;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Locale;
import javax.imageio.ImageIO;

/**
 * Build 585 (B3): Weighted Stipple same-sheet clearance.
 *
 * Build 584 floored only the dot size at render. The same-sheet gap stayed at the stored
 * default of 0.08 mm (and Shared mode hard-coded 0.08 mm), so every Stipple sheet carried
 * hundreds of sub-floor weed gaps that the final-sheet inspector reports as narrow.
 *
 * This renders Weighted Stipple exactly as the app does (TessellationEngine STIPPLE with the
 * render snapshot of the default options, draft, photo down-scaled to 350 px) at 8 in, on the
 * public astronaut fixture, in Overprint (default) and Shared mode. It inspects every exported
 * sheet with FinalCutSheetSafety at the export minimum and gap and requires no narrow or
 * critical finding. Usage: StippleSheetGap585Test [photo] [--report]
 */
public final class StippleSheetGap585Test {
    static final float MIN = .254f, BRIDGE = .5f;

    public static void main(String[] a) throws Exception {
        File photo = new File(a.length > 0 && !a[0].startsWith("--") ? a[0] : "tests/m4/photos/astronaut.png");
        boolean report = a.length > 0 && a[a.length - 1].equals("--report");
        BufferedImage in = ImageIO.read(photo);
        float f = 350f / Math.max(in.getWidth(), in.getHeight());
        int w = Math.max(12, Math.round(in.getWidth() * f)), h = Math.max(12, Math.round(in.getHeight() * f));
        BufferedImage small = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = small.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(in, 0, 0, w, h, null);
        g.dispose();
        int[] px = small.getRGB(0, 0, w, h, null, 0, w);
        float gap = StyleCutGeometryPreflight.exportGapMm(BRIDGE, MIN);
        int failures = 0;
        for (int mode : new int[]{MultiColorStippleEngine.OVERPRINT, MultiColorStippleEngine.SHARED}) {
            MultiColorStippleEngine.Options stored = new MultiColorStippleEngine.Options();
            stored.overlap = mode;
            ok(stored.overprintGapMm < gap, "fixture uses the stored sub-floor default (" + stored.overprintGapMm + " mm)");
            MultiColorStippleEngine.Options snap = stored.flooredForCut(PhysicalSliderFloor.featureMm(MIN), PhysicalSliderFloor.gapMm(BRIDGE, MIN));
            ok(stored.overprintGapMm == .08f, "stored value is not rewritten");
            ok(snap.overprintGapMm >= gap && snap.minGapMm >= gap, "snapshot same-sheet gaps are floored at the export gap " + gap);
            TessellationEngine.Options o = new TessellationEngine.Options();
            o.style = TessellationEngine.STIPPLE; o.layerCount = 5; o.detail = 70; o.widthMm = 8 * 25.4f;
            o.gapMm = StyleCutGeometryPreflight.exportGapMm(BRIDGE, MIN) + .06f; o.registration = false; o.minimumCutMm = MIN;
            o.colors = new int[]{0xff24252c, 0xff71485e, 0xffb36e89, 0xffe3aa9e, 0xfff1d6ba, 0xff7695b1, 0xff694b9d, 0xffd87b45};
            o.stippleOptions = snap.copy(); o.stippleOptions.draft = true;
            TessellationEngine.Result r = TessellationEngine.generate(px, w, h, o);
            int narrow = 0, critical = 0, unverified = 0, dots = 0;
            for (int i = 0; i < o.layerCount; i++) {
                if (r.counts[i] == 0) continue;
                dots += r.counts[i];
                FinalCutSheetSafety.Report rep = FinalCutSheetSafety.inspect("L" + i, r.svg(i), MIN, gap);
                narrow += rep.narrow; critical += rep.critical; unverified += rep.unverified;
                if (report) System.out.println(String.format(Locale.US, "  mode=%d L%d dots=%d narrow=%d critical=%d unverified=%d %s",
                    mode, i, r.counts[i], rep.narrow, rep.critical, rep.unverified, rep.detail.length() > 140 ? rep.detail.substring(0, 140) : rep.detail));
            }
            String line = String.format(Locale.US, "STIPPLE mode=%s dots=%d narrow=%d critical=%d unverified=%d",
                mode == MultiColorStippleEngine.SHARED ? "shared" : "overprint", dots, narrow, critical, unverified);
            System.out.println(line);
            if (dots < 500) { System.out.println("FAIL too few dots: " + line); failures++; }
            if (narrow + critical > 0) { System.out.println("FAIL sub-floor same-sheet geometry: " + line); failures++; }
        }
        if (failures > 0) throw new AssertionError(failures + " Stipple sheet-gap failure(s)");
        System.out.println("PASS 585 Weighted Stipple same-sheet gap at the export floor (Overprint and Shared)");
    }

    static void ok(boolean yes, String what) { if (!yes) throw new AssertionError(what); System.out.println("ok - " + what); }
}
