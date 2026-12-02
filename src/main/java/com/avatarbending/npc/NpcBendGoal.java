package com.avatarbending.npc;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.CastResult;
import com.avatarbending.ability.CastRules;
import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.BenderState;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.server.AbilityCaster;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The combat brain (spec 1.3): every decision tick, score the castable options with
 * {@link NpcDecision}, move into the chosen option's range band, hold the windup, then cast through
 * {@link AbilityCaster#cast} with the NPC's own state. A hit during the windup cancels the cast with
 * nothing spent.
 */
public class NpcBendGoal extends Goal {
    private static final int DECISION_PERIOD = 10;
    private static final int REFUSAL_BACKOFF = 40;
    /** Baguazhang circle-walking radius around the target, in blocks. */
    private static final double AIR_CIRCLE_RADIUS = 3.0;
    /** Tai Chi: the two-arm circle plays for 1.5 s (the npc_water_windup clip length) before the strike. */
    public static final int WATER_WINDUP_TICKS = 30;
    /** Northern Shaolin holds the bow stance this many ticks longer before the strike. */
    public static final int FIRE_EXTRA_HOLD_TICKS = 4;
    private static final int WATER_PULL_BACK_DELAY = 12;

    /**
     * Ticks the NPC holds its windup before casting: the row's own windup, plus the fire stance hold, and
     * for water at least the full circle clip (defence and reactions keep the row's quick timing).
     */
    public static int holdTicks(NpcNation nation, NpcTactics.Role role, int rowWindupTicks) {
        int base = Math.max(1, rowWindupTicks);
        return switch (nation) {
            case FIRE_NATION -> base + FIRE_EXTRA_HOLD_TICKS;
            case WATER_TRIBE -> role == NpcTactics.Role.DEFENSE || role == NpcTactics.Role.REACTION
                    ? base : Math.max(base, WATER_WINDUP_TICKS);
            default -> base;
        };
    }

    private final NpcBenderEntity npc;
    private final Map<String, Long> backoffUntil = new HashMap<>();
    private int nextDecision;
    @Nullable private NpcDecision.Option pending;
    private int windupLeft;
    private int windupTotal;
    /** Ticks until the water master's hands draw back after a strike (0 = none pending). */
    private int pullBackLeft;
    /** Footwork state: which way the NPC is stepping and for how long (spec 1.3, coordinator review). */
    private int footTicks;
    private float footSide = 1f;

    public NpcBendGoal(NpcBenderEntity npc) {
        this.npc = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = npc.getTarget();
        return target != null && target.isAlive() && npc.getRole().bends()
                && !npc.state().getLearned().isEmpty();
    }

    @Override
    public boolean canContinueToUse() { return canUse(); }

    @Override
    public void start() {
        nextDecision = 0;
        npc.setAggressive(true);
        npc.bark(NpcBarks.Situation.SPOT, 0.8f);
    }

    @Override
    public void stop() {
        pending = null;
        windupLeft = 0;
        pullBackLeft = 0;
        npc.setAggressive(false);
        npc.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() { return true; }

    /** A hit cancels the windup (spec 1.4); nothing was spent, the family is not backed off. */
    public void interrupt() {
        if (pending != null) NpcAnimations.send(npc, "");
        pending = null;
        windupLeft = 0;
        pullBackLeft = 0;
        nextDecision = Math.max(nextDecision, 8);
    }

    @Override
    public void tick() {
        LivingEntity target = npc.getTarget();
        if (target == null) return;
        npc.getLookControl().setLookAt(target, 30f, 30f);
        if (npc.nation() == NpcNation.AIR_NOMADS) {
            airTrail(target);
            if (airImpactIn > 0 && --airImpactIn == 0 && airImpactTarget != null) NpcAirVisual.impact(npc, airImpactTarget);
        }

        if (pending != null) {
            npc.getNavigation().stop();
            if (npc.nation() == NpcNation.WATER_TRIBE) NpcWaterWindupVisual.tick(npc, windupTotal - windupLeft, windupTotal);
            if (--windupLeft <= 0) {
                fire(pending, target);
                if (npc.nation() == NpcNation.WATER_TRIBE) pullBackLeft = WATER_PULL_BACK_DELAY;
                pending = null;
                nextDecision = DECISION_PERIOD + npc.getRandom().nextInt(6);
            }
            return;
        }
        if (pullBackLeft > 0 && --pullBackLeft == 0) NpcAnimations.send(npc, NpcAnimations.pullBackClip(npc.nation()));
        if (standingInFire()) { // never fight from inside fire, its own or anyone's
            stepOutOfFire(target);
            return;
        }
        if (--nextDecision > 0) {
            footwork(target);
            return;
        }
        nextDecision = DECISION_PERIOD + npc.getRandom().nextInt(4);
        if (npc.isStaggered()) return;

        double distance = npc.distanceTo(target);
        NpcDecision.Situation situation = new NpcDecision.Situation(distance, npc.hasLineOfSight(target),
                npc.getHealth() / npc.getMaxHealth(), threatIncoming(), enemiesNear(target));
        NpcDecision.Option choice = NpcDecision.choose(options(), situation, npc.getRank().sloppiness(),
                new java.util.Random(npc.getRandom().nextLong()));
        if (choice == null) {
            approach(target, 6.0);
            return;
        }
        NpcTactics.Row row = choice.row();
        if (row.inBand(distance) && (npc.hasLineOfSight(target) || row.role() == NpcTactics.Role.DEFENSE
                || row.role() == NpcTactics.Role.AREA)) {
            beginWindup(choice);
        } else if (distance > row.maxRange()) {
            approach(target, Math.max(1.5, (row.minRange() + row.maxRange()) / 2.0));
        } else {
            retreatFrom(target);
        }
    }

    /** Baguazhang: a faint pale swirl of air at the feet along the circle path, so the ring walk reads (NPC-only). */
    private void airTrail(LivingEntity target) {
        Vec3 v = npc.getDeltaMovement();
        if (v.horizontalDistanceSqr() < 1.0E-4) return;
        if (npc.tickCount % 5 == 0) NpcAirVisual.trail(npc, npc.tickCount / 5);
    }

    /** Ticks until an NPC air blast's impact burst plays on its target (0 = none pending). */
    private int airImpactIn;
    private LivingEntity airImpactTarget;

    private void beginWindup(NpcDecision.Option choice) {
        pending = choice;
        // Fire holds the bow stance a few ticks, water plays the whole Tai Chi circle (see holdTicks).
        windupLeft = holdTicks(npc.nation(), choice.row().role(), choice.row().windupTicks());
        windupTotal = windupLeft;
        pullBackLeft = 0;
        npc.getNavigation().stop();
        NpcAnimations.send(npc, NpcAnimations.windupClip(npc.nation())); // the nation's long anticipation clip
    }

    private void fire(NpcDecision.Option choice, LivingEntity target) {
        // Aim at the target's chest at the moment of release.
        Vec3 eye = npc.getEyePosition();
        Vec3 aim = target.position().add(0, target.getBbHeight() * 0.6, 0).subtract(eye);
        double horiz = Math.sqrt(aim.x * aim.x + aim.z * aim.z);
        npc.setYRot((float) (Math.toDegrees(Math.atan2(-aim.x, aim.z))));
        npc.setYHeadRot(npc.getYRot());
        npc.yBodyRot = npc.getYRot();
        npc.setXRot((float) -Math.toDegrees(Math.atan2(aim.y, horiz)));

        CastResult result = NpcCaster.cast(npc, choice.row().abilityId(), choice.row().charge());
        if (result.fired()) {
            if (npc.nation() == NpcNation.AIR_NOMADS && NpcAirVisual.isThrown(choice.row().abilityId())) {
                NpcAirVisual.blast(npc, target);
                airImpactTarget = target;
                airImpactIn = Mth.clamp((int) (npc.distanceTo(target) / 1.2), 2, 12);
            }
            Abilities.ANIMATIONS.clipFor(choice.row().abilityId(), AnimationPhase.RELEASE)
                    .ifPresent(clip -> NpcAnimations.send(npc, clip));
            npc.bark(NpcBarks.Situation.ATTACK, 0.25f);
        } else {
            backoffUntil.put(choice.row().abilityId(), npc.level().getGameTime() + REFUSAL_BACKOFF);
        }
    }

    /** Every id the NPC could cast right now: learned family, tier, cooldown, chi, not backed off. */
    List<NpcDecision.Option> options() {
        BenderState state = npc.state();
        long now = npc.level().getGameTime();
        List<NpcDecision.Option> out = new ArrayList<>();
        for (String family : state.getLearned()) {
            for (Ability a : Abilities.REGISTRY.forElement(state.getElement())) {
                if (!a.family().equals(family) || !(a instanceof ServerAbility)) continue;
                var row = NpcTactics.get(a.id());
                if (row.isEmpty() || !row.get().role().selectable()) continue;
                if (!state.getTier().allows(a.requiredTier())) continue;
                if (!state.cooldowns().isReady(a.id())) continue;
                float charge = CastRules.effectiveCharge(a, row.get().charge());
                if (state.chi().get() < CastRules.chiCost(a, charge)) continue;
                if (backoffUntil.getOrDefault(a.id(), 0L) > now) continue;
                out.add(new NpcDecision.Option(row.get(), a.requiredTier()));
            }
        }
        return out;
    }

    private boolean threatIncoming() {
        return !npc.level().getEntitiesOfClass(Projectile.class, npc.getBoundingBox().inflate(6),
                p -> p.getOwner() != npc && p.getDeltaMovement().lengthSqr() > 0.01
                        && p.getDeltaMovement().dot(npc.position().subtract(p.position())) > 0).isEmpty()
                || !npc.level().getEntitiesOfClass(com.avatarbending.entity.BendingConstruct.class,
                npc.getBoundingBox().inflate(6), c -> !npc.getUUID().equals(c.ownerId())).isEmpty();
    }

    private int enemiesNear(LivingEntity target) {
        return npc.level().getEntitiesOfClass(LivingEntity.class, npc.getBoundingBox().inflate(5),
                e -> e == target || (e instanceof net.minecraft.world.entity.Mob m && m.getTarget() == npc)).size();
    }

    private void approach(LivingEntity target, double stopAt) {
        if (npc.distanceTo(target) > stopAt) npc.getNavigation().moveTo(target, 1.0);
        else npc.getNavigation().stop();
    }

    /**
     * Movement between casts in the nation's martial-arts style, only while no path is being followed:
     * fire (Northern Shaolin) darts in and out along the line of attack; water (Tai Chi) drifts in a
     * slow arc; earth (Hung Gar) stays rooted and advances one heavy step at a time; air
     * (Baguazhang) circle-walks the target, changing direction now and then.
     */
    void footwork(LivingEntity target) {
        if (!npc.getNavigation().isDone() || npc.isStaggered()) return;
        double d = npc.distanceTo(target);
        if (--footTicks <= 0) {
            footSide = npc.getRandom().nextBoolean() ? 1f : -1f;
            footTicks = switch (npc.nation()) {
                case FIRE_NATION -> 8 + npc.getRandom().nextInt(6);
                case WATER_TRIBE -> 40 + npc.getRandom().nextInt(20);
                case EARTH_KINGDOM -> 30 + npc.getRandom().nextInt(20);
                case AIR_NOMADS -> 90 + npc.getRandom().nextInt(50);
            };
        }
        float keep = d < 3 ? -0.5f : d > 14 ? 0.5f : 0f; // stay out of melee unless built for it
        if (npc.nation() == NpcNation.AIR_NOMADS) keep = Mth.clamp((float) (d - AIR_CIRCLE_RADIUS) * 0.4f, -0.6f, 0.8f); // Baguazhang: hold a ~3-block circle
        float forward;
        float side;
        switch (npc.nation()) {
            case FIRE_NATION -> { forward = footSide * 0.7f + keep; side = 0.15f * footSide; }
            case WATER_TRIBE -> { forward = keep * 0.5f; side = 0.35f * footSide; }
            case EARTH_KINGDOM -> { forward = footTicks % 30 < 5 ? 0.55f + keep : keep * 0.4f; side = 0f; }
            default -> { forward = keep; side = 1.0f * footSide; }
        }
        // Never step into fire (its own fire wall included): turn the step around instead.
        Vec3 toTarget = target.position().subtract(npc.position()).normalize();
        Vec3 sideways = new Vec3(-toTarget.z, 0, toTarget.x);
        Vec3 step = toTarget.scale(forward).add(sideways.scale(side));
        if (step.lengthSqr() > 1.0E-4 && fireNear(npc.position().add(step.normalize().scale(1.5)))) {
            forward = -forward;
            side = -side;
            footSide = -footSide;
        }
        npc.getMoveControl().strafe(forward, side);
    }

    private boolean fireNear(Vec3 at) {
        var p = net.minecraft.core.BlockPos.containing(at);
        for (var q : new net.minecraft.core.BlockPos[]{p, p.below(), p.above()}) {
            if (npc.level().getBlockState(q).is(net.minecraft.tags.BlockTags.FIRE)) return true;
        }
        return false;
    }

    private boolean standingInFire() {
        var pos = npc.blockPosition();
        return npc.isOnFire() || npc.level().getBlockState(pos).is(net.minecraft.tags.BlockTags.FIRE)
                || npc.level().getBlockState(pos.below()).is(net.minecraft.tags.BlockTags.FIRE);
    }

    /** Sidestep perpendicular to the line to the target, to the first side with no fire. */
    private void stepOutOfFire(LivingEntity target) {
        if (!npc.getNavigation().isDone()) return;
        Vec3 line = target.position().subtract(npc.position()).normalize();
        for (int side : new int[]{1, -1}) {
            Vec3 to = npc.position().add(new Vec3(-line.z, 0, line.x).scale(4 * side)).add(line.scale(-2));
            var p = net.minecraft.core.BlockPos.containing(to);
            if (!npc.level().getBlockState(p).is(net.minecraft.tags.BlockTags.FIRE)) {
                npc.getNavigation().moveTo(to.x, to.y, to.z, 1.2);
                return;
            }
        }
    }

    private void retreatFrom(LivingEntity target) {
        Vec3 away = npc.position().subtract(target.position()).normalize().scale(4);
        Vec3 to = npc.position().add(away);
        npc.getNavigation().moveTo(to.x, to.y, to.z, 1.0);
    }
}
