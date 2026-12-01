package com.halftonestudio;

import java.util.Arrays;

/** Photo-relative foundation selection, only on explicit preset application. */
final class OpaqueFoundationSelector {
    private OpaqueFoundationSelector() {}

    static int choose(double[][] samples, double[][] chips) {
        // Preserve a shadow-oriented foundation without assuming that every
        // photograph contains dark tones. Include ties at the quantile so a
        // uniform or quantized photo does not depend on sample ordering.
        double[] lightness = new double[samples.length];
        for (int i = 0; i < samples.length; i++) lightness[i] = samples[i][0];
        Arrays.sort(lightness);
        double threshold = lightness[(int)((samples.length - 1) * .30)];
        int lowerCount = 0;
        for (double[] sample : samples) if (sample[0] <= threshold) lowerCount++;
        int best = 0;
        double bestScore = Double.POSITIVE_INFINITY;
        for (int i = 0; i < chips.length; i++) {
            double all = 0, lower = 0;
            for (double[] sample : samples) {
                double dl = sample[0] - chips[i][0];
                double da = sample[1] - chips[i][1];
                double db = sample[2] - chips[i][2];
                // Match the overprint ownership planner's lightness emphasis.
                double loss = 1.45 * dl * dl + da * da + db * db;
                all += loss;
                if (sample[0] <= threshold) lower += loss;
            }
            double score = .35 * all / samples.length + .65 * lower / lowerCount;
            if (score < bestScore - 1e-12) {
                bestScore = score;
                best = i;
            }
        }
        return best;
    }
}
