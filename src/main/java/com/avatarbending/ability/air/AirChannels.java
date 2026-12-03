package com.avatarbending.ability.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.core.Element;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.ChannelLoop;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.core.air.bending.ChannelRules.EndReason;
import com.avatarbending.core.air.bending.LapCounter;
import com.avatarbending.core.air.bending.ReleaseGuards;
import com.avatarbending.core.sound.SoundCue;
import com.avatarbending.core.sound.SoundLayer;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.sound.AirCues;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The server runtime of air channels (ruling R4B-CHANNEL), plus two observations of the hold that
 * the engine does not expose as hooks: the WINDUP cue when a new air charge is stamped, and
 * Concussive Wake's laps (R4B-LAPS). Server thread only. {@link #tickPlayer} is the whole per-tick
 * rule: the PlayerTickEvent listener and the GameTests both call it (plan deviation 16).
 *
 * <p><b>Input.</b> The client sends {@code CBeginChargePacket} for the EQUIPPED family root on BEND
 * key-down (even on cooldown) and {@code CUseAbilityPacket} on key-up; the server casts only on
 * key-up. A channel starts in its technique's body (the release) and ends on: its length, chi out
 * (never in creative, drift E8), a new BEND press of the same family (seen as a fresh charge stamp;
 * not Wind Run), a fresh sneak press (movement slot), switching the equipped ability, death,
 * logout, dimension change or leaving the air element. A re-press end guards the family
 * ({@link ReleaseGuards}): the AIR cast gate ({@link AirCastGuard}) refuses the release of that same
 * press silently, in creative too (drift E7). When the press and its release reach the server in
 * one tick, before the tick rule saw the press, the gate itself ends the channel ({@link #refuseRelease}).
 * Outside creative the family also gets a {@link #RELEASE_GUARD_TICKS} cooldown, so the hint panel
 * shows it.
 *
 * <p><b>Sound.</b> Every channel plays its LOOP cue ({@link AirLinks#cueFor}, beat LOOP: the
 * variant's own row, else its family's, else the vanilla stand-in) attached to the bender, re-plays
 * it every {@link ChannelLoop#period} ticks and stops it (a stop packet to the players near it) the
 * moment the channel ends, for whatever reason.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AirChannels {
    /** After a re-press ends a channel, the family cannot recast this long - covers that press's release. */
    public static final int RELEASE_GUARD_TICKS = ChargeClock.MAX_CHARGE_TICKS + 20;
    public static final String LAP_FAMILY = "avatarbending:concussive_wake";
    /** Players this close to an ending channel get its loop's stop packet (a sound carries at most 16 x volume). */
    static final double STOP_RANGE = 64.0;

    private static final Map<UUID, EnumMap<AirChannel.Slot, Running>> RUNNING = new HashMap<>();
    private static final Map<UUID, Integer> LAST_STAMP = new HashMap<>();
    private static final Map<UUID, LapCounter> LAPS = new HashMap<>();
    private static final Map<UUID, ReleaseGuards> GUARDS = new HashMap<>();

    private static final class Running {
        final AirChannel channel;
        final String familyId;
        final String abilityId;
        final String equippedAtStart;
        final int startTick;
        final int maxTicks;
        final float drain;
        int age;
        boolean sneakReleased;
        // The LOOP cue.
        SoundCue loop;
        int loopPeriod;
        int loopStartAge;
        @Nullable ServerLevel loopLevel;
        Vec3 loopAt = Vec3.ZERO;

        Running(AirChannel channel, String familyId, String abilityId, String equippedAtStart, int startTick,
                int maxTicks, float drain) {
            this.channel = channel;
            this.familyId = familyId;
            this.abilityId = abilityId;
            this.equippedAtStart = equippedAtStart;
            this.startTick = startTick;
            this.maxTicks = maxTicks;
            this.drain = drain;
        }
    }

    private AirChannels() {}

    /** {@link #start(ServerPlayer, BenderState, String, String, AirChannel, int, float)} for the family root itself. */
    public static void start(ServerPlayer player, BenderState state, String familyId, AirChannel channel,
                             int maxTicks, float drainPerTick) {
        start(player, state, familyId, familyId, channel, maxTicks, drainPerTick);
    }

    /**
     * Starts {@code channel} for {@code player}, ending whatever ran in its slot (REPLACED).
     *
     * @param abilityId the id being cast (a variant picks its own LOOP cue row)
     */
    public static void start(ServerPlayer player, BenderState state, String familyId, String abilityId,
                             AirChannel channel, int maxTicks, float drainPerTick) {
        stop(player, state, channel.slot(), EndReason.REPLACED);
        Running r = new Running(channel, familyId, abilityId, state.getEquipped(), player.server.getTickCount(),
                Math.max(1, maxTicks), Float.isFinite(drainPerTick) ? Math.max(0f, drainPerTick) : 0f);
        r.sneakReleased = !player.isShiftKeyDown();
        RUNNING.computeIfAbsent(player.getUUID(), k -> new EnumMap<>(AirChannel.Slot.class)).put(channel.slot(), r);
        channel.start(player);
        startLoop(player, r);
    }

    public static <T extends AirChannel> Optional<T> find(ServerPlayer player, Class<T> type) {
        EnumMap<AirChannel.Slot, Running> mine = RUNNING.get(player.getUUID());
        if (mine == null) return Optional.empty();
        for (Running r : mine.values()) if (type.isInstance(r.channel)) return Optional.of(type.cast(r.channel));
        return Optional.empty();
    }

    public static boolean isRunning(ServerPlayer player, AirChannel.Slot slot) {
        EnumMap<AirChannel.Slot, Running> mine = RUNNING.get(player.getUUID());
        return mine != null && mine.containsKey(slot);
    }

    /** True while one of {@code player}'s channels belongs to {@code familyId}. */
    public static boolean isRunning(ServerPlayer player, String familyId) {
        return runningOf(player, familyId) != null;
    }

    public static boolean stop(ServerPlayer player, @Nullable BenderState state, AirChannel.Slot slot, EndReason why) {
        EnumMap<AirChannel.Slot, Running> mine = RUNNING.get(player.getUUID());
        Running r = mine == null ? null : mine.get(slot);
        if (r == null) return false;
        end(player, state, slot, r, why);
        return true;
    }

    public static void stopAll(ServerPlayer player, @Nullable BenderState state, EndReason why) {
        for (AirChannel.Slot slot : AirChannel.Slot.values()) stop(player, state, slot, why);
    }

    /** Laps walked during the concussive-wake hold being released now; resets the count. */
    public static int consumeLaps(ServerPlayer player) {
        LapCounter c = LAPS.remove(player.getUUID());
        return c == null ? 0 : c.laps();
    }

    /**
     * True while {@code family}'s re-press release guard is up for {@code player} (R4B-CHANNEL,
     * drift E7): the release that follows the re-press which ENDED the channel must not restart it.
     * A query: nothing changes.
     */
    public static boolean releaseGuarded(ServerPlayer player, String family) {
        ReleaseGuards g = GUARDS.get(player.getUUID());
        return g != null && g.active(family, player.server.getTickCount());
    }

    /**
     * The AIR cast gate's rule ({@link AirCastGuard}): true when this cast attempt of {@code family} is
     * the release of a re-press and must be refused silently. Either the guard is up (consumed here:
     * exactly one release is refused), or the family's channel is still running because the press
     * and its release reached the server in the same tick - then the press ends it here.
     */
    public static boolean refuseRelease(ServerPlayer player, @Nullable BenderState state, String family) {
        int now = player.server.getTickCount();
        ReleaseGuards g = GUARDS.get(player.getUUID());
        if (g != null && g.consume(family, now)) return true;
        Running r = runningOf(player, family);
        if (r == null || !r.channel.endsOnRepress()) return false;
        end(player, state, r.channel.slot(), r, EndReason.REPRESSED);
        g = GUARDS.get(player.getUUID());
        if (g != null) g.consume(family, now);
        return true;
    }

    /** The whole per-tick rule (listener and GameTests). */
    public static void tickPlayer(ServerPlayer player, BenderState state) {
        observeCharge(player, state);
        UUID id = player.getUUID();
        holdGuards(player, state);
        if (!state.bends(Element.AIR)) {
            if (RUNNING.containsKey(id) || AirMotion.hasAnyFloat(player)) {
                stopAll(player, state, EndReason.NOT_AIR);
                AirMotion.forget(player);
            }
            AirFlight.forget(player);
            AirLeap.forget(player);
            return;
        }
        AirFlight.tick(player);
        AirLeap.tick(player);
        EnumMap<AirChannel.Slot, Running> mine = RUNNING.get(id);
        if (mine == null) return;
        boolean creative = player.getAbilities().instabuild;
        for (AirChannel.Slot slot : AirChannel.Slot.values()) {
            Running r = mine.get(slot);
            if (r == null) continue;
            r.age++;
            boolean sneaking = player.isShiftKeyDown();
            boolean sneakEdge = slot == AirChannel.Slot.MOVEMENT && r.sneakReleased && sneaking;
            if (!sneaking) r.sneakReleased = true;
            float drain = ChannelRules.drainFor(r.drain, creative, state.avatar().inAvatarState());
            EndReason why = ChannelRules.check(player.isAlive(), r.age, r.maxTicks, drain, state.chi().get(),
                    r.channel.endsOnRepress() && repressed(state, r), sneakEdge,
                    !r.equippedAtStart.equals(state.getEquipped()));
            if (why == EndReason.NONE) {
                if (drain > 0f) state.chi().spend(drain);
                if (!r.channel.tick(player, r.age)) why = EndReason.FINISHED;
            }
            if (why != EndReason.NONE) {
                end(player, state, slot, r, why);
            } else {
                tickLoop(player, r);
            }
        }
    }

    private static boolean repressed(BenderState state, Running r) {
        ChargeClock.Start s = state.chargeStart();
        return s != null && r.familyId.equals(s.abilityId()) && s.tick() - r.startTick > 0;
    }

    @Nullable
    private static Running runningOf(ServerPlayer player, String familyId) {
        EnumMap<AirChannel.Slot, Running> mine = RUNNING.get(player.getUUID());
        if (mine == null || familyId == null) return null;
        for (Running r : mine.values()) if (familyId.equals(r.familyId)) return r;
        return null;
    }

    private static void end(ServerPlayer player, @Nullable BenderState state, AirChannel.Slot slot, Running r, EndReason why) {
        EnumMap<AirChannel.Slot, Running> mine = RUNNING.get(player.getUUID());
        if (mine != null && mine.get(slot) == r) mine.remove(slot);
        if (mine != null && mine.isEmpty()) RUNNING.remove(player.getUUID());
        try {
            r.channel.end(player, why);
        } finally {
            VfxHandle vfx = r.channel.sustained();
            if (vfx != null) vfx.stop();
            stopLoop(player, r);
            if (why == EndReason.REPRESSED) guardRelease(player, state, r.familyId);
            AnimationSync.broadcastPhase(player, r.familyId, AnimationPhase.RECOVER);
        }
    }

    /** The release of the press that ended the channel must not recast it (R4B-CHANNEL, drift E7). */
    private static void guardRelease(ServerPlayer player, @Nullable BenderState state, String familyId) {
        int now = player.server.getTickCount();
        ChargeClock.Start s = state == null ? null : state.chargeStart();
        int stamp = s != null && familyId.equals(s.abilityId()) ? s.tick() : now;
        GUARDS.computeIfAbsent(player.getUUID(), k -> new ReleaseGuards()).arm(familyId, stamp, now, RELEASE_GUARD_TICKS);
        // Creative has no cooldowns (user rule): the gate alone guards it there.
        if (state == null || player.getAbilities().instabuild) return;
        guard(state, familyId);
        for (Ability a : Abilities.REGISTRY.all()) if (familyId.equals(a.family())) guard(state, a.id());
    }

    private static void guard(BenderState state, String id) {
        state.cooldowns().set(id, Math.max(state.cooldowns().remaining(id), RELEASE_GUARD_TICKS));
    }

    /** Keeps a guard up while the press that armed it is still held (a long hold must not outlast it). */
    private static void holdGuards(ServerPlayer player, BenderState state) {
        ReleaseGuards g = GUARDS.get(player.getUUID());
        if (g == null) return;
        int now = player.server.getTickCount();
        ChargeClock.Start s = state.chargeStart();
        if (s != null) g.hold(s.abilityId(), s.tick(), now, RELEASE_GUARD_TICKS);
        g.prune(now);
        if (g.isEmpty()) GUARDS.remove(player.getUUID());
    }

    private static void observeCharge(ServerPlayer player, BenderState state) {
        ChargeClock.Start s = state.chargeStart();
        if (s == null) return;
        UUID id = player.getUUID();
        Integer last = LAST_STAMP.get(id);
        if (last == null || last.intValue() != s.tick()) {
            LAST_STAMP.put(id, s.tick());
            Optional<Ability> charging = Abilities.REGISTRY.get(s.abilityId());
            if (charging.isPresent() && charging.get().element() == Element.AIR) {
                AirLinks.playCue(player.level(), player.position(), s.abilityId(), charging.get().family(),
                        AirLinks.Phase.WINDUP);
            }
            if (LAP_FAMILY.equals(s.abilityId())) LAPS.put(id, new LapCounter());
        }
        if (LAP_FAMILY.equals(s.abilityId())) {
            LapCounter laps = LAPS.computeIfAbsent(id, k -> new LapCounter());
            if (laps.sample(player.getX(), player.getZ())) {
                AirLinks.playCue(player.level(), player.position(), LAP_FAMILY, LAP_FAMILY, AirLinks.Phase.PULSE);
            }
            double heading = laps.heading(); // the walk's direction (the server's own velocity and xo are not the walk: packets land after the tick)
            if (player.tickCount % 3 == 0 && !Double.isNaN(heading)) { // the wind dragged along the walk grows with each lap
                com.avatarbending.network.ServerVfxEmitter.forEntity(player, player, new ResourceLocation(LAP_FAMILY)) // not a cast start: it must not restart the clip
                        .play(AirAreaVfx.wakeLapTrail(player.position(), new Vec3(-Math.cos(heading), 0, -Math.sin(heading)), laps.laps()));
            }
        }
    }

    // ------------------------------------------------------------------ the LOOP cue

    private static void startLoop(ServerPlayer player, Running r) {
        r.loop = AirLinks.cueFor(r.abilityId, r.familyId, AirLinks.Phase.LOOP);
        r.loopPeriod = ChannelLoop.period(r.loop.name());
        r.loopStartAge = 0;
        r.loopLevel = player.serverLevel();
        r.loopAt = player.position();
        emitLoop(player, r);
    }

    private static void tickLoop(ServerPlayer player, Running r) {
        if (r.loopLevel != player.level()) return; // moved level: the dimension handler ends it
        r.loopAt = player.position();
        if (ChannelLoop.reEmitDue(r.age - r.loopStartAge, r.loopPeriod)) emitLoop(player, r);
    }

    /** Plays the loop cue once, attached to the bender so it moves with them. */
    private static void emitLoop(ServerPlayer player, Running r) {
        ServerLevel level = r.loopLevel;
        if (level == null || r.loop == null) return;
        AirCues.playAttached(level, player, r.loop.name(), SoundSource.PLAYERS);
        loopsPlayed++;
    }

    /**
     * Ends the channel's loop now: a stop packet for each of its sounds to the players near it (and
     * to the bender, wherever they are). The packet stops every instance of that sound for those
     * players, so another running channel nearby with the same cue is played again at once.
     */
    private static void stopLoop(ServerPlayer player, Running r) {
        ServerLevel level = r.loopLevel;
        if (level == null || r.loop == null) return;
        List<ResourceLocation> ids = new ArrayList<>();
        for (SoundLayer layer : r.loop.layers()) {
            ResourceLocation id = SoundLayer.validId(layer.soundId()) ? ResourceLocation.tryParse(layer.soundId()) : null;
            if (id != null) ids.add(id);
        }
        double rangeSq = STOP_RANGE * STOP_RANGE;
        boolean ownerSent = false;
        for (ServerPlayer p : level.players()) {
            if (p.connection == null || p.distanceToSqr(r.loopAt) > rangeSq) continue;
            for (ResourceLocation id : ids) p.connection.send(new ClientboundStopSoundPacket(id, SoundSource.PLAYERS));
            if (p == player) ownerSent = true;
        }
        if (!ownerSent && player.connection != null) {
            for (ResourceLocation id : ids) player.connection.send(new ClientboundStopSoundPacket(id, SoundSource.PLAYERS));
        }
        loopsStopped++;
        r.loopLevel = null;
        // Bring back a neighbour's loop of the same cue that the packet silenced too.
        for (Map.Entry<UUID, EnumMap<AirChannel.Slot, Running>> e : RUNNING.entrySet()) {
            for (Running other : e.getValue().values()) {
                if (other == r || other.loopLevel != level || other.loop == null
                        || !other.loop.name().equals(r.loop.name()) || other.loopAt.distanceToSqr(r.loopAt) > rangeSq) {
                    continue;
                }
                ServerPlayer owner = level.getServer().getPlayerList().getPlayer(e.getKey());
                if (owner == null) continue;
                other.loopStartAge = other.age;
                emitLoop(owner, other);
            }
        }
    }

    private static int loopsPlayed;
    private static int loopsStopped;

    /** Loop cue plays (starts and re-plays) since start-up; GameTests. */
    public static int loopsPlayed() { return loopsPlayed; }

    /** Loop cues stopped since start-up (one per ended channel); GameTests. */
    public static int loopsStopped() { return loopsStopped; }

    // ------------------------------------------------------------------ lifecycle

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        BenderData.of(player).ifPresent(data -> {
            UUID id = player.getUUID();
            if (data.state().bends(Element.AIR) || RUNNING.containsKey(id) || GUARDS.containsKey(id)
                    || AirMotion.hasAnyFloat(player)) {
                tickPlayer(player, data.state());
            }
        });
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            stopAll(p, stateOf(p), EndReason.LOGOUT);
            AirMotion.forget(p);
            forgetPlayer(p.getUUID());
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            stopAll(p, stateOf(p), EndReason.DEAD);
            AirMotion.forget(p);
            forgetPlayer(p.getUUID());
        }
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) stopAll(p, stateOf(p), EndReason.DIMENSION);
    }

    /** A stopping server drops everything (channels hold players, levels and effect handles). */
    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) { shutdown(event.getServer()); }

    /**
     * What a stopping server does (review m6): every online bender's channels END properly (so a float
     * grant, a gravity modifier or a held effect is undone before the player is saved), then the maps go.
     */
    public static void shutdown(MinecraftServer server) {
        for (ServerPlayer p : new ArrayList<>(server.getPlayerList().getPlayers())) shutdownPlayer(p, stateOf(p));
        AirMotion.forgetAll();
        RUNNING.clear();
        LAST_STAMP.clear();
        LAPS.clear();
        GUARDS.clear();
    }

    /** One online bender at server stop: channels end (their effects undone), motion grants and modifiers off. */
    public static void shutdownPlayer(ServerPlayer p, @Nullable BenderState state) {
        stopAll(p, state, EndReason.LOGOUT);
        AirMotion.forget(p);
    }

    private static void forgetPlayer(UUID id) {
        LAST_STAMP.remove(id);
        LAPS.remove(id);
        GUARDS.remove(id);
    }

    @Nullable
    private static BenderState stateOf(ServerPlayer p) {
        return BenderData.of(p).resolve().map(BenderData::state).orElse(null);
    }
}
