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
    public static final int RING_PERIOD = 30;
    public static final int RING_TRAVEL = 40;
    /** Each pulse is a group of this many rings spaced {@link #RING_SPACING} blocks apart, leaving the foot at once. */
    public static final int RING_COUNT = 5;
    public static final float RING_SPACING = 1.0f;
    /** The grey-out of a tap: this strong (0..1 of the world's colour and light removed), held, then faded. */
    public static final float GREY_PEAK = 0.6f;
    public static final float GREY_ACTIVE = 0.12f;
    public static final int GREY_RAMP_TICKS = 2;
    public static final int GREY_HOLD_TICKS = 12;
    public static final int GREY_FADE_TICKS = 10;
    /**
     * Bright bands on a felt body: how many, how tall (half-height as a fraction of the body: about 0.4 block on a
     * player), how long the climb from feet to head takes, and the whole lap (climb, then the head glows).
     */
    public static final int BAND_COUNT = 3;
    public static final float BAND_HALF_HEIGHT = 0.11f;
    public static final float BAND_TRAIL = 0.3f;
    public static final int BAND_CLIMB_TICKS = 16;
    public static final int BAND_PERIOD = 24;
    /** The head (top fraction of the body) glows bright white while the lap's tail runs out. */
    public static final float HEAD_FRACTION = 0.82f;
    /** Brightness of a body between the bands. */
    public static final float BODY_GREY = 0.5f;
    /** Rings never draw wider than this (blocks; the show's rings reach about 5), whatever the sense's range. */
    public static final float MAX_RING_RADIUS = 5.5f;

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

    /** Pale tints of an almost white-and-grey overlay: only a faint edge says what kind a felt thing is. */
    private static final float[][] RGB = {
            {0.80f, 0.92f, 1.00f}, // PLAYER: pale blue
            {1.00f, 0.58f, 0.52f}, // HOSTILE: faint red
            {0.62f, 1.00f, 0.62f}, // PASSIVE: faint green
            {0.96f, 0.88f, 0.70f}, // FUZZY (sand): pale ochre
            {0.94f, 0.97f, 1.00f}, // CAVITY: white wire
            {0.88f, 0.88f, 0.92f}, // METAL: grey-white
            {1.00f, 0.72f, 0.86f}, // HEART: pale pink
    };
    private static final float[] UNKNOWN = {0.6f, 0.6f, 0.6f};

    private SeismicOverlayStyle() {}

    public static float[] rgb(byte kind) {
        return SeismicMarker.validKind(kind) ? RGB[kind].clone() : UNKNOWN.clone();
    }

    /** The ring colour: white, whatever the fidelity (sand rings are told apart by their reach). */
    public static float[] ringRgb(SeismicFidelity fidelity) {
        return new float[]{1f, 1f, 1f};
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
        if (fidelity == null) return 0f;
        float cap = fidelity == SeismicFidelity.FULL ? MAX_RING_RADIUS : MAX_RING_RADIUS * 0.6f;
        return Math.min(fidelity.radius(), cap);
    }

    /**
     * Radii of the rings alive {@code ticksOn} ticks after the sense came on: a pulse of
     * {@link #RING_COUNT} rings {@link #RING_SPACING} blocks apart leaves the feet every
     * {@link #RING_PERIOD} ticks; its leading ring grows to {@code reach} over {@link #RING_TRAVEL}
     * ticks, easing out, the others trail behind it (a trailing ring appears once it is clear of the foot).
     */
    public static float[] ringRadii(int ticksOn, float partialTick, float reach) {
        if (!(reach > 0f) || ticksOn < 0) return new float[0];
        float t = ticksOn + clampPartial(partialTick);
        int pulses = RING_TRAVEL / RING_PERIOD + 1;
        float[] out = new float[pulses * RING_COUNT];
        int n = 0;
        for (int j = 0; j < pulses; j++) {
            float age = t % RING_PERIOD + j * RING_PERIOD;
            if (age > t || age >= RING_TRAVEL) continue;
            float f = age / RING_TRAVEL;
            float front = reach * (1f - (1f - f) * (1f - f));
            for (int i = 0; i < RING_COUNT; i++) {
                float r = front - i * Math.min(RING_SPACING, front / RING_COUNT); // bunched at the foot, a full spacing once out
                if (r >= 0.9f && r < reach) out[n++] = r;
            }
        }
        return java.util.Arrays.copyOf(out, n);
    }

    /** How much of the world's colour and light the grey-out removes {@code age} ticks after a tap lands (negative: not yet). */
    public static float greyOut(float age) {
        if (age < 0f || age >= GREY_RAMP_TICKS + GREY_HOLD_TICKS + GREY_FADE_TICKS) return 0f;
        if (age < GREY_RAMP_TICKS) return GREY_PEAK * age / GREY_RAMP_TICKS;
        if (age < GREY_RAMP_TICKS + GREY_HOLD_TICKS) return GREY_PEAK;
        return GREY_PEAK * (1f - (age - GREY_RAMP_TICKS - GREY_HOLD_TICKS) / GREY_FADE_TICKS);
    }

    /**
     * Brightness (0..1) of a felt body at {@code heightFrac} (0 feet, 1 head): {@link #BODY_GREY} between
     * {@link #BAND_COUNT} bright bands that climb from the feet to the head in {@link #BAND_CLIMB_TICKS} ticks,
     * after which the head glows white and fades; one lap every {@link #BAND_PERIOD} ticks.
     */
    public static float bandBrightness(float heightFrac, int clientTicks, float partialTick) {
        float t = Math.floorMod(clientTicks, BAND_PERIOD) + clampPartial(partialTick);
        float best = 0f;
        if (t < BAND_CLIMB_TICKS) {
            float lead = t / BAND_CLIMB_TICKS;
            for (int i = 0; i < BAND_COUNT; i++) {
                float d = Math.abs(heightFrac - (lead - i * BAND_TRAIL)) / BAND_HALF_HEIGHT;
                best = Math.max(best, d >= 1f ? 0f : 1f - d * d);
            }
        } else if (heightFrac >= HEAD_FRACTION) {
            best = 1f - (t - BAND_CLIMB_TICKS) / (BAND_PERIOD - BAND_CLIMB_TICKS);
        }
        return BODY_GREY + (1f - BODY_GREY) * best;
    }

    /** A ring fades as it spreads: full near the feet, gone at the edge of the sense. */
    public static float ringAlpha(float radius, float reach) {
        if (!(reach > 0f) || !Float.isFinite(radius)) return 0f;
        float f = Math.max(0f, Math.min(1f, radius / reach));
        return 0.9f * (1f - f) + 0.15f;
    }

    /** Band width of a ring: about 0.4 block (the show's crisp line), a little wider as the ring spreads. */
    public static float ringWidth(float radius) {
        return 0.4f + 0.01f * radius;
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
