package com.avatarbending.item.water;

import net.minecraft.world.item.Tier;

/**
 * The bone-headed spear: wooden haft, bone head; the shared Northern and Southern warrior
 * weapon, used for fishing as well as war (water spec 5). Its thrust passes through the wolf
 * shield's notch (see {@link WolfShieldEvents}).
 */
public class BoneSpearItem extends WaterMeleeItem {
    public static final float THRUST_DAMAGE = 5.0f;

    public BoneSpearItem(Tier tier, Properties properties) {
        super(tier, 4.0f, -2.6f, properties);
    }
}
