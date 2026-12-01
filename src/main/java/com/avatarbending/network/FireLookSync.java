package com.avatarbending.network;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps observers told about each player's public fire look ({@link SFireLookPacket}): broadcast
 * to the player and everyone tracking them when it CHANGES (checked on every bender sync, which
 * runs whenever the state changes, e.g. {@code /bending bluefire}), and sent directly to a player
 * who starts tracking someone. Keyed by entity id, so a respawn or dimension change (a new
 * entity) sends it again. Server side only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class FireLookSync {

    private static final Map<Integer, Boolean> LAST_SENT = new ConcurrentHashMap<>();

    private FireLookSync() {}

    private static boolean blueOf(ServerPlayer player) {
        return BenderData.of(player).resolve().map(d -> d.state().isBlueFireEnabled()).orElse(false);
    }

    /** Called with every bender sync: broadcasts the look only when it changed for this entity. */
    public static void onSync(ServerPlayer player) {
        boolean blue = blueOf(player);
        Boolean before = LAST_SENT.put(player.getId(), blue);
        if (before != null && before == blue) return;
        if (before == null && !blue) return; // observers default to orange: nothing to say
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new SFireLookPacket(player.getId(), blue));
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getTarget() instanceof ServerPlayer target)) return;
        if (!(event.getEntity() instanceof ServerPlayer watcher)) return;
        if (!blueOf(target)) return;
        Net.sendToClient(watcher, new SFireLookPacket(target.getId(), true));
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_SENT.remove(event.getEntity().getId());
    }
}
