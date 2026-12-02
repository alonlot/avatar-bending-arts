package com.avatarbending.culture.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.WornGear;
import com.avatarbending.item.water.WaterSkinItem;
import com.avatarbending.network.Net;
import com.avatarbending.network.water.SWornGearPacket;
import com.avatarbending.registry.WaterItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Tells clients which Water Tribe gear a player visibly wears (water skin at the hip, betrothal
 * necklace and armband) so the render layer can draw it on other players too. Rules: {@link WornGear}.
 * Re-checked twice a second and sent only when the mask changes.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class WornGearSync {
    private static final Map<UUID, Integer> SENT = new HashMap<>();

    private WornGearSync() {}

    /** The mask for what {@code player} carries right now. */
    public static int compute(Player player) {
        Inventory inv = player.getInventory();
        boolean skin = false;
        boolean water = false;
        boolean necklace = false;
        boolean armband = false;
        for (int i = 0; i <= inv.items.size(); i++) {
            boolean offhand = i == inv.items.size();
            int slot = offhand ? WornGear.OFFHAND_SLOT : i;
            ItemStack stack = offhand ? inv.offhand.get(0) : inv.items.get(i);
            if (stack.isEmpty()) continue;
            if (WornGear.isSkinCarrySlot(slot) && stack.getItem() == WaterItems.WATER_SKIN.get()) {
                skin = true;
                water |= WaterSkinItem.charges(stack) > 0;
            }
            if (WornGear.isPendantSlot(slot)) {
                necklace |= stack.getItem() == WaterItems.BETROTHAL_NECKLACE.get();
                armband |= stack.getItem() == WaterItems.BETROTHAL_ARMBAND.get();
            }
        }
        return WornGear.skinBits(skin, water)
                | (necklace ? WornGear.NECKLACE : 0) | (armband ? WornGear.ARMBAND : 0);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 10 != 0) return;
        int mask = compute(player);
        Integer before = SENT.put(player.getUUID(), mask);
        if (before == null || before != mask) {
            Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                    new SWornGearPacket(player.getId(), mask));
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer) {
            int mask = SENT.getOrDefault(target.getUUID(), 0);
            if (mask != 0) Net.sendToClient(viewer, new SWornGearPacket(target.getId(), mask));
        }
    }

    /** A new player entity (login, respawn, dimension change) has a new id: forget what was sent. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }
}
