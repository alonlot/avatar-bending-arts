package com.avatarbending.core.fire;

/**
 * The pure composition behind {@link FireDamage#scale}: proper form x blue fire (opt-in, see FirePassives#usesBlueFire) x solar
 * attunement applied to a base damage. No Minecraft types, so it is unit testable;
 * FireDamage gathers the inputs from the world and the player.
 */
public final class FireScaling {
    private FireScaling() {}

    public static float scale(float baseDamage, boolean planted, boolean blueFire,
                              float sunHeight, boolean eclipse) {
        float form = FirePassives.totalDamageMultiplier(planted, blueFire);
        float solar = FireChiConditions.solarDamageMultiplier(sunHeight, eclipse);
        return baseDamage * form * solar;
    }
}
