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
import net.minecraft.world.phys.AABB;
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
        WaterSourceDraw.playFor(this, player); // the little water the claws freeze out of, to the hands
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
        Vec3 hands = WaterProjectileConstruct.muzzle(player, aim);
        Vec3 right = right(player);
        Vec3 up = new Vec3(0, 1, 0);
        Vec3 flat = new Vec3(aim.x, 0, aim.z);
        Vec3 fwd = flat.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : flat.normalize();
        // Up to three creatures in the cone share the swarm.
        List<LivingEntity> marks = Targeting.cone(player, 24, 14);
        if (marks.size() > 3) marks = marks.subList(0, 3);
        Vec3 cloudCentre = hands.add(aim.scale(CondensationRules.CLOUD_AHEAD));
        WaterProjectileConstruct.Kind kind = WaterProjectileConstruct.Kind.ICE_DART;
        // The three real darts hang in the cloud with the rest and leave with it, so the hit lands as the swarm arrives.
        for (int i = 0; i < CondensationRules.DART_COUNT; i++) {
            int slot = i * CondensationRules.SHARD_COUNT / CondensationRules.DART_COUNT;
            Vec3 cloud = slotPoint(hands, fwd, right, up, slot);
            // From its cloud slot each real dart is aimed at the creature the fan would have reached.
            Vec3 base = marks.isEmpty() ? aim : marks.get(0).getBoundingBox().getCenter().subtract(cloud);
            if (base.lengthSqr() < 1e-6) base = aim;
            Vec3 dir = base.normalize().yRot((float) Math.toRadians(CondensationRules.dartYawOffset(i)));
            WaterProjectileConstruct dart = WaterConstruct.spawnFor(level, WaterEntities.WATER_PROJECTILE.get(), player,
                    ctx.abilityId(), hands, WaterProjectileConstruct.LIFE_TICKS,
                    WaterPhase.ICE, DART_SIZE);
            dart.launchSwarm(kind, dir, power.damage(kind.baseDamage()), cloud, CondensationRules.SHARD_GATHER_TICKS,
                    CondensationRules.shardRelease(slot), CondensationRules.shardSpeedScale(slot));
        }
        for (int i = 0; i < CondensationRules.SHARD_COUNT; i++) {
            Vec3 cloud = slotPoint(hands, fwd, right, up, i);
            Vec3 goal;
            if (marks.isEmpty()) {
                goal = cloud.add(aim.scale(12)).add(right.scale(((i * 13) % 7 - 3) * 0.45)).add(0, ((i * 5) % 5 - 2) * 0.4, 0);
            } else {
                LivingEntity m = marks.get(i % marks.size());
                AABB box = m.getBoundingBox();
                goal = new Vec3(box.minX + (box.maxX - box.minX) * (((i * 31) % 10) / 9.0),
                        box.minY + (box.maxY - box.minY) * (((i * 17) % 10) / 9.0),
                        box.minZ + (box.maxZ - box.minZ) * (((i * 23) % 10) / 9.0));
            }
            Vec3 dir = goal.subtract(cloud);
            if (dir.lengthSqr() < 1e-6) dir = aim;
            WaterProjectileConstruct shard = WaterConstruct.spawnFor(level, WaterEntities.WATER_PROJECTILE.get(), player,
                    ctx.abilityId(), hands, WaterProjectileConstruct.LIFE_TICKS, WaterPhase.ICE, DART_SIZE);
            shard.launchSwarm(WaterProjectileConstruct.Kind.ICE_SHARD, dir.normalize(), 0f, cloud,
                    CondensationRules.SHARD_GATHER_TICKS, CondensationRules.shardRelease(i),
                    CondensationRules.shardSpeedScale(i));
        }
        // Spec 7: an ice-making press is audible as a freeze.
        WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_FREEZE, 0.6f);
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "release", 0.9f);
        ctx.vfx().play(IceClawsVfx.darts(hands, aim, cloudCentre));
    }

    /** Hang point of dagger {@code slot}: the hands plus the cloud slot's forward/right/up offsets. */
    private static Vec3 slotPoint(Vec3 hands, Vec3 fwd, Vec3 right, Vec3 up, int slot) {
        double[] o = CondensationRules.shardSlot(slot);
        return hands.add(fwd.scale(o[0])).add(right.scale(o[1])).add(up.scale(o[2]));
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
