package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxEmitter;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.core.air.bending.PushMath;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.network.ServerVfxEmitter;
import com.avatarbending.primitive.AirWorldEdit;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Air spec ability 7, Air Bomb (Adept). Canon: <i>air bomb</i>; <i>shockwave</i>; <i>explosion of air</i>.
 * <ul>
 *   <li>PRIMARY arms the bomb: the forearms cross at the chest and the air is compressed there
 *       (the hold compresses it tighter: a larger radius). On the next landing from at least
 *       {@link #MIN_FALL} blocks within {@link #ARM_TICKS} ticks, an outward current in ALL
 *       directions - wider the further the fall and the tighter the hold ({@link #radiusFor}).</li>
 *   <li>MODIFIER {@link #SHOCKWAVE}: crouch, leap up on the clip's strike keyframe, tuck at the apex,
 *       hurtle back down, land the bomb with extra radius.</li>
 *   <li>SHIFT {@link #EXPLOSION} (Master): standing still, everything is drawn in to the navel, held,
 *       then let loose at once; moving while it gathers weakens it.</li>
 * </ul>
 * The blast pushes living and loose things outward, puts out fires and candles and scatters snow in
 * its radius (R-WORLD). Animation: the landing plays the release clip AT the landing (knees absorb,
 * arms fling out and down from a crossed chest, one frame of a wide low stance, rise into a circling
 * step); while armed the bender holds the compressing pose ({@link #ARMED_ANIM}).
 */
public final class AirBomb {
    public static final String ID = "avatarbending:air_bomb";
    public static final String SHOCKWAVE = "avatarbending:air_bomb_shockwave";
    public static final String EXPLOSION = "avatarbending:air_bomb_explosion";
    /**
     * An animation id, not an ability: the arming cast's moment plays this id's "release", the
     * compressing pose (air_bomb_loop), so the landing fling is kept for the landing itself.
     */
    public static final String ARMED_ANIM = "avatarbending:air_bomb_armed";
    /** CONSTANT: blocks of fall that make a landing a bomb. */
    public static final float MIN_FALL = 1.5f;
    /** CONSTANT: radius of the smallest landing blast. */
    public static final float BASE_RADIUS = 3f;
    /** CONSTANT: no landing blast is wider than this (before the staff focus). */
    public static final float MAX_RADIUS = 9f;
    /** CONSTANT: the bomb stays armed this long (5 s). */
    public static final int ARM_TICKS = 100;
    /** CONSTANT: extra radius of the shockwave's landing. */
    public static final float SHOCK_BONUS = 2f;
    /** CONSTANT: the shockwave's leap and its drive back down (blocks/tick). */
    static final double LEAP_SPEED = 1.1;
    static final double DIVE_SPEED = -1.6;
    /** CONSTANT: the standing explosion's radius at no hold and its growth with the hold. */
    static final float EXPLOSION_RADIUS = 4f;
    static final float EXPLOSION_GROWTH = 3f;
    /** CONSTANT: moving while the explosion gathers leaves this much of it. */
    static final float MOVING_FACTOR = 0.6f;
    /** CONSTANT: block edits per blast (R-WORLD caps). */
    static final int EDIT_BUDGET = 24;

    private AirBomb() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, c -> arm(c, 0f, false));
        AirAbilities.add(registry, animations, SHOCKWAVE, c -> arm(c, SHOCK_BONUS, true));
        AirAbilities.add(registry, animations, EXPLOSION, AirBomb::explosion);
        AnimationClipSet clips = AirClips.of(ID);
        animations.register(ARMED_ANIM, new AnimationClipSet(clips.windup(), clips.loop(), clips.loop(), null), 0f);
    }

    // ------------------------------------------------------------------ pure numbers

    /** Radius of a landing blast: the fall height and the hold both widen it. Pure. */
    public static float radiusFor(float fall, float charge, float bonus) {
        float f = Float.isFinite(fall) ? Math.max(0f, fall) : 0f;
        float c = Float.isFinite(charge) ? Math.max(0f, Math.min(1f, charge)) : 0f;
        float b = Float.isFinite(bonus) ? Math.max(0f, bonus) : 0f;
        return Math.min(MAX_RADIUS, BASE_RADIUS + 0.5f * f + 2f * c + b);
    }

    /** Radius of the standing explosion of air; moving while it gathers weakens it. Pure. */
    public static float explosionRadius(float charge, boolean still) {
        float c = Float.isFinite(charge) ? Math.max(0f, Math.min(1f, charge)) : 0f;
        return Math.min(MAX_RADIUS, EXPLOSION_RADIUS + EXPLOSION_GROWTH * c) * (still ? 1f : MOVING_FACTOR);
    }

    /** How hard the blast throws a thing at {@code distance} from its centre. Pure. */
    static double throwStrength(double distance, float radius, float power) {
        double f = Math.max(0.3, PushMath.falloff(distance, radius));
        return (0.8 + 0.8 * clamp(power)) * f;
    }

    // ------------------------------------------------------------------ bodies

    /**
     * PRIMARY and SHOCKWAVE: start the armed channel at once (so a re-press, sneak or chi-out can end
     * it); the shockwave's leap waits for its clip's strike keyframe.
     */
    static void arm(AirCast c, float bonus, boolean shock) {
        float p = c.charge();
        VfxHandle aura = c.ctx().vfx().startAnchored(AirAreaVfx.bombArmed(p));
        c.startChannel(new ArmedChannel(c.id(), p, bonus, shock ? Math.max(1, c.strikeTicks()) : -1, aura,
                c.ctx().vfx()), ARM_TICKS + (shock ? c.strikeTicks() : 0));
        c.cue(AirLinks.Phase.WINDUP);
        Vec3 chest = c.player().position().add(0, 1.15, 0);
        if (shock) {
            c.castLook(AirAreaVfx.bombArm(chest, p)); // plays the leap clip; the leap lands on its strike
        } else {
            // The arming moment holds the compressing pose: the fling is the LANDING's clip.
            new ServerVfxEmitter(c.player(), new ResourceLocation(ARMED_ANIM)).play(AirAreaVfx.bombArm(chest, p));
        }
    }

    /**
     * SHIFT (Master): the gather runs through the clip's anticipation; the explosion lands on its
     * strike keyframe, weaker if the bender moved meanwhile.
     */
    static void explosion(AirCast c) {
        float p = c.charge();
        ServerPlayer player = c.player();
        Vec3 start = player.position();
        float focus = c.radius(1f);
        VfxEmitter emitter = c.ctx().vfx();
        VfxHandle gather = emitter.startAnchored(AirAreaVfx.explosionGather(p));
        c.atStrike(() -> {
            gather.stop();
            boolean still = player.position().distanceToSqr(start) < 0.25
                    && player.getDeltaMovement().horizontalDistance() < 0.1;
            float r = explosionRadius(p, still) * focus;
            detonate(player, emitter, ID, r, still ? p : p * MOVING_FACTOR, true);
        });
        c.cue(AirLinks.Phase.WINDUP);
        // The cast look is the explosion itself: the client holds it until the strike keyframe.
        c.castLook(AirAreaVfx.bombBlast(start, explosionRadius(p, true) * focus, p, true));
    }

    /**
     * The outward current: living things and loose things blown away, fires out, snow scattered.
     *
     * @param castLookPlayed true when the cast look already carries the blast's look (the explosion)
     */
    static void detonate(ServerPlayer p, VfxEmitter vfx, String abilityId, float radius, float power, boolean castLookPlayed) {
        ServerLevel level = p.serverLevel();
        Vec3 centre = p.position();
        for (LivingEntity e : Targeting.sphere(level, centre, radius, p)) {
            double s = throwStrength(e.position().distanceTo(centre), radius, power);
            AirForce.push(p, e, AirForce.radial(centre, e.position(), s, 0.35), AirLinks.Hit.GUST);
        }
        for (Entity e : AirForce.looseNear(level, centre, radius, p)) {
            AirForce.push(p, e, AirForce.radial(centre, e.position(), 0.6, 0.3), AirLinks.Hit.GUST);
        }
        BlockEditBudget edits = AirWorldEdit.budget(EDIT_BUDGET);
        BlockPos o = p.blockPosition();
        int r = (int) Math.ceil(radius);
        for (BlockPos q : BlockPos.betweenClosed(o.offset(-r, -1, -r), o.offset(r, 1, r))) {
            if (edits.exhausted()) break;
            if (q.distToCenterSqr(centre) > (double) radius * radius) continue; // area sample, not a ray seed
            BlockPos at = q.immutable();
            AirWorldEdit.extinguish(level, p, at, Direction.UP, edits);
            AirWorldEdit.scatterSnow(level, p, at, Direction.UP, edits);
        }
        if (!castLookPlayed) vfx.play(AirAreaVfx.bombBlast(centre, radius, power, false));
        AirLinks.playCue(level, centre, abilityId, ID, AirLinks.Phase.IMPACT);
    }

    /**
     * The armed bomb (slot ARMED). Tracks the deepest fall; on the first landing from
     * {@link #MIN_FALL} or more it detonates, plays the landing clip and ends. A landing from less
     * (a hop) leaves it armed. The shockwave leaps on its strike tick and drives down once it tops out.
     */
    static final class ArmedChannel implements AirChannel {
        private final String abilityId;
        private final float power;
        private final float bonus;
        private final int leapAge;
        private final VfxHandle aura;
        private final VfxEmitter emitter;
        private float fall;
        private boolean leapt;
        private boolean leapSkipped;
        private boolean dived;
        private boolean detonated;

        ArmedChannel(String abilityId, float power, float bonus, int leapAge, VfxHandle aura, VfxEmitter emitter) {
            this.abilityId = abilityId;
            this.power = power;
            this.bonus = bonus;
            this.leapAge = leapAge;
            this.aura = aura;
            this.emitter = emitter;
        }

        @Override public Slot slot() { return Slot.ARMED; }

        boolean detonated() { return detonated; }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            if (leapAge > 0 && !leapt && !leapSkipped) {
                if (age < leapAge) return true; // crouching into the leap
                if (!p.onGround()) { leapSkipped = true; return true; } // no leap off thin air: stay armed for a landing
                Vec3 v = p.getDeltaMovement();
                AirMotion.velocity(p, new Vec3(v.x, LEAP_SPEED, v.z));
                p.setOnGround(false);
                leapt = true;
                return true;
            }
            if (!p.onGround()) {
                fall = Math.max(fall, p.fallDistance);
                Vec3 v = p.getDeltaMovement();
                if (leapt && !dived && (v.y <= 0.05 || age > leapAge + 12)) {
                    AirMotion.velocity(p, new Vec3(v.x, DIVE_SPEED, v.z)); // hurtle back down
                    dived = true;
                }
                return true;
            }
            if (leapt && age <= leapAge + 2) return true; // the launch tick may still read as grounded
            if (fall >= MIN_FALL) {
                float r = radiusFor(fall, power, bonus) * AirLinks.focus(p, AirLinks.FocusStat.RADIUS);
                detonate(p, emitter, abilityId, r, Math.max(power, Math.min(1f, fall / 8f)), false);
                // The landing fling. One tick later: ending this channel broadcasts RECOVER, which would cut it.
                AirStrikes.schedule(p, 1, () -> AnimationSync.broadcastPhase(p, ID, AnimationPhase.RELEASE));
                detonated = true;
                return false;
            }
            fall = 0f; // a hop: still armed for a real landing
            return true;
        }

        @Override
        public void end(ServerPlayer p, ChannelRules.EndReason why) {
            if (!detonated) AnimationSync.broadcastPhase(p, ID, AnimationPhase.RECOVER); // the window closed unspent
        }

        @Nullable @Override public VfxHandle sustained() { return aura; }
    }

    private static float clamp(float v) { return Float.isNaN(v) ? 0f : Math.max(0f, Math.min(1f, v)); }
}
