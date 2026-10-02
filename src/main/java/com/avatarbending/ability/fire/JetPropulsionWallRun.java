package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.fire.JetPropulsionConstruct;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Canon: "wall run" - run up a vertical surface on jets. Fire spec, ability 12, the spec's
 * <b>shift</b> variant of {@link JetPropulsion} (SHIFT), MASTER tier (checked per variant).
 *
 * <p>The cast looks for a wall in front of the caster: a block-collider ray from their chest along
 * their HORIZONTAL facing, {@link JetPropulsionMath#WALL_START_REACH} blocks long (the horizontal facing
 * from the yaw alone, so looking up or down at the wall still works). It must hit a block on a
 * horizontal face; the wall's inward direction is the opposite of that face's normal (rulings R-D /
 * R-FWE: the face is read from the hit, nothing is derived from {@code BlockPos.containing}). With no wall
 * the cast does nothing and is refunded ("facing open air, nothing happens"). Otherwise a
 * {@link JetPropulsionConstruct} in {@code WALL_RUN} mode climbs the caster at
 * {@link JetPropulsionMath#CLIMB_SPEED} blocks/tick for up to {@link JetPropulsionMath#WALL_RUN_TICKS}
 * ticks, re-probing the wall on the server every tick, and hops them over the top when the wall ends.
 * It draws on the shared jet fuel tank ({@link JetPropulsion#grantFuel}); a short Slow Fall covers the
 * descent. No damage, no world edit.
 *
 * <p>Animation: {@code jet_propulsion_wall_run_release} - pose ref FA-6 (arms straight overhead,
 * legs together trailing down: pose doc 5.2 row 12 names the vertical wall-run explicitly), with the
 * legs pumping as the runner climbs.
 */
public class JetPropulsionWallRun implements ServerAbility {

    public static final String ID = "avatarbending:jet_propulsion_wall_run";

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.MASTER; }
    @Override public float chiCost() { return 10f; }
    @Override public int cooldownTicks() { return 40; }
    @Override public String family() { return JetPropulsion.ID; }
    @Override public AbilityVariant variant() { return AbilityVariant.SHIFT; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        VfxRamp ramp = MovementCast.rampFor(ctx);

        BlockHitResult wall = MovementCast.movable(player) ? findWall(level, player) : null;
        int granted = wall != null ? JetPropulsion.grantFuel(player, JetPropulsionMath.WALL_RUN_TICKS) : 0;
        if (granted <= 0) {
            JetPropulsion.fizzle(ctx, this, ramp);
            return;
        }

        // Inward direction of the wall: opposite to the hit face's normal.
        double wallDx = -wall.getDirection().getStepX();
        double wallDz = -wall.getDirection().getStepZ();
        double[] v = JetPropulsionMath.wallRunVelocity(wallDx, wallDz);
        player.setDeltaMovement(v[0], v[1], v[2]);
        player.hurtMarked = true;
        JetPropulsion.slowFall(player,
                JetPropulsionMath.slowFallTicks(granted, JetPropulsionMath.WALL_RUN_SLOW_FALL_TAIL_TICKS));
        JetPropulsionConstruct.begin(player, ctx.abilityId(), JetPropulsionConstruct.Mode.WALL_RUN, granted, v,
                wallDx, wallDz, ramp);

        // Cast-time player-emitter play: the cast start that carries the wall-run release clip (R29).
        ctx.vfx().play(JetPropulsionVfx.wallBurst(player.position(), wallDx, wallDz, ramp));
        level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.7f, 1.5f);
    }

    /** The wall the caster is facing, or null: a collider hit on a horizontal face within reach of the chest. */
    static BlockHitResult findWall(ServerLevel level, ServerPlayer player) {
        // Horizontal facing from the yaw alone (pitch 0), so aiming up or down at the wall still works.
        Vec3 facing = Vec3.directionFromRotation(0f, player.getYRot());
        Vec3 chest = player.position().add(0, 0.9, 0);
        BlockHitResult hit = level.clip(new ClipContext(chest,
                chest.add(facing.scale(JetPropulsionMath.WALL_START_REACH)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK || hit.getDirection().getAxis().isVertical()) return null;
        return hit;
    }
}
