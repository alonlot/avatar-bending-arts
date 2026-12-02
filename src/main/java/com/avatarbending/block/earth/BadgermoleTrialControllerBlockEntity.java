package com.avatarbending.block.earth;

import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.BadgermoleCavernGeometry;
import com.avatarbending.core.earth.JingMeter;
import com.avatarbending.core.earth.NeutralJingTrial;
import com.avatarbending.entity.creatures.BadgermoleLessonEvent;
import com.avatarbending.entity.creatures.BadgermoleTrialActor;
import com.avatarbending.registry.EarthBlockEntities;
import com.avatarbending.registry.EarthSounds;
import com.avatarbending.world.earth.BadgermoleCavern;
import com.avatarbending.world.earth.BadgermoleTrials;
import com.avatarbending.world.earth.EarthGroundSampler;
import com.avatarbending.world.earth.EarthPersistentFlags;
import com.avatarbending.world.earth.EarthPlayerTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The badgermole trial (earth spec 3, master gate) and the cavern's upkeep, every server tick:
 *
 * <ol>
 *   <li><b>Beat 1, enter without light.</b> Players in the dark zone lose Night Vision; one holding
 *   a light-emitting block gets "the torch gutters out" on the action bar; once a second every
 *   light-emitting block placed in the zone is broken and dropped.</li>
 *   <li><b>Beats 2 and 3</b> run per student through {@link NeutralJingTrial}, fed by the student's
 *   real {@link JingMeter}. Only earthbenders who have not passed are students. Attacks and casts
 *   reach the trial through {@link BadgermoleTrials}. Every failure (attack, cast, leaving the den)
 *   requests a maze re-stamp. Beat 3 is led by a {@link BadgermoleTrialActor} when one is attached
 *   and pacified, otherwise the controller pulses the pads itself.</li>
 *   <li><b>Layout re-stamp (P-8).</b> After a failure and every
 *   {@link BadgermoleCavernGeometry#RESTAMP_INTERVAL_TICKS}, the next maze template goes in at the
 *   maze origin, deferred while anyone is in the maze corridors. The templates never contain the den.</li>
 * </ol>
 *
 * <p><b>Reward split.</b> On a pass this controller certifies only what the gate itself is: it sets
 * the Blind Bandit flag ({@link EarthPersistentFlags}) and the Master tier, then posts
 * {@link BadgermoleLessonEvent}. Teaching abilities (seismic sense, earth armor; phase ruling P-5)
 * belongs to lane-earth's listener of that event, never to this block.
 *
 * <p>Student sessions are transient (a restart mid-trial starts it over); the pass itself persists
 * through the Blind Bandit flag.
 */
public class BadgermoleTrialControllerBlockEntity extends BlockEntity {
    public static final String MSG_TORCH = "message.avatarbending.badgermole.torch";
    public static final String MSG_BEGIN = "message.avatarbending.badgermole.begin";
    public static final String MSG_LISTEN = "message.avatarbending.badgermole.listening";
    public static final String MSG_JING_FULL = "message.avatarbending.badgermole.jing_full";
    public static final String MSG_AGAIN = "message.avatarbending.badgermole.again";
    public static final String MSG_FAILED = "message.avatarbending.badgermole.failed";
    public static final String MSG_PASSED = "message.avatarbending.badgermole.passed";

    private static final class Session {
        final NeutralJingTrial trial;
        int lastPad = -1;

        Session(NeutralJingTrial trial) {
            this.trial = trial;
        }
    }

    private final Map<UUID, Session> sessions = new HashMap<>();
    @Nullable
    private BadgermoleTrialActor actor;
    private int layout;
    private boolean stampClockStarted;
    private long lastStamp;
    private boolean restampPending;

    public BadgermoleTrialControllerBlockEntity(BlockPos pos, BlockState state) {
        super(EarthBlockEntities.BADGERMOLE_TRIAL_CONTROLLER.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BadgermoleTrialControllerBlockEntity be) {
        if (level instanceof ServerLevel serverLevel) {
            be.tickWith(serverLevel, serverLevel.getGameTime(), serverLevel.players());
        }
    }

    /**
     * One tick against an explicit player list: {@link #serverTick} passes the level's players;
     * GameTests pass their detached players (which the level does not list).
     */
    public void tickWith(ServerLevel level, long now, List<ServerPlayer> candidates) {
        BlockPos c = getBlockPos();
        if (!stampClockStarted) {           // worldgen placed layout A: the three-day clock starts now
            stampClockStarted = true;
            lastStamp = now;
            setChanged();
        }
        boolean second = Math.floorMod(now, 20L) == 0L;
        List<ServerPlayer> here = new ArrayList<>();
        for (ServerPlayer p : candidates) {
            if (p.level() == level && p.isAlive() && !p.isSpectator()) here.add(p);
        }

        // Beat 1: enter without light.
        boolean anyInZone = false;
        for (ServerPlayer p : here) {
            if (!BadgermoleCavern.inCavern(c, p.position())) continue;
            anyInZone = true;
            BadgermoleCavern.stripNightVision(p);
            if (second && BadgermoleCavern.holdsLight(p)) {
                p.displayClientMessage(Component.translatable(MSG_TORCH), true);
            }
        }
        if (anyInZone && second) BadgermoleCavern.sweepLight(level, c);

        // Beats 2 and 3.
        Set<UUID> seen = new HashSet<>();
        for (ServerPlayer p : here) {
            seen.add(p.getUUID());
            boolean inChamber = BadgermoleCavern.inChamber(c, p.position());
            Session s = sessions.get(p.getUUID());
            if (s == null) {
                if (!inChamber || !eligible(p)) continue;
                s = new Session(new NeutralJingTrial(BadgermoleCavernGeometry.PADS.length, level.getRandom().nextLong()));
                s.lastPad = BadgermoleCavern.padUnder(c, p);
                sessions.put(p.getUUID(), s);
            }
            tickStudent(level, now, p, s, inChamber, second);
        }
        for (Iterator<Map.Entry<UUID, Session>> it = sessions.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Session> e = it.next();
            NeutralJingTrial.Phase phase = e.getValue().trial.phase();
            if (!seen.contains(e.getKey()) || phase == NeutralJingTrial.Phase.IDLE || phase == NeutralJingTrial.Phase.PASSED) {
                BadgermoleTrials.release(e.getKey(), this);
                it.remove();
            }
        }

        boolean mazeOccupied = false;
        for (ServerPlayer p : here) {
            if (BadgermoleCavern.inMaze(c, p)) {
                mazeOccupied = true;
                break;
            }
        }
        maybeRestamp(level, now, mazeOccupied);
    }

    private static boolean eligible(ServerPlayer p) {
        return EarthGroundSampler.isEarthbender(p) && !EarthPersistentFlags.blindBandit(p);
    }

    private void tickStudent(ServerLevel level, long now, ServerPlayer p, Session s, boolean inChamber, boolean second) {
        JingMeter jing = EarthPlayerTracker.jing(p);
        NeutralJingTrial.Event e = s.trial.tick(now, inChamber, !BadgermoleCavern.holdsLight(p), jing.full(), jing.fullTicks());
        handle(level, p, s, e);
        if (s.trial.phase() == NeutralJingTrial.Phase.LISTENING && second && e != NeutralJingTrial.Event.BEGAN) {
            int pct = jing.full() ? Math.min(99, jing.fullTicks() * 100 / NeutralJingTrial.LISTEN_FULL_TICKS) : 0;
            p.displayClientMessage(Component.translatable(MSG_LISTEN, pct), true);
        }
        int pad = inChamber ? BadgermoleCavern.padUnder(getBlockPos(), p) : -1;
        if (pad != s.lastPad) {
            s.lastPad = pad;
            if (s.trial.phase() == NeutralJingTrial.Phase.COPY) handle(level, p, s, s.trial.step(now, pad));
        }
    }

    /** Attack or cast by {@code player}: fails their trial if they are a student here. */
    public boolean interrupt(ServerPlayer player) {
        Session s = sessions.get(player.getUUID());
        if (s == null || !(level instanceof ServerLevel serverLevel)) return false;
        NeutralJingTrial.Event e = s.trial.interrupt();
        handle(serverLevel, player, s, e);
        if (e != NeutralJingTrial.Event.FAILED) return false;
        sessions.remove(player.getUUID());
        BadgermoleTrials.release(player.getUUID(), this);
        return true;
    }

    private void handle(ServerLevel level, ServerPlayer p, Session s, NeutralJingTrial.Event e) {
        BlockPos c = getBlockPos();
        switch (e) {
            case BEGAN -> {
                BadgermoleTrials.enrol(p, this);
                cue(level, p.getX(), p.getY(), p.getZ(), "earth.gate.trial_begin", 1.0F);
                p.displayClientMessage(Component.translatable(MSG_BEGIN), true);
            }
            case JING_FULL -> {
                cue(level, c.getX() + 0.5D, c.getY() + 1.0D, c.getZ() + 0.5D, "earth.gate.jing_full", 1.2F);
                cue(level, c.getX() + 0.5D, c.getY() + 1.0D, c.getZ() + 0.5D, "earth.hero.neutral_jing_gate", 1.0F);
                p.displayClientMessage(Component.translatable(MSG_JING_FULL), true);
            }
            case PULSE -> {
                if (actor != null && actor.isPacified()) {
                    // the badgermole leads the whole route once, at the first pulse of a sequence
                    if (s.trial.pulsesShown() == 1) {
                        List<BlockPos> route = new ArrayList<>();
                        for (int i : s.trial.sequence()) route.add(BadgermoleCavern.padPos(c, i));
                        actor.leadRoute(route);
                    }
                } else {
                    pulse(level, BadgermoleCavern.padPos(c, s.trial.lastPulsedPad()));
                }
            }
            case MATCH -> {
                BlockPos pad = BadgermoleCavern.padPos(c, s.lastPad);
                cue(level, pad.getX() + 0.5D, pad.getY() + 1.0D, pad.getZ() + 0.5D, "earth.gate.match", 1.0F);
            }
            case WRONG_PAD, TIMED_OUT -> p.displayClientMessage(Component.translatable(MSG_AGAIN), true);
            case LEFT, FAILED -> {
                cue(level, p.getX(), p.getY(), p.getZ(), "earth.gate.trial_fail", 1.2F);
                p.displayClientMessage(Component.translatable(MSG_FAILED), true);
                requestRestamp();
            }
            case PASSED -> reward(level, p);
            default -> { }
        }
    }

    /** A pad "stamps": dust through the floor and a deep thump at the pad. */
    private static void pulse(ServerLevel level, BlockPos pad) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(pad)),
                pad.getX() + 0.5D, pad.getY() + 1.05D, pad.getZ() + 0.5D, 30, 0.35D, 0.05D, 0.35D, 0.12D);
        cue(level, pad.getX() + 0.5D, pad.getY() + 1.0D, pad.getZ() + 0.5D, "earth.badgermole.stamp", 1.4F);
    }

    private static void cue(ServerLevel level, double x, double y, double z, String name, float volume) {
        EarthSounds.play(level, null, x, y, z, EarthSounds.get(name), SoundSource.BLOCKS, volume, 1.0F);
    }

    private void reward(ServerLevel level, ServerPlayer p) {
        EarthPersistentFlags.setBlindBandit(p, true);
        BenderData.of(p).ifPresent(d -> d.state().setTier(MasteryTier.MASTER));
        BenderCapability.sync(p);
        BlockPos c = getBlockPos();
        cue(level, c.getX() + 0.5D, c.getY() + 1.0D, c.getZ() + 0.5D, "earth.gate.trial_complete", 1.5F);
        p.displayClientMessage(Component.translatable(MSG_PASSED), false);
        MinecraftForge.EVENT_BUS.post(new BadgermoleLessonEvent(p, c));
    }

    /** P-8 layout swap: due after a failure or every three days; never while the maze is occupied. */
    public boolean maybeRestamp(ServerLevel level, long now, boolean mazeOccupied) {
        boolean due = restampPending || now - lastStamp >= BadgermoleCavernGeometry.RESTAMP_INTERVAL_TICKS;
        if (!due || mazeOccupied) return false;
        int next = BadgermoleCavernGeometry.nextLayout(layout);
        if (!BadgermoleCavern.stamp(level, getBlockPos(), next)) {
            lastStamp = now;               // a missing template: retry in three days, do not spin
            restampPending = false;
            setChanged();
            return false;
        }
        layout = next;
        lastStamp = now;
        restampPending = false;
        setChanged();
        return true;
    }

    public void requestRestamp() {
        restampPending = true;
        setChanged();
    }

    public void setActor(@Nullable BadgermoleTrialActor actor) { this.actor = actor; }

    public boolean restampPending() { return restampPending; }
    public int layout() { return layout; }
    public long lastStamp() { return lastStamp; }

    /** The trial phase of {@code player} here (IDLE when they are not a student). */
    public NeutralJingTrial.Phase phaseOf(ServerPlayer player) {
        Session s = sessions.get(player.getUUID());
        return s == null ? NeutralJingTrial.Phase.IDLE : s.trial.phase();
    }

    /** {@code player}'s trial here, or null when they are not a student (read-only use: tests, debug). */
    @Nullable
    public NeutralJingTrial trialOf(ServerPlayer player) {
        Session s = sessions.get(player.getUUID());
        return s == null ? null : s.trial;
    }

    /** The current beat-3 order of {@code player}, or an empty array. */
    public int[] sequenceOf(ServerPlayer player) {
        Session s = sessions.get(player.getUUID());
        return s == null ? new int[0] : s.trial.sequence();
    }

    @Override
    public void setRemoved() {
        for (UUID id : sessions.keySet()) BadgermoleTrials.release(id, this);
        sessions.clear();
        super.setRemoved();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Layout", layout);
        tag.putBoolean("StampClock", stampClockStarted);
        tag.putLong("LastStamp", lastStamp);
        tag.putBoolean("RestampPending", restampPending);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        layout = Math.floorMod(tag.getInt("Layout"), BadgermoleCavernGeometry.LAYOUT_NAMES.length);
        stampClockStarted = tag.getBoolean("StampClock");
        lastStamp = tag.getLong("LastStamp");
        restampPending = tag.getBoolean("RestampPending");
    }
}
