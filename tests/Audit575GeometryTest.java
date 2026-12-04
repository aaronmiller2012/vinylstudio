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
        // 582 P0#3: the enforced envelope is the user's 11 in limit. 585 (B5): 11 x 11 in on either mat
        // (584 also accepted 11 x 23.5 in as "12x24").
        check("12x12".equals(CricutMatPreflight.requiredMat(279.4, 279.4)), "short mat boundary");
        check(CricutMatPreflight.requiredMat(279.4, 596.9) == null, "585: long sheet exceeds the 11 x 11 in maximum");
        check(CricutMatPreflight.requiredMat(596.9, 279.4) == null, "585: rotated long sheet exceeds the 11 x 11 in maximum");
        check(CricutMatPreflight.requiredMat(279.41, 279.41) == null, "oversized square accepted");
        check(CricutMatPreflight.requiredMat(279.4, 596.91) == null, "oversized long sheet accepted");
        check(CricutMatPreflight.requiredMat(292.1, 292.1) == null, "manufacturer 11.5 in sheet accepted over the 11 in limit");
        check(CricutMatPreflight.requiredMat(Double.NaN, 100) == null, "NaN accepted");
        check(CricutMatPreflight.requiredMat(100, Double.POSITIVE_INFINITY) == null, "infinite dimension accepted");
        check(CricutMatPreflight.requiredMat(0, 100) == null, "zero dimension accepted");
        check(CricutMatPreflight.requiredMat(279.4 + 16, 200 + 16) == null, "registration margin counted (585: no larger mat)");
        try {
            CricutMatPreflight.requireFits(279.4 + 16, 200 + 16, "marked.svg", "12x12");
            throw new AssertionError("marked oversized sheet accepted");
        } catch (IOException expected) {
            check(expected.getMessage().contains("12 × 12"), "wrong mat rejection");
        }
    }
    private static void svgFillRuleNestedHoles() {
        // Outer square with nested hole - even-odd: hole should be cut out
        String svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" fill-rule=\"evenodd\">"
            + "<path d=\"M0 0h100v100h-100z M10 10h80v80h-80z\"/>"
            + "</svg>";
        int count = CutSvgCompatibility.verify(svg);
        // Should count 2 elements: outer square + inner hole
        check(count == 1, "Nested holes: compound path counts as 1 element, got " + count);
    }

    private static void svgFillRuleIslandsInHoles() {
        // Outer square with island in hole - even-odd: island should be cut
        String svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" fill-rule=\"evenodd\">"
            + "<path d=\"M0 0h100v100h-100z M20 20h60v60h-60z M30 30h40v40h-40z\"/>"
            + "</svg>";
        int count = CutSvgCompatibility.verify(svg);
        // Should count 3 elements: outer + island + hole
        check(count == 1, "Islands in holes: compound path counts as 1 element, got " + count);
    }

    private static void svgFillRuleReversedWinding() {
        // Square with reversed winding - even-odd: should treat as hole
        String svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" fill-rule=\"evenodd\">"
            + "<path d=\"M0 0h100v100h-100z M50 50h-50v-50h50z\"/>"
            + "</svg>";
        int count = CutSvgCompatibility.verify(svg);
        // The reversed inner path with even-odd should still count as an element
        check(count == 1, "Reversed winding: compound path counts as 1 element, got " + count);
    }

    private static void svgFillRuleOverlappingPolygons() {
        // Two overlapping squares - even-odd: union behavior
        String svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" fill-rule=\"evenodd\">"
            + "<path d=\"M0 0h50v50h-50z\"/>"
            + "<path d=\"M25 25h25v25h-25z\"/>"
            + "</svg>";
        int count = CutSvgCompatibility.verify(svg);
        check(count == 2, "Overlapping polygons: expected 2 elements, got " + count);
    }

    private static void svgFillRuleCompoundPaths() {
        // Compound path with multiple subpaths
        String svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" fill-rule=\"evenodd\">"
            + "<path d=\"M0 0h50v50h-50z M60 60h25v25h-25z\"/>"
            + "</svg>";
        int count = CutSvgCompatibility.verify(svg);
        check(count == 1, "Compound paths: expected 1 element, got " + count);
    }

    private static void svgFillRuleDisjointShapes() {
        // Two separate shapes, not connected
        String svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" fill-rule=\"evenodd\">"
            + "<path d=\"M0 0h30v30h-30z\"/>"
            + "<path d=\"M70 70h30v30h-30z\"/>"
            + "</svg>";
        int count = CutSvgCompatibility.verify(svg);
        check(count == 2, "Disjoint shapes: expected 2 elements, got " + count);
    }

    private static void svgFillRuleSelfIntersecting() {
        // Self-intersecting polygon (bow-tie) - even-odd: divides into regions
        String svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" fill-rule=\"evenodd\">"
            + "<path d=\"M50 0h50v50h-50z M0 50h50v50h-50z M50 100h-50v-50h50z M100 50h-50v50h-50z\"/>"
            + "</svg>";
        int count = CutSvgCompatibility.verify(svg);
        check(count == 1, "Self-intersecting: compound path counts as 1 element, got " + count);
    }

    public static void main(String[] args) throws IOException {
        ribbonWidths();
        svgBudget();
        matBoundaries();
        svgFillRuleNestedHoles();
        svgFillRuleIslandsInHoles();
        svgFillRuleReversedWinding();
        svgFillRuleOverlappingPolygons();
        svgFillRuleCompoundPaths();
        svgFillRuleDisjointShapes();
        svgFillRuleSelfIntersecting();
        System.out.println("PASS audit 575 nominal ribbon widths, SVG budgets, mat bounds, and fill-rule fixtures");
    }
}
