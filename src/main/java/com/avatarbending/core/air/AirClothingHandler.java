package com.avatarbending.core.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.item.air.AirClothingItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

/** Applies clothing set bonuses to airbenders (Air spec section 6). */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AirClothingHandler {
    public static final UUID SPEED_MODIFIER_ID = UUID.fromString("5b0a3d2e-3c1f-4d8e-9a57-1f0c7a2e4b01");
    private static final EquipmentSlot[] ARMOR_SLOTS =
            {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private AirClothingHandler() {}

    public static Map<AirClothing.Garment, Integer> worn(LivingEntity entity) {
        Map<AirClothing.Garment, Integer> counts = new EnumMap<>(AirClothing.Garment.class);
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (entity.getItemBySlot(slot).getItem() instanceof AirClothingItem piece) {
                counts.merge(piece.garment(), 1, Integer::sum);
            }
        }
        return counts;
    }

    /** Bonuses only reach airbenders. Safe on both sides (the owner's BenderData is synced). */
    public static AirClothing.Bonus bonusFor(Player player) {
        if (!AirBenders.isAirBender(player)) return AirClothing.Bonus.NONE;
        return AirClothing.combine(worn(player));
    }

    public static void refresh(Player player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        speed.removeModifier(SPEED_MODIFIER_ID);
        float bonus = bonusFor(player).speed();
        if (bonus > 0f) {
            speed.addTransientModifier(new AttributeModifier(SPEED_MODIFIER_ID,
                    "Air Nomad clothing", bonus, AttributeModifier.Operation.MULTIPLY_BASE));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        if (event.player.tickCount % 20 == 0) refresh(event.player);
    }

    /** Runs on both sides: the owning client applies its own jump, the server mirrors it. */
    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        float jump = bonusFor(player).jumpBoost();
        if (jump > 0f) player.setDeltaMovement(player.getDeltaMovement().add(0, jump, 0));
    }
}
