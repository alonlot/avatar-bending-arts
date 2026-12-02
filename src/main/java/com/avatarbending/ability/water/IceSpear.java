package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.IceSpearRules;
import com.avatarbending.core.water.WaterDamage;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct.Kind;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * #7 Ice Spear (Adept). Canon: <i>ice spear</i>; <i>ice disc</i>; <i>ice projectiles</i>;
 * <i>iceberg spike</i>.
 * <ul>
 *   <li>L: freeze a stream into a spike and fire it - the held mass (#1) becomes the spear, else one
 *       real source block is drawn for it; it flies true and leaves packed ice where it strikes
 *       ({@code Kind.ICE_SPEAR}).</li>
 *   <li>hold L: <b>iceberg spike</b> - packed-ice spikes erupt upward out of the water or ice beneath
 *       the target (two blocks tall, three at a full hold) on every side that has water or ice,
 *       striking it and throwing it into the air. Over dry ground nothing rises (canon: the spike
 *       comes from water beneath).</li>
 *   <li>R: a flat fan of {@value IceSpearRules#DISC_COUNT} ice discs. The freeze is audible (spec 7).</li>
 *   <li>shift: plant a spear in the surface aimed at as a climbable anchor - a pointed ice shaft
 *       standing out of that face (the {@code ice_spear_anchor} block), driven in on the throw's strike beat (1D {@code Targeting.surfacePick}, row E10).</li>
 * </ul>
 * Only L reads the hold. Animation (spec): <b>Turn and Strike with Heel (Chuan Shen Teng Chiao)</b> -
 * pivot on the ball of the rear foot, wrists cross at the chest and then split apart as the heel
 * kicks out; the spike leaves along the line of the front arm at the instant the heel lands. Pakku
 * firing on Katara; Katara's spear stopped an inch from Yon Rha; the Northern Tribe's offshore
 * spikes. Scroll WS-3 figs 8 / 9 / 10; clips in {@link WaterAnimations}.
 */
public final class IceSpear extends WaterAbility {
    public static final Spec SPEAR = new Spec("ice_spear", AbilityVariant.PRIMARY, 12f, 30, WaterPhase.ICE);
    public static final Spec DISCS = new Spec("ice_spear_discs", AbilityVariant.MODIFIER, 14f, 40, WaterPhase.ICE);
    public static final Spec ANCHOR = new Spec("ice_spear_anchor", AbilityVariant.SHIFT, 5f, 20, WaterPhase.ICE);
    static final String FAMILY = "ice_spear";

    public IceSpear(Spec spec) { super(spec); }

    /** The family's three registered instances (L, R, shift), root first. */
    public static List<WaterAbility> variants() {
        return List.of(new IceSpear(SPEAR), new IceSpear(DISCS), new IceSpear(ANCHOR));
    }

    @Override
    public boolean usesCharge() { return variant() == AbilityVariant.PRIMARY; }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "windup", 0.8f);
        switch (variant()) {
            // The spear, the spike and the discs leave on the clip's strike beat (the heel kick), not the press.
            case PRIMARY -> WaterStrikes.onStrike(player, id(), () -> {
                if (held(ctx)) spike(ctx, power);
                else spear(ctx, power);
            }, refundOnDrop(ctx));
            case MODIFIER -> WaterStrikes.onStrike(player, id(), () -> discs(ctx, power), refundOnDrop(ctx));
            case SHIFT -> WaterStrikes.onStrike(player, id(), () -> anchor(ctx, power), refundOnDrop(ctx));
        }
    }

    /**
     * The water for one frozen projectile: the held mass (consumed; its size returned), else one
     * real source block drawn out of the world (NaN returned: default size).
     */
    private static float takeWater(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 hands = WaterProjectileConstruct.muzzle(player, player.getLookAngle());
        WaterMassConstruct held = WaterConstructs.heldMass(player);
        if (held != null) {
            float size = held.size();
            held.discard();
            return size;
        }
        BlockPos source = WaterSources.nearestDrawable(player, WaterSources.DRAW_RADIUS);
        if (source != null && WaterWorldEdit.drawSource(level, player, source,
                StreamTheWater.faceToward(player, source), WaterWorldEdit.budget(1))) {
            ctx.vfx().play(StreamTheWaterVfx.draw(Vec3.atCenterOf(source), hands, 0.6f));
        }
        return Float.NaN;
    }

    private static void spear(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float size = IceSpearRules.spearSize(takeWater(ctx));
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_FREEZE, 0.7f);
        WaterProjectileConstruct p = WaterBullet.fire(player, ctx.abilityId(), Kind.ICE_SPEAR, WaterPhase.ICE, size, power);
        ctx.vfx().play(IceSpearVfx.form(WaterProjectileConstruct.muzzle(player, p.velocity()), p.velocity()));
    }

    private static void discs(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        takeWater(ctx);
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_FREEZE, 0.8f); // spec 7: every R press
        Vec3 aim = WaterCast.aim(player, power.spreadDegrees());
        for (int i = 0; i < IceSpearRules.DISC_COUNT; i++) {
            Vec3 dir = aim.yRot((float) Math.toRadians(IceSpearRules.discYawOffset(i)));
            WaterProjectileConstruct disc = WaterConstruct.spawnFor(level, WaterEntities.WATER_PROJECTILE.get(), player,
                    ctx.abilityId(), WaterProjectileConstruct.muzzle(player, dir), WaterProjectileConstruct.LIFE_TICKS,
                    WaterPhase.ICE, IceSpearRules.DISC_SIZE);
            disc.launch(Kind.ICE_DISC, dir, power.damage(Kind.ICE_DISC.baseDamage()));
        }
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "release", 0.9f);
        ctx.vfx().play(IceSpearVfx.fan(WaterProjectileConstruct.muzzle(player, aim), aim));
    }

    private static void spike(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        int height = IceSpearRules.spikeHeight(charge(ctx));
        LivingEntity target = Targeting.raycastEntity(player, IceSpearRules.SPIKE_RANGE);
        BlockPos at;
        if (target != null) {
            at = target.blockPosition();
        } else {
            BlockHitResult look = player.serverLevel().clip(new net.minecraft.world.level.ClipContext(
                    player.getEyePosition(), player.getEyePosition().add(player.getLookAngle().scale(IceSpearRules.SPIKE_RANGE)),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.SOURCE_ONLY, player));
            if (look.getType() != HitResult.Type.BLOCK) return;
            at = look.getBlockPos();
        }
        icebergSpike(ctx, player, target, at, power, height);
    }

    /**
     * Raises packed-ice spikes {@code height} tall around {@code feet} (the four sides, and the spot
     * itself when no creature stands in it) wherever there is water or ice at or just below that spot,
     * then strikes and throws {@code target}. Returns the number of columns raised (0 over dry ground).
     */
    public static int icebergSpike(AbilityContext ctx, ServerPlayer player, LivingEntity target, BlockPos feet,
                                   WaterCast.Power power, int height) {
        ServerLevel level = player.serverLevel();
        BlockEditBudget budget = WaterWorldEdit.budget(5 * height);
        int columns = 0;
        BlockPos[] bases = new BlockPos[5];
        int k = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) bases[k++] = feet.relative(side);
        bases[k] = feet;
        for (BlockPos spot : bases) {
            BlockPos base = waterAt(level, spot);
            if (base == null) continue;
            int placed = 0;
            for (int y = 0; y < height; y++) {
                BlockPos p = base.above(y);
                if (occupied(level, p)) break;
                if (!WaterWorldEdit.placeIce(level, player, p, Direction.UP, budget, power.freeze(), true,
                        WaterWorldEdit.NO_CAP)) break;
                placed++;
            }
            if (placed > 0) {
                columns++;
                ctx.vfx().play(IceSpearVfx.eruption(Vec3.atBottomCenterOf(base), placed));
            }
        }
        Vec3 c = Vec3.atBottomCenterOf(feet);
        if (columns == 0) {
            // Dry ground: frost cracks across it and nothing rises (canon: the spike needs water beneath).
            ctx.vfx().play(IceSpearVfx.fizzle(c));
            WaterSoundCues.play(level, c, WaterSoundCues.Cue.CREEPING_ICE, 0.7f);
            return 0;
        }
        WaterSoundCues.play(level, c, WaterSoundCues.Cue.ICE_FREEZE, 1f);
        WaterSoundCues.playFamily(level, c, FAMILY, "impact", 1f);
        if (target != null && target.hurt(WaterDamage.source(player), power.damage(IceSpearRules.SPIKE_DAMAGE))) {
            target.setDeltaMovement(target.getDeltaMovement().x, IceSpearRules.launch(height), target.getDeltaMovement().z);
            target.hurtMarked = true;
        }
        return columns;
    }

    /** The water or ice block AT {@code spot}, or just below it; null over dry ground. */
    private static BlockPos waterAt(ServerLevel level, BlockPos spot) {
        for (BlockPos p : new BlockPos[] {spot, spot.below()}) {
            BlockState s = level.getBlockState(p);
            if (s.is(Blocks.WATER) || s.is(BlockTags.ICE)) {
                // a surface already frozen still lets the spike rise from it: start above solid ice
                return s.is(Blocks.WATER) ? p : p.above();
            }
        }
        return null;
    }

    /** Never entomb a creature in a spike. */
    private static boolean occupied(ServerLevel level, BlockPos pos) {
        return !level.getEntitiesOfClass(LivingEntity.class, new AABB(pos), LivingEntity::isAlive).isEmpty();
    }

    private static void anchor(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Targeting.SurfacePick pick = Targeting.surfacePick(player, IceSpearRules.ANCHOR_REACH);
        if (pick == null) return;
        takeWater(ctx);
        BlockPos spot = pick.adjacent();
        if (occupied(level, spot)) return;
        if (WaterWorldEdit.placeAnchor(level, player, spot, pick.face(), WaterWorldEdit.budget(1), power.freeze())) {
            Vec3 at = Vec3.atCenterOf(spot);
            WaterSoundCues.play(level, at, WaterSoundCues.Cue.ICE_FREEZE, 0.9f);
            WaterSoundCues.playFamily(level, at, FAMILY, "impact", 0.7f);
            ctx.vfx().play(IceSpearVfx.anchor(at, WaterProjectileConstruct.muzzle(player, player.getLookAngle())));
        }
    }
}
