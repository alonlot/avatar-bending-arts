package com.avatarbending.world.earth;

import com.avatarbending.registry.EarthItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

/**
 * Earth armour effects (earth spec 5). Plan 3D Task 3 adds the helmet fire shield and the Kyoshi
 * counter here; the Si Wong sandbender headgear check is live now because Plan 3B's Dust Cloud
 * reads it.
 */
public final class EarthArmorEffects {
    private EarthArmorEffects() {}

    /** Si Wong sandbender head wraps and goggles give immunity to sandstorm blindness (earth
     *  spec 5): true when the player wears the sandbender helmet in the head slot. A player only,
     *  so a mob is never immune. */
    public static boolean immuneToDustBlind(Player player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).is(EarthItems.SI_WONG_SANDBENDER_HELMET.get());
    }
}
