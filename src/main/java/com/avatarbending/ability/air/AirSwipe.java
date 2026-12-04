package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.AnimationBinding;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Air spec ability 4, Air Swipe (Novice). Canon: <i>air swipe</i> - a crescent-shaped wave of
 * compressed air (Aang against Azula during the invasion; Jinora knocking back the Lieutenant).
 * <ul>
 *   <li>PRIMARY - a wide piercing crescent of cutting wind: it strikes and knocks back everyone in its
 *       arc, each once; held, it grows wide enough to deflect colossal projectiles - every projectile
 *       it crosses is sent along its heading as the bender's ({@link AirForce#redirectAlong}: another
 *       bender's current is turned, a fireball swallowed, other elements' constructs left alone, drift
 *       E21). It is also master spec 5.4's "gale slice": it shears leaves, grass and flowers in its
 *       path and puts out what burns there (through {@code AirWorldEdit}: mobGriefing, claims, caps).</li>
 *   <li>MODIFIER {@link #REDIRECT} - the catch: for a few ticks from the strike, every projectile or
 *       rival current in front within reach is caught and returned to its sender, the bender's now
 *       ({@link AirForce#returnToSender}).</li>
 * </ul>
 * Animation: AA-5 - a single broad arm arc from low-outside to high-across, the whole torso following
 * like a discus turn; the crescent leaves the hand edge-on on the release clip's strike keyframe
 * ({@link AirCast#atStrike}, ruling R-AIR-STRIKE). Looks: {@link AirVfx#swipeRelease} (the crescent
 * ribbon leaving the hand, streaks off its horns, grit from the turn), the flying blade
 * {@link AirVfx#swipeFlight}, {@link AirVfx#redirectRelease} / {@link AirVfx#redirectCatch}. Sound per
 * beat: {@code air_windup_gather} on the coil, {@code air_swipe_release} / {@code air_swipe_redirect_release}
 * on the strike, {@code air_impact_gust} where the crescent spends itself and for each caught projectile.
 *
 * <p>The crescent's numbers are pure ({@link #halfWidth}, {@link #crescent}) so the definition test pins them.
 */
public final class AirSwipe {
    public static final String ID = "avatarbending:air_swipe";
    public static final String REDIRECT = "avatarbending:air_swipe_redirect";
    /** CONSTANT: the crescent's half width: a tap 1.5 blocks each side, a full hold 3 (capped at 4 with the focus). */
    static final float BASE_HALF_WIDTH = 1.5f;
    static final float HELD_HALF_WIDTH = 1.5f;
    static final float MAX_HALF_WIDTH = 4f;
    /** CONSTANT: the redirect's reach in front of the eye (before the staff focus). */
    static final float REDIRECT_REACH = 4f;
    /** CONSTANT: the redirect keeps catching for this many ticks from its strike (a fast arrow is not missed between two ticks). */
    static final int CATCH_TICKS = 6;
    /** CONSTANT: a projectile slower than this (blocks/tick) is lying still, not incoming. */
    static final double MIN_INCOMING_SPEED = 0.02;

    /** CONSTANT: blocks per tick. Fight feel 2.4: the crescent lives 3-5 ticks, so its 14 block range is flown in 5 (14 / 2.9). */
    static final double SWIPE_SPEED = 2.9;

    private AirSwipe() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, AirSwipe::swipe);
        AirAbilities.add(registry, animations, REDIRECT, AirSwipe::redirect);
    }

    // ------------------------------------------------------------------ the crescent (pure)

    /** The crescent's half width for {@code charge}; {@code radiusMul} is the staff focus. */
    static float halfWidth(float charge, float radiusMul) {
        return Math.min(MAX_HALF_WIDTH, (BASE_HALF_WIDTH + HELD_HALF_WIDTH * clamp(charge)) * radiusMul);
    }

    /** The crescent along {@code dir}: wide, piercing, deflecting, shearing; a hold hits harder and edits more. */
    static AirProjectileConstruct.Params crescent(Vec3 dir, float charge, float halfWidth, float rangeMul, float damageMul) {
        float p = clamp(charge);
        return AirProjectileConstruct.Params.builder(dir)
                .speed(SWIPE_SPEED).range(14f * rangeMul).hitRadius(AirLook.SWIPE_HIT_RADIUS).size(halfWidth, 1.0f)
                .damage((2f + 2f * p) * damageMul).knockback(0.9f + 0.6f * p, 0.2f)
                .pierce(true).deflects(true).shears(true).gusts(true).editBudget(8 + Math.round(8f * p))
                .hit(AirLinks.Hit.GUST).shape(AirProjectileConstruct.Shape.CRESCENT).power(p)
                .build();
    }

    // ------------------------------------------------------------------ bodies

    static void swipe(AirCast c) {
        float p = c.charge();
        float half = halfWidth(p, c.radius(1f));
        c.atStrike(() -> {
            AirProjectileConstruct.launch(c.player(), c.abilityId(), c.hand(),
                    crescent(c.look(), p, half, c.range(1f), c.damage(1f)));
            c.cue(AirLinks.Phase.RELEASE);
        });
        c.castLook(AirVfx.swipeRelease(c.hand(), c.look(), c.feet(), half, p));
    }

    static void redirect(AirCast c) {
        float reach = c.radius(REDIRECT_REACH);
        boolean[] caughtOne = {false};
        for (int k = 0; k < CATCH_TICKS; k++) {
            boolean strikeTick = k == 0;
            AirStrikes.schedule(c.player(), c.strikeTicks() + k, () -> {
                if (strikeTick) c.cue(AirLinks.Phase.RELEASE);
                if (catchAndReturn(c, reach) > 0 && !caughtOne[0]) {
                    caughtOne[0] = true;
                    c.cueAt(c.eye().add(c.look().scale(1.5)), AirLinks.Phase.IMPACT);
                }
            });
        }
        c.castLook(AirVfx.redirectRelease(c.hand(), c.look(), c.feet()));
    }

    /** One catch: every incoming thing in front of the eye within {@code reach} goes back to its sender. */
    static int catchAndReturn(AirCast c, float reach) {
        ServerPlayer p = c.player();
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        int caught = 0;
        for (Entity e : AirForce.incomingNear(c.level(), eye, reach, p)) {
            if (e.getBoundingBox().getCenter().subtract(eye).dot(look) <= 0) continue; // behind the bender
            if (!(e instanceof BendingConstruct) && e.getDeltaMovement().length() < MIN_INCOMING_SPEED) continue; // lying still
            if (!AirForce.returnToSender(p, e)) continue;
            caught++;
            if (e.isAlive()) c.ctx().vfx().play(AirVfx.redirectCatch(e.position(), e.getDeltaMovement()));
        }
        return caught;
    }

    private static float clamp(float v) { return Float.isNaN(v) ? 0f : Math.max(0f, Math.min(1f, v)); }
}
