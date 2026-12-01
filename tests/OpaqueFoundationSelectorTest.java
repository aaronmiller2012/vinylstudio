package com.halftonestudio;

import java.util.Arrays;
import java.util.Random;

public final class OpaqueFoundationSelectorTest {
    private static int checks;
    private static void ok(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        Random random = new Random(580);
        for (int trial = 0; trial < 1000; trial++) {
            double[][] chips = new double[8][3];
            for (double[] c : chips) {
                c[0] = random.nextDouble();
                c[1] = random.nextDouble() * .4 - .2;
                c[2] = random.nextDouble() * .4 - .2;
            }
            int expected = trial % 8;
            double[][] samples = new double[100][];
            Arrays.fill(samples, chips[expected].clone());
            ok(OpaqueFoundationSelector.choose(samples, chips) == expected,
                "Uniform subject must select its own available color");
            for (int i = 0; i < 30; i++) samples[i] = chips[0];
            int before = OpaqueFoundationSelector.choose(samples, chips);
            for (int i = samples.length - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                double[] tmp = samples[i]; samples[i] = samples[j]; samples[j] = tmp;
            }
            ok(before == OpaqueFoundationSelector.choose(samples, chips), "Sample order changed foundation");
        }
        double[][] neutral = {{.15,0,0},{.30,0,0},{.50,0,0},{.65,0,0},
                              {.80,0,0},{.90,0,0},{.95,0,0},{1,0,0}};
        double[][] high = new double[100][], low = new double[100][];
        Arrays.fill(high, neutral[6]); Arrays.fill(low, neutral[1]);
        for (int i = 0; i < 30; i++) { high[i] = neutral[5]; low[i] = neutral[0]; }
        ok(OpaqueFoundationSelector.choose(high, neutral) == 5, "High-key subject lost light foundation");
        ok(OpaqueFoundationSelector.choose(low, neutral) == 0, "Low-key subject lost shadow foundation");
        System.out.println("PASS " + checks + " foundation selector checks");
    }
}
