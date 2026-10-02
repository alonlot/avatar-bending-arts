package com.avatarbending.primitive;

/**
 * Pure gate/attenuation maths for heat-haze sources - Plan 1B amendment G ("markHeatSource
 * discards its position, so any cast within tracking range - behind you, through a wall - wobbles
 * the whole screen"), built in Plan 1D task F4. The Minecraft-aware lookup (camera position, look
 * vector, FOV option, window aspect) stays in {@code client.vfx.AvatarPostChain}.
 *
 * <p><b>Frustum test: a camera-forward cone, not the level renderer's culling frustum.</b> Heat
 * sources are marked from packet handlers and the client tick, outside the render pass, where
 * {@code LevelRenderer}'s culling frustum is a private field that is only meaningful while a frame
 * is being rendered (reading it would need SRG reflection). The cone's half-angle is the screen's
 * DIAGONAL half-FOV ({@link #coneHalfAngle}), so it circumscribes the rectangular frustum: it
 * never drops a source that is on screen, and only admits sources slightly off the corners. An
 * angular margin of {@code asin(SOURCE_RADIUS / d)} widens it for nearby sources, because the
 * haze a source makes spreads ~{@link #SOURCE_RADIUS} blocks around it.
 *
 * <p>Not addressed (documented limitation): occlusion. A source in front of the camera behind a
 * wall still counts; distance falloff keeps that mild.
 */
public final class HeatHazeGate {

    /** Sources further than this from the camera never contribute (blocks). */
    public static final double MAX_DISTANCE = 32.0;
    /** Sources this close always count at full weight: you are standing in the heat, and a
     *  source at your feet sits outside the view cone even though its haze fills the view. */
    public static final double NEAR_RADIUS = 3.0;
    /** How far haze visibly spreads around a source; drives the cone's angular margin. */
    public static final double SOURCE_RADIUS = 2.0;
    /** Per-client-tick multiplicative decay of the accumulated haze strength. */
    public static final float DECAY_PER_TICK = 0.9f;

    private HeatHazeGate() {}

    /**
     * Half-angle (radians) of the cone that circumscribes a perspective frustum.
     *
     * @param verticalFovDegrees the full vertical field of view.
     * @param aspect             width / height.
     */
    public static double coneHalfAngle(double verticalFovDegrees, double aspect) {
        double t = Math.tan(Math.toRadians(Math.max(1.0, Math.min(179.0, verticalFovDegrees))) / 2.0);
        double a = aspect > 0 && Double.isFinite(aspect) ? aspect : 1.0;
        return Math.atan(t * Math.sqrt(1.0 + a * a));
    }

    /**
     * How much a heat source at {@code source} contributes, 0 (gated out) to 1.
     * <ul>
     *   <li>within {@link #NEAR_RADIUS}: 1;</li>
     *   <li>beyond {@link #MAX_DISTANCE}, or outside the view cone (plus margin): 0;</li>
     *   <li>otherwise {@code (1 - f)^2} with {@code f} the distance fraction between NEAR_RADIUS
     *       and MAX_DISTANCE - smooth, and exactly 0 at the cutoff so a source crossing it never
     *       pops.</li>
     * </ul>
     *
     * @param forwardUnit the camera's unit look vector.
     */
    public static float weight(double[] camera, double[] forwardUnit, double[] source, double coneHalfAngle) {
        double dx = source[0] - camera[0], dy = source[1] - camera[1], dz = source[2] - camera[2];
        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (!Double.isFinite(d)) return 0f;
        if (d <= NEAR_RADIUS) return 1f;
        if (d >= MAX_DISTANCE) return 0f;

        double cos = (dx * forwardUnit[0] + dy * forwardUnit[1] + dz * forwardUnit[2]) / d;
        double limit = Math.min(Math.PI, coneHalfAngle + Math.asin(Math.min(1.0, SOURCE_RADIUS / d)));
        if (cos < Math.cos(limit)) return 0f;

        double f = (d - NEAR_RADIUS) / (MAX_DISTANCE - NEAR_RADIUS);
        return (float) ((1 - f) * (1 - f));
    }

    /**
     * The per-tick contribution of a HELD (sustained) heat source of {@code intensity}, chosen so
     * the accumulated strength settles at {@code intensity} under {@link #DECAY_PER_TICK} instead
     * of ratcheting up to the post chain's cap (steady state x = x*decay + c  =>  c = x*(1-decay)).
     */
    public static float sustainedPerTick(float intensity) {
        return intensity * (1f - DECAY_PER_TICK);
    }
}
