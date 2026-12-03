package com.avatarbending.server.combat.timing;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.combat.timing.AttackTiming;
import com.avatarbending.core.combat.timing.AttackTimingTable;
import com.avatarbending.core.combat.timing.CastBuffer;
import com.avatarbending.network.CUseAbilityPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Server glue of the cast lock and input buffer (fight-feel spec 1.1): one pure
 * {@link CastBuffer} per player who has a gated cast in flight. {@code CUseAbilityPacket.release} asks it on every
 * player press and tells it when a cast fired; a tick handler fires a queued press on its cancel tick through
 * {@link CUseAbilityPacket#perform}. Abilities with no gated table entry never touch it. Cleared on death,
 * logout, dimension change and server stop.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class CastGate {
    private CastGate() {}

    /** What a queued press carries: the ability and the charge measured on the press tick. */
    public record Queued(String abilityId, float charge) {}

    /** A player's buffer and the player object it fires for (kept so detached test players work too). */
    private static final class Slot {
        ServerPlayer player;
        final CastBuffer<Queued> buffer = new CastBuffer<>();
        Slot(ServerPlayer player) { this.player = player; }
    }

    private static final Map<UUID, Slot> BUFFERS = new HashMap<>();

    private static Slot slot(ServerPlayer player) {
        Slot s = BUFFERS.computeIfAbsent(player.getUUID(), k -> new Slot(player));
        s.player = player;
        return s;
    }

    /** The gate's verdict on a player press of {@code abilityId} with the charge measured now. */
    public static synchronized CastBuffer.Result onPress(ServerPlayer player, String abilityId, float charge) {
        if (AttackTimingTable.gatedFor(abilityId).isEmpty()) return CastBuffer.Result.FIRE;
        return slot(player).buffer.press(player.server.getTickCount(), new Queued(abilityId, charge));
    }

    /** A cast of {@code abilityId} fired: lock the caster until its cancel point (gated abilities only). */
    public static synchronized void onFired(ServerPlayer player, String abilityId) {
        AttackTiming timing = AttackTimingTable.gatedFor(abilityId).orElse(null);
        if (timing == null) return;
        slot(player).buffer.fired(player.server.getTickCount(), timing);
    }

    /** Drops the lock and the queue of one player. */
    public static synchronized void clear(UUID player) {
        BUFFERS.remove(player);
    }

    public static synchronized void clearAll() {
        BUFFERS.clear();
    }

    /** Whether the player is committed to a gated cast right now (GameTests, diagnostics). */
    public static synchronized boolean locked(ServerPlayer player) {
        Slot s = BUFFERS.get(player.getUUID());
        return s != null && s.buffer.locked(player.server.getTickCount());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        long tick = event.getServer().getTickCount();
        record Due(ServerPlayer player, Queued queued) {}
        List<Due> due = new ArrayList<>();
        synchronized (CastGate.class) {
            for (Iterator<Slot> it = BUFFERS.values().iterator(); it.hasNext(); ) {
                Slot s = it.next();
                Queued q = s.buffer.pollDue(tick);
                if (q != null) due.add(new Due(s.player, q));
                else if (s.buffer.idle(tick)) it.remove();
            }
        }
        for (Due d : due) {
            if (!d.player().isAlive()) continue;
            CUseAbilityPacket.perform(d.player(), d.queued().abilityId(), d.queued().charge(), d.queued().charge());
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) clear(p.getUUID());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        clear(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        clear(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        clearAll();
    }
}
