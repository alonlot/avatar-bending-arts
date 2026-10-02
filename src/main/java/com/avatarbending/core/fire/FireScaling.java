package com.avatarbending.core.fire;

import com.avatarbending.core.MasteryTier;

/**
 * The pure composition behind {@link FireDamage#scale}: proper form x blue fire x solar
 * attunement applied to a base damage. No Minecraft types, so it is unit testable;
 * FireDamage gathers the inputs from the world and the player.
 */
public final class FireScaling {
    private FireScaling() {}

    public static float scale(float baseDamage, boolean planted, MasteryTier tier,
                              float sunHeight, boolean eclipse) {
        float form = FirePassives.totalDamageMultiplier(planted, tier);
        float solar = FireChiConditions.solarDamageMultiplier(sunHeight, eclipse);
        return baseDamage * form * solar;
    }
}
