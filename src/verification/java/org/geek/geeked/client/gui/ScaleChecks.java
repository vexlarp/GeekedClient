package org.geek.geeked.client.gui;

/** Runs without a world or GPU. Covers window rounding and the event-to-render round trip. */
public final class ScaleChecks {
    private static void near(double actual, double expected) {
        if (Math.abs(actual - expected) > .0005)
            throw new AssertionError(actual + " != " + expected);
    }

    public static void main(String[] args) {
        for (int pixels : new int[]{480, 720, 768, 854, 1080, 1366, 1917, 1920, 2160, 3840}) {
            int logical = UiScale.units(pixels);
            for (int scale = 1; scale <= 12; ++scale) {
                int scaled = Math.ceilDiv(pixels, scale);
                float factor = UiScale.factor(scale);
                near(factor * scale, 2);
                for (int pos : new int[]{0, 12, 103, logical / 2, logical - 8}) {
                    double screenPixel = pos * (double)factor * scale;
                    near(screenPixel, pos * 2.0);
                    near(UiScale.input(screenPixel * scaled / pixels, pixels, scaled), pos);
                }
                int panel = Math.min(500, logical-16);
                near(panel * (double)factor * scale, Math.min(1000, 2*(logical-16)));
            }
        }
        System.out.println("Fixed UI scale, odd-size rounding and cursor mapping passed.");
    }
}

