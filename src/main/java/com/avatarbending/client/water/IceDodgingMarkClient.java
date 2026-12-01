package com.avatarbending.client.water;

import com.avatarbending.AvatarBending;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/** Client-only: which entity wears which ice-dodging mark, as told by the server. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class IceDodgingMarkClient {
    private static final Map<Integer, String> MARKS = new HashMap<>();

    private IceDodgingMarkClient() {}

    public static void set(int entityId, String mark) {
        if (mark == null || mark.isEmpty()) MARKS.remove(entityId);
        else MARKS.put(entityId, mark);
    }

    public static String get(int entityId) {
        return MARKS.getOrDefault(entityId, "");
    }

    public static void clear() {
        MARKS.clear();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }
}
