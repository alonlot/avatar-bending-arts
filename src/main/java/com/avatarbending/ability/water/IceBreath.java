package com.avatarbending.ability.water;

import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.sound.water.WaterSoundPlayer;
import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.CondensationRules;
import com.avatarbending.core.water.ConeMath;
import com.avatarbending.core.water.PhaseChangeRules;
import com.avatarbending.core.water.WaterDamage;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.VaporCloudConstruct;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * #10 Ice Breath (Adept). Canon: <i>ice breath</i>; <i>steam manipulation</i>;
 * <i>condensation</i>; <i>phase change</i> (gas). Zero arm motion - it works arm-bound
 * ({@code WaterPassives.allowedWhileArmsBound}) and, like Ice Claws, off pure condensation.
 * <ul>
 *   <li>L: a cone of freezing vapour ({@value CondensationRules#BREATH_RANGE} blocks,
 *       {@value CondensationRules#BREATH_HALF_ANGLE} degrees): real vanilla freeze ticks, a slow and
 *       a little cold damage on every creature in it, and every exposed water surface in the cone
 *       freezes into bent ice (D2 melt timer).</li>
 *   <li>hold L: a deep breath, then a lingering cloud of freezing mist where the bender looks
 *       ({@link VaporCloudConstruct.Kind#FREEZING_MIST}); the water under it freezes too.</li>
 *   <li>R: steam screen - the phase flipped the other way: up to three real water sources nearby
 *       are boiled away into a concealing fog ({@link VaporCloudConstruct.Kind#STEAM}) that blinds
 *       everyone inside but the bender, whom it hides. With nothing to boil, only a thin wisp.</li>
 *   <li>shift: condense vapour from the air to refill the water skin; with no skin, the water
 *       gathers in the hand as a small held mass (#1's).</li>
 * </ul>
 * Animation (spec): <b>zero arm motion</b>, and that is the point - deep diaphragmatic inhale,
 * shoulders dropping, chin tucked, a held beat, then a long exhale with the head driving forward and
 * the spine unrolling. Katara freezing Jet to a tree; Katara's steam cloud hiding a ship. The pose
 * reference has no image for it; clips in {@link WaterAnimations}.
 */
public final class IceBreath extends WaterAbility {
    public static final Spec BREATH = new Spec("ice_breath", AbilityVariant.PRIMARY, 9f, 30, WaterPhase.ICE);
    public static final Spec STEAM = new Spec("ice_breath_steam", AbilityVariant.MODIFIER, 10f, 80, WaterPhase.VAPOR);
    public static final Spec CONDENSE = new Spec("ice_breath_condense", AbilityVariant.SHIFT, 5f, 60, WaterPhase.VAPOR);
    static final String FAMILY = "ice_breath";
    public static final double RANGE = CondensationRules.BREATH_RANGE;
    public static final double HALF_ANGLE = CondensationRules.BREATH_HALF_ANGLE;
    /** How far the held breath reaches to set its mist. */
    public static final double MIST_REACH = 8;
    /** How far the steam screen looks for water to boil. */
    public static final int STEAM_REACH = 6;

    /** The held breath keeps blowing for {@code EXHALE_PULSES * EXHALE_GAP_TICKS} ticks after it leaves the mouth. */
    public static final int EXHALE_PULSES = 6;
    public static final int EXHALE_GAP_TICKS = 2;

    public IceBreath(Spec spec) { super(spec); }

    /** The family's three registered instances (L, R, shift), root first. */
    public static List<WaterAbility> variants() {
        return List.of(new IceBreath(BREATH), new IceBreath(STEAM), new IceBreath(CONDENSE));
    }

    /** Only L reads the hold (the mist); R and shift are presses. */
    @Override
    public boolean usesCharge() { return variant() == AbilityVariant.PRIMARY; }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "windup", 0.7f);
        if (!WaterSourceDraw.takeHeldDrawn(this, player)) WaterSourceDraw.playFor(this, player);
        switch (variant()) {
            case PRIMARY -> {
                if (held(ctx)) mist(ctx, power);
                else breathe(ctx, power);
            }
            case MODIFIER -> steam(ctx, power);
            case SHIFT -> condense(ctx);
        }
    }

    private static void breathe(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_BREATH, 1f);
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "release", 0.9f);
        for (LivingEntity e : Targeting.cone(player, RANGE, HALF_ANGLE)) {
            if (!e.hurt(WaterDamage.source(player), power.damage(1.5f))) continue;
            e.setTicksFrozen(CondensationRules.chill(e.getTicksFrozen(), e.getTicksRequiredToFreeze(),
                    CondensationRules.BREATH_CHILL));
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            e.clearFire();
        }
        Vec3 mouth = player.getEyePosition();
        ctx.vfx().play(IceBreathVfx.breath(mouth, player.getLookAngle(), RANGE, HALF_ANGLE));
        List<BlockPos> frozen = freezeSurfacesInCone(level, player, power.freeze());
        for (BlockPos p : frozen) ctx.vfx().play(IceBreathVfx.frostAt(Vec3.atCenterOf(p).add(0, 0.5, 0)));
        if (!frozen.isEmpty()) {
            Vec3 first = Vec3.atCenterOf(frozen.get(0));
            WaterSoundCues.play(level, first, WaterSoundCues.Cue.ICE_FREEZE, 0.8f);
            WaterSoundCues.playFamily(level, first, FAMILY, "impact", 0.8f);
            WaterSoundPlayer.play(level, first.x, first.y, first.z, WaterSoundCatalog.FROST_SPREAD, 0.6f, 1f);
        }
    }

    private static void mist(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        ctx.vfx().play(IceBreathVfx.inhale(player.getEyePosition()));
        BlockHitResult aim = Targeting.lookBlock(player, MIST_REACH);
        Vec3 at = aim.getLocation();
        BlockPos centre = aim.getType() == HitResult.Type.BLOCK
                ? aim.getBlockPos().relative(aim.getDirection())   // CONTROLLER_RULES 7
                : BlockPos.containing(at);                          // a miss ends in open air
        Vec3 cloudAt = Vec3.atBottomCenterOf(centre).add(0, 0.6, 0);
        double radius = CondensationRules.mistRadius(power.scale());
        VaporCloudConstruct cloud = WaterConstruct.spawnFor(level, WaterEntities.VAPOR_CLOUD.get(), player,
                ctx.abilityId(), cloudAt, CondensationRules.MIST_TICKS, WaterPhase.VAPOR, (float) radius);
        cloud.setup(VaporCloudConstruct.Kind.FREEZING_MIST, radius);
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_BREATH, 1f);
        WaterSoundCues.playFamily(level, cloudAt, FAMILY, "release", 0.9f);
        // A long exhale from the mouth that builds the cloud: the stream runs out for most of a second and the cloud
        // thickens behind it (the cloud's own look fades in over the same ticks).
        Vec3 mouth = player.getEyePosition();
        Vec3 toCloud = cloudAt.subtract(mouth);
        double reach = Math.min(MIST_REACH, toCloud.length() + 1);
        ctx.vfx().play(IceBreathVfx.breath(mouth, toCloud, reach, 15));
        for (int i = 1; i <= EXHALE_PULSES; i++) {
            StrikeTimer.schedule(level, i * EXHALE_GAP_TICKS, () -> {
                if (!player.isRemoved()) ctx.vfx().play(IceBreathVfx.exhale(player.getEyePosition(), toCloud, reach));
            });
        }
        // Frost settles on whoever stands in the mist, once it has built and again as it lingers.
        double frostR = radius + 1;
        for (int delay : new int[]{12, 36, 64}) {
            StrikeTimer.schedule(level, delay, () -> {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                        new net.minecraft.world.phys.AABB(cloudAt, cloudAt).inflate(frostR, 2.5, frostR),
                        t -> t != player && t.isAlive())) {
                    ctx.vfx().play(IceBreathVfx.frostOn(e.position(), e.getBbHeight(), e.getBbWidth()));
                }
            });
        }
        List<BlockPos> frozen = freezeSurfacesNear(level, player, centre, (int) Math.ceil(radius), power.freeze());
        for (BlockPos p : frozen) ctx.vfx().play(IceBreathVfx.frostAt(Vec3.atCenterOf(p).add(0, 0.5, 0)));
    }

    /**
     * Freezes every water source with open air above it inside the breath cone from the eye along
     * the look, nearest first, at most {@value CondensationRules#BREATH_FREEZE_BUDGET}; the breath
     * must be able to reach the surface (no freezing through walls). Returns the frozen positions.
     */
    public static List<BlockPos> freezeSurfacesInCone(ServerLevel level, ServerPlayer player, PhaseChangeRules.Freeze freeze) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        BlockPos c = BlockPos.containing(eye);
        int r = (int) Math.ceil(RANGE);
        List<BlockPos> candidates = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) {
            if (!isSurface(level, pos)) continue;
            Vec3 top = Vec3.atCenterOf(pos).add(0, 0.4, 0);
            if (!ConeMath.inCone(eye.x, eye.y, eye.z, look.x, look.y, look.z, top.x, top.y, top.z,
                    RANGE + 0.5, HALF_ANGLE)) continue;
            if (!reaches(level, player, eye, top, pos)) continue;
            candidates.add(pos.immutable());
        }
        candidates.sort((a, b) -> Double.compare(Vec3.atCenterOf(a).distanceToSqr(eye), Vec3.atCenterOf(b).distanceToSqr(eye)));
        BlockEditBudget budget = WaterWorldEdit.budget(CondensationRules.BREATH_FREEZE_BUDGET);
        List<BlockPos> frozen = new ArrayList<>();
        for (BlockPos pos : candidates) {
            if (budget.exhausted()) break;
            if (WaterWorldEdit.freeze(level, player, pos, Direction.UP, budget, freeze)) frozen.add(pos);
        }
        return frozen;
    }

    private static List<BlockPos> freezeSurfacesNear(ServerLevel level, ServerPlayer player, BlockPos center, int r,
                                                     PhaseChangeRules.Freeze freeze) {
        BlockEditBudget budget = WaterWorldEdit.budget(16);
        List<BlockPos> frozen = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -2, -r), center.offset(r, 1, r))) {
            if (budget.exhausted()) break;
            if (pos.distSqr(center) > (double) (r + 1) * (r + 1)) continue;
            if (isSurface(level, pos) && WaterWorldEdit.freeze(level, player, pos.immutable(), Direction.UP, budget, freeze)) {
                frozen.add(pos.immutable());
            }
        }
        return frozen;
    }

    /** A water source whose top is open to the air (the breath freezes surfaces, not depths). */
    private static boolean isSurface(ServerLevel level, BlockPos pos) {
        var s = level.getBlockState(pos);
        return s.is(Blocks.WATER) && s.getFluidState().isSource() && level.getBlockState(pos.above()).isAir();
    }

    /** Nothing solid between the mouth and the surface (fluids do not block the breath). */
    private static boolean reaches(ServerLevel level, ServerPlayer player, Vec3 eye, Vec3 top, BlockPos pos) {
        BlockHitResult hit = level.clip(new ClipContext(eye, top, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(pos);
    }

    private static void steam(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        BlockEditBudget budget = WaterWorldEdit.budget(CondensationRules.STEAM_MAX_BOIL);
        List<BlockPos> boiled = new ArrayList<>();
        for (int i = 0; i < CondensationRules.STEAM_MAX_BOIL; i++) {
            BlockPos source = nearestWater(player);
            if (source == null || !WaterWorldEdit.evaporate(level, player, source, budget)) break;
            boiled.add(source);
            ctx.vfx().play(IceBreathVfx.boil(Vec3.atCenterOf(source).add(0, 0.5, 0)));
        }
        Vec3 at = boiled.isEmpty()
                ? Targeting.lookPoint(player, 3)
                : Vec3.atCenterOf(boiled.get(0)).add(0, 1, 0);
        // A big water body in reach makes a fog bank: the cloud sits over the body's middle and is far wider.
        int water = WaterSources.countWater(level, player.blockPosition(), FOG_REACH, 3, 1);
        if (CondensationRules.isFogBody(water)) at = fogCentre(level, player, water, at);
        double radius = CondensationRules.fogRadius(water, boiled.size(), power.scale());
        VaporCloudConstruct cloud = WaterConstruct.spawnFor(level, WaterEntities.VAPOR_CLOUD.get(), player,
                ctx.abilityId(), at, CondensationRules.steamTicks(boiled.size(), water), WaterPhase.VAPOR, (float) radius);
        cloud.setup(VaporCloudConstruct.Kind.STEAM, radius);
        WaterSoundCues.play(level, at, WaterSoundCues.Cue.STEAM, 1f);
        WaterSoundCues.playFamily(level, at, FAMILY, "release", 0.8f);
    }

    /** How far (blocks, horizontally) the steam looks for a water body big enough to become a fog bank. */
    public static final int FOG_REACH = 10;

    /** The fog bank's centre: just above the middle of the water sources in reach (their mean position). */
    private static Vec3 fogCentre(ServerLevel level, ServerPlayer player, int water, Vec3 fallback) {
        BlockPos c = player.blockPosition();
        double sx = 0, sy = Double.NEGATIVE_INFINITY, sz = 0;
        int n = 0;
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-FOG_REACH, -3, -FOG_REACH), c.offset(FOG_REACH, 1, FOG_REACH))) {
            var s = level.getBlockState(pos);
            if (!(s.is(Blocks.WATER) && s.getFluidState().isSource())) continue;
            sx += pos.getX() + 0.5;
            sz += pos.getZ() + 0.5;
            sy = Math.max(sy, pos.getY());
            n++;
        }
        if (n == 0) return fallback;
        return new Vec3(sx / n, sy + 1.0, sz / n);
    }

    /** The nearest water SOURCE the bender can see within {@link #STEAM_REACH} (only liquid boils). */
    private static BlockPos nearestWater(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        BlockPos c = player.blockPosition();
        int r = STEAM_REACH;
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) {
            double d = pos.distSqr(c);
            if (d > (double) r * r || d >= bestD) continue;
            var s = level.getBlockState(pos);
            if (!(s.is(Blocks.WATER) && s.getFluidState().isSource())) continue;
            if (!WaterSources.inSight(level, player, eye, pos)) continue;
            best = pos.immutable();
            bestD = d;
        }
        return best;
    }

    private static void condense(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 hands = IceClaws.hand(player, 0);
        ctx.vfx().play(IceBreathVfx.condense(hands));
        int added = WaterSources.fillSkin(player, CondensationRules.CONDENSE_CHARGES);
        if (added == 0) {
            WaterMassConstruct mass = WaterConstructs.heldMass(player);
            if (mass == null) {
                mass = WaterConstruct.spawnFor(level, WaterEntities.WATER_MASS.get(), player, ctx.abilityId(),
                        player.getEyePosition().add(player.getLookAngle().scale(1.6)),
                        WaterMassConstruct.LIFE_TICKS, WaterPhase.LIQUID, 0.6f);
                mass.setVolume(1);
            } else if (mass.phase() == WaterPhase.LIQUID) {
                mass.setVolume(mass.volume() + 1);
            }
        }
        WaterSoundCues.play(level, hands, WaterSoundCues.Cue.DRAW, 0.6f);
        WaterSoundCues.playFamily(level, hands, FAMILY, "release", 0.5f);
    }
}
