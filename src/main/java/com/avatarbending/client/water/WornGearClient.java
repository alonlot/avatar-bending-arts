package com.avatarbending.client.water;

import com.avatarbending.AvatarBending;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/** Client-only: which entity visibly wears which Water Tribe gear ({@code WornGear} bits), as told by the server. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class WornGearClient {
    private static final Map<Integer, Integer> MASKS = new HashMap<>();

    private WornGearClient() {}

    public static void set(int entityId, int mask) {
        if (mask == 0) MASKS.remove(entityId);
        else MASKS.put(entityId, mask);
    }

    public static int get(int entityId) {
        return MASKS.getOrDefault(entityId, 0);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        MASKS.clear();
    }
}
