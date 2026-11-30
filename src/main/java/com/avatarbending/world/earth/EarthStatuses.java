package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.core.earth.TimedFlags;
import com.avatarbending.network.Net;
import com.avatarbending.network.earth.SEarthStatusPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.PacketDistributor;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Timed earth states per player (Plan 3B Task 13; server thread only): rock shoes and
 * magnetization here, and the later dust-stepping, storm, seismic sense, armours, tunneling,
 * meteor fall and line skating. Re-applying a status restarts it cleanly (its behaviour's
 * {@code end} runs before the new {@code start}). {@link #tick} is driven by
 * {@link EarthStatusTicker} every player tick and runs expiry first, then each active behaviour.
 *
 * <p>Adding a status: the enum constant already exists ({@code EarthStatus}); the ability that
 * applies it calls {@link #register} once from its own block in {@code EarthAbilities.bootstrap}.
 * Nothing here switches over statuses.
 *
 * <p>Every change (apply, clear, expiry, and a change of {@link EarthGravity} grip) is sent to the
 * player and everyone tracking them as one {@link SEarthStatusPacket} (the active mask and the
 * grip), which the client uses for the hanging poses.
 */
public final class EarthStatuses {
    public static final int INDEFINITE = -1;

    private static final Map<UUID, TimedFlags<EarthStatus>> FLAGS = new HashMap<>();
    private static final Map<UUID, EnumMap<EarthStatus, Float>> MAGNITUDES = new HashMap<>();
    private static final EnumMap<EarthStatus, StatusBehaviour> BEHAVIOURS = new EnumMap<>(EarthStatus.class);

    private EarthStatuses() {}

    /** Sets the behaviour of {@code status} (idempotent: a re-bootstrap replaces it). */
    public static void register(EarthStatus status, StatusBehaviour behaviour) {
        BEHAVIOURS.put(status, behaviour);
    }

    /** Starts (or restarts) {@code status} for {@code ticks} ({@link #INDEFINITE}: until cleared). */
    public static void apply(ServerPlayer player, EarthStatus status, int ticks, float magnitude) {
        long now = player.level().getGameTime();
        TimedFlags<EarthStatus> flags = FLAGS.computeIfAbsent(player.getUUID(), k -> new TimedFlags<>(EarthStatus.class));
        if (flags.active(status, now)) behaviour(status).end(player);
        flags.set(status, ticks < 0 ? Long.MAX_VALUE : now + Math.max(1, ticks));
        MAGNITUDES.computeIfAbsent(player.getUUID(), k -> new EnumMap<>(EarthStatus.class)).put(status, magnitude);
        behaviour(status).start(player, magnitude);
        sync(player);
    }

    public static boolean has(Entity entity, EarthStatus status) {
        TimedFlags<EarthStatus> flags = FLAGS.get(entity.getUUID());
        return flags != null && flags.active(status, entity.level().getGameTime());
    }

    public static float magnitude(Entity entity, EarthStatus status) {
        EnumMap<EarthStatus, Float> m = MAGNITUDES.get(entity.getUUID());
        Float v = m == null ? null : m.get(status);
        return v == null ? 0f : v;
    }

    /** The active statuses as a sync mask ({@link EarthStatus#bit()}). */
    public static int mask(Entity entity) {
        TimedFlags<EarthStatus> flags = FLAGS.get(entity.getUUID());
        if (flags == null) return 0;
        int mask = 0;
        for (EarthStatus s : flags.active(entity.level().getGameTime())) mask |= s.bit();
        return mask;
    }

    public static void clear(ServerPlayer player, EarthStatus status) {
        TimedFlags<EarthStatus> flags = FLAGS.get(player.getUUID());
        if (flags != null && flags.clear(status)) {
            behaviour(status).end(player);
            sync(player);
        }
    }

    public static void clearAll(ServerPlayer player) {
        TimedFlags<EarthStatus> flags = FLAGS.remove(player.getUUID());
        MAGNITUDES.remove(player.getUUID());
        if (flags != null) for (EarthStatus s : flags.keys()) behaviour(s).end(player);
        EarthGravity.release(player);
        if (flags != null) sync(player);
    }

    public static void tick(ServerPlayer player) {
        TimedFlags<EarthStatus> flags = FLAGS.get(player.getUUID());
        if (flags == null) return;
        long now = player.level().getGameTime();
        boolean changed = false;
        for (EarthStatus s : flags.expired(now)) {
            flags.clear(s);
            behaviour(s).end(player);
            changed = true;
        }
        for (EarthStatus s : flags.active(now)) behaviour(s).tick(player, magnitude(player, s));
        if (flags.isEmpty()) {
            FLAGS.remove(player.getUUID());
            MAGNITUDES.remove(player.getUUID());
        }
        if (changed) sync(player);
    }

    /** Sends {@code player}'s statuses and grip to the player and everyone tracking them. */
    public static void sync(ServerPlayer player) {
        if (player.connection == null) return;
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), packet(player));
    }

    /** Tells {@code viewer} about {@code player} (a viewer that just started tracking them). */
    static void syncTo(ServerPlayer viewer, ServerPlayer player) {
        if (viewer.connection == null) return;
        Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer), packet(player));
    }

    private static SEarthStatusPacket packet(ServerPlayer player) {
        return new SEarthStatusPacket(player.getId(), mask(player), EarthGravity.grip(player));
    }

    static void reset() {
        FLAGS.clear();
        MAGNITUDES.clear();
        EarthGravity.reset();
    }

    private static StatusBehaviour behaviour(EarthStatus status) {
        return BEHAVIOURS.getOrDefault(status, StatusBehaviour.NONE);
    }
}
