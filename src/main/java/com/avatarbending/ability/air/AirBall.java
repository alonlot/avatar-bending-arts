package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.Targeting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

/**
 * Air spec ability 2, Air Ball (Novice). Canon: <i>air ball</i>; <i>fruit pie launch</i> (Gyatso and
 * Aang).
 * <ul>
 *   <li>PRIMARY - a compressed sphere thrown like a cannonball: knockback and off-balance (a short
 *       stagger); held, it is larger, slower and heavier. A spiral technique (R4B-SPIRAL).</li>
 *   <li>MODIFIER {@link #LEVITATE} - a gentle sphere that carries a small creature or item inside it
 *       (R4B-LEVITATE-SMALL: at most a 1x1-block box, never a player). With a fruit pie in the off
 *       hand it launches one pie instead, harmlessly (ruling R4B-PIE; spec 8 "Air Ball's R input
 *       throws one").</li>
 * </ul>
 * Animation (pose ref 5.4): the hands circle toward each other at chest height, palms facing, the
 * orbit tightens (windup and loop clips, with the {@code air_ball_form} cue), the whole body turns and
 * the ball leaves the lead palm on the release clip's strike keyframe ({@link AirCast#atStrike},
 * ruling R-AIR-STRIKE). The release look ({@link AirVfx#ballRelease}) is the sphere the palms rolled
 * and grit flung round the feet; the flying ball is a spinning sphere of swirl rings and streaks
 * ({@link AirVfx#flight} BALL) that hums its flight loop ({@code air_ball_flight_loop}) with whatever
 * it carries riding inside, and bursts with {@code air_ball_impact}.
 *
 * <p>The currents' numbers are pure ({@link #ball}, {@link #levitation}, {@link #isSmall}) so the
 * definition test pins them; the bodies only add the bender, the load, the focus and the timing.
 */
public final class AirBall {
    public static final String ID = "avatarbending:air_ball";
    public static final String LEVITATE = "avatarbending:air_ball_levitate";
    /** CONSTANT: how far ahead the levitation looks for its load. */
    static final float LOAD_RANGE = 8f;
    /**
     * CONSTANT: a levitation sphere that carries a load flies this far (blocks), then hovers with it for
     * {@link #HOVER_TICKS} (2.75 s), lifting it {@link #HOVER_LIFT} blocks over the first {@link #HOVER_RISE_TICKS}.
     */
    public static final double CARRY_RUN = 4.5;
    public static final int HOVER_TICKS = 55;
    public static final double HOVER_LIFT = 1.2;
    public static final int HOVER_RISE_TICKS = 20;
    /** CONSTANT: half size of a sphere that wraps a load: big enough to hold a chicken-sized body. */
    public static final float CARRY_SIZE = 0.6f;
    /** CONSTANT: block edits per cast (R-WORLD caps). */
    static final int EDIT_BUDGET = 4;
    /** CONSTANT: a launched pie cannot be picked up for this long (it is meant to fly). */
    static final int PIE_PICKUP_DELAY = 40;

