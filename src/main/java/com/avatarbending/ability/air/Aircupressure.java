package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.AnimationBinding;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Air spec ability 10, Aircupressure (Adept). Canon: <i>aircupressure</i> (Tagah) - tiny missiles of
 * compressed air flicked from two twirled fingers at an opponent's pressure points.
 * <ul>
 *   <li>PRIMARY - a burst of thin, fast air bullets off the two fingers: {@link #burstCount} of them
 *       (3, or 5 at a full hold), one every {@link #BURST_GAP} ticks from the release clip's strike
 *       keyframe ({@link AirCast#atStrike}, ruling R-AIR-STRIKE), each aimed where the bender looks
 *       when it leaves. A bullet does a little damage and strikes a pressure point
 *       ({@link #pressurePoint}): a short stagger (slowness) and a weakened arm; {@link #PARALYSE_AT}
 *       points struck within {@link #POINT_WINDOW} ticks lock the body for {@link #PARALYSIS_TICKS}
 *       (a brief paralysis). Never lethal beyond its small damage: the effects only hinder.</li>
 *   <li>MODIFIER {@link #CATCH} - canon names its own counter: an open palm catches the rival air
 *       bullets (another bender's bullets or small air packets, {@link #catchable}) in front within reach for {@link #CATCH_TICKS} ticks
 *       from the strike, and the caught air feeds the bender's next technique:
 *       {@link #CATCH_REFUND} chi per bullet (more than the catch costs).</li>
 * </ul>
 * Animation (no still): the smallest-scale move in the roster - weight settled, almost still; only
 * the wrist and two extended fingers twirl in a tight cone, then the flick (clips {@code air_acu_*}).
 * Looks: {@link AirVfx#acuRelease} (the fingers' tight conical twirl and the flick's snap),
 * {@link AirVfx#acuFlight} (a thin fast bullet with a tight streak), {@link AirVfx#acuImpact} (a
 * small burst at the point), {@link AirVfx#acuCatch} (the palm swallowing the bullet). Sound per
 * beat: {@code aircupressure_release} on every flick, {@code aircupressure_impact} where a bullet
 * strikes and when the palm catches one.
 */
public final class Aircupressure {
    public static final String ID = "avatarbending:aircupressure";
    public static final String CATCH = "avatarbending:aircupressure_catch";
    /** CONSTANT: chi given back per caught bullet (the catch costs 3). */
    public static final float CATCH_REFUND = 4f;
    /** CONSTANT: how far in front the catching palm reaches (before the focus). */
    public static final float CATCH_REACH = 4f;
    /** CONSTANT: the palm stays open this many ticks from its strike (a 2.6 blocks/tick bullet is not missed). */
    static final int CATCH_TICKS = 6;
    /** CONSTANT: ticks between two flicks of a burst. */
    static final int BURST_GAP = 2;
    /** CONSTANT: a bullet's speed (blocks/tick), base range and base damage. */
    static final double BULLET_SPEED = 2.6;
    static final float BULLET_RANGE = 20f;
    static final float BULLET_DAMAGE = 1.5f;
    /** CONSTANT: the stagger of one bullet (slowness II), in ticks. */
    static final int STAGGER_TICKS = 30;
    /** CONSTANT: the weakened arm of a struck point (weakness I), in ticks. */
    static final int WEAKNESS_TICKS = 60;
    /** CONSTANT: points struck within this many ticks of each other add up. */
    static final int POINT_WINDOW = 40;
    /** CONSTANT: this many points struck in a row lock the body. */
    static final int PARALYSE_AT = 3;
    /** CONSTANT: how long the lock lasts (1.5 s): brief, never a stun-lock. */
    static final int PARALYSIS_TICKS = 30;
    /** Persistent-data keys of the points struck on a target. */
    static final String POINTS_KEY = "avatarbending.acu_points";
    static final String LAST_KEY = "avatarbending.acu_last";

    private Aircupressure() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, Aircupressure::burst);
        AirAbilities.add(registry, animations, CATCH, Aircupressure::catchBullets);
    }

    // ------------------------------------------------------------------ numbers (pure)

    /** Bullets in a burst: 3 on a tap, 5 at a full hold. */
    static int burstCount(float charge) {
        return 3 + Math.round(2f * clamp(charge));
    }

    /** One bullet along {@code dir}: thin, fast, a small hit, a pressure-point stagger. */
    public static AirProjectileConstruct.Params bullet(Vec3 dir, float range, float damage, float power) {
        return AirProjectileConstruct.Params.builder(dir)
                .speed(BULLET_SPEED).range(range).hitRadius(0.15f).size(0.08f, 0.08f).damage(damage)
                .knockback(0.15f, 0f).offBalance(STAGGER_TICKS).hit(AirLinks.Hit.GUST)
                .shape(AirProjectileConstruct.Shape.BULLET).power(power).build();
    }

    /** The points struck on a target after one more bullet at {@code now}: a run continues within the window. */
    static int pointsAfter(int previous, long lastTick, long now) {
        boolean inRun = previous > 0 && now >= lastTick && now - lastTick <= POINT_WINDOW;
        return inRun ? previous + 1 : 1;
    }

    // ------------------------------------------------------------------ the pressure point

    /**
     * A bullet has struck {@code target} (called by the current once its hit is accepted): the arm
     * weakens; {@link #PARALYSE_AT} points in a row lock the body briefly - deep slowness, mining
     * fatigue and a weaker arm. Only effects: no damage beyond the bullet's own.
     */
    public static void pressurePoint(LivingEntity target, long now) {
        CompoundTag data = target.getPersistentData();
        int points = pointsAfter(data.getInt(POINTS_KEY), data.getLong(LAST_KEY), now);
        data.putLong(LAST_KEY, now);
        if (points >= PARALYSE_AT) {
            data.putInt(POINTS_KEY, 0); // the lock spends the run
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, PARALYSIS_TICKS, 6, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, PARALYSIS_TICKS, 2, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, PARALYSIS_TICKS, 1, false, false));
        } else {
            data.putInt(POINTS_KEY, points);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WEAKNESS_TICKS, 0, false, false));
        }
    }

    // ------------------------------------------------------------------ bodies

    static void burst(AirCast c) {
        float p = c.charge();
        int count = burstCount(p);
        float range = c.range(BULLET_RANGE);
        float damage = c.damage(BULLET_DAMAGE);
        for (int k = 0; k < count; k++) {
            AirStrikes.schedule(c.player(), c.strikeTicks() + k * BURST_GAP, () -> {
                ServerPlayer bender = c.player();
                Vec3 look = bender.getLookAngle();
                AirProjectileConstruct.launch(bender, c.abilityId(), c.fist(), bullet(look, range, damage, p));
                c.cue(AirLinks.Phase.RELEASE);
            });
        }
        c.castLook(AirVfx.acuRelease(c.fist(), c.look(), p));
    }

    static void catchBullets(AirCast c) {
        float reach = c.radius(CATCH_REACH);
        boolean[] caughtOne = {false};
        float[] refunded = {0f};
        // What the catch itself cost: nothing in creative or the Avatar State (review M3).
        float paid = c.player().getAbilities().instabuild || c.state().avatar().inAvatarState() ? 0f : c.entry().chi();
        for (int k = 0; k < CATCH_TICKS; k++) {
            AirStrikes.schedule(c.player(), c.strikeTicks() + k, () -> {
                int[] fed = {0};
                int caught = catchNow(c, reach, fed);
                if (caught > 0) {
                    float back = refundFor(fed[0], refunded[0], paid);
                    refunded[0] += back;
                    c.state().chi().refund(back);
                    if (!caughtOne[0]) {
                        caughtOne[0] = true;
                        c.cueAt(c.hand(), AirLinks.Phase.IMPACT);
                    }
                }
            });
        }
        c.castLook(AirVfx.acuPalm(c.hand(), c.look()));
    }

    /**
     * The chi a catch gives back for {@code bullets} more caught bullets: {@link #CATCH_REFUND} each,
     * but never more than the catch itself cost over the whole cast (review M3: no chi from nothing).
     */
    static float refundFor(int bullets, float alreadyRefunded, float catchCost) {
        float room = Math.max(0f, catchCost - Math.max(0f, alreadyRefunded));
        return Math.min(room, CATCH_REFUND * Math.max(0, bullets));
    }

    /** A palm catches air bullets and small packets, never a ball, a crescent, a blade or a wake. */
    static boolean catchable(AirProjectileConstruct.Shape shape) {
        return shape == AirProjectileConstruct.Shape.BULLET || shape == AirProjectileConstruct.Shape.PACKET
                || shape == AirProjectileConstruct.Shape.SWEEP;
    }

    /** Swallows every rival air current in front of the palm within {@code reach}; returns how many. */
    static int catchNow(AirCast c, float reach) { return catchNow(c, reach, new int[1]); }

    /** As {@link #catchNow(AirCast, float)}; {@code paidOut[0]} receives how many of them carried paid chi (not creative / Avatar State). */
    static int catchNow(AirCast c, float reach, int[] paidOut) {
        ServerPlayer p = c.player();
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        AABB box = p.getBoundingBox().inflate(reach);
        List<AirProjectileConstruct> rivals = c.level().getEntitiesOfClass(AirProjectileConstruct.class, box,
                b -> b.isAlive() && !p.getUUID().equals(b.ownerId()) && b.params() != null && catchable(b.params().shape())
                        && b.position().distanceToSqr(eye) <= (double) reach * reach
                        && b.position().subtract(eye).dot(look) > 0);
        for (AirProjectileConstruct bullet : rivals) {
            if (bullet.paidChi() && !alliedOwner(p, bullet)) paidOut[0]++;
            c.ctx().vfx().play(AirVfx.acuCatch(bullet.position(), eye.subtract(bullet.position())));
            bullet.swallow();
        }
        return rivals.size();
    }

    /** A teammate's bullet pays no chi to catch (review M3), when its owner can be found. */
    private static boolean alliedOwner(ServerPlayer catcher, AirProjectileConstruct bullet) {
        ServerPlayer owner = catcher.server.getPlayerList().getPlayer(bullet.ownerId());
        return owner != null && owner.isAlliedTo(catcher);
    }

    private static float clamp(float v) { return Float.isNaN(v) ? 0f : Math.max(0f, Math.min(1f, v)); }
}
