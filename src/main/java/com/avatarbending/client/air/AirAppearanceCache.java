package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.HeadStyle;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/**
 * What this client knows about every visible player's air appearance (their own included).
 * Bounded: past MAX_ENTRIES it is cleared and refilled by the next StartTracking syncs.
 * Written by the network handler and read by renderers, both on the client main thread.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class AirAppearanceCache {
    public record Appearance(boolean tattooed, HeadStyle headStyle, boolean gliding) {
        public static final Appearance NONE = new Appearance(false, HeadStyle.NONE, false);
    }

    public static final int MAX_ENTRIES = 512;
    private static final Map<Integer, Appearance> BY_ENTITY = new HashMap<>();

    private AirAppearanceCache() {}

    public static void put(int entityId, Appearance appearance) {
        if (BY_ENTITY.size() >= MAX_ENTRIES && !BY_ENTITY.containsKey(entityId)) BY_ENTITY.clear();
        BY_ENTITY.put(entityId, appearance);
    }

    public static Appearance get(int entityId) {
        return BY_ENTITY.getOrDefault(entityId, Appearance.NONE);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        BY_ENTITY.clear();
    }
}