    private AirBall() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, AirBall::ball);
        AirAbilities.add(registry, animations, LEVITATE, AirBall::levitate);
    }

    // ------------------------------------------------------------------ the currents (pure)

    /** R4B-LEVITATE-SMALL: at most a 1x1-block box. */
    public static boolean isSmall(float width, float height) { return width <= 1.0f && height <= 1.0f; }

    /** The thrown ball along {@code dir}; the hold makes it larger, slower and heavier. */
    static AirProjectileConstruct.Params ball(Vec3 dir, float charge, float rangeMul, float damageMul) {
        float p = clamp(charge);
        return AirProjectileConstruct.Params.builder(dir)
                .speed(1.2 - 0.5 * p).range(16f * rangeMul).hitRadius(0.4f + 0.5f * p)
                .size(0.4f + 0.4f * p, 0.4f + 0.4f * p).damage((2f + 3f * p) * damageMul)
                .knockback(1.0f + p, 0.3f).offBalance(30 + Math.round(30f * p))
                .gusts(true).editBudget(EDIT_BUDGET).hit(AirLinks.Hit.SPIRAL)
                .shape(AirProjectileConstruct.Shape.BALL).power(p)
                .build();
    }

    /** The levitation sphere: slow, harmless, a held one carries further. */
    static AirProjectileConstruct.Params levitation(Vec3 dir, float charge, float rangeMul) {
        float p = clamp(charge);
        return AirProjectileConstruct.Params.builder(dir)
                .speed(0.6).range((12f + 6f * p) * rangeMul).hitRadius(0.3f).size(0.4f, 0.4f)
                .damage(0f).knockback(0.4f, 0.2f).hit(AirLinks.Hit.SPIRAL)
                .shape(AirProjectileConstruct.Shape.BALL).power(Math.max(0.3f, p))
                .build();
    }

    /** The sphere that wraps a load: the levitation's numbers, a little larger so the load sits inside it. */
    static AirProjectileConstruct.Params carrying(Vec3 dir, float charge, float rangeMul) {
        float p = clamp(charge);
        return AirProjectileConstruct.Params.builder(dir)
                .speed(0.6).range((12f + 6f * p) * rangeMul).hitRadius(0.3f).size(CARRY_SIZE, CARRY_SIZE)
                .damage(0f).knockback(0.4f, 0.2f).hit(AirLinks.Hit.SPIRAL)
                .shape(AirProjectileConstruct.Shape.BALL).power(Math.max(0.3f, p))
                .build();
    }

    // ------------------------------------------------------------------ bodies

    static void ball(AirCast c) {
        float p = c.charge();
        c.atStrike(() -> {
            AirProjectileConstruct.launch(c.player(), c.abilityId(), c.fist(), ball(c.look(), p, c.range(1f), c.damage(1f)));
            c.cue(AirLinks.Phase.RELEASE);
        });
        c.castLook(AirVfx.ballRelease(c.fist(), c.look(), c.feet(), p, false));
    }

    static void levitate(AirCast c) {
        float p = c.charge();
        c.atStrike(() -> {
            Vec3 at = c.hand();
            Entity load = pickLoad(c.player(), at);
            AirProjectileConstruct sphere = AirProjectileConstruct.launch(c.player(), c.abilityId(), at,
                    load != null ? carrying(c.look(), p, c.range(1f)) : levitation(c.look(), p, c.range(1f)));
            if (load != null) sphere.carry(load);
            c.cue(AirLinks.Phase.RELEASE);
        });
        c.castLook(AirVfx.ballRelease(c.hand(), c.look(), c.feet(), p, true));
    }

    /**
     * What the sphere carries: one fruit pie from the off hand (R4B-PIE), else the small creature in
     * the look line (never a player), else the nearest loose item on it; null for an empty sphere.
     */
    @Nullable
    public static Entity pickLoad(ServerPlayer player, Vec3 at) {
        ItemStack off = player.getOffhandItem();
        if (AirLinks.isFruitPie(off)) {
            ItemStack pie = off.split(1);
            ItemEntity item = new ItemEntity(player.serverLevel(), at.x, at.y, at.z, pie);
            item.setPickUpDelay(PIE_PICKUP_DELAY);
            player.serverLevel().addFreshEntity(item);
            return item;
        }
        // The first creature in the look line: a big one (or a person) shields what stands behind it.
        LivingEntity target = Targeting.raycastEntity(player, LOAD_RANGE,
                e -> e != player.getRootVehicle() && !player.isPassengerOfSameVehicle(e));
        if (target != null && !(target instanceof Player) && AirForce.liftable(target)
                && isSmall(target.getBbWidth(), target.getBbHeight())) return target;
        if (target != null) return null;
        Vec3 eye = player.getEyePosition();
        Vec3 end = Targeting.raycastBlock(player, LOAD_RANGE).getLocation();
        return player.serverLevel().getEntitiesOfClass(ItemEntity.class, new AABB(eye, end).inflate(1.0),
                        i -> i.isAlive() && i.getBoundingBox().inflate(0.5).clip(eye, end).isPresent())
                .stream().min(Comparator.comparingDouble(i -> i.distanceToSqr(eye))).orElse(null);
    }

    private static float clamp(float v) { return Float.isNaN(v) ? 0f : Math.max(0f, Math.min(1f, v)); }
}
