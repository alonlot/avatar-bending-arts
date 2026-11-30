package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.core.earth.MetalArmorRule;
import com.avatarbending.registry.EarthItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;

import java.util.UUID;

/**
 * Metal armor (earth spec #13 shift): armor and knockback resistance from the ingots the bender
 * carries (they are the armor; not consumed, ruling P-24). Re-counted every 20 ticks; ends with no metal left.
 */
public final class MetalArmorBehaviour implements StatusBehaviour {
    static final UUID ARMOR_ID = UUID.fromString("3f6a1c52-1b7e-4b8e-9a41-6d0c2e7f9a11");
    static final UUID KNOCKBACK_ID = UUID.fromString("3f6a1c52-1b7e-4b8e-9a41-6d0c2e7f9a12");

    public static int carriedPoints(ServerPlayer player) {
        return MetalArmorRule.points(Metal.count(player, Items.IRON_INGOT), Metal.count(player, EarthItems.METEORITE_INGOT.get()));
    }

    @Override
    public void start(ServerPlayer player, float magnitude) {
        apply(player, Math.round(magnitude));
        MetalbendingVfx.armorForms(player);
    }

    @Override
    public void tick(ServerPlayer player, float magnitude) {
        if (player.tickCount % 10 == 0) MetalbendingVfx.armorGleam(player);
        if (player.tickCount % 20 != 0) return;
        int points = carriedPoints(player);
        if (points <= 0) {
            EarthStatuses.clear(player, EarthStatus.METAL_ARMOR);
            return;
        }
        apply(player, points);
    }

    @Override
    public void end(ServerPlayer player) {
        remove(player);
    }

    private static void apply(ServerPlayer player, int points) {
        remove(player);
        AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
        if (armor != null) {
            armor.addTransientModifier(new AttributeModifier(ARMOR_ID, "avatarbending metal armor", points,
                    AttributeModifier.Operation.ADDITION));
        }
        AttributeInstance kb = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kb != null) {
            kb.addTransientModifier(new AttributeModifier(KNOCKBACK_ID, "avatarbending metal armor",
                    MetalArmorRule.knockbackResistance(points), AttributeModifier.Operation.ADDITION));
        }
    }

    private static void remove(ServerPlayer player) {
        AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
        if (armor != null) armor.removeModifier(ARMOR_ID);
        AttributeInstance kb = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kb != null) kb.removeModifier(KNOCKBACK_ID);
    }
}
