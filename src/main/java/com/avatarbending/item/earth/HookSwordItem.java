package com.avatarbending.item.earth;

import net.minecraft.world.item.Tier;

/** Jet's hook swords (earth spec 6): three weapons in one; two held together hook end to end
 *  for reach (EarthWeaponEvents). */
public class HookSwordItem extends EarthMeleeWeaponItem {
    public HookSwordItem(Tier tier, float attackDamage, float attackSpeed, Properties properties) {
        super(tier, attackDamage, attackSpeed, 0.0, properties);
    }
}
