package com.avatarbending.entity.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.fire.FireballBarrageCurve;
import com.avatarbending.ability.fire.FireballBarrageVfx;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import com.avatarbending.registry.FireEntities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * One dart of Fireball Barrage (canon "fireball barrage / cloud of flame darts", Fire spec ability 3).
 * A {@link FireProjectileConstruct} (ruling R-PROJ: no hand-rolled bolts) with two differences,
 * both through the base class's hooks:
 * <ul>
 *   <li>it {@linkplain #ignoresHurtFrames() ignores the target's hurt frames}: a volley is several
 *       small darts in quick succession at the same creature, and each must land its own hit
 *       (vanilla's 10-tick window would otherwise swallow every dart after the first);</li>
 *   <li>it ignites blocks only when it was thrown with a block budget (the scatter variant: "darts
 *       that start fires"); the primary's darts burn out on impact without editing anything;</li>
 *   <li>its flight effect is a lean small-dart look ({@link FireballBarrageVfx#dartFlight}), since
 *       up to nine of them fly at once.</li>
 * </ul>
 * Everything else - swept collision, owner immunity, range, expiry, persistence - is the base
 * class. Spawn it with {@link #throwDart}.
 */
public class FireDartConstruct extends FireProjectileConstruct {

    public FireDartConstruct(EntityType<? extends FireDartConstruct> type, Level level) {
        super(type, level);
    }

    /** Throws a dart for {@code owner}: same muzzle/wall rules as {@link #launch}. */
    public static FireDartConstruct throwDart(ServerPlayer owner, ResourceLocation abilityId,
                                              Params params, int lifeTicks) {
        return launchAs(FireEntities.FIRE_DART.get(), owner, abilityId, params, lifeTicks);
    }

    /**
     * Throws a dart that leaves {@code hand} (the scatter's claw: every rod of a throw starts at ONE
     * hand); a block between the eye and the hand starts it at the eye, as for the muzzle.
     */
    public static FireDartConstruct throwDartFrom(ServerPlayer owner, ResourceLocation abilityId,
                                                  Params params, int lifeTicks, Vec3 hand) {
        return launchFrom(FireEntities.FIRE_DART.get(), owner, abilityId, params, lifeTicks,
                owner.getEyePosition(), hand);
    }

    @Override
    protected boolean ignoresHurtFrames() { return true; }

    @Override
    protected boolean ignitesBlocks() { return false; } // no vanilla fire blocks: see onBlockHit

    /**
     * The scatter's "darts that start fires": the world effects of spec 5.4 on the block hit (ice
     * melts, snow and foliage burn away, a candle is lit), and a construct-owned ground flame
     * (toolkit visuals, no block placed) where the dart landed: it hurts and ignites what stands in
     * it for a small fraction of the dart's damage and goes out after
     * {@link FireballBarrageCurve#FLAME_LIFE_TICKS} ticks.
     */
    @Override
    protected void onBlockHit(ServerLevel level, ServerPlayer owner, BlockHitResult hit) {
        Params p = params();
        if (p == null || p.blockBudget() <= 0) return;
        FireWorldEdit.affect(level, owner, hit.getBlockPos(), hit.getDirection(), new BlockEditBudget(p.blockBudget()));
        BlockPos spot = groundSpot(level, hit.getBlockPos().relative(hit.getDirection()));
        if (spot == null) return;
        Vec3 at = Vec3.atBottomCenterOf(spot);
        double min = FireballBarrageCurve.FLAME_MIN_SPACING;
        boolean crowded = !level.getEntitiesOfClass(BlazingRingFlamesConstruct.class, new AABB(at, at).inflate(min),
                f -> owner.getUUID().equals(f.ownerId()) && f.position().distanceToSqr(at) < min * min).isEmpty();
        if (crowded) return;
        BlazingRingFlamesConstruct.spawnFlame(owner, abilityId(), at,
                p.damage() * FireballBarrageCurve.FLAME_DAMAGE_FRACTION, p.ramp(),
                FireballBarrageCurve.FLAME_LIFE_TICKS);
    }

    /** The air cell resting on the ground at or below {@code from} (up to four down); null if none. */
    @Nullable
    private static BlockPos groundSpot(ServerLevel level, BlockPos from) {
        BlockPos pos = from;
        for (int i = 0; i <= 4; i++, pos = pos.below()) {
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) return null;
            if (level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) return pos;
        }
        return null;
    }

    @Override
    protected VfxSpec flightSpec() {
        // A dart that starts fires is a rod of the scatter's claw; the primary's darts stay small balls.
        if (params().blockBudget() > 0) {
            return FireballBarrageVfx.clawFlight(params().ramp(), params().power(), params().direction());
        }
        return FireballBarrageVfx.dartFlight(params().ramp(), params().power());
    }
}
