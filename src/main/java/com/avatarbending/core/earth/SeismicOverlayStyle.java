package com.avatarbending.core.earth;

/**
 * How the seismic overlay draws (pure; the client renderer only turns these numbers into
 * vertices): a colour per marker kind, a slow alpha "breath" driven by client ticks (20 Hz; never
 * frames), the box a marker occupies, the vibration rings that sweep out from the bender's feet,
 * the flare a creature gets as a ring passes it, and the heartbeat of a truth-seeing subject.
 */
public final class SeismicOverlayStyle {
    public static final int PULSE_TICKS = 40;
    public static final float MIN_ALPHA = 0.45f;
    public static final float MAX_ALPHA = 0.85f;

    /** A new ring leaves the feet every RING_PERIOD ticks and takes RING_TRAVEL ticks to reach its edge. */
    public static final int RING_PERIOD = 20;
    public static final int RING_TRAVEL = 40;
    /** Rings never draw wider than this (blocks), whatever the sense's range. */
    public static final float MAX_RING_RADIUS = 24f;

    /**
     * Ticks between the press and the foot landing in each cast clip (the overlay is revealed on the
     * landing): the toggle's stomp, the probe's heavy stomp, the truth-seeing foot-plant.
     */
    public static final int REVEAL_TOGGLE_TICKS = 10;
    public static final int REVEAL_PROBE_TICKS = 12;
    public static final int REVEAL_HEART_TICKS = 8;
    /** The shock ring of a landed foot: it leaves the toes at {@link #STOMP_RING_START} and fades by this many ticks. */
    public static final int STOMP_RING_TICKS = 18;
    public static final float STOMP_RING_START = 1.0f;
    /** A beating heart sends out two rings per beat ("lub-dub"). */
    public static final float BEAT_RING_MIN = 0.5f;
    public static final float BEAT_RING_SPAN = 1.4f;

    private static final float[][] RGB = {
            {0.55f, 0.85f, 1.00f}, // PLAYER: pale blue
            {1.00f, 0.32f, 0.28f}, // HOSTILE: red
            {0.55f, 1.00f, 0.50f}, // PASSIVE: green
            {0.85f, 0.72f, 0.45f}, // FUZZY (sand): ochre
            {0.30f, 0.55f, 1.00f}, // CAVITY: bright blue
            {0.88f, 0.88f, 0.92f}, // METAL: grey-white
            {1.00f, 0.45f, 0.70f}, // HEART: warm pink
    };
    private static final float[] UNKNOWN = {0.6f, 0.6f, 0.6f};

    private SeismicOverlayStyle() {}

    public static float[] rgb(byte kind) {
        return SeismicMarker.validKind(kind) ? RGB[kind].clone() : UNKNOWN.clone();
    }

    /** The ring colour for a fidelity: earthen amber when the feet read clearly, ochre on sand. */
    public static float[] ringRgb(SeismicFidelity fidelity) {
        return fidelity == SeismicFidelity.FUZZY ? new float[]{0.85f, 0.72f, 0.45f}
                : new float[]{0.95f, 0.78f, 0.42f};
    }

    public static float alpha(int clientTicks, float partialTick) {
        double phase = (time(clientTicks, partialTick, PULSE_TICKS) / PULSE_TICKS) * 2.0 * Math.PI;
        float wave = (float) (0.5 - 0.5 * Math.cos(phase));
        return MIN_ALPHA + (MAX_ALPHA - MIN_ALPHA) * wave;
    }

    /** {minX, minY, minZ, maxX, maxY, maxZ}: the marker's x/z is its centre, y its bottom. */
    public static double[] bounds(SeismicMarker m) {
        double hw = m.width() / 2.0;
        return new double[]{m.x() - hw, m.y(), m.z() - hw, m.x() + hw, m.y() + m.height(), m.z() + hw};
    }

    /** How far the sense's rings sweep for {@code fidelity} (0: no rings - the feet feel nothing). */
    public static float ringReach(SeismicFidelity fidelity) {
        return fidelity == null ? 0f : Math.min(fidelity.radius(), MAX_RING_RADIUS);
    }

