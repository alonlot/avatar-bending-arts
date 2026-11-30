package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthEquipmentRules;
import com.avatarbending.item.earth.HookSwordItem;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/** Hook swords hooked together (one in each hand) extend entity reach; server-authoritative,
 *  and the attribute is syncable so the client pick follows. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthWeaponEvents {
    public static final UUID HOOKED_UUID = UUID.fromString("0b7e5c2d-8a4f-4d19-b6e3-7f1a2c9d5e84");

    private EarthWeaponEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        updateHookSwordReach(event.player);
    }

    public static void updateHookSwordReach(Player player) {
        AttributeInstance reach = player.getAttribute(ForgeMod.ENTITY_REACH.get());
        if (reach == null) return;
        double bonus = EarthEquipmentRules.hookSwordReachBonus(
                player.getMainHandItem().getItem() instanceof HookSwordItem,
                player.getOffhandItem().getItem() instanceof HookSwordItem);
        AttributeModifier current = reach.getModifier(HOOKED_UUID);
        if (bonus > 0.0 && current == null) {
            reach.addTransientModifier(new AttributeModifier(HOOKED_UUID, "Hooked hook swords", bonus,
                    AttributeModifier.Operation.ADDITION));
        } else if (bonus <= 0.0 && current != null) {
            reach.removeModifier(HOOKED_UUID);
        }
    }
}
