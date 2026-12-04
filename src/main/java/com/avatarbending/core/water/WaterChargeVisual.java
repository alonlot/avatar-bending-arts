package com.avatarbending.core.water;

import java.util.Set;

/**
 * The charge-hold build-up shown at the casting hand while a water ability's input is held (pure,
 * no Minecraft types). Abilities opt in by id ({@link #OPT_IN}); the size, spin and particle
 * counts all grow with the held charge so a viewer can read how far the charge has come.
 */
public final class WaterChargeVisual {
    /** Ability ids (path only) that show a hand build-up while charging. */
    public static final Set<String> OPT_IN = Set.of("water_whip", "water_bullet");

    /**
     * Ability ids (path only) whose held (primary) cast takes water from a source: the stream from the source to
     * the hands starts with the hold, not with the release. Water Whip and Water Bullet also show a build-up.
     * Ice Spear is not here: its hold is the spike, which takes no water.
     */
    public static final Set<String> DRAW_ON_HOLD = Set.of("water_whip", "water_bullet", "water_rings", "water_spout",
            "ice_prison", "ice_breath", "stream_the_water", "water_shield");

    /**
     * Draw-on-hold abilities that have no build-up of their own: once the drawn water reaches the hands a plain
     * held water mass stays there until the cast starts (the same orb as the build-up, bullet-sized).
     */
    public static final Set<String> HELD_MASS = Set.of("water_rings", "water_spout", "ice_prison", "ice_breath",
            "stream_the_water", "water_shield");
    /** The held mass never grows past this charge (an orb about 0.6 block across), so it never hides the caster. */
    public static final float HELD_MASS_MAX_CHARGE = 0.5f;

    /** Hold ticks before the build-up first shows (a tap never flashes it). */
    public static final int SHOW_AFTER = 2;
    /** Orb diameter in blocks at no charge and at full charge. */
    public static final double MIN_SIZE = 0.3;
    public static final double MAX_SIZE = 0.9;
    /** The spinning ribbon ring's radius at no charge and at full charge. */
    public static final double MIN_RING = 0.25;
    public static final double MAX_RING = 0.75;

    /** Water Bullet's own look: two loops at the hands that merge into one ring in front of the chest. */
    public static final String TWIN_LOOPS = "water_bullet";
    /** Each hand loop's radius at no charge and (once merged) the single ring's radius at full charge. */
    public static final double LOOP_MIN_RADIUS = 0.25;
    public static final double LOOP_MAX_RADIUS = 0.5;
    /** The charge at which the loops start to close in, and the sideways distance of each hand from the chest line. */
    public static final float MERGE_FROM = 0.65f;
    public static final double HAND_SPREAD = 0.45;

    /** Water Whip's own look: two short whips (2 blocks at full charge) circling the body at shoulder and waist height. */
    public static final String TWIN_WHIPS = "water_whip";
    public static final double WHIP_MIN_LENGTH = 0.9;
    public static final double WHIP_MAX_LENGTH = 2.0;
    /** Orbit radius round the bender and the heights (below the eye) of the shoulder and waist whips. */
    public static final double WHIP_ORBIT = 0.85;
    public static final double WHIP_SHOULDER_DROP = 0.35;
    public static final double WHIP_WAIST_DROP = 0.95;

    private WaterChargeVisual() {}

    /** Whether the ability (full id or bare path) draws two circling whips instead of the orb. */
    public static boolean twinWhips(String abilityId) {
        if (abilityId == null) return false;
        int colon = abilityId.indexOf(':');
        return TWIN_WHIPS.equals(colon >= 0 ? abilityId.substring(colon + 1) : abilityId);
    }

    /** Length of each circling whip for a charge 0..1: 0.9 block at the start, 2 blocks at full charge. */
    public static double whipLength(float charge) { return lerp(WHIP_MIN_LENGTH, WHIP_MAX_LENGTH, clamp01(charge)); }

    /** Width of each circling whip at its head: it thickens with the charge. */
    public static float whipWidth(float charge) { return (float) lerp(0.14, 0.26, clamp01(charge)); }

    /** Whether the ability (full id or bare path) draws the twin hand loops instead of the orb-and-ribbons build-up. */
    public static boolean twinLoops(String abilityId) {
        if (abilityId == null) return false;
        int colon = abilityId.indexOf(':');
        return TWIN_LOOPS.equals(colon >= 0 ? abilityId.substring(colon + 1) : abilityId);
    }

