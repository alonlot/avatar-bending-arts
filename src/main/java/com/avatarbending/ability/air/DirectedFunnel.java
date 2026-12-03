package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.PushMath;
import com.avatarbending.entity.air.AirFunnelConstruct;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.AvatarBending;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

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
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class DirectedFunnel {
    public static final String ID = "avatarbending:directed_funnel";
    public static final String AIM = "avatarbending:directed_funnel_aim";
    public static final String RETURNING = "avatarbending:directed_funnel_returning";
    /** CONSTANT: the returning-wind cyclone's radius and height. */
    public static final float RETURN_RADIUS = 3.5f;
    static final float RETURN_HEIGHT = 3.2f;
    /** CONSTANT: how far ahead of the eye the funnel's centre hangs (its intake, half a barrel back, is at the palms), and how far the bender can steer it from. */
    static final double PLACE_AHEAD = 1.9;
    /** CONSTANT: the funnel hangs this far below the eye, so its narrow end sits at the palms (the show's coal cannon). */
    static final double PLACE_DROP = -0.6;
    static final double AIM_REACH = 24;
    /** CONSTANT: the funnel lasts 10 s, a full hold 20 s; returning wind 4 s, a full hold 8 s. */
    static final int FUNNEL_TICKS = 200;
    static final int RETURN_TICKS = 80;

    /** Each bender's last funnel (R4B-FUNNEL-ONE), so a new one replaces it wherever it hangs. Cleared on server stop. */
    private static final Map<UUID, UUID> LAST_FUNNEL = new ConcurrentHashMap<>();

    private DirectedFunnel() {}

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) { LAST_FUNNEL.clear(); }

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
    static Vec3 placeAt(Vec3 eye, Vec3 look) { return eye.add(look.normalize().scale(PLACE_AHEAD)).add(0, PLACE_DROP, 0); }

    /**
     * {@link #placeAt} pulled back so the barrel (centre plus half its length along the look) stays in front
     * of any wall: the eye-to-muzzle line is clipped against blocks.
     */
    static Vec3 placeClipped(ServerPlayer p, Vec3 eye, Vec3 look) {
        Vec3 l = look.normalize();
        double half = AirFunnelConstruct.LENGTH / 2;
        BlockHitResult hit = p.level().clip(new ClipContext(eye, eye.add(l.scale(PLACE_AHEAD + half)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (hit.getType() == HitResult.Type.MISS) return placeAt(eye, look);
        double ahead = Math.max(0, Math.min(PLACE_AHEAD, hit.getLocation().distanceTo(eye) - half - 0.1));
        return eye.add(l.scale(ahead)).add(0, PLACE_DROP, 0);
    }

    /** Discards the bender's previous funnel: the remembered one wherever it is, plus a 64-block sweep. */
    static void discardOld(ServerPlayer p) {
        UUID last = LAST_FUNNEL.remove(p.getUUID());
        if (last != null) {
            for (ServerLevel level : p.server.getAllLevels()) {
                if (level.getEntity(last) instanceof AirFunnelConstruct f) f.discard();
            }
        }
        for (AirFunnelConstruct old : funnelsOf(p, 64)) old.discard();
    }

    static void place(AirCast c) {
        ServerPlayer p = c.player();
        int life = FUNNEL_TICKS + Math.round(FUNNEL_TICKS * c.charge());
        c.atStrike(() -> {
            discardOld(p);
            AirFunnelConstruct made = AirFunnelConstruct.place(p, c.abilityId(), placeClipped(p, p.getEyePosition(), p.getLookAngle()),
                    p.getLookAngle(), life);
            if (made != null) LAST_FUNNEL.put(p.getUUID(), made.getUUID());
            c.cue(AirLinks.Phase.RELEASE);
        });
        c.castLook(AirAreaVfx.funnelShape(placeAt(c.eye(), c.look()), c.look()));
    }

    static void aim(AirCast c) {
        ServerPlayer p = c.player();
        c.atStrike(() -> nearest(p).ifPresent(f -> {
            Vec3 before = f.axis();
            f.aim(p.getLookAngle());
            c.ctx().vfx().play(AirAreaVfx.funnelTurn(f.position(), before, f.axis(), (float) AirFunnelConstruct.LENGTH)); // the swing
        }));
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
            for (Entity e : AirForce.incomingNear(p.serverLevel(), centre, radius, p)) {
                if (AirForce.returnToSender(p, e) && e.isAlive()) { // the catch: a burst where it turned, streaks along its new way
                    cast.ctx().vfx().play(AirVfx.redirectCatch(e.position(), e.getDeltaMovement()));
                }
            }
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
