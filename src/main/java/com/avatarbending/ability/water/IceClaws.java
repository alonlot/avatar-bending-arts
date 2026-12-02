package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.CondensationRules;
import com.avatarbending.core.water.WaterDamage;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.IceGauntletConstruct;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * #5 Ice Claws (Novice). Canon: <i>ice claws</i>; <i>ice gauntlet</i>; <i>condensation</i>. The
 * technique "uses very little water", so it is the one attack that works off pure condensation
 * with no source nearby (Plan A's {@code WaterSourceRules.canDraw}; {@code WaterCastRules} takes
 * no skin charge for it).
 * <ul>
 *   <li>L: water condenses round the fingers and locks into claws, and the bender rakes: every
 *       creature in a short arc ({@value CondensationRules#CLAW_REACH} blocks, 35 degrees, line of
 *       sight) is cut and briefly slowed by the cold.</li>
 *   <li>R: fire the claws forward as {@value CondensationRules#DART_COUNT} ice darts in a narrow
 *       fan ({@code WaterProjectileConstruct.Kind.ICE_DART}).</li>
 *   <li>shift: ice gauntlet - a sheath of ice on the lead hand ({@link IceGauntletConstruct}) that
 *       parries melee for ten seconds or {@value CondensationRules#GAUNTLET_PARRIES} blows
 *       ({@link WaterDefenseHandler}).</li>
 * </ul>
 * All three are presses: no variant reads the charge. Animation (spec): hands chamber at the hips
 * palms-up, fingers splayed; water spirals around each finger and locks with a snap; strikes are
 * short raking arcs from a high guard, elbows in. Hama's demonstration to Katara. Only WA-4 (splayed
 * fingers before the face) is sourced in the pose reference; clips in {@link WaterAnimations}.
 */
public final class IceClaws extends WaterAbility {
    public static final Spec CLAWS = new Spec("ice_claws", AbilityVariant.PRIMARY, 4f, 10, WaterPhase.ICE);
    public static final Spec DARTS = new Spec("ice_claws_darts", AbilityVariant.MODIFIER, 7f, 24, WaterPhase.ICE);
    public static final Spec GAUNTLET = new Spec("ice_claws_gauntlet", AbilityVariant.SHIFT, 8f, 100, WaterPhase.ICE);
    static final String FAMILY = "ice_claws";
    public static final double RAKE_HALF_ANGLE = 35;
    /** At most this many creatures are cut by one rake. */
    public static final int RAKE_TARGETS = 2;
    public static final float DART_SIZE = 0.3f;
    public static final float GAUNTLET_SIZE = 0.35f;

    public IceClaws(Spec spec) { super(spec); }

    /** The family's three registered instances (L, R, shift), root first. */
    public static List<WaterAbility> variants() {
        return List.of(new IceClaws(CLAWS), new IceClaws(DARTS), new IceClaws(GAUNTLET));
    }

    @Override
    public boolean usesCharge() { return false; }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "windup", 0.7f);
        if (variant() == AbilityVariant.PRIMARY) talons(ctx);
        // The claws, darts and gauntlet all land on the release clip's strike beat, not the press.
        WaterStrikes.onStrike(player, id(), () -> {
            switch (variant()) {
                case PRIMARY -> rake(ctx, power);
                case MODIFIER -> darts(ctx, power);
                case SHIFT -> gauntlet(ctx, power);
            }
        }, refundOnDrop(ctx));
    }

    /** The ice talons stand on both hands from the press (the chamber) through the rake. */
    private static void talons(AbilityContext ctx) {
        ServerPlayer player = ctx.player();
        for (IceGauntletConstruct old : WaterConstructs.ownedBy(player, IceGauntletConstruct.class)) {
            if (old.isClaws()) old.discard();
        }
        Vec3 mid = IceGauntletConstruct.leadHand(player);
        IceGauntletConstruct claws = WaterConstruct.spawnFor(player.serverLevel(), WaterEntities.ICE_GAUNTLET.get(), player,
                ctx.abilityId(), mid, IceGauntletConstruct.CLAWS_TICKS, WaterPhase.ICE, GAUNTLET_SIZE);
        claws.setClaws();
        WaterSoundCues.play(player.serverLevel(), player.position(), WaterSoundCues.Cue.ICE_FREEZE, 0.5f);
    }

    private static void rake(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 right = right(player);
        ctx.vfx().play(IceClawsVfx.form(hand(player, -1), hand(player, 1), look));
        List<LivingEntity> cut = Targeting.cone(player, CondensationRules.CLAW_REACH, RAKE_HALF_ANGLE);
        int hits = 0;
        for (LivingEntity target : cut) {
            if (hits >= RAKE_TARGETS) break;
            if (!target.hurt(WaterDamage.source(player), power.damage(CondensationRules.CLAW_DAMAGE))) continue;
            hits++;
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0));
            target.setTicksFrozen(CondensationRules.chill(target.getTicksFrozen(), target.getTicksRequiredToFreeze(), 30));
            Vec3 at = target.getBoundingBox().getCenter();
            ctx.vfx().play(IceClawsVfx.rake(at, right, at.subtract(player.getEyePosition())));
            WaterSoundCues.playFamily(level, at, FAMILY, "impact", 0.8f);
        }
        if (hits == 0) ctx.vfx().play(IceClawsVfx.whiff(player.getEyePosition().add(look.scale(1.8)).subtract(0, 0.35, 0),
                right, look));
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "release", 0.8f);
    }

    private static void darts(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 aim = WaterCast.aim(player, power.spreadDegrees());
        WaterProjectileConstruct.Kind kind = WaterProjectileConstruct.Kind.ICE_DART;
        for (int i = 0; i < CondensationRules.DART_COUNT; i++) {
            Vec3 dir = aim.yRot((float) Math.toRadians(CondensationRules.dartYawOffset(i)));
            WaterProjectileConstruct dart = WaterConstruct.spawnFor(level, WaterEntities.WATER_PROJECTILE.get(), player,
                    ctx.abilityId(), WaterProjectileConstruct.muzzle(player, dir), WaterProjectileConstruct.LIFE_TICKS,
                    WaterPhase.ICE, DART_SIZE);
            dart.launch(kind, dir, power.damage(kind.baseDamage()));
        }
        // Spec 7: an ice-making press is audible as a freeze.
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_FREEZE, 0.6f);
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "release", 0.9f);
        ctx.vfx().play(IceClawsVfx.darts(WaterProjectileConstruct.muzzle(player, aim), aim));
    }

    private static void gauntlet(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        for (IceGauntletConstruct old : WaterConstructs.ownedBy(player, IceGauntletConstruct.class)) if (!old.isClaws()) old.discard();
        WaterDefenseHandler.armGauntlet(player, CondensationRules.GAUNTLET_TICKS);
        Vec3 hand = IceGauntletConstruct.leadHand(player);
        WaterConstruct.spawnFor(level, WaterEntities.ICE_GAUNTLET.get(), player, ctx.abilityId(),
                hand.subtract(0, GAUNTLET_SIZE * 0.5, 0), CondensationRules.GAUNTLET_TICKS, WaterPhase.ICE,
                GAUNTLET_SIZE * Math.max(1f, Math.min(1.5f, power.scale())));
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_FREEZE, 0.8f);
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "loop", 0.6f);
        ctx.vfx().play(IceClawsVfx.form(hand(player, 1), hand, player.getLookAngle()));
    }

    /** The bender's right vector, level with the ground. */
    static Vec3 right(ServerPlayer player) {
        Vec3 f = Vec3.directionFromRotation(0, player.getYRot());
        return new Vec3(-f.z, 0, f.x);
    }

    /** A hand in front of the chest: side -1 left, +1 right. */
    static Vec3 hand(ServerPlayer player, int side) {
        Vec3 f = Vec3.directionFromRotation(0, player.getYRot());
        return player.position().add(0, player.getBbHeight() * 0.68, 0).add(f.scale(0.5)).add(right(player).scale(0.3 * side));
    }
}
