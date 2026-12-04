package com.avatarbending.ability.water;

import com.avatarbending.server.DelayedCasts;
import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.IcePrisonRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.CreepingIceConstruct;
import com.avatarbending.entity.water.IceShellConstruct;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * #8 Ice Prison (Adept). Canon: <i>ice prison</i>; <i>ice dome</i>; <i>ice cover</i>; <i>quiet grip
 * of ice</i>; <i>creeping ice</i>; <i>ice line</i>. All its ice is real and melts on the D2 timer.
 * <ul>
 *   <li>L: <b>creeping ice</b> races along the ground toward the target ({@link CreepingIceConstruct}),
 *       freezing the water it crosses, and locks the target's feet in ice shackles.</li>
 *   <li>hold L: <b>ice dome</b> - envelop the target in water, then seal it: a round shell of real ice
 *       ({@link IcePrisonRules#dome}) two blocks out, roofed. Sealed around the look point if no
 *       creature is aimed at.</li>
 *   <li>R: <b>ice prison</b> - full encasement: ice on every side of the target's body, over its
 *       head and under its feet, and its <b>arms bound</b> (spec 2.1, {@link ArmBinding}: a bound
 *       bender loses arm bending - Katara pinning Azula). High chi. The freeze is audible. When the caster
 *       stands in water and the target is within {@value IcePrisonRules#JOINT_REACH} blocks, the caster is
 *       frozen too (<b>joint flash-freeze</b>) and breaks out after 1.5 s with a steam puff; the target stays bound.</li>
 *   <li>shift: <b>ice line</b> - a row of twisting ice columns rising one after another along the
 *       ground, striking and throwing whoever stands where one rises (Unalaq).</li>
 * </ul>
 * Only L reads the hold. Animation (spec): <b>Brush Left Knee and Twist Step (Tso Lou Hsi Yao Pu)</b> -
 * the left palm sweeps down and across the knee while the right palm pushes forward at head height
 * and the body steps in; the low sweep lays the creeping ice, the high push seals it. Katara's dome on
 * Zuko at the Spirit Oasis; Katara pinning Azula; Unalaq's ice line. Scroll WS-5; clips in
 * {@link WaterAnimations}.
 */
public final class IcePrison extends WaterAbility {
    public static final Spec CREEPING = new Spec("ice_prison", AbilityVariant.PRIMARY, 12f, 40, WaterPhase.ICE);
    public static final Spec ENCASE = new Spec("ice_prison_encase", AbilityVariant.MODIFIER, 22f, 120, WaterPhase.ICE);
    public static final Spec LINE = new Spec("ice_prison_line", AbilityVariant.SHIFT, 14f, 60, WaterPhase.ICE);
    static final String FAMILY = "ice_prison";

    public IcePrison(Spec spec) { super(spec); }

    /** The family's three registered instances (L, R, shift), root first. */
    public static List<WaterAbility> variants() {
        return List.of(new IcePrison(CREEPING), new IcePrison(ENCASE), new IcePrison(LINE));
    }

    @Override
    public boolean usesCharge() { return variant() == AbilityVariant.PRIMARY; }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "windup", 0.8f);
        // Where the water that freezes comes from, to the hands (by the encasement's strike beat; at once for the others).
        if (!WaterSourceDraw.takeHeldDrawn(this, player)) WaterSourceDraw.playFor(this, player);
        switch (variant()) {
            case PRIMARY -> {
                if (held(ctx)) dome(ctx, power);
                else creep(ctx, CreepingIceConstruct.Kind.CREEP);
            }
            // The encasement closes on the release clip's strike beat, not the press.
            case MODIFIER -> WaterStrikes.onStrike(player, id(), () -> encase(ctx, power), refundOnDrop(ctx));
            case SHIFT -> creep(ctx, CreepingIceConstruct.Kind.LINE);
        }
    }

    private static Vec3 flatLook(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        return flat.lengthSqr() < 1e-6 ? Vec3.directionFromRotation(0, player.getYRot()) : flat.normalize();
    }

    private static void creep(AbilityContext ctx, CreepingIceConstruct.Kind kind) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        LivingEntity target = kind == CreepingIceConstruct.Kind.CREEP
                ? Targeting.raycastEntity(player, IcePrisonRules.TARGET_RANGE) : null;
        Vec3 heading = target != null ? target.position().subtract(player.position()) : flatLook(player);
        Vec3 start = player.position().add(new Vec3(heading.x, 0, heading.z).normalize().scale(0.6));
        CreepingIceConstruct ice = WaterConstruct.spawnFor(level, WaterEntities.CREEPING_ICE.get(), player,
                ctx.abilityId(), new Vec3(start.x, player.getY(), start.z), 80, WaterPhase.ICE, 0.5f);
        ice.setup(kind, heading, IcePrisonRules.CREEP_RANGE, target);
        ctx.vfx().play(IcePrisonVfx.sweep(player.position(), heading));
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.CREEPING_ICE, 0.9f);
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "release", 0.9f);
    }

    /** The creature aimed at, or null. */
    private static LivingEntity aimed(ServerPlayer player) {
        return Targeting.raycastEntity(player, IcePrisonRules.TARGET_RANGE);
    }

    private static void dome(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        LivingEntity target = aimed(player);
        BlockPos feet;
        if (target != null) {
            feet = target.blockPosition();
        } else {
            BlockHitResult hit = Targeting.lookBlock(player, IcePrisonRules.TARGET_RANGE);
            if (hit.getType() != HitResult.Type.BLOCK) return;
            feet = hit.getBlockPos().relative(hit.getDirection()); // CONTROLLER_RULES 7
        }
        if (feet.closerThan(player.blockPosition(), IcePrisonRules.DOME_RADIUS + 1)) return; // never dome yourself in
        Vec3 c = Vec3.atBottomCenterOf(feet).add(0, 1.5, 0);
        // Water wraps the target first, then freezes from the bottom up into the dome: the rendered shell
        // (water envelope, then smooth ice) stands over the real ice blocks.
        spawnShell(player, ctx, feet, IceShellConstruct.Kind.DOME, (float) IcePrisonRules.DOME_RH + 0.55f,
                (float) IcePrisonRules.DOME_RV + 0.55f, IcePrisonRules.DOME_WATER_TICKS, IcePrisonRules.DOME_RISE_TICKS,
                Vec3.atBottomCenterOf(feet), 0);
        ctx.vfx().play(IcePrisonVfx.waterWrap(c, IcePrisonRules.DOME_RADIUS + 0.4));
        WaterSoundCues.play(level, c, WaterSoundCues.Cue.WHIP, 0.6f);
        freezeUp(ctx, player, feet, IcePrisonRules.dome(), power, IcePrisonRules.DOME_WATER_TICKS,
                IcePrisonRules.DOME_LAYER_TICKS, c, IcePrison.DOME_FROST_RADIUS, false);
        // The hold lands with the water (HOLD_APPLY_TICKS = 0): the dome walls are real ice within FREEZE_MAX_TICKS.
        // TODO FIGHTFEEL-CORE: a trap hit reaction (target pose, break-out burst) belongs to the combat core; the slow stays.
        if (target != null) target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, IcePrisonRules.LOCK_TICKS, 6));
    }

    private static void encase(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_FREEZE, 0.8f); // spec 7: every R press
        LivingEntity target = aimed(player);
        if (target == null) return;
        BlockPos feet = target.blockPosition();
        int height = Math.max(1, (int) Math.ceil(target.getBbHeight() - 0.01));
        Vec3 c = target.getBoundingBox().getCenter();
        // Frost flash at the feet, then ice climbs the body over about 0.3 s.
        ctx.vfx().play(IcePrisonVfx.encaseFlash(Vec3.atBottomCenterOf(feet), target.getBbHeight()));
        IceShellConstruct shell = spawnShell(player, ctx, feet, IceShellConstruct.Kind.ENCASE,
                target.getBbWidth() * 0.5f + 0.34f, target.getBbHeight() + 0.2f, 0, IcePrisonRules.ENCASE_RISE_TICKS,
                target.position(), IcePrisonRules.ENCASE_BIND_TICKS);
        shell.holdTarget(target);
        freezeUp(ctx, player, feet, IcePrisonRules.encase(height), power, IcePrisonRules.ENCASE_BLOCK_START_TICKS,
                IcePrisonRules.ENCASE_LAYER_TICKS, c,
                (float) Math.max(0.9, target.getBbHeight() * 0.6), true);
        if (IcePrisonRules.isJoint(standsInWater(player), player.distanceTo(target))) freezeCasterWith(ctx, player, target);
        ArmBinding.bind(target, IcePrisonRules.ENCASE_BIND_TICKS);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, IcePrisonRules.ENCASE_BIND_TICKS, 6));
        target.addEffect(new MobEffectInstance(MobEffects.JUMP, IcePrisonRules.ENCASE_BIND_TICKS, 128, false, false));
        target.setTicksFrozen(Math.max(target.getTicksFrozen(), target.getTicksRequiredToFreeze()));
        target.setDeltaMovement(Vec3.ZERO);
        target.hurtMarked = true;
    }

    /** Whether the caster stands in water or on a water source (the joint flash-freeze's condition). */
    static boolean standsInWater(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos feet = player.blockPosition();
        if (player.isInWater() || level.getFluidState(feet).is(FluidTags.WATER)) return true;
        BlockPos below = feet.below();
        return level.getBlockState(below).is(Blocks.WATER) && level.getFluidState(below).isSource();
    }

    /**
     * Joint flash-freeze (show: Katara and Azula frozen in one block of ice, Katara breaking out while Azula stays bound):
     * the caster is encased as well, her own shell standing {@link IcePrisonRules#JOINT_CASTER_FREE_TICKS} ticks. When it
     * ends the shell breaks, her arm binding and slow lift and a steam puff rises; the target keeps the full binding.
     */
    private static void freezeCasterWith(AbilityContext ctx, ServerPlayer caster, LivingEntity target) {
        int free = IcePrisonRules.JOINT_CASTER_FREE_TICKS;
        IceShellConstruct shell = spawnShell(caster, ctx, caster.blockPosition(), IceShellConstruct.Kind.ENCASE,
                caster.getBbWidth() * 0.5f + 0.34f, caster.getBbHeight() + 0.2f, 0, IcePrisonRules.ENCASE_RISE_TICKS,
                caster.position(), free + IceShellConstruct.FADE_TICKS + 2);
        shell.holdTarget(caster);
        shell.breakOutAt(free);
        ctx.vfx().play(IcePrisonVfx.encaseFlash(caster.position(), caster.getBbHeight()));
        ArmBinding.bind(caster, free + 2);
        caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, free, 6, false, false));
        caster.addEffect(new MobEffectInstance(MobEffects.JUMP, free, 128, false, false));
        // FIGHTFEEL-CORE TODO: a hit reaction for the target (shove or flinch as the caster's ice bursts) belongs to the combat core.
    }

    /** The rendered shell: a dome stands as long as its real blocks do (D2 melt timer); an encasement for the whole binding. */
    private static IceShellConstruct spawnShell(ServerPlayer player, AbilityContext ctx, BlockPos feet,
                                                IceShellConstruct.Kind kind, float rx, float ry, int waterTicks,
                                                int riseTicks, Vec3 at, int fixedTotal) {
        ServerLevel level = player.serverLevel();
        int melt = WaterWorldEdit.meltDelay(WaterWorldEdit.temperatureAt(level, feet), false,
                WaterCast.freezeOf(player), WaterWorldEdit.NO_CAP);
        int total = fixedTotal > 0 ? fixedTotal
                : waterTicks + riseTicks + Math.max(IceShellConstruct.FADE_TICKS + 1, Math.min(melt, 6000));
        IceShellConstruct shell = WaterConstruct.spawnFor(level, WaterEntities.ICE_SHELL.get(), player, ctx.abilityId(),
                at, total + 2, WaterPhase.ICE, 1f);
        shell.setup(kind, rx, ry, waterTicks, riseTicks, total);
        return shell;
    }

    /** Frost flash radius of the dome's first layer. */
    static final float DOME_FROST_RADIUS = 2.4f;

    /**
     * Places {@code shape} bottom-up: layer {@code i} of it {@code startTicks + i * ticksPerLayer} ticks from now, a
     * frost flash with the first, the impact cue with the last. A layer whose cells are taken is skipped.
     */
    private static void freezeUp(AbilityContext ctx, ServerPlayer player, BlockPos feet, List<IcePrisonRules.Offset> shape,
                                 WaterCast.Power power, int startTicks, int ticksPerLayer, Vec3 c, float frostRadius,
                                 boolean bigFinish) {
        ServerLevel level = player.serverLevel();
        List<List<IcePrisonRules.Offset>> layers = IcePrisonRules.layers(shape);
        for (int i = 0; i < layers.size(); i++) {
            List<IcePrisonRules.Offset> layer = layers.get(i);
            boolean first = i == 0, last = i == layers.size() - 1;
            DelayedCasts.schedule(level.getServer(), IcePrisonRules.layerDelay(startTicks, i, ticksPerLayer), player, () -> {
                int placed = build(level, player, feet, layer, power);
                if (first) {
                    ctx.vfx().play(IcePrisonVfx.envelop(c, frostRadius));
                    WaterSoundCues.play(level, c, WaterSoundCues.Cue.ICE_FREEZE, 1f);
                }
                if (last && bigFinish) ctx.vfx().play(IcePrisonVfx.frostBurst(c, frostRadius * 1.6));
                if (last && placed > 0) WaterSoundCues.playFamily(level, c, FAMILY, "impact", 1f);
            });
        }
    }

    /** Places real ice at each offset from {@code feet} that is air or water and holds no creature. */
    private static int build(ServerLevel level, ServerPlayer player, BlockPos feet, List<IcePrisonRules.Offset> shape,
                             WaterCast.Power power) {
        BlockEditBudget budget = WaterWorldEdit.budget(shape.size());
        int placed = 0;
        for (IcePrisonRules.Offset o : shape) {
            BlockPos p = feet.offset(o.dx(), o.dy(), o.dz());
            BlockState s = level.getBlockState(p);
            if (!s.isAir() && !s.is(Blocks.WATER)) continue;
            if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(p), LivingEntity::isAlive).isEmpty()) continue;
            Direction face = o.dy() > 0 && o.dx() == 0 && o.dz() == 0 ? Direction.DOWN : Direction.UP;
            if (WaterWorldEdit.placeIce(level, player, p, face, budget, power.freeze(), false, WaterWorldEdit.NO_CAP)) placed++;
        }
        return placed;
    }
}
