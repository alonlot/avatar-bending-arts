package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.entity.fire.FlameShieldConstruct;
import com.avatarbending.server.DelayedCasts;
import com.avatarbending.sound.FireCues;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Canon: "wall of flames" (Flame Shield): the spec's <b>R: placed wall</b>. Fire spec ability 8,
 * Adept tier, MODIFIER variant of the family root {@code avatarbending:flame_shield} (chosen by
 * holding the modifier key on release, ruling R-INPUT).
 *
 * <p>A fixed slab of flame, {@code 2 * }{@value FlameShieldMath#WALL_HALF_WIDTH} wide and
 * {@value FlameShieldMath#WALL_HEIGHT} tall, standing on the ground ahead of the caster for
 * {@value FlameShieldMath#WALL_LIFE_TICKS} ticks and facing them: one {@link FlameShieldConstruct}
 * ({@code Mode.WALL}). Anything that touches it is burned once and set alight; it stops projectiles
 * from BOTH sides (see {@link FlameShieldConstruct} for what is absorbed and what is deflected). It
 * does not move when the caster does and leaves no fire blocks behind: it is an entity, not a world
 * edit (the same as Blazing Ring's suspended circle).
 *
 * <p><b>Placement.</b> The horizontal part of the caster's look vector (their yaw when looking
 * straight up or down) gives the direction; the wall stands {@value FlameShieldMath#WALL_RANGE}
 * blocks ahead, pulled in to stop short of an obstacle in that direction (never closer than
 * {@value FlameShieldMath#WALL_MIN_DISTANCE}); its foot rests on the ground found by scanning down
 * from the caster's feet level (a one block step is climbed). The plan's three overlapping
 * entities and {@code Targeting.lookPoint} placement are replaced by this (labelled deviation:
 * {@code lookPoint} could put the wall in mid-air or under the caster's feet).
 *
 * <p><b>Animation.</b> Pose reference FA-5 (pose doc section 5.2 row 8): deep horse stance, both
 * arms overhead, the wall erupting ahead - exactly this variant. The cast emits a flourish from the
 * player emitter, so the packet is stamped with THIS id and plays
 * {@code flame_shield_wall_release}. See {@link FlameShield}.
 */
public class FlameShieldWall implements ServerAbility {

    public static final String ID = "avatarbending:flame_shield_wall";

    /** The placing gesture (a sharp two-arm sweep) is the first 0.3 s of the release clip; the wall rises on its end. */
    public static final float STRIKE_SECONDS = FireTimings.FLAME_SHIELD_WALL_STRIKE_SECONDS;
    /** {@link #STRIKE_SECONDS} in server ticks (as {@code AnimationBinding.strikeTicks} rounds it). */
    public static final int STRIKE_TICKS = Math.round(STRIKE_SECONDS * com.avatarbending.primitive.AnimationBinding.TICKS_PER_SECOND);

    @Override public String id() { return ID; }
    @Override public String family() { return FlameShield.ID; }
    @Override public AbilityVariant variant() { return AbilityVariant.MODIFIER; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.ADEPT; }
    @Override public float chiCost() { return 12f; }
    @Override public int cooldownTicks() { return FireTimings.cooldown(id()); }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        // The wall rises on the strike beat of the release clip (after the placing sweep); the aim is read then.
        var ramp = FlameShield.ramp(ctx);
        var abilityId = ctx.abilityId();
        float damage = FireDamage.scale(player, ctx.state(), FlameShieldMath.WALL_DAMAGE);
        DelayedCasts.schedule(player.server, STRIKE_TICKS, player, () -> {
            if (player.isRemoved() || !player.isAlive() || player.serverLevel() != level) return;
            place(player, level, abilityId, damage, ramp);
        });

        // The cast flourish at the caster's raised hands. A player-emitter play at cast time is the
        // cast start (R29): it is what carries this variant's release clip to every viewer.
        ctx.vfx().play(FlameShieldVfx.cast(player.getEyePosition().add(0, 0.4, 0), FlameShield.ramp(ctx), 0.0));

        FireCues.play(level, player, "flame_shield_wall.cast");
    }

    private static void place(ServerPlayer player, ServerLevel level, net.minecraft.resources.ResourceLocation abilityId,
                              float damage, com.avatarbending.primitive.VfxRamp ramp) {
        Vec3 look = player.getLookAngle();
        double[] dir = FlameShieldMath.horizontalDirection(look.x, look.z, player.getYRot());

        // How far ahead: stop short of whatever is in the way (a horizontal block clip at chest height).
        Vec3 from = new Vec3(player.getX(), player.getY() + 0.6, player.getZ());
        double probe = FlameShieldMath.WALL_RANGE + FlameShieldMath.WALL_STANDOFF;
        BlockHitResult hit = level.clip(new ClipContext(from,
                from.add(dir[0] * probe, 0, dir[1] * probe),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double obstacle = hit.getType() == HitResult.Type.MISS ? Double.POSITIVE_INFINITY
                : from.distanceTo(hit.getLocation());
        double distance = FlameShieldMath.wallDistance(obstacle);

        double x = player.getX() + dir[0] * distance;
        double z = player.getZ() + dir[1] * distance;
        double y = groundY(level, x, player.getY(), z);
        // The wall faces the caster: its normal is the direction the caster looks along.
        Vec3 foot = new Vec3(x, y, z);

        FlameShieldConstruct.spawnShield(player, abilityId, FlameShieldConstruct.Mode.WALL, foot,
                FlameShieldMath.WALL_LIFE_TICKS,
                damage,
                ramp, dir[0], dir[1]);
    }

    /**
     * The top of the ground under (x, z): scanning down from the cell at the caster's feet level
     * (so a one block step is climbed, a ceiling is never mistaken for ground), the first block
     * with a collision shape. Falls back to the caster's feet when there is none within
     * {@value FlameShieldMath#WALL_FLOOR_SCAN} blocks (a pit or a ledge: the wall stands level).
     */
    static double groundY(ServerLevel level, double x, double feetY, double z) {
        int startY = (int) Math.floor(feetY + 0.01);
        for (int dy = 0; dy <= FlameShieldMath.WALL_FLOOR_SCAN; dy++) {
            BlockPos pos = BlockPos.containing(x, startY - dy, z);
            BlockState state = level.getBlockState(pos);
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (!shape.isEmpty()) return pos.getY() + shape.max(Direction.Axis.Y);
        }
        return feetY;
    }
}
