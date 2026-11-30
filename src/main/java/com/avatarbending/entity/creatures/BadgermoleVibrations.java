package com.avatarbending.entity.creatures;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.creatures.BadgermoleLesson;
import com.avatarbending.core.creatures.BadgermoleRules;
import com.avatarbending.network.AnimationSync;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.VanillaGameEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.NoteBlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What the blind badgermoles feel through the ground (creatures spec 3.3): a server-side tracker of
 * every player's footsteps, jumps and casts, each player's neutral-jing lesson, and the music that
 * pacifies them.
 *
 * <p>Real players are observed every tick ({@link TickEvent.PlayerTickEvent}). Casting is read from
 * the player's VFX emission counter ({@link AnimationSync#vfxEmissions}), so no shared cast path
 * needed a hook. GameTest players are not ticked by the server, so tests call {@link #observe}
 * themselves. Music: a note block played ({@link NoteBlockEvent.Play}), and the vanilla game events
 * of a jukebox starting, a note block and an instrument (goat horn) ({@link VanillaGameEvent});
 * badgermoles also re-check for a jukebox that is still playing.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class BadgermoleVibrations {
    /** Ticks without an observation after which a listener is considered gone. */
    static final int STALE_TICKS = 40;
    private static final long NEVER = -1_000_000L;

    /** One player as the ground carries them. */
    public static final class Listener {
        private final WeakReference<Player> player;
        private Vec3 lastPos;
        private long lastSeen;
        private long lastMove = NEVER, lastJump = NEVER, lastCast = NEVER;
        private int vfx;
        private boolean crouching;
        private final BadgermoleLesson lesson = new BadgermoleLesson();

        Listener(Player player) {
            this.player = new WeakReference<>(player);
            this.lastPos = player.position();
            if (player instanceof ServerPlayer sp) this.vfx = AnimationSync.vfxEmissions(sp);
        }

        @Nullable public Player player() { return player.get(); }

        public BadgermoleLesson lesson() { return lesson; }

        public long ticksSinceMove(long now) { return now - lastMove; }

        /** Not moving, jumping or bending lately: standing still. */
        public boolean still(long now) {
            return now - lastMove > BadgermoleRules.MOVE_MEMORY && now - lastJump > BadgermoleRules.JUMP_MEMORY
                    && now - lastCast > BadgermoleRules.CAST_MEMORY;
        }

        public boolean heardFrom(Vec3 pos, long now) {
            Player p = player.get();
            if (p == null) return false;
            return BadgermoleRules.isHeard(p.position().distanceTo(pos), crouching, now - lastMove,
                    now - lastJump, now - lastCast);
        }
    }

    private static final Map<UUID, Listener> LISTENERS = new HashMap<>();

    private BadgermoleVibrations() {}

    private static Listener entry(Player player) {
        Listener l = LISTENERS.get(player.getUUID());
        if (l == null || l.player() != player) {
            l = new Listener(player);
            LISTENERS.put(player.getUUID(), l);
        }
        return l;
    }

    /** Records one tick of {@code player}: did they move, crouch, bend? Server side. */
    public static Listener observe(Player player) {
        Listener l = entry(player);
        long now = player.level().getGameTime();
        Vec3 pos = player.position();
        double dx = pos.x - l.lastPos.x, dz = pos.z - l.lastPos.z;
        if (dx * dx + dz * dz > 0.0004) noteMove(l, now);
        l.lastPos = pos;
        l.crouching = player.isCrouching() || player.isShiftKeyDown();
        if (player instanceof ServerPlayer sp) {
            int v = AnimationSync.vfxEmissions(sp);
            if (v != l.vfx) noteCast(l, now);
            l.vfx = v;
        }
        l.lastSeen = now;
        return l;
    }

    private static void noteMove(Listener l, long now) {
        l.lastMove = now;
        l.lesson.reset();
    }

    private static void noteCast(Listener l, long now) {
        l.lastCast = now;
        l.lesson.reset();
    }

    /** The player bent (also read from the VFX counter; this is the direct seam). */
    public static void noteCast(Player player) {
        noteCast(entry(player), player.level().getGameTime());
    }

    public static void noteJump(Player player) {
        Listener l = entry(player);
        l.lastJump = player.level().getGameTime();
        l.lesson.reset();
    }

    /** The player attacked a badgermole: their lesson fails. */
    public static void failLesson(Player player) {
        entry(player).lesson.fail(player.level().getGameTime());
    }

    /** The player's lesson (created on first use). */
    public static BadgermoleLesson lesson(Player player) {
        return entry(player).lesson;
    }

    /** Live listeners in {@code level} within {@code range} of {@code pos}. */
    public static List<Listener> near(Level level, Vec3 pos, double range) {
        long now = level.getGameTime();
        List<Listener> out = new ArrayList<>();
        LISTENERS.values().removeIf(l -> {
            Player p = l.player();
            return p == null || p.isRemoved();
        });
        for (Listener l : LISTENERS.values()) {
            Player p = l.player();
            if (p == null || p.level() != level || !p.isAlive() || p.isSpectator()) continue;
            if (now - l.lastSeen > STALE_TICKS) continue;
            if (p.position().distanceToSqr(pos) > range * range) continue;
            out.add(l);
        }
        return out;
    }

    /** Pacifies every badgermole within {@link BadgermoleRules#MUSIC_RANGE} of {@code pos}; returns how many. */
    public static int pacifyAround(ServerLevel level, Vec3 pos) {
        double r = BadgermoleRules.MUSIC_RANGE;
        List<BadgermoleEntity> found = level.getEntitiesOfClass(BadgermoleEntity.class, new AABB(pos, pos).inflate(r),
                b -> b.isAlive() && b.position().distanceToSqr(pos) <= r * r);
        for (BadgermoleEntity b : found) b.pacify();
        return found.size();
    }

    // ------------------------------------------------------------------ Forge events

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.player.level().isClientSide) observe(event.player);
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof Player p && !p.level().isClientSide) noteJump(p);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LISTENERS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onNoteBlock(NoteBlockEvent.Play event) {
        if (event.getLevel() instanceof ServerLevel level) pacifyAround(level, event.getPos().getCenter());
    }

    @SubscribeEvent
    public static void onGameEvent(VanillaGameEvent event) {
        GameEvent e = event.getVanillaEvent();
        if (e != GameEvent.JUKEBOX_PLAY && e != GameEvent.NOTE_BLOCK_PLAY && e != GameEvent.INSTRUMENT_PLAY) return;
        if (event.getLevel() instanceof ServerLevel level) pacifyAround(level, event.getEventPosition());
    }
}
