package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthGround;
import com.avatarbending.core.earth.JingMeter;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Transient per-earthbender state: the cached ground sample and the neutral-jing meter (earth
 * spec passives Ground contact, Neutral jing). Its own PlayerTickEvent subscriber, independent of
 * BenderCapability's tick (which Plan 1D is rewriting). Server thread only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthPlayerTracker {
    public static final int WINDOW = 5;
    public static final double THREAT_RADIUS = 16.0;
    public static final int RECENT_ATTACKER_TICKS = 100;
    /** More than this in one tick is a teleport, not movement. */
    public static final double TELEPORT_DISTANCE = 8.0;

    private static final Map<UUID, State> STATES = new HashMap<>();

    private static final class State {
        final JingMeter jing = new JingMeter();
        final ArrayDeque<Vec3> positions = new ArrayDeque<>();
        EarthGround ground;
        ResourceKey<Level> lastDimension;
    }

    private EarthPlayerTracker() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        tickPlayer(player);
    }

    /** One tick of bookkeeping for one player. */
    public static void tickPlayer(ServerPlayer player) {
        if (!EarthGroundSampler.isEarthbender(player)) {
            STATES.remove(player.getUUID());
            return;
        }
        State s = state(player);
        if (!player.isAlive()) {
            // Death ends the wait; the corpse must not carry a stale window into the respawn.
            s.jing.interrupt();
            s.positions.clear();
            s.lastDimension = null;
            return;
        }
        s.ground = EarthGroundSampler.sample(player);

        Vec3 now = player.position();
        // A dimension change or a one-tick jump (teleport) is not walking: restart the window so
        // the displacement does not read as fleeing.
        Vec3 last = s.positions.peekLast();
        if ((s.lastDimension != null && s.lastDimension != player.level().dimension())
                || (last != null && last.distanceToSqr(now) > TELEPORT_DISTANCE * TELEPORT_DISTANCE)) {
            s.positions.clear();
        }
        s.lastDimension = player.level().dimension();
        s.positions.addLast(now);
        while (s.positions.size() > WINDOW + 1) s.positions.removeFirst();
        int span = s.positions.size() - 1;
        if (span == 0) {
            s.jing.tick(false, false);
            return;
        }
        Vec3 oldest = s.positions.peekFirst();
        double dx = (now.x - oldest.x) / span;
        double dy = (now.y - oldest.y) / span;
        double dz = (now.z - oldest.z) / span;

        boolean still = JingMeter.isStill(dx, dy, dz, player.onGround());
        boolean fleeing = false;
        if (!still) {
            LivingEntity threat = nearestThreat(player);
            if (threat != null) {
                fleeing = JingMeter.isFleeing(dx, dz, player.getX() - threat.getX(), player.getZ() - threat.getZ());
            }
        }
        s.jing.tick(still, fleeing);
    }

    public static JingMeter jing(ServerPlayer player) {
        return state(player).jing;
    }

    /** Last per-tick sample, or a fresh one if this player has not been ticked yet. */
    public static EarthGround ground(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        return s != null && s.ground != null ? s.ground : EarthGroundSampler.sample(player);
    }

    /** EarthCastBus listener: a cast is "acting decisively" and ends the wait. */
    static void onEarthCast(ServerPlayer player, String abilityId) {
        State s = STATES.get(player.getUUID());
        if (s != null) s.jing.interrupt();
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        State s = STATES.get(player.getUUID());
        if (s != null) s.jing.interrupt();
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        STATES.clear();
    }

    private static State state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new State());
    }

    /** Nearest living Enemy, mob targeting this player, or recent attacker within 16 blocks. */
    private static LivingEntity nearestThreat(ServerPlayer player) {
        LivingEntity attacker = player.getLastHurtByMob();
        boolean recent = attacker != null
                && player.tickCount - player.getLastHurtByMobTimestamp() <= RECENT_ATTACKER_TICKS;
        AABB box = player.getBoundingBox().inflate(THREAT_RADIUS);
        List<LivingEntity> candidates = player.serverLevel().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != player && e.isAlive()
                        && (e instanceof Enemy
                        || (e instanceof Mob mob && mob.getTarget() == player)
                        || (recent && e == attacker)));
        LivingEntity best = null;
        double bestSq = THREAT_RADIUS * THREAT_RADIUS;
        for (LivingEntity e : candidates) {
            double d = e.distanceToSqr(player);
            if (d <= bestSq) {
                bestSq = d;
                best = e;
            }
        }
        return best;
    }
}
