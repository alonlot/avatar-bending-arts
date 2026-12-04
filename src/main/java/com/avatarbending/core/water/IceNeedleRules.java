package com.avatarbending.core.water;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The look numbers of the ice-spike prison (#8 Ice Prison, the encasement): a sheaf of tall tapered ice needles that
 * fan outward round the prisoner and rise above the head, leaving the head free. Offsets are relative to the prisoner's
 * feet. Pure: no Minecraft types, JUnit-tested; {@code IceShellRenderer} only draws what this class lays out.
 */
public final class IceNeedleRules {
    private IceNeedleRules() {}

    /** One needle: where it stands, how big it is and how far it leans out. */
    public record Needle(double azimuth, double baseRadius, double width, double height, double leanDeg, double stagger) {
        /** Distance of the needle axis from the prisoner's axis at height {@code y} (it leans straight out). */
        public double radialAt(double y) { return baseRadius + y * Math.tan(Math.toRadians(leanDeg)); }

        /** Width at height {@code y}: tapers linearly to a point at the top. */
        public double widthAt(double y) { return width * Math.max(0, 1 - y / height); }

        /** The inner face of the needle at height {@code y} (nearest it comes to the axis). */
        public double innerFaceAt(double y) { return radialAt(y) - widthAt(y) * 0.5; }
    }

    /** 16-20 needles (show: 15-25). */
    public static final int COUNT = 18;
    public static final double WIDTH_MIN = 0.15, WIDTH_MAX = 0.30;
    /** Heights for a 1.95-tall prisoner (scaled with the body): the tall rank rises above the head. */
    public static final double HEIGHT_MIN = 1.6, HEIGHT_MAX = 2.5, TALL_RANK_MIN = 2.05;
    public static final double REFERENCE_BODY = 1.95;
    /** Lean out from vertical, degrees (5-15). */
    public static final double LEAN_MIN = 10, LEAN_MAX = 15;
    /** Head is a box this wide (radius) and tall; the needles keep this gap clear all round it. */
    public static final double HEAD_RADIUS = 0.25, HEAD_HEIGHT = 0.5, HEAD_GAP = 0.35;
    /** Head-on opacity of the needles (opaque white-blue, not glassy). */
    public static final float ALPHA = 0.85f;
    /** Face colour and line colour (0xRRGGBB) of the show's ice. */
    public static final int FACE_RGB = 0xE3F2F7, LINE_RGB = 0xB4D3E7;
    /** Needles start staggering in over this many ticks and are full grown by {@link IcePrisonRules#ENCASE_RISE_TICKS} + this. */
    public static final double STAGGER_TICKS = 1.0;

    private static double frac(double x) { return x - Math.floor(x); }

    /** The sheaf for a prisoner {@code bodyHalfWidth} wide (half) and {@code bodyHeight} tall. */
    public static List<Needle> needles(double bodyHalfWidth, double bodyHeight) {
        double scale = Math.max(0.6, Math.min(1.8, bodyHeight / REFERENCE_BODY));
        List<Needle> out = new ArrayList<>(COUNT);
        for (int i = 0; i < COUNT; i++) {
            double az = (i * 2.399963 + 0.4) % (Math.PI * 2);
            double base = bodyHalfWidth + 0.12 + 0.06 * frac(i * 0.618 + 0.1);
            double width = WIDTH_MIN + (WIDTH_MAX - WIDTH_MIN) * frac(i * 0.754 + 0.3);
            boolean tall = i % 3 != 2;
            double u = frac(i * 0.382 + 0.15);
            double h = (tall ? TALL_RANK_MIN + (HEIGHT_MAX - TALL_RANK_MIN) * u
                    : HEIGHT_MIN + (TALL_RANK_MIN - HEIGHT_MIN) * u * 0.95) * scale;
            double lean = LEAN_MIN + (LEAN_MAX - LEAN_MIN) * frac(i * 0.447 + 0.2);
            out.add(new Needle(az, base, width, h, lean, STAGGER_TICKS * frac(i * 0.311)));
        }
        return Collections.unmodifiableList(out);
    }

    /** Height of the underside of the head above the feet. */
    public static double headBottom(double bodyHeight) { return Math.max(0.3, bodyHeight - HEAD_HEIGHT); }

    /**
     * Nearest any needle's inner face comes to the prisoner's axis across the head's height; the head is free when this
     * is at least {@link #HEAD_RADIUS} + {@link #HEAD_GAP}.
     */
    public static double minHeadClearance(List<Needle> needles, double bodyHeight) {
        double lo = headBottom(bodyHeight), min = Double.MAX_VALUE;
        for (Needle n : needles) {
            double top = Math.min(n.height(), bodyHeight);
            for (double y = lo; y <= top + 1e-9; y += 0.05) min = Math.min(min, n.innerFaceAt(y));
        }
        return min;
    }

    /** Growth (0..1) of {@code n} {@code ticks} after contact, the freeze taking {@code riseTicks}: staggered, then smooth. */
    public static double growth(Needle n, double ticks, double riseTicks) {
        double x = Math.max(0, Math.min(1, (ticks - n.stagger()) / Math.max(1e-6, riseTicks)));
        return x * x * (3 - 2 * x);
    }

    /** Ticks from contact until every needle stands full grown. */
    public static int solidTicks() {
        return (int) Math.ceil(IcePrisonRules.ENCASE_RISE_TICKS + STAGGER_TICKS);
    }
}
