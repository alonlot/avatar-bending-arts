package com.avatarbending.world.earth;

import com.avatarbending.core.air.GliderController;
import com.avatarbending.core.earth.DustCloudRules;
import com.avatarbending.core.earth.EarthGrip;
import com.avatarbending.entity.earth.DustStepConstruct;
import com.avatarbending.registry.EarthEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Dust-stepping (earth spec #10, shift; the Flying Opera Company, later Avatar Kyoshi): the bender
 * walks on air, and under each stride a thin pillar of the ground shoots up to meet the foot
 * ({@link DustStepConstruct}) and sinks again - "thin pillars raised underfoot, so you appear to walk
 * on air".
 *
 * <p>Ruling (how the bender is held): earth takes the bender's gravity away ({@link EarthGravity},
 * grip {@link EarthGrip#NONE}: no hanging pose) for as long as bendable ground lies within
 * {@link #REACH} blocks below, so they walk level at the height they reached; the pillars are the
 * visible support, raised every {@link DustCloudRules#STRIDE} walked (at most one every
 * {@link DustCloudRules#MIN_STRIDE_TICKS}), alternating feet, and one stands under the feet while they
 * stand still. Standing on pillar colliders instead would drop the bender through them on any real
 * connection (the step spawns a round trip after the client has moved). Holding sneak lets them
 * sink (gravity back) until it is let go; over ground earth cannot bend (or none in reach) the hold
 * fails and they fall. The cast ({@link #climb}) first climbs
 * {@link DustCloudRules#CLIMB_STRIDES} strides up into the air along the look. Cost if wrong: a
 * collider-based step instead.
 */
public final class DustSteppingBehaviour implements StatusBehaviour {
    /** How far below the feet bendable ground may be for the pillars to reach. */
    public static final int REACH = 24;
    /** A still bender gets a fresh pillar under the feet this often (ticks). */
    static final int STAND_REFRESH = DustStepConstruct.LIFE - DustStepConstruct.SINK_TICKS;
    /** Horizontal blocks per tick below which the bender is not walking, and the ticks of that which mean standing. */
    static final double STILL = 0.02;
    static final int STOP_TICKS = 4;
    /** Half the gap between the feet (blocks). */
    static final double FOOT_SIDE = 0.16;
    static final String ABILITY = "avatarbending:dust_cloud_dust_stepping";

    private static final class State {
        int climbTick = -1;
        Vec3 climbDir = Vec3.ZERO;
        double lastX = Double.NaN;
        double lastZ;
        double walked;
        int sinceStride = 1000;
        int stillTicks;
        int strides;
        boolean sinking;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    /** The cast: climb {@link DustCloudRules#CLIMB_STRIDES} strides up into the air along {@code dir}. */
    public static void climb(ServerPlayer player, Vec3 dir) {
        State s = state(player);
        Vec3 flat = new Vec3(dir.x, 0, dir.z);
        s.climbDir = flat.lengthSqr() < 1.0E-6 ? Vec3.ZERO : flat.normalize();
        s.climbTick = 0;
    }

    /** True while the cast's climb is still under way. */
    public static boolean climbing(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        return s != null && s.climbTick >= 0;
    }

    private static State state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), k -> new State());
    }

    @Override
    public void start(ServerPlayer player, float magnitude) {
        STATES.remove(player.getUUID());
        State s = state(player);
        s.lastX = player.getX();
        s.lastZ = player.getZ();
    }

    @Override
    public void tick(ServerPlayer player, float magnitude) {
        State s = state(player);
        ServerLevel level = player.serverLevel();
        BlockPos ground = groundBelow(player);
        boolean earth = ground != null && EarthTargets.bendableAt(level, ground);
        double dx = player.getX() - (Double.isNaN(s.lastX) ? player.getX() : s.lastX);
        double dz = player.getZ() - (Double.isNaN(s.lastX) ? player.getZ() : s.lastZ);
        s.lastX = player.getX();
        s.lastZ = player.getZ();
        s.sinceStride++;

        if (!earth) {
            // Nothing earth can raise a pillar from: no support.
            s.climbTick = -1;
            EarthGravity.release(player);
            return;
        }
        GliderController.resetFloatingKick(player);

        if (s.climbTick >= 0) {
            climbTick(player, level, s, ground);
            return;
        }

        boolean sneak = player.isShiftKeyDown();
        if (sneak) {
            // Sinking: gravity back while sneak is held.
            s.sinking = true;
            EarthGravity.release(player);
            return;
        }
        if (s.sinking || !EarthGravity.holding(player)) {
            s.sinking = false;
            EarthGravity.hold(player, EarthGrip.NONE);
            player.setDeltaMovement(0, 0, 0);
            player.hurtMarked = true;
        }
        player.resetFallDistance();
        if (onRealGround(player, ground)) return;

        double step = Math.sqrt(dx * dx + dz * dz);
        if (step > STILL) {
            s.walked += step;
            s.stillTicks = 0;
        } else {
            s.stillTicks++;
        }
        boolean standing = s.stillTicks >= STOP_TICKS;
        if (!standing && DustCloudRules.strideDue(s.walked, s.sinceStride)) {
            Vec3 dir = new Vec3(dx, 0, dz);
            stride(player, level, ground, dir.lengthSqr() < 1.0E-6 ? EarthTargets.horizontalLook(player) : dir.normalize(),
                    DustCloudRules.footSide(s.strides++), 0.0);
            s.walked = 0;
            s.sinceStride = 0;
        } else if (standing && (s.sinceStride >= STAND_REFRESH
                || (s.stillTicks == STOP_TICKS && s.sinceStride > DustCloudRules.MIN_STRIDE_TICKS))) {
            // Standing still on air: a pillar right under the feet.
            stride(player, level, ground, EarthTargets.horizontalLook(player), 0, 0.0);
            s.walked = 0;
            s.sinceStride = 0;
        }
    }

    /** One tick of the cast's climb: up and along the look, a pillar meeting each planted foot. */
    private static void climbTick(ServerPlayer player, ServerLevel level, State s, BlockPos ground) {
        int stride = DustCloudRules.climbStride(s.climbTick);
        if (stride < 0) {
            s.climbTick = -1;
            player.setDeltaMovement(0, 0, 0);
            player.hurtMarked = true;
            return;
        }
        EarthGravity.hold(player, EarthGrip.NONE);
        player.resetFallDistance();
        double per = DustCloudRules.CLIMB_STRIDE_TICKS;
        double vy = DustCloudRules.CLIMB_RISE / per;
        player.setDeltaMovement(s.climbDir.x * DustCloudRules.CLIMB_RUN / per, vy, s.climbDir.z * DustCloudRules.CLIMB_RUN / per);
        player.hurtMarked = true;
        int inStride = s.climbTick % DustCloudRules.CLIMB_STRIDE_TICKS;
        if (inStride == DustCloudRules.CLIMB_STRIDE_TICKS - DustStepConstruct.RISE_TICKS) {
            // The pillar shoots up to where this stride's foot will be planted at the stride's end.
            Vec3 dir = s.climbDir.lengthSqr() < 1.0E-6 ? EarthTargets.horizontalLook(player) : s.climbDir;
            stride(player, level, ground, dir, DustCloudRules.footSide(stride), vy * DustStepConstruct.RISE_TICKS);
            s.strides = stride + 1;
            s.sinceStride = 0;
        }
        s.climbTick++;
    }

    /** Raises one pillar under the foot on {@code side} (+1 left, -1 right, 0 between the feet). */
    @Nullable
    static DustStepConstruct stride(ServerPlayer player, ServerLevel level, BlockPos ground, Vec3 dir, int side,
                                    double footRise) {
        Vec3 left = new Vec3(dir.z, 0, -dir.x);
        Vec3 foot = player.position().add(left.scale(FOOT_SIDE * side)).add(dir.scale(0.15));
        BlockPos under = EarthTargets.groundBelow(level, BlockPos.containing(foot.x, player.getY() - 0.1, foot.z), REACH);
        if (under == null || !EarthTargets.bendableAt(level, under)) under = ground;
        BlockState state = level.getBlockState(under);
        double top = under.getY() + level.getBlockState(under).getCollisionShape(level, under).max(net.minecraft.core.Direction.Axis.Y);
        double footY = player.getY() + footRise;
        if (footY - top < 0.2) return null; // the foot is on the ground: no pillar needed
        DustStepConstruct step = DustStepConstruct.raise(level, EarthEntities.DUST_STEP.get(), player, ABILITY,
                new Vec3(foot.x, top, foot.z), footY, state);
        EarthSoundCues.play(level, new Vec3(foot.x, footY, foot.z), "dust_cloud", "impact", 0.25f, 1.7f);
        return step;
    }

    /**
     * The earth below the bender that the pillars rise from: the first ground below within
     * {@link #REACH}, or - when that one block is not earth (a paving tile) - a bendable block right
     * beside it on the same level; null over no ground. Callers still check it is bendable.
     */
    @Nullable
    public static BlockPos groundBelow(ServerPlayer player) {
        BlockPos g = EarthTargets.groundBelow(player.level(), BlockPos.containing(player.getX(), player.getY() - 0.1, player.getZ()), REACH);
        if (g == null || EarthTargets.bendableAt(player.level(), g)) return g;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos c = g.offset(dx, 0, dz);
                if ((dx != 0 || dz != 0) && EarthTargets.bendableAt(player.level(), c)) return c;
            }
        }
        return g;
    }

    private static boolean onRealGround(ServerPlayer player, BlockPos ground) {
        double top = ground.getY() + player.level().getBlockState(ground).getCollisionShape(player.level(), ground)
                .max(net.minecraft.core.Direction.Axis.Y);
        return player.getY() - top < 0.2;
    }

    @Override
    public void end(ServerPlayer player) {
        STATES.remove(player.getUUID());
        EarthGravity.release(player);
    }
}
