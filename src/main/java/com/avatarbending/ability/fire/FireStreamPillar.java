package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.entity.fire.FirePillarConstruct;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.server.DelayedCasts;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The SHIFT variant of {@link FireStream}: the fire pillar. Canon: the White Lotus master at Ba Sing Se throws
 * both arms up and out, sweeps them down, and tall narrow columns of fire roar up from the ground at the
 * target one after another. Area denial: the aimed point (a creature on the look line if there is one, else the
 * ground at the end of the look ray) gets a column {@value FirePillarMath#HEIGHT} blocks tall that stands
 * 1.8 s; two smaller columns follow it at its sides, {@value FirePillarMath#STAGGER_TICKS} ticks apart. See
 * {@link FirePillarConstruct} for what a column does to what stands in it. No vanilla fire blocks.
 *
 * <p>SHIFT is the fire_stream family's free third input (the root is the stream, R the tracking missile).
 * Animation: {@code fire_stream_pillar_release}, arms thrown up and out, then swept down; the columns rise on
 * the downward sweep ({@link #STRIKE_SECONDS}).
 */
public class FireStreamPillar implements ServerAbility {
    public static final String ID = "avatarbending:fire_stream_pillar";
    public static final String RELEASE_CLIP = "avatarbending:fire_stream_pillar_release";

    /** Seconds into the clip of the downward sweep, when the first column erupts. Must match the clip's key. */
    public static final float STRIKE_SECONDS = FireTimings.FIRE_STREAM_PILLAR_STRIKE_SECONDS;
    public static final int STRIKE_TICKS = Math.round(STRIKE_SECONDS * AnimationBinding.TICKS_PER_SECOND);

    @Override public String id() { return ID; }
    @Override public Element element() { return Element.FIRE; }
    @Override public MasteryTier requiredTier() { return MasteryTier.NOVICE; }
    @Override public float chiCost() { return 14f; }
    @Override public int cooldownTicks() { return FireTimings.cooldown(id()); }
    @Override public String family() { return FireStream.ID; }
    @Override public AbilityVariant variant() { return AbilityVariant.SHIFT; }

    @Override
    public void execute(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        VfxRamp ramp = FirePassives.rampFor(ctx.state());
        float damage = FireDamage.scale(player, ctx.state(), FirePillarMath.DAMAGE);
        float satelliteDamage = FireDamage.scale(player, ctx.state(), FirePillarMath.SATELLITE_DAMAGE);

        // The aim is read at the cast: a precursor (ground glow, a few sparks, a rumble) shows at the spot from the
        // release tick, and the first column erupts there on the slam (STRIKE_TICKS later).
        Vec3 target = aimPoint(level, player);
        Vec3 look = player.getLookAngle();
        DelayedCasts.schedule(player.server, STRIKE_TICKS, player, () -> {
            if (player.isRemoved() || !player.isAlive() || player.serverLevel() != level) return;
            FirePillarConstruct.spawnColumn(player, ctx.abilityId(), target, damage, FirePillarMath.HEIGHT, ramp);
            for (int i = 1; i < FirePillarMath.COLUMNS; i++) {
                double[] off = FirePillarMath.satelliteOffset(i, look.x, look.z);
                int index = i;
                Vec3 at = groundAt(level, target.x + off[0], target.y, target.z + off[1]);
                // each side column shows its own precursor for PRECURSOR_TICKS before it erupts
                DelayedCasts.schedule(player.server, STRIKE_TICKS + FirePillarMath.STAGGER_TICKS * index
                        - FirePillarMath.PRECURSOR_TICKS, player, () -> {
                    if (player.isRemoved() || !player.isAlive() || player.serverLevel() != level) return;
                    precursor(ctx, level, at, ramp);
                });
                DelayedCasts.schedule(player.server, STRIKE_TICKS + FirePillarMath.STAGGER_TICKS * index, player, () -> {
                    if (player.isRemoved() || !player.isAlive() || player.serverLevel() != level) return;
                    FirePillarConstruct.spawnColumn(player, ctx.abilityId(), at, satelliteDamage,
                            FirePillarMath.HEIGHT * FirePillarMath.SATELLITE_HEIGHT_FACTOR, ramp);
                });
            }
        });

        // The cast-time play is the cast start (R29): it carries the pillar clip to every viewer.
        Vec3 eye = player.getEyePosition();
        ctx.vfx().play(FirePillarVfx.cast(eye.add(player.getLookAngle().scale(0.6)).add(0, -0.5, 0), ramp));
        precursor(ctx, level, target, ramp); // after the cast play (which starts the clip), from the release tick
    }

    /** The warning at a spot a column is about to erupt from: a glow ring and sparks, and a ground rumble. */
    private static void precursor(AbilityContext ctx, ServerLevel level, Vec3 at, VfxRamp ramp) {
        new com.avatarbending.network.ServerVfxEmitter(ctx.player(), ctx.abilityId()).playFollowUp(FirePillarVfx.precursor(at, ramp));
        com.avatarbending.sound.FireCues.play(level, at, "fire_stream_pillar.impact");
    }

    /**
     * Where the first column stands: on the ground under the first creature on the look line within
     * {@link FirePillarMath#RANGE}, else on the block the ray hits, else on the ground below the end of the ray.
     */
    static Vec3 aimPoint(ServerLevel level, ServerPlayer player) {
        LivingEntity creature = Targeting.raycastEntity(player, FirePillarMath.RANGE);
        if (creature != null) return groundAt(level, creature.getX(), creature.getY() + 0.1, creature.getZ());
        BlockHitResult hit = Targeting.raycastBlock(player, FirePillarMath.RANGE);
        Vec3 at = hit.getLocation();
        if (hit.getType() == HitResult.Type.BLOCK) {
            // the surface the ray hit: its top face stands on a floor, a wall or ceiling falls to the floor below it
            return groundAt(level, at.x, at.y + (hit.getDirection().getStepY() > 0 ? 0.1 : -0.1), at.z);
        }
        return groundAt(level, at.x, at.y, at.z);
    }

    /**
     * The top of the ground under (x, z), searched from 2 blocks above {@code y} down to 16 below it: the first
     * air block with a solid block under it. When there is none, {@code y} itself.
     */
    static Vec3 groundAt(ServerLevel level, double x, double y, double z) {
        int top = (int) Math.floor(y) + 2;
        int bottom = Math.max(level.getMinBuildHeight(), (int) Math.floor(y) - 16);
        for (int by = top; by >= bottom; by--) {
            BlockPos pos = new BlockPos((int) Math.floor(x), by, (int) Math.floor(z));
            if (!level.hasChunkAt(pos)) break;
            if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                    && !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty()) {
                return new Vec3(x, by, z);
            }
        }
        return new Vec3(x, y, z);
    }
}