    /** Radius of each twin loop for a charge 0..1 (0.25 block at the start, 0.5 = a ring 1 block across at full charge). */
    public static double loopRadius(float charge) { return lerp(LOOP_MIN_RADIUS, LOOP_MAX_RADIUS, clamp01(charge)); }

    /** 0 while the two loops sit at the hands, 1 once they are one ring in front of the chest (smooth from {@link #MERGE_FROM}). */
    public static float mergeFraction(float charge) {
        float t = (clamp01(charge) - MERGE_FROM) / (1f - MERGE_FROM);
        t = Math.max(0f, Math.min(1f, t));
        return t * t * (3f - 2f * t);
    }

    /** How far each loop sits to its side of the chest line: the hand spread, closing to zero as the loops merge. */
    public static double loopSideOffset(float charge) { return HAND_SPREAD * (1.0 - mergeFraction(charge)); }

    /** Whether the held cast of the ability (full id or bare path) starts its source stream with the hold. */
    public static boolean drawsOnHold(String abilityId) {
        if (abilityId == null) return false;
        int colon = abilityId.indexOf(':');
        return DRAW_ON_HOLD.contains(colon >= 0 ? abilityId.substring(colon + 1) : abilityId);
    }

    /** Whether the ability (full id or bare path) shows the build-up. */
    public static boolean optedIn(String abilityId) {
        if (abilityId == null) return false;
        int colon = abilityId.indexOf(':');
        return OPT_IN.contains(colon >= 0 ? abilityId.substring(colon + 1) : abilityId);
    }

    /** Whether the ability (full id or bare path) keeps a plain held water mass at the hands after its draw arrives. */
    public static boolean heldMass(String abilityId) {
        if (abilityId == null) return false;
        int colon = abilityId.indexOf(':');
        return HELD_MASS.contains(colon >= 0 ? abilityId.substring(colon + 1) : abilityId);
    }

    /** Whether the held mass is drawn on this hold tick: not before the held draw (taking {@code travel} ticks) has arrived. */
    public static boolean massVisible(int heldTicks, int travel) { return travel > 0 && heldTicks >= SHOW_AFTER + travel; }

    /** Charge used to size the held mass: the hold's charge, capped at {@link #HELD_MASS_MAX_CHARGE}. */
    public static float massCharge(float charge) { return Math.min(HELD_MASS_MAX_CHARGE, clamp01(charge)); }

    /** Whether the build-up is drawn on this tick of the hold. */
    public static boolean visible(int heldTicks) { return heldTicks >= SHOW_AFTER; }

    /** Charge 0..1 for {@code heldTicks} of a hold that reaches full at {@code maxTicks}. */
    public static float charge(int heldTicks, int maxTicks) {
        if (maxTicks <= 0 || heldTicks <= 0) return 0f;
        return Math.min(1f, heldTicks / (float) maxTicks);
    }

    /** Orb diameter for a charge 0..1. */
    public static double orbSize(float charge) { return lerp(MIN_SIZE, MAX_SIZE, clamp01(charge)); }

    /** Radius of the spinning ribbon ring for a charge 0..1. */
    public static double ringRadius(float charge) { return lerp(MIN_RING, MAX_RING, clamp01(charge)); }

    /** Ribbon width: thin at first, a firm band at full charge. */
    public static float ribbonWidth(float charge) { return (float) lerp(0.07, 0.14, clamp01(charge)); }

    /** Spin angle (radians) of the ring after {@code heldTicks}: it speeds up as the charge grows. */
    public static double spin(int heldTicks, float charge) {
        double t = Math.max(0, heldTicks);
        return t * (0.35 + 0.25 * clamp01(charge));
    }

    /** Drip/splash particles per drawn tick. */
    public static int drops(float charge) { return 1 + Math.round(3f * clamp01(charge)); }

    /**
     * A point on the ring in the hand's local frame (u, v across the ring plane, w along its
     * axis): {@code angle} round the ring, the plane tilted {@code tilt} radians about u.
     */
    public static double[] ringPoint(double radius, double angle, double tilt) {
        double u = Math.cos(angle) * radius;
        double v = Math.sin(angle) * radius;
        return new double[] {u, v * Math.cos(tilt), v * Math.sin(tilt)};
    }

    private static double lerp(double a, double b, double t) { return a + (b - a) * t; }

    private static float clamp01(float v) { return Float.isFinite(v) ? Math.max(0f, Math.min(1f, v)) : 0f; }
}
