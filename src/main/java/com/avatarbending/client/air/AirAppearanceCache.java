package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.HeadStyle;
import net.minecraft.client.player.RemotePlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * What this client knows about every visible player's air appearance (their own included).
 * <ul>
 *   <li>An entry is dropped when that (remote) player leaves the client level, i.e. when the
 *       server stops tracking it; the server's StartTracking sync refills it when it comes back.
 *       The local player's own entry is kept: it is re-sent on join, respawn and dimension change.</li>
 *   <li>Everything is forgotten on LoggingIn and LoggingOut, so nothing leaks between worlds.</li>
 *   <li>Bounded at MAX_ENTRIES as a last resort: past it only the least recently used entry is
 *       evicted, never the whole cache.</li>
 * </ul>
 * Written by the network handler and read by renderers, both on the client main thread.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class AirAppearanceCache {
    public record Appearance(boolean tattooed, HeadStyle headStyle, boolean gliding) {
        public static final Appearance NONE = new Appearance(false, HeadStyle.NONE, false);
    }

    public static final int MAX_ENTRIES = 512;
    /** Access-ordered, so the eldest entry is the least recently rendered or synced. */
    private static final Map<Integer, Appearance> BY_ENTITY = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, Appearance> eldest) {
            return size() > MAX_ENTRIES;
        }
    };

    private AirAppearanceCache() {}

    public static void put(int entityId, Appearance appearance) {
        BY_ENTITY.put(entityId, appearance);
    }

    public static Appearance get(int entityId) {
        return BY_ENTITY.getOrDefault(entityId, Appearance.NONE);
    }

    public static void remove(int entityId) {
        BY_ENTITY.remove(entityId);
    }

    public static void clear() {
        BY_ENTITY.clear();
    }

    public static int size() {
        return BY_ENTITY.size();
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof RemotePlayer player) {
            remove(player.getId());
        }
    }

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        clear();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }
}
