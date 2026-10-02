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
import java.util.List;

/**
 * Sustained sounds for the fire abilities (Plan 1E Task 12). Minecraft cannot loop a sound the server sends,
 * so a loop here is the cue played at once and then PLAYED AGAIN every {@link LoopClock#period()} ticks (the
 * clip length minus a small overlap) for as long as the move that owns it lasts; when the move ends the loop
 * is stopped with a {@link ClientboundStopSoundPacket} so the sound ends WHEN THE MOVE ENDS, not a few
 * seconds later when the clip runs out.
 *
 * <p>Ownership: a loop belongs to a key ({@link #key(Entity, String)}: the owner's UUID plus a slot name, so
 * two fire streams, or the shield and the sphere, never share a key). An entity-following loop plays at the
 * entity's current position and ends by itself, on the next tick, when the entity is removed, dead, or no
 * longer in the level (a construct discarded, a player logging out, dying or changing dimension). Every
 * loop has a hard cap ({@link LoopClock#MAX_CAP_TICKS}, 20 s), so a move that forgets to stop one cannot leak
 * it; the number of live loops is bounded ({@link #MAX_ACTIVE}); a level unload drops its loops and a server
 * stop clears everything (loops hold level and entity references).
 *
 * <p>The stop packet stops EVERY playing instance of that sound event from the {@link SoundSource#PLAYERS}
 * source on the receiving client, so when another live loop of the same cue is near the one that ended, that
 * loop is re-played at once (and re-timed) instead of falling silent until its next re-emit.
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
        if (ACTIVE.size() >= MAX_ACTIVE) {
            AvatarBending.LOGGER.error("Looping sound table is full ({}): loop \"{}\" was dropped", MAX_ACTIVE, key);
            return false;
        }
        SoundCue table = FireCueTable.cue(cue).orElseThrow();
        ResourceLocation[] ids = new ResourceLocation[table.layers().size()];
        for (int i = 0; i < ids.length; i++) {
            ids[i] = SoundLayer.validId(table.layers().get(i).soundId())
                    ? new ResourceLocation(table.layers().get(i).soundId())
                    : new ResourceLocation("minecraft", "empty");
        }
        long now = level.getServer().getTickCount();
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

    /** Loops ended since start-up, for any reason (stop, owner gone, cap). */
    public static int stoppedCount() {
        return stopped;
    }

    // ------------------------------------------------------------------ internals

    /** Plays the loop's cue once more where its owner is now. */
    private static void emit(Loop loop) {
        if (loop.follow != null) {
            Vec3 at = loop.follow.position();
            loop.x = at.x;
            loop.y = at.y + loop.follow.getBbHeight() * 0.5;
            loop.z = at.z;
        }
        loop.emitted++;
        FireCues.play(loop.level, loop.x, loop.y, loop.z, loop.cue, SoundSource.PLAYERS, 1f);
    }

    /** Removes loop {@code index} and silences it for the players near it; re-plays any neighbour it also silenced. */
    private static void end(int index) {
        Loop loop = ACTIVE.remove(index);
        stopped++;
        double rangeSq = STOP_RANGE * STOP_RANGE;
        for (ServerPlayer player : loop.level.players()) {
            if (player.connection == null) continue; // a detached test player has no connection
            if (player.distanceToSqr(loop.x, loop.y, loop.z) > rangeSq) continue;
            for (ResourceLocation id : loop.ids) {
                player.connection.send(new ClientboundStopSoundPacket(id, SoundSource.PLAYERS));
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

    /** A level going away takes its loops with it (no packets: its players are leaving too). */
    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        ACTIVE.removeIf(loop -> loop.level == event.getLevel());
    }

    /** A stopping server drops every loop: they hold level and entity references. */
    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ACTIVE.removeIf(loop -> loop.level.getServer() == event.getServer());
    }
}
