package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.core.air.bending.FloatGrants;
import com.avatarbending.entity.air.AirVortexConstruct;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.Targeting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Air spec ability 13, Tornado (master bracket; ADEPT per R-BRACKET-TIER). Canon: <i>air vortex</i>;
 * <i>tornado</i>; <i>hurricanes</i>.
 * <ul>
 *   <li>PRIMARY tap: a mid-air kick summons a ranged tornado (Aang against Combustion Man at the
 *       Western Air Temple). The canon kick is thrown from a jump: the bender hops {@link #HOP_LEAD}
 *       ticks before the release clip's strike keyframe, so the horizontal roundhouse lands at the
 *       top of the hop and the tornado peels off the instep. Held (charge &gt;= {@link #VORTEX_AT}):
 *       a large static air vortex where the bender looks that traps, disorients and throws
 *       projectiles out (R4B-HOLD).</li>
 *   <li>MODIFIER {@link #RIDE}: a tight standing spin that widens until the feet leave the ground -
 *       ride it at speed, climbing near-vertical faces (Aang escaping Ozai at Wulong Forest).</li>
 *   <li>SHIFT {@link #MERGE}: with other airbenders within {@link #MERGE_RADIUS} blocks, one far
 *       larger tornado (R4B-MERGE); alone, an ordinary one.</li>
 * </ul>
 */
public final class Tornado {
    public static final String ID = "avatarbending:tornado";
    public static final String RIDE = "avatarbending:tornado_ride";
    public static final String MERGE = "avatarbending:tornado_merge";
    /** CONSTANT: from this charge the cast is the static air vortex. */
    public static final float VORTEX_AT = 0.6f;
    /** CONSTANT: the travelling tornado's speed (blocks/tick), reach, radius and height. */
    public static final double TRAVEL_SPEED = 0.35;
    public static final float TRAVEL_RANGE = 20f;
    public static final float TAP_RADIUS = 1.6f;
    public static final float TAP_HEIGHT = 6f;
    /** CONSTANT: the static vortex: where the bender looks (reach), radius, height. */
    static final float VORTEX_REACH = 12f;
    static final float VORTEX_RADIUS = 3f;
    static final float VORTEX_GROWTH = 1.5f;
    static final float VORTEX_HEIGHT = 7f;
    /** CONSTANT: merging. */
    public static final double MERGE_RADIUS = 8;
    public static final float MAX_MERGE_SCALE = 3f;
    /** CONSTANT: the ride's speed, climb, and how long it lasts (4 s, a full hold 8 s). */
    public static final double RIDE_SPEED = 0.9;
    public static final double CLIMB_SPEED = 0.6;
    static final int RIDE_TICKS = 80;
    /** CONSTANT: the rider is held this far above the ground under them (the feet leave the ground, canon), and rises/sinks at most this fast. */
    public static final double RIDE_HEIGHT = 2.2;
    static final double RIDE_RISE_MAX = 0.3;
    static final double RIDE_SINK_MAX = 0.3;

    /** Vertical speed of a rider at {@code y} over ground at {@code groundY}: terrain-following toward {@link #RIDE_HEIGHT}, smooth, capped. Pure. */
    public static double rideVy(double y, double groundY, boolean pressedAgainstFace) {
        if (pressedAgainstFace) return CLIMB_SPEED;
        double err = groundY + RIDE_HEIGHT - y;
        return Math.max(-RIDE_SINK_MAX, Math.min(RIDE_RISE_MAX, err * 0.25));
    }
    /** CONSTANT: the hop starts this many ticks before the strike, so the kick is thrown at its top. */
    static final int HOP_LEAD = 6;
    static final double HOP_SPEED = 0.42;

    private Tornado() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, Tornado::tornado);
        AirAbilities.add(registry, animations, RIDE, Tornado::ride);
        AirAbilities.add(registry, animations, MERGE, Tornado::merge);
    }

    /** Size factor of a merged tornado with {@code others} other airbenders nearby. Pure. */
    public static float mergeScale(int others) { return Math.min(MAX_MERGE_SCALE, 1f + 0.5f * Math.max(0, others)); }

    /** True when a cast of {@code charge} is the held static vortex. Pure. */
    public static boolean isVortex(float charge) { return charge >= VORTEX_AT; }

    static void tornado(AirCast c) {
        float p = c.charge();
        if (isVortex(p)) {
            ServerPlayer player = c.player();
            float reach = c.range(VORTEX_REACH), r = c.radius(VORTEX_RADIUS + VORTEX_GROWTH * p);
            int life = 120 + Math.round(80f * p);
            c.atStrike(() -> {
                Vec3 at = ground(player, Targeting.lookPoint(player, reach));
                AirVortexConstruct.spawn(player, c.abilityId(), at, AirVortexConstruct.Mode.STATIC, Vec3.ZERO, 0,
                        r, VORTEX_HEIGHT, life, p);
                c.cue(AirLinks.Phase.RELEASE);
            });
        } else {
            kick(c, 1f, 1f);
        }
        c.cue(AirLinks.Phase.WINDUP);
        c.castLook(AirAreaVfx.vortexBirth(c.foot(), TAP_RADIUS, p));
    }

    /** The mid-air kick: hop, then on the strike keyframe the tornado peels off the instep. */
    static void kick(AirCast c, float scale, float lifeScale) {
        ServerPlayer p = c.player();
        AirStrikes.schedule(p, Math.max(0, c.strikeTicks() - HOP_LEAD), () -> {
            if (p.onGround()) {
                Vec3 v = p.getDeltaMovement();
                AirMotion.velocity(p, new Vec3(v.x, HOP_SPEED, v.z)); // canon: the kick is thrown from the air
            }
        });
        float radius = c.radius(TAP_RADIUS) * scale, height = TAP_HEIGHT * scale, power = c.charge();
        int life = Math.round(lifeScale * (float) Math.ceil(c.range(TRAVEL_RANGE) / TRAVEL_SPEED));
        c.atStrike(() -> {
            Vec3 dir = c.horizontalLook();
            Vec3 base = new Vec3(p.getX(), Math.floor(p.getY() + 0.01), p.getZ()).add(dir.scale(2));
            AirVortexConstruct.spawn(p, c.abilityId(), ground(p, base.add(0, 1, 0)), AirVortexConstruct.Mode.TRAVELLING, dir,
                    TRAVEL_SPEED, radius, height, life, power);
            c.cue(AirLinks.Phase.RELEASE);
        });
    }

    static void ride(AirCast c) {
        int strike = Math.max(1, c.strikeTicks());
        c.startChannel(new RideChannel(c, strike), strike + RIDE_TICKS + Math.round(RIDE_TICKS * c.charge()));
        c.castLook(AirAreaVfx.vortexBirth(c.feet(), 1.2f, c.charge()));
    }

    static void merge(AirCast c) {
        ServerPlayer p = c.player();
        int others = otherAirbendersNear(p, MERGE_RADIUS) + airNpcsNear(p, MERGE_RADIUS);
        kick(c, mergeScale(others), others > 0 ? 1.5f : 1f);
        // An ally's own funnel standing near joins this one: it is taken into the merged tornado at the strike.
        c.atStrike(() -> absorbAlliedVortices(p, MERGE_RADIUS));
        c.cue(AirLinks.Phase.WINDUP);
        c.castLook(AirAreaVfx.vortexBirth(c.foot(), TAP_RADIUS * mergeScale(others), 1f));
    }

    static int otherAirbendersNear(ServerPlayer p, double r) {
        return p.serverLevel().getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(r),
                o -> o != p && o.isAlive() && !o.isSpectator() && BenderData.of(o).resolve().map(d -> d.state().bends(Element.AIR)).orElse(false)).size();
    }

    /** Air Nomad NPC airbenders within {@code r} of {@code p}: allies that merge a tornado like a player would. */
    static int airNpcsNear(ServerPlayer p, double r) {
        return p.serverLevel().getEntitiesOfClass(com.avatarbending.npc.NpcBenderEntity.class, p.getBoundingBox().inflate(r),
                n -> n.isAlive() && n.state().bends(Element.AIR)).size();
    }

    /** Removes the tornadoes other airbenders have standing within {@code r} of {@code p} (they become part of the merged one). */
    static int absorbAlliedVortices(ServerPlayer p, double r) {
        int absorbed = 0;
        // the merged tornado the caster has just peeled off (the newest of its travelling funnels): the allies' funnels flow into it
        AirVortexConstruct merged = null;
        for (AirVortexConstruct v : p.serverLevel().getEntitiesOfClass(AirVortexConstruct.class, p.getBoundingBox().inflate(r),
                v -> v.isAlive() && v.mode() == AirVortexConstruct.Mode.TRAVELLING && p.getUUID().equals(v.ownerId()))) {
            if (merged == null || v.tickCount < merged.tickCount) merged = v;
        }
        for (AirVortexConstruct v : p.serverLevel().getEntitiesOfClass(AirVortexConstruct.class, p.getBoundingBox().inflate(r),
                v -> v.isAlive() && !v.isDrifting() && v.ownerId() != null && !v.ownerId().equals(p.getUUID()))) {
            if (merged != null) v.driftInto(merged);
            else v.discard();
            absorbed++;
        }
        return absorbed;
    }

    /** The ground under a point (a down ray from it, 8 blocks), else the point itself. */
    static Vec3 ground(ServerPlayer p, Vec3 point) {
        BlockHitResult hit = p.level().clip(new ClipContext(point, point.add(0, -8, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return hit.getType() == HitResult.Type.MISS ? point : hit.getLocation();
    }

    /**
     * The ride (slot MOVEMENT). Until the strike keyframe the bender spins in place (the clip's
     * tight standing spin); then gravity is off and the tornado carries them where they look,
     * climbing any face they run into; anyone close is flung off the spinning wall.
     */
    static final class RideChannel implements AirChannel {
        private final AirCast cast;
        private final int strikeAge;
        @Nullable private VfxHandle vfx;
        private boolean riding;

        RideChannel(AirCast cast, int strikeAge) {
            this.cast = cast;
            this.strikeAge = strikeAge;
        }

        @Override public Slot slot() { return Slot.MOVEMENT; }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            if (age < strikeAge) return true;
            if (!riding) {
                AirMotion.gravity(p, 0.0);
                AirMotion.grantFloat(p, FloatGrants.Reason.TORNADO_RIDE);
                vfx = cast.ctx().vfx().startAnchored(AirAreaVfx.rideVortex(1.2f, 2.6f, 0.6f));
                riding = true;
            }
            Vec3 l = p.getLookAngle();
            Vec3 h = new Vec3(l.x, 0, l.z).lengthSqr() < 1e-6 ? Vec3.ZERO : new Vec3(l.x, 0, l.z).normalize();
            // Held RIDE_HEIGHT above the ground under the rider (terrain-following); climbs while pressed against a face.
            Vec3 under = ground(p, p.position().add(0, 0.5, 0));
            boolean found = under.y < p.getY() + 0.5 - 1e-6 || p.onGround();
            double vy = found ? rideVy(p.getY(), under.y, p.horizontalCollision) : (p.horizontalCollision ? CLIMB_SPEED : 0.0);
            AirMotion.velocity(p, new Vec3(h.x * RIDE_SPEED, vy, h.z * RIDE_SPEED));
            p.fallDistance = 0f;
            if (age % 5 == 0) {
                for (LivingEntity e : Targeting.sphere(p.serverLevel(), p.position(), 1.8, p)) {
                    AirForce.push(p, e, AirForce.radial(p.position(), e.position(), 0.5, 0.2), AirLinks.Hit.SPIRAL);
                }
            }
            AirVfx.keepAlive(vfx, AirAreaVfx.rideVortex(1.2f, 2.6f, 0.6f), age - strikeAge);
            return true;
        }

        @Override
        public void end(ServerPlayer p, ChannelRules.EndReason why) {
            if (!riding) return;
            AirMotion.clearGravity(p);
            p.fallDistance = 0f; // set down gently: slow falling follows, no fall damage
            AirMotion.revokeFloat(p, FloatGrants.Reason.TORNADO_RIDE);
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false));
        }

        @Nullable @Override public VfxHandle sustained() { return vfx; }
    }
}
