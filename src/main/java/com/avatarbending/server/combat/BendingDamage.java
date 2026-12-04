package com.avatarbending.server.combat;

import com.avatarbending.core.Element;
import com.avatarbending.core.air.bending.AirDamage;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.water.WaterDamage;
import com.avatarbending.world.earth.EarthDamage;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;

/** Maps the six bending damage types to their element (fight-feel combat core). */
public final class BendingDamage {
    private BendingDamage() {}

    /** The element of a bending damage source, {@link Element#NONE} for anything else. */
    public static Element elementOf(DamageSource source) {
        ResourceKey<DamageType> key = source.typeHolder().unwrapKey().orElse(null);
        if (key == null) return Element.NONE;
        if (key == FireDamage.FIRE_BENDING || key.equals(FireDamage.FIRE_BENDING)) return Element.FIRE;
        if (key.equals(WaterDamage.WATER_BENDING)) return Element.WATER;
        if (key.equals(EarthDamage.EARTH_BENDING) || key.equals(EarthDamage.EARTH_BENDING_PROJECTILE)) return Element.EARTH;
        if (key.equals(AirDamage.AIR_BENDING) || key.equals(AirDamage.AIR_BULLET)) return Element.AIR;
        return Element.NONE;
    }

    public static boolean isBending(DamageSource source) { return elementOf(source) != Element.NONE; }
}