    /**
     * Radii of the rings alive {@code ticksOn} ticks after the sense came on: one leaves the feet
     * every {@link #RING_PERIOD} ticks and grows to {@code reach} over {@link #RING_TRAVEL} ticks,
     * easing out (fast from the feet, slowing at the edge). At most RING_TRAVEL / RING_PERIOD + 1.
     */
    public static float[] ringRadii(int ticksOn, float partialTick, float reach) {
        if (!(reach > 0f) || ticksOn < 0) return new float[0];
        float t = ticksOn + clampPartial(partialTick);
        int alive = RING_TRAVEL / RING_PERIOD + 1;
        float[] out = new float[alive];
        int n = 0;
        for (int i = 0; i < alive; i++) {
            float age = t % RING_PERIOD + i * RING_PERIOD;
            if (age > t || age >= RING_TRAVEL) continue;
            float f = age / RING_TRAVEL;
            out[n++] = reach * (1f - (1f - f) * (1f - f));
        }
        return java.util.Arrays.copyOf(out, n);
    }

    /** A ring fades as it spreads: full near the feet, gone at the edge of the sense. */
    public static float ringAlpha(float radius, float reach) {
        if (!(reach > 0f) || !Float.isFinite(radius)) return 0f;
        float f = Math.max(0f, Math.min(1f, radius / reach));
        return 0.9f * (1f - f) + 0.15f;
    }

    /** Band width of a ring: wide enough to read at recorder distance, wider as the ring spreads. */
    public static float ringWidth(float radius) {
        return Math.max(0.55f, 0.22f * radius);
    }

    /** Radius of the stomp's shock ring {@code age} ticks after the foot lands (starts outside the caster's feet, eases out). */
    public static float stompRingRadius(float age, float reach) {
        float f = Math.max(0f, Math.min(1f, age / STOMP_RING_TICKS));
        float ease = 1f - (1f - f) * (1f - f) * (1f - f);
        return STOMP_RING_START + (Math.max(reach, STOMP_RING_START) - STOMP_RING_START) * ease;
    }

    /** The stomp ring's brightness: full at the landing, gone at {@link #STOMP_RING_TICKS}. */
    public static float stompRingAlpha(float age) {
        float f = Math.max(0f, Math.min(1f, age / STOMP_RING_TICKS));
        return 1f - f * f;
    }

    /** Where in its beat a heart at {@code bpm} is, 0..1 (0 when no read). */
    public static float beatPhase(int bpm, int clientTicks, float partialTick) {
        if (bpm <= 0) return 0f;
        float beatTicks = 1200f / Math.min(bpm, HeartRead.MAX_BPM);
        return ((clientTicks + clampPartial(partialTick)) % beatTicks) / beatTicks;
    }

    /**
     * Progress 0..1 of the beat ring that starts at {@code start} (beat phase) and lasts {@code span}
     * of the beat, or -1 while it is not alive. The lub ring starts at 0, the dub ring at 0.22.
     */
    public static float beatRingProgress(float phase, float start, float span) {
        float d = phase - start;
        return d < 0f || d >= span ? -1f : d / span;
    }

    /** Extra brightness (0..1) a creature at {@code distance} gets while a ring of {@code radius} passes it. */
    public static float ringFlare(double distance, float radius) {
        double d = (distance - radius) / 1.5;
        return (float) Math.exp(-d * d);
    }

    /** A heartbeat: a sharp double thump each beat at {@code bpm}, 0..1 (0 when no read). */
    public static float heartbeat(int bpm, int clientTicks, float partialTick) {
        if (bpm <= 0) return 0f;
        float beatTicks = 1200f / Math.min(bpm, HeartRead.MAX_BPM);
        float phase = ((clientTicks + clampPartial(partialTick)) % beatTicks) / beatTicks;
        float lub = (float) Math.exp(-Math.pow((phase - 0.05) / 0.05, 2));
        float dub = 0.6f * (float) Math.exp(-Math.pow((phase - 0.28) / 0.05, 2));
        return Math.min(1f, lub + dub);
    }

    private static float time(int ticks, float partial, int period) {
        return Math.floorMod(ticks, period) + clampPartial(partial);
    }

    private static float clampPartial(float partialTick) {
        return Float.isFinite(partialTick) ? Math.max(0f, Math.min(1f, partialTick)) : 0f;
    }
}
