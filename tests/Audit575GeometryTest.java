package com.halftonestudio;
import java.io.IOException;

/** Executable audit regressions; not physical cutter qualification. */
public final class Audit575GeometryTest {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
    private static void ribbonWidths() {
        float[] hairpin = {0f, 0f, 10f, 0f, 10f, .1f, 0f, .1f};
        float[] straight = {0f, 0f, 5f, 0f, 10f, 0f};
        float min = .4f, max = .5f;
        for (float[] line : new float[][]{hairpin, straight}) {
            float[] widths = TspArtEngine.ribbonHalfWidths(line, max, min);
            check(widths.length == line.length / 2, "one width per vertex");
            for (float w : widths)
                check(Float.isFinite(w) && w >= min && w <= max, "nominal half-width outside range: " + w);
        }
        for (float w : TspArtEngine.ribbonHalfWidths(straight, max, min))
            check(Math.abs(w - max) < 1e-6f, "straight line needlessly narrowed");
        float w = max;
        for (int i = 0; i < 41; i++) {
            float next = TspArtEngine.reducedHalfWidth(w, min, i > 20 ? .6f : .82f);
            check(next >= min && next <= w, "repair violated width bounds");
            w = next;
        }
        check(w == min && TspArtEngine.reducedHalfWidth(w, min, .6f) == w, "repair must stop at minimum");
    }
    private static String svgPaths(int count, boolean compound) {
        StringBuilder s = new StringBuilder("<svg xmlns=\"http://www.w3.org/2000/svg\">");
        if (compound) s.append("<path fill-rule=\"evenodd\" d=\"");
        for (int i = 0; i < count; i++) {
            if (!compound) s.append("<path d=\"");
            s.append("M").append(i * 2).append(" 0h1v1h-1Z ");
            if (!compound) s.append("\"/>");
        }
        if (compound) s.append("\"/>");
        return s.append("</svg>").toString();
    }
    private static void svgBudget() {
        check(CutSvgCompatibility.verify(svgPaths(4999, false)) == 4999, "4999 paths rejected");
        check(CutSvgCompatibility.verify(svgPaths(5000, false)) == 5000, "5000 paths rejected");
        try {
            CutSvgCompatibility.verify(svgPaths(5001, false));
            throw new AssertionError("5001 paths accepted");
        } catch (IllegalArgumentException expected) {
            check(expected.getMessage().contains("5000"), "wrong path limit rejection");
        }
        check(CutSvgCompatibility.verify(svgPaths(5001, true)) == 1, "compound subpaths counted as elements");
    }
    private static void matBoundaries() throws IOException {
        check("12x12".equals(CricutMatPreflight.requiredMat(292.1, 292.1)), "short mat boundary");
        check("12x24".equals(CricutMatPreflight.requiredMat(292.1, 596.9)), "long mat boundary");
        check("12x24".equals(CricutMatPreflight.requiredMat(596.9, 292.1)), "rotated long mat boundary");
        check(CricutMatPreflight.requiredMat(292.11, 292.11) == null, "oversized square accepted");
        check(CricutMatPreflight.requiredMat(292.1, 596.91) == null, "oversized long sheet accepted");
        check(CricutMatPreflight.requiredMat(Double.NaN, 100) == null, "NaN accepted");
        check(CricutMatPreflight.requiredMat(100, Double.POSITIVE_INFINITY) == null, "infinite dimension accepted");
        check(CricutMatPreflight.requiredMat(0, 100) == null, "zero dimension accepted");
        check("12x24".equals(CricutMatPreflight.requiredMat(279.4 + 16, 200 + 16)), "registration margin excluded");
        try {
            CricutMatPreflight.requireFits(279.4 + 16, 200 + 16, "marked.svg", "12x12");
            throw new AssertionError("marked oversized sheet accepted");
        } catch (IOException expected) {
            check(expected.getMessage().contains("12 × 12"), "wrong mat rejection");
        }
    }
    public static void main(String[] args) throws IOException {
        ribbonWidths();
        svgBudget();
        matBoundaries();
        System.out.println("PASS audit 575 nominal ribbon widths, SVG budgets and mat bounds");
    }
}
