package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.PushMath;
import com.avatarbending.entity.air.AirFunnelConstruct;
import com.avatarbending.primitive.AnimationBinding;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Air spec ability 9, Directed Funnel (Adept). Canon: <i>directed funnel</i> (Aang's coal cannon);
 * <i>returning wind</i>.
 * <ul>
 *   <li>PRIMARY places the funnel - a cannon barrel of air - in front of the bender on the release
 *       clip's strike keyframe, both hands shaping the horizontal spiral (one at a time,
 *       R4B-FUNNEL-ONE: a new one replaces the old). Items, blocks and projectiles fed into its
 *       intake fire out of the muzzle ({@link AirFunnelConstruct}). The hold keeps it longer.</li>
 *   <li>MODIFIER {@link #AIM} turns its mouth to where the bender looks.</li>
 *   <li>SHIFT {@link #RETURNING}: race in a circle to raise a cyclone round the bender that catches
 *       arrows and hurled things and sends them back at whoever threw them (a GUARD channel), loose
 *       items whirled round it.</li>
 * </ul>
 */
public final class DirectedFunnel {
    public static final String ID = "avatarbending:directed_funnel";
    public static final String AIM = "avatarbending:directed_funnel_aim";
    public static final String RETURNING = "avatarbending:directed_funnel_returning";
    /** CONSTANT: the returning-wind cyclone's radius and height. */
    public static final float RETURN_RADIUS = 3.5f;
    static final float RETURN_HEIGHT = 3.2f;
    /** CONSTANT: how far ahead of the eye the funnel's centre hangs, and how far the bender can steer it from. */
    static final double PLACE_AHEAD = 2.5;
    static final double AIM_REACH = 24;
    /** CONSTANT: the funnel lasts 10 s, a full hold 20 s; returning wind 4 s, a full hold 8 s. */
    static final int FUNNEL_TICKS = 200;
    static final int RETURN_TICKS = 80;

    private DirectedFunnel() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, DirectedFunnel::place);
        AirAbilities.add(registry, animations, AIM, DirectedFunnel::aim);
        AirAbilities.add(registry, animations, RETURNING, DirectedFunnel::returning);
    }

    /** The bender's funnels within {@code reach}. */
    static List<AirFunnelConstruct> funnelsOf(ServerPlayer p, double reach) {
        return p.level().getEntitiesOfClass(AirFunnelConstruct.class, p.getBoundingBox().inflate(reach),
                f -> p.getUUID().equals(f.ownerId()));
    }

    /** Where the funnel hangs: {@link #PLACE_AHEAD} along the look from the eye, a little below it. Pure apart from Vec3. */
    static Vec3 placeAt(Vec3 eye, Vec3 look) { return eye.add(look.normalize().scale(PLACE_AHEAD)).add(0, -0.4, 0); }

    static void place(AirCast c) {
        ServerPlayer p = c.player();
        int life = FUNNEL_TICKS + Math.round(FUNNEL_TICKS * c.charge());
        c.atStrike(() -> {
            for (AirFunnelConstruct old : funnelsOf(p, 64)) old.discard();
            AirFunnelConstruct.place(p, c.abilityId(), placeAt(p.getEyePosition(), p.getLookAngle()), p.getLookAngle(), life);
            c.cue(AirLinks.Phase.RELEASE);
        });
        c.castLook(AirAreaVfx.funnelShape(placeAt(c.eye(), c.look()), c.look()));
    }

    static void aim(AirCast c) {
        ServerPlayer p = c.player();
        c.atStrike(() -> nearest(p).ifPresent(f -> f.aim(p.getLookAngle())));
        Vec3 at = nearest(p).map(AirFunnelConstruct::position).orElse(c.hand());
        c.castLook(AirVfx.puff(c.hand(), at.subtract(c.hand()), 0.5f));
    }

    static Optional<AirFunnelConstruct> nearest(ServerPlayer p) {
        return funnelsOf(p, AIM_REACH).stream().min(Comparator.comparingDouble(f -> f.distanceToSqr(p)));
    }

    static void returning(AirCast c) {
        float r = c.radius(RETURN_RADIUS);
        int strike = Math.max(1, c.strikeTicks());
        c.startChannel(new ReturningWindChannel(c, r, strike), strike + RETURN_TICKS + Math.round(RETURN_TICKS * c.charge()));
        c.castLook(AirAreaVfx.vortexBirth(c.feet(), r, c.charge()));
    }

    /**
     * The returning-wind cyclone (slot GUARD), from the strike keyframe on: every projectile or
     * other bender's construct inside it is sent back at its thrower; loose items are whirled
     * round the ring.
     */
    static final class ReturningWindChannel implements AirChannel {
        private final AirCast cast;
        private final float radius;
        private final int strikeAge;
        @Nullable private VfxHandle vfx;

        ReturningWindChannel(AirCast cast, float radius, int strikeAge) {
            this.cast = cast;
            this.radius = radius;
            this.strikeAge = strikeAge;
        }

        @Override public Slot slot() { return Slot.GUARD; }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            if (age < strikeAge) return true; // the race round the circle
            if (vfx == null) vfx = cast.ctx().vfx().startAnchored(AirAreaVfx.cyclone(radius, RETURN_HEIGHT, 0.6f));
            Vec3 centre = p.getBoundingBox().getCenter();
            for (Entity e : AirForce.incomingNear(p.serverLevel(), centre, radius, p)) AirForce.returnToSender(p, e);
            if (age % 2 == 0) {
                for (Entity e : p.serverLevel().getEntitiesOfClass(ItemEntity.class, new AABB(centre, centre).inflate(radius))) {
                    AirForce.push(p, e, AirForce.v3(PushMath.swirl(AirForce.v(centre), AirForce.v(e.position()),
                            0.25, radius * 0.7, 0.05, 0.02)), AirLinks.Hit.SPIRAL);
                }
            }
            AirVfx.keepAlive(vfx, AirAreaVfx.cyclone(radius, RETURN_HEIGHT, 0.6f), age - strikeAge);
            return true;
        }

        @Nullable @Override public VfxHandle sustained() { return vfx; }
    }
}
