package com.avatarbending.worldgen.water;

import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.block.water.TrainingTargetBlock;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.PostureRhythm;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.core.water.WaterScrollForm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Pakku's school, the awakening trial (water spec 2.2): the master drills the scroll form and
 * the student reproduces it on moving targets as a rhythm challenge. Passing awakens water at
 * Novice (ruling P-6). The master refuses bloodbenders outright (P-3/P-7), and his dialogue
 * carries the canon change the spec asks for -- the old Northern school would not teach women
 * to fight, and a girl from the South ended that; nothing is gated by player appearance.
 *
 * <p>One drill per lectern at a time, in memory (a drill lasts 33 seconds). The lectern's
 * scheduled tick drives {@link #onBeat}; each target's use drives {@link #onStrike}.
 */
public final class AwakeningDrill {

    /** How far from the lectern the eight posture targets may stand. */
    public static final int SEARCH_RADIUS = 20;
    public static final int SEARCH_HEIGHT = 4;

    private record Key(ResourceKey<Level> dimension, BlockPos lectern) {}

    private static final class Session {
        final UUID player;
        final BlockPos[] targets;
        final PostureRhythm rhythm = new PostureRhythm();

        Session(UUID player, BlockPos[] targets) {
            this.player = player;
            this.targets = targets;
        }
    }

    private static final Map<Key, Session> SESSIONS = new HashMap<>();

    private AwakeningDrill() {}

    public static boolean isActive(ServerLevel level, BlockPos lectern) {
        return SESSIONS.containsKey(new Key(level.dimension(), lectern.immutable()));
    }

    public static void onLecternUsed(ServerLevel level, BlockPos lectern, ServerPlayer player) {
        BenderState state = WaterTrials.state(player);
        if (state == null) return;
        if (WaterProfiles.get(player).isBloodbender()) {
            WaterTrials.say(player, "pakku_refuses_bloodbender");
            return;
        }
        if (state.getElement() == Element.WATER) {
            WaterTrials.say(player, state.getTier() == MasteryTier.MASTER
                    ? "pakku_master_dialogue" : "pakku_student_dialogue");
            return;
        }
        if (state.getElement() != Element.NONE) {
            WaterTrials.say(player, "pakku_other_element");
            return;
        }
        Key key = new Key(level.dimension(), lectern.immutable());
        if (SESSIONS.containsKey(key)) {
            WaterTrials.say(player, "drill_busy");
            return;
        }
        BlockPos[] targets = findTargets(level, lectern);
        if (targets == null) {
            WaterTrials.say(player, "drill_courtyard_incomplete");
            return;
        }
        Session session = new Session(player.getUUID(), targets);
        SESSIONS.put(key, session);
        WaterTrials.say(player, "drill_begins");
        lightOnly(level, session, lectern, session.rhythm.expectedPosture());
        level.scheduleTick(lectern, level.getBlockState(lectern).getBlock(), PostureRhythm.BEAT_TICKS);
    }

    /** The lectern's scheduled tick: one beat of the form. */
    public static void onBeat(ServerLevel level, BlockPos lectern) {
        Key key = new Key(level.dimension(), lectern.immutable());
        Session session = SESSIONS.get(key);
        if (session == null) return;
        PostureRhythm.Outcome outcome = session.rhythm.onBeat();
        if (outcome == PostureRhythm.Outcome.CONTINUE) {
            lightOnly(level, session, lectern, session.rhythm.expectedPosture());
            level.scheduleTick(lectern, level.getBlockState(lectern).getBlock(), PostureRhythm.BEAT_TICKS);
            return;
        }
        // a missed beat: the student may have walked off, so look them up rather than assume
        finish(level, key, session, outcome, level.getServer().getPlayerList().getPlayer(session.player));
    }

    /** A target was struck (used) by {@code player}. */
    public static void onStrike(ServerLevel level, BlockPos target, ServerPlayer player) {
        for (Map.Entry<Key, Session> entry : SESSIONS.entrySet()) {
            Session session = entry.getValue();
            if (!entry.getKey().dimension().equals(level.dimension())) continue;
            if (!session.player.equals(player.getUUID())) continue;
            if (!contains(session.targets, target)) continue;
            BlockState state = level.getBlockState(target);
            if (!(state.getBlock() instanceof TrainingTargetBlock)) return;
            PostureRhythm.Outcome outcome = session.rhythm.onStrike(state.getValue(TrainingTargetBlock.POSTURE));
            if (outcome == PostureRhythm.Outcome.CONTINUE) {
                level.setBlock(target, state.setValue(TrainingTargetBlock.LIT, false), 3);
                level.sendParticles(ParticleTypes.SPLASH, target.getX() + 0.5, target.getY() + 1.0,
                        target.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0.1);
                WaterTrials.play(level, target, SoundEvents.PLAYER_SPLASH, 1.2f);
                WaterWorldVfx.targetStruck(level, player, target, entry.getKey().lectern());
                return;
            }
            if (outcome == PostureRhythm.Outcome.PASSED) {
                WaterWorldVfx.targetStruck(level, player, target, entry.getKey().lectern());
            }
            finish(level, entry.getKey(), session, outcome, player);
            return;
        }
        WaterTrials.say(player, "target_idle");
    }

    private static void finish(ServerLevel level, Key key, Session session, PostureRhythm.Outcome outcome,
                               ServerPlayer student) {
        SESSIONS.remove(key);
        lightOnly(level, session, key.lectern(), -1);
        if (outcome == PostureRhythm.Outcome.PASSED) {
            awaken(level, key.lectern(), student);
            return;
        }
        if (student != null) {
            WaterTrials.say(student, outcome == PostureRhythm.Outcome.FAILED_WRONG_TARGET
                    ? "drill_wrong_target" : "drill_missed_beat");
        }
        WaterTrials.play(level, key.lectern(), SoundEvents.VILLAGER_NO, 0.8f);
    }

    /** Passing is always reached through a strike, so the student is the striking player. */
    private static void awaken(ServerLevel level, BlockPos lectern, ServerPlayer student) {
        BenderState state = WaterTrials.state(student);
        if (state == null || !state.awaken(Element.WATER)) return;
        state.setTier(MasteryTier.NOVICE);
        BenderCapability.sync(student);
        level.sendParticles(ParticleTypes.SPLASH, lectern.getX() + 0.5, lectern.getY() + 1.2,
                lectern.getZ() + 0.5, 40, 0.6, 0.4, 0.6, 0.2);
        WaterSoundCues.play(level, Vec3.atCenterOf(lectern), WaterSoundCues.Cue.RELEASE, 1.0f);
        WaterWorldVfx.awakening(level, student);
        WaterTrials.say(student, "awakened_water");
    }

    /** Lights the target of {@code posture} and puts out all the others; -1 puts all out. */
    private static void lightOnly(ServerLevel level, Session session, BlockPos lectern, int posture) {
        ServerPlayer student = level.getServer().getPlayerList().getPlayer(session.player);
        for (BlockPos pos : session.targets) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof TrainingTargetBlock)) continue;
            boolean lit = state.getValue(TrainingTargetBlock.POSTURE) == posture;
            if (state.getValue(TrainingTargetBlock.LIT) != lit) {
                level.setBlock(pos, state.setValue(TrainingTargetBlock.LIT, lit), 3);
                if (lit) WaterWorldVfx.targetLit(level, student, pos, lectern, PostureRhythm.BEAT_TICKS);
            }
        }
    }

    /**
     * Finds one target per posture near the lectern -- the nearest of each, so a second courtyard
     * within reach (a neighbouring school, or a neighbouring GameTest plot) never lends a target;
     * null if any posture is missing.
     */
    private static BlockPos[] findTargets(ServerLevel level, BlockPos lectern) {
        BlockPos[] found = new BlockPos[WaterScrollForm.POSTURE_COUNT];
        for (BlockPos pos : BlockPos.betweenClosed(
                lectern.offset(-SEARCH_RADIUS, -SEARCH_HEIGHT, -SEARCH_RADIUS),
                lectern.offset(SEARCH_RADIUS, SEARCH_HEIGHT, SEARCH_RADIUS))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof TrainingTargetBlock) {
                int posture = state.getValue(TrainingTargetBlock.POSTURE);
                if (found[posture] == null || pos.distSqr(lectern) < found[posture].distSqr(lectern)) {
                    found[posture] = pos.immutable();
                }
            }
        }
        for (BlockPos pos : found) {
            if (pos == null) return null;
        }
        return found;
    }

    private static boolean contains(BlockPos[] targets, BlockPos pos) {
        for (BlockPos t : targets) {
            if (t.equals(pos)) return true;
        }
        return false;
    }
}
