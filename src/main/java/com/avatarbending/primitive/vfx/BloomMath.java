package com.avatarbending.primitive.vfx;

/**
 * The numbers behind the bloom chain, kept out of the GL code so they are tested: gaussian
 * kernels folded for bilinear sampling (a 9-tap blur in 5 texture reads), the size of each
 * downsampled level, and how much each level adds back in the composite. Pure.
 */
public final class BloomMath {

    /** Most levels the chain ever builds (1/2, 1/4, 1/8, 1/16 of the screen). */
    public static final int MAX_LEVELS = 4;

    private BloomMath() {}

    /**
     * A normalised discrete gaussian: {@code radius + 1} weights for offsets 0..radius; the full
     * symmetric kernel ({@code w0 + 2 * sum(w1..wr)}) sums to 1.
     */
    public static double[] gaussian(int radius, double sigma) {
        if (radius < 0) throw new IllegalArgumentException("radius " + radius);
        if (!(sigma > 0)) throw new IllegalArgumentException("sigma " + sigma);
        double[] w = new double[radius + 1];
        double sum = 0;
        for (int i = 0; i <= radius; i++) {
            w[i] = Math.exp(-(i * i) / (2 * sigma * sigma));
            sum += i == 0 ? w[i] : 2 * w[i];
        }
        for (int i = 0; i <= radius; i++) w[i] /= sum;
        return w;
    }

    /**
     * Folds a gaussian of even radius into bilinear taps: tap 0 at offset 0, then one tap per pair
     * of texels at the weighted position between them. Returns {@code {offsets, weights}}, each of
     * length {@code radius / 2 + 1}; the symmetric sum {@code w0 + 2 * sum(rest)} is still 1.
     */
    public static double[][] linearTaps(double[] gaussian) {
        int radius = gaussian.length - 1;
        if (radius % 2 != 0) throw new IllegalArgumentException("radius must be even, got " + radius);
        int taps = radius / 2 + 1;
        double[] off = new double[taps];
        double[] wt = new double[taps];
        off[0] = 0;
        wt[0] = gaussian[0];
        for (int t = 1; t < taps; t++) {
            int a = 2 * t - 1, b = 2 * t;
            double w = gaussian[a] + gaussian[b];
            wt[t] = w;
            off[t] = (a * gaussian[a] + b * gaussian[b]) / w;
        }
        return new double[][] {off, wt};
    }

    /** Pixel size of downsample level {@code level} (1 = half) of a {@code full}-pixel edge; never 0. */
    public static int levelSize(int full, int level) {
        return Math.max(1, full >> level);
    }

    /**
     * Composite weight of each blurred level, wider levels a little weaker so the glow has a hot
     * centre and a long soft tail; normalised to sum to 1 for any level count 1..MAX_LEVELS.
     */
    public static float[] levelWeights(int levels) {
        int n = Math.max(1, Math.min(MAX_LEVELS, levels));
        float[] raw = {1.0f, 0.8f, 0.6f, 0.45f};
        float[] out = new float[n];
        float sum = 0;
        for (int i = 0; i < n; i++) sum += raw[i];
        for (int i = 0; i < n; i++) out[i] = raw[i] / sum;
        return out;
    }

    /**
     * Soft-knee bright pass: how much of a pixel of brightness {@code luma} passes into the chain.
     * 0 below {@code threshold - knee}, a smooth quadratic through the knee, then linear
     * ({@code luma - threshold}) above it. Mirrors the prefilter shader.
     */
    public static double brightPass(double luma, double threshold, double knee) {
        double soft = luma - threshold + knee;
        soft = Math.max(0.0, Math.min(2 * knee, soft));
        soft = knee > 0 ? soft * soft / (4 * knee + 1e-5) : 0.0;
        double contribution = Math.max(soft, luma - threshold);
        return luma > 1e-5 ? Math.max(0.0, contribution) : 0.0;
    }
}
