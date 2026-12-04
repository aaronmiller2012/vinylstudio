package com.halftonestudio;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.zip.ZipOutputStream;

/**
 * Build 585 (B1/B6): export review must be decided by the final-sheet inspector, with the real
 * counts.
 *  - An unapproved final sheet with a critical contact raises {@link FinalCutReviewRequired}
 *    (so the app can offer the reviewed INSPECTION-ONLY ZIP) and the message carries the counts.
 *    Build 584 threw a plain IOException, which the specialty path reported as a dead-end
 *    failure; with the 584 pre-approval dialog the user never saw any count at all.
 *  - SuiteExportWriter reports the writer's final-sheet counts, and a bundle sealed with them is
 *    not qualified. Build 584 sealed every suite/specialty/Snip-base bundle with 0/0/0.
 *  - A clean sheet still qualifies with 0/0/0.
 */
public final class ExportReview585Test {
    private static void ok(boolean yes, String what) { if (!yes) throw new AssertionError(what); System.out.println("ok - " + what); }

    static float[] square(float x, float y, float s) { return new float[]{x, y, x + s, y, x + s, y + s, x, y + s}; }

    static StyleKit.Result result(boolean collide) {
        StyleKit.Result r = new StyleKit.Result(100f, 100f);
        StyleKit.Layer a = new StyleKit.Layer("Base", 0xff202020);
        a.loops.add(square(10, 10, 20));
        if (collide) a.loops.add(square(20, 20, 20)); // overlaps the first square on the same sheet
        a.loops.add(square(60, 60, 20));
        r.layers.add(a);
        StyleKit.Layer b = new StyleKit.Layer("Accent", 0xffd04020);
        b.loops.add(square(55, 10, 15));
        r.layers.add(b);
        return r;
    }

    public static void main(String[] args) throws Exception {
        final float minCut = .254f, minGap = .254f;
        File tmp = Files.createTempDirectory("review585").toFile();
        try {
            // 1. Unapproved final sheet with a critical contact.
            StyleKit.Result bad = result(true);
            String svg = NewStyleExport.layerSvg(bad, 0, false, 0, 2.5f, 1f, null, minCut, false);
            FinalCutSheetSafety.Report report = FinalCutSheetSafety.inspect("L01.svg", svg, minCut);
            ok(report.critical > 0, "fixture has a real critical contact (" + report.critical + ")");
            IOException refused = null;
            try (ZipOutputStream zip = new ZipOutputStream(new ByteArrayOutputStream())) {
                CutSheetZipWriter cuts = new CutSheetZipWriter(zip, OutputDeviceProfile.CRICUT, minCut, minGap, false).selectMat("12x12");
                cuts.put("L01.svg", svg);
                try { cuts.finish(); } catch (IOException e) { refused = e; }
            }
            ok(refused != null, "unapproved critical sheet is refused");
            ok(refused instanceof FinalCutReviewRequired, "critical refusal offers the reviewed inspection-only route (was a plain IOException in 584)");
            ok(refused.getMessage().contains("intersecting or invalid contours"), "message keeps the critical wording used by ExportFailureText");
            ok(refused.getMessage().matches("(?s).*Inspection: [1-9][0-9]* critical contact\\(s\\), \\d+ narrow feature\\(s\\), \\d+ incomplete check\\(s\\) on 1 of 1 sheet\\(s\\)\\..*"),
                "message carries the real counts: " + refused.getMessage().replace('\n', ' '));

            // 2. Reviewed suite export: the counts reach the sealed bundle.
            SuiteExportWriter.Params p = params(bad, true, minCut, minGap);
            VerifiedExportBundle.Builder builder = VerifiedExportBundle.builder(tmp);
            SuiteExportWriter.write(builder, p);
            ok(p.foundCritical > 0, "SuiteExportWriter reports final-sheet critical findings (" + p.foundCritical + ")");
            try (PreparedExport ready = PreparedExport.seal(builder, false, tmp, p.foundCritical, p.foundNarrow, p.foundUnverified)) {
                ok(ready.critical == p.foundCritical && !ready.qualified(), "bundle sealed with real counts is not qualified");
            }

            // 3. Clean suite export: unapproved, qualifies, 0/0/0.
            SuiteExportWriter.Params clean = params(result(false), false, minCut, minGap);
            VerifiedExportBundle.Builder cb = VerifiedExportBundle.builder(tmp);
            SuiteExportWriter.write(cb, clean);
            ok(clean.foundCritical == 0 && clean.foundNarrow == 0 && clean.foundUnverified == 0, "clean sheets report 0/0/0");
            try (PreparedExport ready = PreparedExport.seal(cb, false, tmp, clean.foundCritical, clean.foundNarrow, clean.foundUnverified)) {
                ok(ready.qualified(), "clean bundle qualifies");
            }
        } finally {
            deleteTree(tmp);
        }
        System.out.println("PASS 585 export review counts and inspection-only routing");
    }

    static SuiteExportWriter.Params params(StyleKit.Result cut, boolean acknowledged, float minCut, float minGap) {
        SuiteExportWriter.Params p = new SuiteExportWriter.Params();
        p.style = 0; p.device = OutputDeviceProfile.CRICUT; p.mat = "12x12"; p.minCut = minCut; p.minGap = minGap;
        p.acknowledged = acknowledged; p.sourceFindings = false; p.marks = false; p.markStyle = 0; p.markSize = 2.5f; p.clearance = 1f;
        p.mazeMountingColor = 0xfffaf9f5; p.cut = cut; p.cutStage = null; p.geometryWarnings = new java.util.ArrayList<>();
        return p;
    }

    static void deleteTree(File f) {
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteTree(k);
        f.delete();
    }
}
