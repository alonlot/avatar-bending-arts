package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.water.WaterDamage;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.core.water.WaterWhipRules;
import com.avatarbending.entity.water.IceWhipConstruct;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * #3 Water Whip (Novice). Canon: <i>water whip</i>; <i>water lashing</i>; <i>partial ice whip</i>;
 * <i>water kick</i> (pro-bending).
 * <ul>
 *   <li>L: a lashing tendril - a continuous water whip that trails the lead palm, bows out through
 *       the sweep and cracks on the aim line ({@link WaterWhipRules}). The crack strikes the creature
 *       aimed at; the body of the whip lashes anything else it sweeps through (half damage, each
 *       once); a lash that strikes no creature splashes the block it cracks on (puts fire out,
 *       hydrates). Hold L: a longer, heavier whip (reach 6 to 10, harder crack, more knockback); a
 *       mass already held (#1) or the moon makes it heavier still.</li>
 *   <li>R: the partial ice whip - the far end of the whip freezes around the target and hauls them
 *       in toward the bender, chilled and slowed. The freeze is audible on every press (spec 7).</li>
 *   <li>shift: the <b>water kick</b> - a high arcing kick drives a low stream along the ground, up
 *       to 8 blocks, striking each creature in its path once and dousing fire. Lower-body bending,
 *       so it is the one water attack left while the arms are bound (spec 2.1). <b>D6</b>:
 *       pro-bending style, a post-war technique - labelled so in its in-game name.</li>
 * </ul>
 * Water is not used up: the tendril is pulled from the source in reach (the gate requires one) and
 * falls back to it.
 *
 * <p>Animation (spec): <b>Single Whip (Tan Pien)</b> - the rear hand closes into a hook and extends
 * behind, the waist turns, and the lead palm sweeps out horizontally across the body; the whip
 * trails the lead palm and cracks at the end of the turn - the move Katara learned off the scroll.
 * Keyed from the scroll WS-6 fig 17 / 18 / 16 (R-T1-9). The kick is keyed from WS-3 figs 8-10 (the
 * stream driven off the foot; pose doc), keeping the D6 label. Clips in {@link WaterAnimations}.
 */
public final class WaterWhip extends WaterAbility {
    public static final Spec LASH = new Spec("water_whip", AbilityVariant.PRIMARY, 7f, 14, WaterPhase.LIQUID);
    public static final Spec ICE = new Spec("water_whip_ice", AbilityVariant.MODIFIER, 10f, 30, WaterPhase.ICE);
    public static final Spec KICK = new Spec("water_whip_kick", AbilityVariant.SHIFT, 6f, 20, WaterPhase.LIQUID);
    static final String FAMILY = "water_whip";

    public WaterWhip(Spec spec) { super(spec); }

    /** The family's three registered instances (L, R, shift), root first (ruling T8-1: not {@code family()}). */
    public static List<WaterAbility> variants() {
        return List.of(new WaterWhip(LASH), new WaterWhip(ICE), new WaterWhip(KICK));
    }

    /** Only the lash reads the hold (reach and weight); R and shift are presses. */
    @Override
    public boolean usesCharge() { return variant() == AbilityVariant.PRIMARY; }

    @Override
    protected void run(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        // The draw swells as the arm winds; the whip itself lands on the clip's strike beat.
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "windup", 0.7f);
        // Where the whip's water comes from, to the hand, by the strike beat; a held mass is the water already in hand.
        // A held whip already drew its stream when the hold began (WaterChargeTicker); a tap draws inside its windup.
        boolean drawnOnHold = WaterSourceDraw.takeHeldDrawn(this, player);
        if (!drawnOnHold && WaterConstructs.heldMass(player) == null) WaterSourceDraw.playFor(this, player);
        // Spec 7: the freeze is audible on every R press.
        if (variant() == AbilityVariant.MODIFIER) WaterSoundCues.play(level, player.position(), WaterSoundCues.Cue.ICE_FREEZE, 0.8f);
        WaterStrikes.onStrike(player, id(), () -> {
            switch (variant()) {
                case PRIMARY -> lash(ctx, power);
                case MODIFIER -> iceWhip(ctx, power);
                case SHIFT -> kick(ctx, power);
            }
        }, refundOnDrop(ctx));
    }

    /** The lead palm (right hand), a little below and beside the eye. */
    static Vec3 leadPalm(ServerPlayer player) {
        return player.getEyePosition().add(rightOf(player).scale(0.45)).add(player.getLookAngle().scale(0.3))
                .subtract(0, 0.4, 0);
    }

    /** The off palm (left hand), mirror of {@link #leadPalm}. */
    static Vec3 offPalm(ServerPlayer player) {
        return player.getEyePosition().subtract(rightOf(player).scale(0.45)).add(player.getLookAngle().scale(0.3))
                .subtract(0, 0.4, 0);
    }

    /** The player's right, flat. */
    static Vec3 rightOf(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        Vec3 r = new Vec3(-look.z, 0, look.x);
        if (r.lengthSqr() < 1e-6) r = Vec3.directionFromRotation(0, player.getYRot() + 90f);
        return r.normalize();
    }

    /** Whom a whip may strike: a living creature, not the bender, their ride or a construct. */
    private static boolean lashable(ServerPlayer player, LivingEntity e) {
        return e != player && e.isAlive() && !e.isSpectator()
                && e != player.getRootVehicle() && !player.isPassengerOfSameVehicle(e);
    }

    private static void lash(AbilityContext ctx, WaterCast.Power power) {
        if (WaterWhipRules.isFull(charge(ctx))) {
            Entity heavy = heavyTarget(ctx.player(), WaterWhipRules.reach(charge(ctx)));
            if (heavy != null) {
                flip(ctx, power, heavy);
                return;
            }
        }
        lash(ctx, power, false);
        if (WaterWhipRules.isFull(charge(ctx))) {
            // Full whip: the off hand's rope lashes 0.3 s later (same damage rules per hit).
            StrikeTimer.schedule(ctx.player().serverLevel(), WaterWhipRules.TWIN_DELAY_TICKS, () -> {
                if (ctx.player().isAlive()) lash(ctx, power, true);
            });
        }
    }

    /**
     * One rope's lash (fight feel 1.2, 2.2). It is NOT hit-scan: on the strike beat the tip leaves the palm and
     * runs the whip's line at {@link WaterWhipRules#TIP_SPEED} blocks per tick, the rope growing out of the
     * hand behind it. The body of the whip hits each creature it passes when the tip reaches it, the crack hits
     * the aimed creature when the tip arrives, and a wall stops the tip where it stands. A held liquid mass is
     * taken for the strike and coils back onto the bender after it ({@link WaterMassReturn}).
     */
    private static void lash(AbilityContext ctx, WaterCast.Power power, boolean offHand) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float c = charge(ctx);
        WaterMassConstruct held = WaterConstructs.heldMass(player);
        float heft = power.scale() * (1f + 0.5f * c) * (held != null ? Math.max(1f, held.size()) : 1f);
        WaterMassReturn.Taken taken = held != null && held.phase() == WaterPhase.LIQUID ? WaterMassReturn.take(held) : null;
        double reach = WaterWhipRules.reach(c);

        LivingEntity target = Targeting.raycastEntity(player, reach, e -> lashable(player, e));
        BlockHitResult block = null;
        Vec3 tip;
        if (target != null) {
            tip = target.position().add(0, target.getBbHeight() * 0.6, 0);
        } else {
            block = Targeting.raycastBlock(player, reach);
            tip = block.getLocation();
        }
        // The sweep comes across from the right: the belly trails on the palm's side.
        // The hits follow the flat line; the drawn rope arcs overhead.
        Vec3 palm = offHand ? offPalm(player) : leadPalm(player);
        Vec3 side = offHand ? rightOf(player).scale(-1) : rightOf(player);
        double hump = offHand ? WaterWhipRules.OFF_HAND_HUMP : 1.0;
        double length = palm.distanceTo(tip);
        int arrival = WaterWhipRules.travelTicks(length);
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "release", offHand ? 0.8f : 1f);

        Set<LivingEntity> seen = new HashSet<>();
        if (target != null) seen.add(target);
        Vec3[] prevTip = {palm};
        boolean[] over = {false};
        final LivingEntity crackTarget = target;
        final BlockHitResult aimBlock = block;
        final Vec3 aimTip = tip;
        for (int k = 1; k <= arrival; k++) {
            final int tick = k;
            StrikeTimer.schedule(level, k, () -> {
                if (over[0] || !player.isAlive() || player.isRemoved() || player.serverLevel() != level) return;
                double f = WaterWhipRules.tipFraction(tick, length);
                List<Vec3> flat = WaterWhipVfx.path(palm, aimTip, side, 0.0, f);
                Vec3 tipNow = flat.get(flat.size() - 1);
                // A wall in the way stops the tip where it stands.
                BlockHitResult wall = level.clip(new ClipContext(prevTip[0], tipNow, ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, player));
                boolean wallStop = wall.getType() == HitResult.Type.BLOCK && !(tick == arrival && aimBlock != null);
                if (wallStop) {
                    over[0] = true;
                    Vec3 end = wall.getLocation();
                    ctx.vfx().play(WaterWhipVfx.lash(WaterWhipVfx.path(leadPalmOrOff(player, offHand), end, side, hump, 1.0),
                            false, heft, false));
                    WaterWorldEdit.splash(level, player, wall, 1, WaterWorldEdit.budget(4), power.freeze());
                    WaterMassReturn.coilBack(ctx, player, end, taken, false, ctx.abilityId());
                    return;
                }
                prevTip[0] = tipNow;
                boolean struck = sweepBody(level, player, flat, seen, power.damage(WaterWhipRules.bodyDamage(c)));
                if (tick < arrival) {
                    ctx.vfx().play(WaterWhipVfx.lash(WaterWhipVfx.path(leadPalmOrOff(player, offHand), aimTip, side, hump, f),
                            false, heft, false, true, 3));
                    return;
                }
                // The tip has arrived: the crack.
                over[0] = true;
                if (crackTarget != null && crackTarget.isAlive()
                        && crackTarget.getBoundingBox().inflate(0.9).contains(aimTip)
                        && crackTarget.hurt(WaterDamage.source(player), power.damage(WaterWhipRules.crackDamage(c)))) {
                    struck = true; // side effects only when the hit landed (Task 1 amendment)
                    double kb = WaterWhipRules.knockback(c) * Math.min(1.6, heft);
                    // FIGHTFEEL-CORE: a light hit should flinch the target (spec 1.3); only this knockback until the core lane lands.
                    crackTarget.knockback(kb, player.getX() - crackTarget.getX(), player.getZ() - crackTarget.getZ());
                    crackTarget.clearFire();
                    WaterSoundCues.playFamily(level, aimTip, FAMILY, "impact", 0.9f);
                }
                if (crackTarget == null && aimBlock != null && aimBlock.getType() == HitResult.Type.BLOCK) {
                    WaterWorldEdit.splash(level, player, aimBlock, 1, WaterWorldEdit.budget(4), power.freeze());
                }
                ctx.vfx().play(WaterWhipVfx.lash(WaterWhipVfx.path(leadPalmOrOff(player, offHand), aimTip, side, hump, 1.0),
                        false, heft, struck));
                WaterMassReturn.coilBack(ctx, player, aimTip, taken, false, ctx.abilityId());
            });
        }
    }

    /** A boat or minecart: carried things the full whip flips. */
    private static boolean isVehicle(Entity e) { return e instanceof Boat || e instanceof AbstractMinecart; }

    /**
     * The nearest thing on the aim line within {@code reach} if it is heavy ({@link WaterWhipRules#isHeavy}): a wide
     * body, a boat or a minecart. A smaller creature in front (or nothing) gives null, and the whip lashes as usual.
     */
    private static Entity heavyTarget(ServerPlayer player, double reach) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 lineEnd = eye.add(player.getLookAngle().scale(reach));
        BlockHitResult wall = level.clip(new ClipContext(eye, lineEnd, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        Vec3 end = wall.getType() == HitResult.Type.MISS ? lineEnd : wall.getLocation();
        double best = eye.distanceToSqr(end);
        Entity found = null;
        AABB box = player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
        for (Entity e : level.getEntities(player, box, e -> e.isAlive() && e.isPickable() && !e.isSpectator()
                && e != player.getRootVehicle() && !player.isPassengerOfSameVehicle(e)
                && (e instanceof LivingEntity l ? lashable(player, l) : isVehicle(e)))) {
            var clip = e.getBoundingBox().inflate(0.3).clip(eye, end);
            if (clip.isEmpty()) continue;
            double d = eye.distanceToSqr(clip.get());
            if (d <= best) {
                best = d;
                found = e;
            }
        }
        return found != null && WaterWhipRules.isHeavy(found.getBbWidth(), isVehicle(found)) ? found : null;
    }

    /** The two hook points under {@code target}: its right and left edge as the bender sees it, tucked under it. */
    private static Vec3[] hooks(ServerPlayer player, Entity target) {
        Vec3 across = rightOf(player).scale(WaterWhipRules.hookOffset(target.getBbWidth()));
        Vec3 foot = target.position().add(0, 0.05, 0);
        return new Vec3[] {foot.add(across), foot.subtract(across)};
    }

    /**
     * The flip (show W19): both ropes of a full whip run out at the tip speed, hook UNDER a heavy target from its
     * two sides and toss it {@link WaterWhipRules#FLIP_LIFT} blocks up with a half roll, then stay hooked and follow
     * it up. The creature takes a share of the crack's damage; a boat or minecart takes none.
     */
    private static void flip(AbilityContext ctx, WaterCast.Power power, Entity target) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        float c = charge(ctx);
        WaterMassConstruct held = WaterConstructs.heldMass(player);
        float heft = power.scale() * (1f + 0.5f * c) * (held != null ? Math.max(1f, held.size()) : 1f);
        WaterMassReturn.Taken taken = held != null && held.phase() == WaterPhase.LIQUID ? WaterMassReturn.take(held) : null;
        Vec3[] palms = {leadPalm(player), offPalm(player)};
        Vec3[] sides = {rightOf(player), rightOf(player).scale(-1)};
        double[] humps = {1.0, WaterWhipRules.OFF_HAND_HUMP};
        Vec3[] aim = hooks(player, target);
        double longest = Math.max(palms[0].distanceTo(aim[0]), palms[1].distanceTo(aim[1]));
        int arrival = WaterWhipRules.travelTicks(longest);
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "release", 1f);
        boolean[] over = {false};
        for (int k = 1; k <= arrival; k++) {
            final int tick = k;
            StrikeTimer.schedule(level, k, () -> {
                if (over[0] || !player.isAlive() || player.isRemoved() || player.serverLevel() != level) return;
                if (tick < arrival) {
                    for (int r = 0; r < 2; r++) {
                        double f = WaterWhipRules.tipFraction(tick, palms[r].distanceTo(aim[r]));
                        ctx.vfx().play(WaterWhipVfx.lash(WaterWhipVfx.path(palms[r], aim[r], sides[r], humps[r], f),
                                false, heft, false, true, 3));
                    }
                    return;
                }
                over[0] = true;
                toss(ctx, power, player, level, target, palms, sides, humps, heft, c, taken);
            });
        }
    }

    private static void toss(AbilityContext ctx, WaterCast.Power power, ServerPlayer player, ServerLevel level, Entity target,
                             Vec3[] palms, Vec3[] sides, double[] humps, float heft, float c, WaterMassReturn.Taken taken) {
        Vec3[] hooked = hooks(player, target);
        if (target.isAlive() && !target.isRemoved()) {
            boolean vehicle = isVehicle(target);
            double v0 = WaterWhipRules.liftVelocity(WaterWhipRules.FLIP_LIFT,
                    vehicle ? WaterWhipRules.GRAVITY_VEHICLE : WaterWhipRules.GRAVITY_LIVING);
            Vec3 now = target.getDeltaMovement();
            target.setDeltaMovement(now.x * 0.3, v0, now.z * 0.3);
            target.setOnGround(false);
            target.hurtMarked = true;
            if (target instanceof LivingEntity victim) {
                victim.hurt(WaterDamage.source(player), power.damage(WaterWhipRules.crackDamage(c)) * WaterWhipRules.FLIP_DAMAGE_SHARE);
                victim.clearFire();
            }
            WaterSoundCues.playFamily(level, target.position(), FAMILY, "impact", 1f);
            ctx.vfx().play(WaterWhipVfx.hookSpray(hooked[0], hooked[1], heft));
            float step = (float) (WaterWhipRules.FLIP_ROLL_DEGREES / WaterWhipRules.FLIP_ROLL_TICKS);
            for (int k = 1; k <= WaterWhipRules.FLIP_ROLL_TICKS; k++) {
                StrikeTimer.schedule(level, k, () -> {
                    if (!target.isAlive() || target.isRemoved()) return;
                    target.setYRot(target.getYRot() + step);
                    if (target instanceof LivingEntity l) {
                        l.setYBodyRot(l.yBodyRot + step);
                        l.setYHeadRot(l.yHeadRot + step);
                    }
                });
            }
            for (int k = 1; k <= WaterWhipRules.FLIP_FOLLOW_TICKS; k++) {
                StrikeTimer.schedule(level, k, () -> {
                    if (!player.isAlive() || player.isRemoved() || !target.isAlive() || target.isRemoved()) return;
                    Vec3[] ends = hooks(player, target);
                    for (int r = 0; r < 2; r++) {
                        Vec3 palm = r == 0 ? leadPalm(player) : offPalm(player);
                        ctx.vfx().play(WaterWhipVfx.lash(WaterWhipVfx.path(palm, ends[r], sides[r], humps[r], 1.0),
                                false, heft, false, true, 3));
                    }
                });
            }
        }
        for (int r = 0; r < 2; r++) {
            ctx.vfx().play(WaterWhipVfx.lash(WaterWhipVfx.path(palms[r], hooked[r], sides[r], humps[r], 1.0),
                    false, heft, false));
        }
        WaterMassReturn.coilBack(ctx, player, hooked[0].add(hooked[1]).scale(0.5), taken, false, ctx.abilityId());
    }

    private static Vec3 leadPalmOrOff(ServerPlayer player, boolean offHand) {
        return offHand ? offPalm(player) : leadPalm(player);
    }

    /**
     * The body of the whip lashes every other creature along {@code path} (the part the tip has reached), once
     * each, if the bender can see it (no lashing through walls). True if any hit landed.
     */
    private static boolean sweepBody(ServerLevel level, ServerPlayer player, List<Vec3> path,
                                     Set<LivingEntity> seen, float damage) {
        boolean any = false;
        Vec3 eye = player.getEyePosition();
        for (int i = 0; i < path.size() - 1; i++) {
            Vec3 a = path.get(i), b = path.get(i + 1);
            AABB box = new AABB(a, b).inflate(WaterWhipRules.BODY_RADIUS);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> lashable(player, e))) {
                if (seen.contains(e)) continue;
                if (e.getBoundingBox().inflate(WaterWhipRules.BODY_RADIUS).clip(a, b).isEmpty()
                        && !e.getBoundingBox().inflate(WaterWhipRules.BODY_RADIUS).contains(a)) continue;
                seen.add(e);
                BlockHitResult wall = level.clip(new ClipContext(eye, e.getBoundingBox().getCenter(),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                if (wall.getType() != HitResult.Type.MISS) continue;
                if (e.hurt(WaterDamage.source(player), damage)) {
                    e.clearFire();
                    any = true;
                }
            }
        }
        return any;
    }

    private static void iceWhip(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        LivingEntity target = Targeting.raycastEntity(player, WaterWhipRules.ICE_REACH, e -> lashable(player, e));
        Vec3 tip = target != null ? target.position().add(0, target.getBbHeight() * 0.5, 0)
                : Targeting.lookPoint(player, WaterWhipRules.ICE_REACH);
        List<Vec3> path = WaterWhipVfx.path(leadPalm(player), tip, rightOf(player));
        boolean hauled = false;
        if (target != null && target.hurt(WaterDamage.source(player), power.damage(WaterWhipRules.ICE_DAMAGE))) {
            // The frozen end grips: the hit's own knockback is replaced by the haul toward the bender.
            double[] v = WaterWhipRules.haul(target.getX() - player.getX(), target.getY() - player.getY(),
                    target.getZ() - player.getZ());
            target.setDeltaMovement(v[0], v[1], v[2]);
            target.hasImpulse = true;
            target.hurtMarked = true;
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2));
            int need = target.getTicksRequiredToFreeze();
            target.setTicksFrozen(Math.max(target.getTicksFrozen(), Math.round(need * 0.7f)));
            WaterSoundCues.play(level, tip, WaterSoundCues.Cue.ICE_FREEZE, 0.8f);
            WaterSoundCues.playFamily(level, tip, FAMILY, "impact", 0.9f);
            hauled = true;
        }
        ctx.vfx().play(WaterWhipVfx.lash(path, true, power.scale(), hauled));
        // The frozen far end is a solid body of ice crystals; it follows the haul.
        IceWhipConstruct ice = WaterConstruct.spawnFor(level, WaterEntities.ICE_WHIP.get(), player, ctx.abilityId(),
                path.get(WaterWhipVfx.firstFrozenPoint(path.size())), IceWhipConstruct.LIFE_TICKS, WaterPhase.ICE, 1f);
        ice.setSegment(path.get(Math.max(0, WaterWhipVfx.firstFrozenPoint(path.size()) - 1)), path.get(path.size() - 1));
        if (hauled) {
            final LivingEntity grip = target;
            for (int delay = 1; delay <= IceWhipConstruct.LIFE_TICKS - 2; delay++) {
                StrikeTimer.schedule(level, delay, () -> {
                    if (ice.isRemoved() || !grip.isAlive() || !player.isAlive()) return;
                    Vec3 end = grip.position().add(0, grip.getBbHeight() * 0.5, 0);
                    List<Vec3> now = WaterWhipVfx.path(leadPalm(player), end, rightOf(player));
                    ice.setSegment(now.get(Math.max(0, WaterWhipVfx.firstFrozenPoint(now.size()) - 1)),
                            now.get(now.size() - 1));
                });
            }
        }
        if (hauled) {
            // The frozen end holds the target and comes back with it: redraw the whip as the haul drags it in.
            final LivingEntity hauledTarget = target;
            for (int delay = 3; delay <= 9; delay += 3) {
                StrikeTimer.schedule(level, delay, () -> {
                    if (!hauledTarget.isAlive() || !player.isAlive()) return;
                    Vec3 end = hauledTarget.position().add(0, hauledTarget.getBbHeight() * 0.5, 0);
                    ctx.vfx().play(WaterWhipVfx.lash(WaterWhipVfx.path(leadPalm(player), end, rightOf(player)), true,
                            power.scale(), false, true));
                });
            }
        }
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "release", 1f);
    }

    /** D6: the low stream along the ground hits each body once, stops at a wall and douses fire on its path. */
    private static void kick(AbilityContext ctx, WaterCast.Power power) {
        ServerPlayer player = ctx.player();
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1e-6) flat = Vec3.directionFromRotation(0, player.getYRot());
        flat = flat.normalize();
        Vec3 start = player.position().add(0, 0.4, 0);
        Vec3 end = start.add(flat);
        Set<LivingEntity> struck = new HashSet<>();
        float damage = power.damage(WaterWhipRules.KICK_DAMAGE);
        Vec3 prev = start;
        for (int i = 0; i < WaterWhipRules.kickSamples(); i++) {
            Vec3 p = start.add(flat.scale(WaterWhipRules.kickDistance(i)));
            BlockHitResult wall = level.clip(new ClipContext(prev, p, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, player));
            if (wall.getType() == HitResult.Type.BLOCK) {
                end = wall.getLocation();
                WaterWorldEdit.splash(level, player, wall, 1, WaterWorldEdit.budget(4), power.freeze());
                break;
            }
            end = p;
            prev = p;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(p, 0.9, 1.2, 0.9),
                    e -> lashable(player, e))) {
                if (struck.add(e) && e.hurt(WaterDamage.source(player), damage)) {
                    e.knockback(0.5, -flat.x, -flat.z);
                    e.clearFire();
                    WaterSoundCues.playFamily(level, e.position(), FAMILY, "impact", 0.8f);
                }
            }
            // The stream flows through the air cell at foot level (not a ray seed: CONTROLLER_RULES 7 n/a).
            BlockPos feet = BlockPos.containing(p.x, player.getY(), p.z);
            if (level.getBlockState(feet).is(BlockTags.FIRE)) {
                WaterWorldEdit.applyWater(level, player, feet, Direction.UP, WaterWorldEdit.budget(1), power.freeze());
            }
        }
        Vec3 foot = player.position().add(rightOf(player).scale(0.2)).add(0, 0.2, 0);
        ctx.vfx().play(WaterWhipVfx.kick(foot, start.add(flat.scale(0.8)).subtract(0, 0.25, 0),
                end.subtract(0, 0.25, 0), power.scale()));
        WaterSoundCues.playFamily(level, player.position(), FAMILY, "release", 0.9f);
    }
}
