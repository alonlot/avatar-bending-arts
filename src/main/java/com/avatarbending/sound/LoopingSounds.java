package com.avatarbending.sound;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.sound.Beat;
import com.avatarbending.core.sound.FireCueTable;
import com.avatarbending.core.sound.LoopClock;
import com.avatarbending.core.sound.SoundCue;
import com.avatarbending.core.sound.SoundLayer;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sustained sounds for the fire abilities (Plan 1E Task 12). Minecraft cannot loop a sound the server sends,
 * so a loop here is the cue played at once and then PLAYED AGAIN every {@link LoopClock#period()} ticks (the
 * clip length minus a small overlap) for as long as the move that owns it lasts; when the move ends the loop
 * is stopped with a {@link ClientboundStopSoundPacket} so the sound ends WHEN THE MOVE ENDS, not a few
 * seconds later when the clip runs out.
 *
 * <p>Ownership: a loop belongs to a key ({@link #key(Entity, String)}: the owner's UUID plus a slot name, so
 * two fire streams, or the shield and the sphere, never share a key). An entity-following loop is played
 * ATTACHED to its owner entity ({@link FireCues#playAttached}, which sends {@code ClientboundSoundEntityPacket}),
 * so the client moves the sound with the entity and stops it itself when the entity is removed: a jet's thrust,
 * a disc's hum or a walking player's charge hum stays with its source instead of staying where it started. It
 * ends by itself, on the next tick, when the entity is removed, dead, or no longer in the level (a construct
 * discarded, a player logging out, dying or changing dimension). Every loop has a hard cap
 * ({@link LoopClock#MAX_CAP_TICKS}, 20 s), so a move that forgets to stop one cannot leak it; the number of
 * live loops is bounded ({@link #MAX_ACTIVE}, and {@link #MAX_PER_OWNER} for one owner); a level unload drops
 * its loops and a server stop clears everything (loops hold level and entity references).
 *
 * <p>The stop packet stops EVERY playing instance of that sound event from the {@link SoundSource#PLAYERS}
 * source on the receiving client, so it is sent only for a loop that ends while its owner is still alive
 * (release, cancel, cap, an owner that died or changed dimension, a position loop); when the owner entity is
 * removed the client ends the attached sound itself and nothing is sent. When another live loop of the same
 * cue is near a loop that was stopped with a packet, that loop is re-played at once (and re-timed) instead of
 * falling silent until its next re-emit.
 *
 * <p>Server thread only (ability code, packet handlers and the tick event all run there). The per-tick work
 * allocates nothing: a flat list walked by index, and the packet and cue resolution happen at start and
 * stop, not per tick. Plays go through {@link FireCues}, so the cue table still owns the layers and an
 * unresolvable layer is the usual counted ERROR.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class LoopingSounds {
    private LoopingSounds() {}

    /** The most loops alive at once; a start past this is refused with an error rather than queued. */
    public static final int MAX_ACTIVE = 64;
    /** The most loops one owner entity may have at once (charge, stream, blowtorch, shield: a few), so one owner cannot fill the table. */
    public static final int MAX_PER_OWNER = 6;
    /** A refused start is logged at most once per (cue, owner) per this many server ticks (10 s); every refusal is still counted. */
    static final int REFUSAL_LOG_INTERVAL_TICKS = 200;
    private static final int REFUSAL_MEMORY = 128;
    /** Players within this many blocks of a stopped loop get the stop packet (a sound carries at most 16 x volume). */
    static final double STOP_RANGE = 64.0;

    private static final class Loop {
        final String key;
        final ServerLevel level;
        @Nullable final Entity follow;
        final String cue;
        final LoopClock clock;
        final ResourceLocation[] ids;
        double x, y, z;
        int emitted;
        int attachedEmits;

        Loop(String key, ServerLevel level, @Nullable Entity follow, String cue, LoopClock clock,
             ResourceLocation[] ids, double x, double y, double z) {
            this.key = key;
            this.level = level;
            this.follow = follow;
            this.cue = cue;
            this.clock = clock;
            this.ids = ids;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private static final List<Loop> ACTIVE = new ArrayList<>(MAX_ACTIVE);
    private static int stopped;
    private static int refused;
    private static int refusalLogs;
    private static int unloadSweeps;
    private static int stopBroadcasts;
    /** (cue, owner) -> server tick of the last refusal that was logged; bounded, least recently refused forgotten first. */
    private static final Map<String, Long> REFUSAL_LOGGED = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Long> eldest) {
            return size() > REFUSAL_MEMORY;
        }
    };

    // ------------------------------------------------------------------ keys

    /** The key for {@code owner}'s loop in {@code slot} ({@code "charge"}, {@code "loop"}): its UUID plus the slot. */
    public static String key(Entity owner, String slot) {
        return owner.getStringUUID() + "/" + slot;
    }

    // ------------------------------------------------------------------ start

    /**
     * Plays {@code abilityId}'s {@code beat} cue at {@code owner} and, if that cue is a loop cue, keeps it
     * sounding until {@link #stop(Entity, String)}, the owner's removal or {@code capTicks}. A cue that is not
     * a loop cue is just played once. Silent, without an error, when the ability has no such beat.
     *
     * @return true if a cue was found (and played or started)
     */
    public static boolean startBeat(Entity owner, String slot, String abilityId, Beat beat, int capTicks) {
        if (!(owner.level() instanceof ServerLevel level)) return false;
        var cue = FireCueTable.beatCue(abilityId, beat);
        if (cue.isEmpty()) return false;
        if (!FireCueTable.isLoopCue(cue.get())) {
            FireCues.play(level, owner, cue.get());
            return true;
        }
        return start(key(owner, slot), level, owner, owner.position(), cue.get(), capTicks);
    }

    /**
     * Starts {@code cue} (which must be a loop cue) as a loop under {@code key}, playing it now. An existing
     * loop with the same key is stopped first. With a {@code follow} entity it plays at that entity and ends
     * when it goes; without one it plays at {@code pos} until stopped or capped.
     *
     * @return false (and a counted error) for an unknown or non-loop cue, a full table or a client level
     */
    public static boolean start(String key, ServerLevel level, @Nullable Entity follow, Vec3 pos, String cue, int capTicks) {
        if (!FireCueTable.isLoopCue(cue)) {
            // FireCues.play() is the one place that counts and logs unknown cues; a known one-shot is the caller's mistake.
            if (FireCueTable.cue(cue).isEmpty()) {
                FireCues.play(level, pos, cue); // counted + logged once
            } else {
                AvatarBending.LOGGER.error("LoopingSounds.start(\"{}\"): \"{}\" is not a loop cue", key, cue);
            }
            return false;
        }
        stop(key);
        long now = level.getServer().getTickCount();
        if (ACTIVE.size() >= MAX_ACTIVE) {
            refuse(key, cue, now, "the looping sound table is full (" + MAX_ACTIVE + ")");
            return false;
        }
        if (follow != null && loopsOf(follow) >= MAX_PER_OWNER) {
            refuse(key, cue, now, "its owner already has " + MAX_PER_OWNER + " loops");
            return false;
        }
        SoundCue table = FireCueTable.cue(cue).orElseThrow();
        ResourceLocation[] ids = new ResourceLocation[table.layers().size()];
        for (int i = 0; i < ids.length; i++) {
            ids[i] = SoundLayer.validId(table.layers().get(i).soundId())
                    ? new ResourceLocation(table.layers().get(i).soundId())
                    : new ResourceLocation("minecraft", "empty");
        }
        Loop loop = new Loop(key, level, follow, cue, new LoopClock(now, FireCueTable.loopClipTicks(cue), capTicks),
                ids, pos.x, pos.y, pos.z);
        ACTIVE.add(loop);
        emit(loop);
        return true;
    }

    // ------------------------------------------------------------------ stop

    /** Stops {@code owner}'s loop in {@code slot} (a no-op if none is running). */
    public static void stop(Entity owner, String slot) {
        stop(key(owner, slot));
    }

    /** Stops the loop under {@code key} now: a stop packet to the players near it, then the entry is gone. */
    public static void stop(String key) {
        for (int i = 0; i < ACTIVE.size(); i++) {
            if (ACTIVE.get(i).key.equals(key)) {
                end(i);
                return;
            }
        }
    }

    // ------------------------------------------------------------------ queries (tests and diagnostics)

    public static boolean isActive(String key) {
        return emitCount(key) >= 0;
    }

    public static boolean isActive(Entity owner, String slot) {
        return isActive(key(owner, slot));
    }

    /** How many times the loop under {@code key} has played (the start included), or -1 if it is not running. */
    public static int emitCount(String key) {
        for (int i = 0; i < ACTIVE.size(); i++) {
            if (ACTIVE.get(i).key.equals(key)) return ACTIVE.get(i).emitted;
        }
        return -1;
    }

    public static int activeCount() {
        return ACTIVE.size();
    }

    /** How many of the loop's plays (start and replays) were entity-attached, or -1 if it is not running. */
    public static int attachedEmitCount(String key) {
        for (int i = 0; i < ACTIVE.size(); i++) {
            if (ACTIVE.get(i).key.equals(key)) return ACTIVE.get(i).attachedEmits;
        }
        return -1;
    }

    /** Starts refused since start-up (full table or owner at its bound); every one counts, only some are logged. */
    public static int refusedCount() {
        return refused;
    }

    /** Refusals actually written to the log (rate-limited per cue and owner). */
    public static int refusalLogCount() {
        return refusalLogs;
    }

    /** Loop ends that went the stop-packet route (owner still alive, or a position loop); an owner removal sends none. */
    public static int stopBroadcastCount() {
        return stopBroadcasts;
    }

    /** Server-level unloads handled since start-up (a client-level unload must never be counted: see {@link #onLevelUnload}). */
    public static int unloadSweepCount() {
        return unloadSweeps;
    }

    /** Loops ended since start-up, for any reason (stop, owner gone, cap). */
    public static int stoppedCount() {
        return stopped;
    }

    // ------------------------------------------------------------------ internals

    /** Counts and (rate-limited) logs a start that was refused. */
    private static void refuse(String key, String cue, long now, String why) {
        refused++;
        String slot = cue + "|" + key;
        Long last = REFUSAL_LOGGED.get(slot);
        if (last != null && now - last >= 0 && now - last < REFUSAL_LOG_INTERVAL_TICKS) return;
        REFUSAL_LOGGED.put(slot, now);
        refusalLogs++;
        AvatarBending.LOGGER.error("Looping sound \"{}\" ({}) was dropped: {} (logged at most once per {} s for it)",
                key, cue, why, REFUSAL_LOG_INTERVAL_TICKS / 20);
    }

    private static int loopsOf(Entity owner) {
        int n = 0;
        for (int i = 0; i < ACTIVE.size(); i++) {
            if (ACTIVE.get(i).follow == owner) n++;
        }
        return n;
    }

    /** Moves the loop's remembered point to where its owner entity is now (a no-op for a position loop). */
    private static void refreshPosition(Loop loop) {
        if (loop.follow == null) return;
        Vec3 at = loop.follow.position();
        loop.x = at.x;
        loop.y = at.y + loop.follow.getBbHeight() * 0.5;
        loop.z = at.z;
    }

    /**
     * Plays the loop's cue once more: attached to its owner entity (so the client moves it with the owner), or,
     * for a loop with no owner entity, at its fixed point.
     */
    private static void emit(Loop loop) {
        refreshPosition(loop);
        loop.emitted++;
        if (loop.follow != null && !ownerGone(loop)) {
            loop.attachedEmits++;
            FireCues.playAttached(loop.level, loop.follow, loop.cue, SoundSource.PLAYERS, 1f);
        } else {
            FireCues.play(loop.level, loop.x, loop.y, loop.z, loop.cue, SoundSource.PLAYERS, 1f);
        }
    }

    /**
     * Removes loop {@code index}. A loop whose owner entity is removed needs no packet (the client ends a sound
     * attached to a removed entity itself), so nothing is sent and no neighbouring loop is disturbed; any other
     * loop is silenced for the players near it, and a neighbour of the same cue that the stop also silenced is
     * re-played.
     */
    private static void end(int index) {
        Loop loop = ACTIVE.remove(index);
        stopped++;
        if (loop.follow != null && loop.follow.isRemoved()) return;
        stopBroadcasts++;
        refreshPosition(loop);
        double rangeSq = STOP_RANGE * STOP_RANGE;
        for (ServerPlayer player : loop.level.players()) {
            sendStop(loop, player, rangeSq);
        }
        // A player who changed dimension away from the loop's level is no longer in loop.level.players().
        if (loop.follow instanceof ServerPlayer owner && owner.level() != loop.level && owner.connection != null) {
            for (ResourceLocation id : loop.ids) {
                owner.connection.send(new ClientboundStopSoundPacket(id, SoundSource.PLAYERS));
            }
        }
        // The packet stopped every instance of the sound for those players, including a neighbouring loop of the
        // same cue (two players charging side by side): bring those back now, re-timed.
        long now = loop.level.getServer().getTickCount();
        for (int i = 0; i < ACTIVE.size(); i++) {
            Loop other = ACTIVE.get(i);
            if (other.level == loop.level && other.cue.equals(loop.cue)
                    && dist2(other, loop) <= rangeSq) {
                other.clock.restart(now);
                emit(other);
            }
        }
    }

    private static void sendStop(Loop loop, ServerPlayer player, double rangeSq) {
        if (player.connection == null) return; // a detached test player has no connection
        if (player.distanceToSqr(loop.x, loop.y, loop.z) > rangeSq) return;
        for (ResourceLocation id : loop.ids) {
            player.connection.send(new ClientboundStopSoundPacket(id, SoundSource.PLAYERS));
        }
    }

    private static double dist2(Loop a, Loop b) {
        double dx = a.x - b.x, dy = a.y - b.y, dz = a.z - b.z;
        return dx * dx + dy * dy + dz * dz;
    }

    private static boolean ownerGone(Loop loop) {
        Entity e = loop.follow;
        if (e == null) return false;
        if (e.isRemoved() || e.level() != loop.level) return true;
        return e instanceof LivingEntity living && !living.isAlive();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) return;
        long now = event.getServer().getTickCount();
        for (int i = ACTIVE.size() - 1; i >= 0; i--) {
            if (i >= ACTIVE.size()) continue; // an end() may have restarted/removed neighbours; stay in bounds
            Loop loop = ACTIVE.get(i);
            if (loop.level.getServer() != event.getServer()) continue;
            if (ownerGone(loop)) {
                end(i);
                continue;
            }
            switch (loop.clock.tick(now)) {
                case EXPIRED -> end(i);
                case EMIT -> emit(loop);
                default -> { }
            }
        }
    }

    /**
     * A level going away takes its loops with it (no packets: its players are leaving too). Forge fires this
     * for the CLIENT level too, on the client thread (in singleplayer the integrated server runs on another
     * thread), so anything but a {@link ServerLevel} is ignored before the loop list is touched: the list is
     * server-thread state and a client-thread sweep could throw a ConcurrentModificationException.
     */
    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        unloadSweeps++;
        ACTIVE.removeIf(loop -> loop.level == level);
    }

    /** A stopping server drops every loop: they hold level and entity references. */
    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ACTIVE.removeIf(loop -> loop.level.getServer() == event.getServer());
        REFUSAL_LOGGED.clear();
    }
}
