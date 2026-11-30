package com.avatarbending.core.earth;

/**
 * Pure set-effect maths for Plan 3D's equipment (earth spec 5 and 6). The Minecraft side
 * (world.earth.EarthArmorEffects, WristShieldFormation, EarthWeaponEvents) only gathers booleans
 * and counts and applies the factors returned here.
 */
public final class EarthEquipmentRules {
    /** cos(60 degrees): a source counts as frontal within 60 degrees of the horizontal look. */
    public static final double FRONTAL_COS = 0.5;
    /** Raised bender helmet: frontal fire damage x0.4 (60% blocked). */
    public static final float HELMET_SHIELD_FACTOR = 0.4f;
    /** Kyoshi counter: the wearer takes x0.6 of a frontal melee blow ... */
    public static final float KYOSHI_TAKEN_FACTOR = 0.6f;
    /** ... and returns 40% of the original blow to the attacker. */
    public static final float KYOSHI_REFLECT_FRACTION = 0.4f;
    public static final int KYOSHI_MIN_PIECES = 3;
    /** Kyoshi shield wall: projectile damage x0.5 inside a formation of at least two raised shields. */
    public static final float FORMATION_FACTOR = 0.5f;
    public static final int FORMATION_MIN_SHIELDS = 2;
    public static final double FORMATION_RADIUS = 1.6;
    /** Hook swords hooked end to end (both hands): +1.5 blocks of entity reach. */
    public static final double HOOK_SWORD_REACH_BONUS = 1.5;

    public record Counter(float takenFactor, float reflectFraction) {}

    private static final Counter NO_COUNTER = new Counter(1f, 0f);

    private EarthEquipmentRules() {}

    public static boolean isFrontal(double lookX, double lookZ, double toSourceX, double toSourceZ) {
        double a = Math.sqrt(lookX * lookX + lookZ * lookZ);
        double b = Math.sqrt(toSourceX * toSourceX + toSourceZ * toSourceZ);
        if (a < 1e-6 || b < 1e-6) return false;
        return (lookX * toSourceX + lookZ * toSourceZ) / (a * b) >= FRONTAL_COS;
    }

    public static float helmetShieldFactor(boolean benderHelmet, boolean sneaking, boolean fire, boolean frontal) {
        return benderHelmet && sneaking && fire && frontal ? HELMET_SHIELD_FACTOR : 1f;
    }

    public static Counter kyoshiCounter(int piecesWorn, boolean melee, boolean frontal) {
        return piecesWorn >= KYOSHI_MIN_PIECES && melee && frontal
                ? new Counter(KYOSHI_TAKEN_FACTOR, KYOSHI_REFLECT_FRACTION) : NO_COUNTER;
    }

    public static float formationFactor(int raisedShieldsInRange, boolean projectile) {
        return projectile && raisedShieldsInRange >= FORMATION_MIN_SHIELDS ? FORMATION_FACTOR : 1f;
    }

    public static double hookSwordReachBonus(boolean mainHook, boolean offHook) {
        return mainHook && offHook ? HOOK_SWORD_REACH_BONUS : 0.0;
    }
}
