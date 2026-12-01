package com.avatarbending.worldgen.water;

import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.block.water.ChiPathNodeBlock;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.ChiPathRoute;
import com.avatarbending.core.water.WaterProfiles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The healing-hut trial, master trial part one (water spec 2.2): route the water along the
 * mannequin's carved chi path, in order, without crossing a branch, against a timer. Success
 * grants MASTER tier and teaches Healing (ruling P-6) -- the one Master ability that is not a
 * weapon, taught first on purpose. Needs ADEPT; refused to bloodbenders (P-3).
 *
 * <p>Sessions live in memory for the thirty seconds a trial lasts (ruling C-12).
 */
public final class HealingHutTrial {

    public static final String HEALING_ID = "avatarbending:healing";
    /** How far from the mannequin's head its carved nodes may be. */
    public static final int FIGURE_RADIUS = 6;

    private static final class Session {
        final ResourceKey<Level> dimension;
        final BlockPos mannequin;
        final List<BlockPos> nodes;
        final ChiPathRoute route;
        /** The node lit last, where the next stretch of the traced ribbon starts. */
        BlockPos last;

        Session(ResourceKey<Level> dimension, BlockPos mannequin, List<BlockPos> nodes, ChiPathRoute route) {
            this.dimension = dimension;
            this.mannequin = mannequin;
            this.nodes = nodes;
            this.route = route;
        }
    }

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private HealingHutTrial() {}

    public static boolean isActive(ServerPlayer player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    public static void onMannequinUsed(ServerLevel level, BlockPos mannequin, ServerPlayer player) {
        BenderState state = WaterTrials.state(player);
        if (state == null) return;
        if (state.getElement() != Element.WATER) {
            WaterTrials.say(player, "healer_water_only");
            return;
        }
        if (WaterProfiles.get(player).isBloodbender()) {
            WaterTrials.say(player, "healer_refuses_bloodbender");
            return;
        }
        if (state.hasLearned(HEALING_ID)) {
            WaterTrials.say(player, "healer_already_taught");
            return;
        }
        if (!state.getTier().allows(MasteryTier.ADEPT)) {
            WaterTrials.say(player, "healer_needs_adept");
            return;
        }
        if (SESSIONS.containsKey(player.getUUID())) {
            WaterTrials.say(player, "healer_in_progress");
            return;
        }
        List<BlockPos> nodes = findNodes(level, mannequin);
        int[] steps = nodes.stream().map(level::getBlockState)
                .filter(s -> !s.getValue(ChiPathNodeBlock.BRANCH))
                .mapToInt(s -> s.getValue(ChiPathNodeBlock.STEP)).toArray();
        if (!ChiPathRoute.isWellFormed(steps)) {
            WaterTrials.say(player, "healer_figure_incomplete");
            return;
        }
        setLit(level, nodes, false);
        SESSIONS.put(player.getUUID(), new Session(level.dimension(), mannequin.immutable(), nodes,
                new ChiPathRoute(steps.length, level.getGameTime())));
        WaterTrials.say(player, "healer_begin");
        level.scheduleTick(mannequin, level.getBlockState(mannequin).getBlock(), ChiPathRoute.TIME_LIMIT_TICKS + 1);
    }

    public static void onNodeTouched(ServerLevel level, BlockPos node, ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || !session.dimension.equals(level.dimension()) || !session.nodes.contains(node)) {
            WaterTrials.say(player, "node_idle");
            return;
        }
        BlockState state = level.getBlockState(node);
        ChiPathRoute.Outcome outcome = session.route.touch(state.getValue(ChiPathNodeBlock.STEP),
                state.getValue(ChiPathNodeBlock.BRANCH), level.getGameTime());
        switch (outcome) {
            case CONTINUE -> {
                level.setBlock(node, state.setValue(ChiPathNodeBlock.LIT, true), 3);
                level.sendParticles(ParticleTypes.GLOW, node.getX() + 0.5, node.getY() + 0.5,
                        node.getZ() + 0.5, 6, 0.2, 0.2, 0.2, 0.01);
                if (!node.equals(session.last)) {
                    WaterWorldVfx.chiTraced(level, player, session.last, node);
                    session.last = node.immutable();
                }
            }
            case COMPLETED -> succeed(level, session, player);
            default -> fail(level, player.getUUID(), session, player, outcome);
        }
    }

    /** The mannequin's scheduled tick: fails any trial on it whose time has run out. */
    public static void onMannequinTick(ServerLevel level, BlockPos mannequin) {
        List<UUID> expired = new ArrayList<>();
        for (Map.Entry<UUID, Session> entry : SESSIONS.entrySet()) {
            Session s = entry.getValue();
            if (s.dimension.equals(level.dimension()) && s.mannequin.equals(mannequin)
                    && s.route.expire(level.getGameTime()) == ChiPathRoute.Outcome.FAILED_TIMEOUT) {
                expired.add(entry.getKey());
            }
        }
        for (UUID uuid : expired) {
            Session s = SESSIONS.get(uuid);
            fail(level, uuid, s, level.getServer().getPlayerList().getPlayer(uuid),
                    ChiPathRoute.Outcome.FAILED_TIMEOUT);
        }
    }

    private static void succeed(ServerLevel level, Session session, ServerPlayer player) {
        SESSIONS.remove(player.getUUID());
        BenderState state = WaterTrials.state(player);
        if (state == null) return;
        state.setTier(MasteryTier.MASTER);
        state.learn(HEALING_ID, Element.WATER, MasteryTier.MASTER);
        BenderCapability.sync(player);
        setLit(level, session.nodes, false);
        BlockPos m = session.mannequin;
        level.sendParticles(ParticleTypes.GLOW, m.getX() + 0.5, m.getY() + 0.5, m.getZ() + 0.5,
                30, 0.5, 0.8, 0.5, 0.02);
        WaterSoundCues.play(level, Vec3.atCenterOf(m), WaterSoundCues.Cue.HEALING, 1.0f);
        WaterWorldVfx.chiSucceeded(level, player, m);
        WaterTrials.say(player, "healer_success");
    }

    private static void fail(ServerLevel level, UUID uuid, Session session, ServerPlayer player,
                             ChiPathRoute.Outcome outcome) {
        SESSIONS.remove(uuid);
        setLit(level, session.nodes, false);
        WaterTrials.play(level, session.mannequin, SoundEvents.VILLAGER_NO, 0.9f);
        if (player == null) return;
        WaterWorldVfx.chiFailed(level, player, session.last != null ? session.last : session.mannequin);
        WaterTrials.say(player, switch (outcome) {
            case FAILED_BRANCH -> "healer_failed_branch";
            case FAILED_ORDER -> "healer_failed_order";
            default -> "healer_failed_timeout";
        });
    }

    private static List<BlockPos> findNodes(ServerLevel level, BlockPos mannequin) {
        List<BlockPos> nodes = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(mannequin.offset(-FIGURE_RADIUS, -FIGURE_RADIUS, -FIGURE_RADIUS),
                mannequin.offset(FIGURE_RADIUS, FIGURE_RADIUS, FIGURE_RADIUS))) {
            if (level.getBlockState(pos).getBlock() instanceof ChiPathNodeBlock) nodes.add(pos.immutable());
        }
        return nodes;
    }

    private static void setLit(ServerLevel level, List<BlockPos> nodes, boolean lit) {
        for (BlockPos pos : nodes) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof ChiPathNodeBlock && state.getValue(ChiPathNodeBlock.LIT) != lit) {
                level.setBlock(pos, state.setValue(ChiPathNodeBlock.LIT, lit), 3);
            }
        }
    }
}
