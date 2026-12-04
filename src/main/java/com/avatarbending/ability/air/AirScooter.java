package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.core.air.bending.ScooterSeat;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.entity.air.AirScooterConstruct;
import com.avatarbending.primitive.AirWorldEdit;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.HitTracker;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.Tags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/**
 * Air spec ability 11, Air Scooter (master bracket; ADEPT per R-BRACKET-TIER). Canon: <i>air
 * scooter</i> (invented by Aang at twelve - the invention-path key, spec 4); <i>air wheel</i>
 * (Tenzin's modification). A MOVEMENT channel that RIDES a real ball of air
 * ({@link AirScooterConstruct}, a client-steered vehicle): the bender stands on top of the
 * spinning sphere and it carries them, fast, up steps and across water, wherever they steer.
 * <ul>
 *   <li>PRIMARY - ride the scooter (10-20 s). Held while standing still (charge &gt;=
 *       {@link #HOVER_AT}) it is the levitation instead: the ball lifts the bender a block off
 *       the ground and holds them in place for 5-10 s (spec).</li>
 *   <li>MODIFIER {@link #PASSENGER} - the creature or player right in front climbs on behind the
 *       bender and rides along (ruling R4B-PASSENGER).</li>
 *   <li>SHIFT {@link #WHEEL} - the air wheel: the sphere spins round the bender instead of under
 *       them and cuts through {@code avatarbending:air_cuttable} blocks in its path (spec open
 *       item: that whitelist, at most {@link #WHEEL_CUT_BUDGET} per ride, never with mob griefing
 *       off; nothing drops), shouldering creatures aside.</li>
 * </ul>
 * A fresh sneak, a re-press, chi running out or the ride's end puts the bender down. While ridden it
 * tells the 4C master seat every 10 ticks (the invention path; a neutral seam until 4C merges).
 * Looks ({@link AirMobilityVfx}): the mount forms the sphere between two hands circling at knee
 * height and the hop flings grit; the ridden ball is three stacked orbits of wind with its core
 * drawn in and a streak trail; the wheel is a big sphere rolling round the body. Sound:
 * {@code air_scooter_start} at the mount, the low rotating {@code air_scooter_loop} while ridden.
 * Animation: the mount (hands circling at knee height, the hop) then the standing adult ride,
 * a hand trailing, counter-rotating against the spin; the wheel with the arms crossed inside it.
 */
@Mod.EventBusSubscriber(modid = com.avatarbending.AvatarBending.MODID)
public final class AirScooter {
    public static final String ID = "avatarbending:air_scooter";
    public static final String PASSENGER = "avatarbending:air_scooter_passenger";
    public static final String WHEEL = "avatarbending:air_scooter_wheel";
    /** CONSTANT: from this charge, a scooter cast while standing still levitates in place. */
    public static final float HOVER_AT = 0.5f;
    /** CONSTANT: "standing still" - moved less than this (blocks) in the last tick. */
    static final double STILL = 0.05;
    /** CONSTANT: a ride lasts 10 s tapped, 20 s held; the levitation 5 s at the threshold, 10 s full. */
    public static final int RIDE_BASE_TICKS = 200;
    public static final int RIDE_HELD_TICKS = 200;
    public static final int HOVER_BASE_TICKS = 100;
    public static final int HOVER_HELD_TICKS = 100;
    /** CONSTANT: reach for the passenger (blocks). */
    public static final double PASSENGER_REACH = 4.0;
    /** CONSTANT: blocks the air wheel may cut in one ride. */
    public static final int WHEEL_CUT_BUDGET = 24;
    /** CONSTANT: re-aim the wheel's look every this many ticks. */
    static final int REAIM_TICKS = 4;

    private AirScooter() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, c -> ride(c, false, false));
        AirAbilities.add(registry, animations, PASSENGER, c -> ride(c, true, false));
        AirAbilities.add(registry, animations, WHEEL, c -> ride(c, false, true));
    }

    /** The seated pose hook (bound for animations only, never an ability): the sit clip for a still rider. */
    static void registerPoses(AnimationBinding animations) {
        animations.register(AirClips.SCOOTER_SIT_POSE, AirClips.of(AirClips.SCOOTER_SIT_POSE), 0f);
    }

    // ------------------------------------------------------------------ numbers (pure)

    /** Which ball a cast rides: the wheel, the held levitation (still, charged), or the ride. */
    static AirScooterConstruct.Mode mode(boolean wheel, boolean passenger, float charge, double movedLastTick) {
        if (wheel) return AirScooterConstruct.Mode.WHEEL;
        if (!passenger && clamp(charge) >= HOVER_AT && movedLastTick < STILL) return AirScooterConstruct.Mode.HOVER;
        return AirScooterConstruct.Mode.RIDE;
    }

    /** How long the channel lasts in {@code mode} at {@code charge}. */
    static int ticks(AirScooterConstruct.Mode mode, float charge) {
        float p = clamp(charge);
        if (mode == AirScooterConstruct.Mode.HOVER) {
            // 5 s at the threshold, 10 s at a full hold (spec: "5-10 seconds").
            float t = (p - HOVER_AT) / (1f - HOVER_AT);
            return HOVER_BASE_TICKS + Math.round(HOVER_HELD_TICKS * Math.max(0f, Math.min(1f, t)));
        }
        return RIDE_BASE_TICKS + Math.round(RIDE_HELD_TICKS * p);
    }

    // ------------------------------------------------------------------ body

    static void ride(AirCast c, boolean withPassenger, boolean wheel) {
        ServerPlayer p = c.player();
        double moved = Math.hypot(p.getX() - p.xo, p.getZ() - p.zo);
        AirScooterConstruct.Mode mode = mode(wheel, withPassenger, c.charge(), moved);
        Entity passenger = withPassenger ? passengerFor(p) : null;
        c.startChannel(new ScooterChannel(c, mode, passenger), ticks(mode, c.charge()));
        c.cue(AirLinks.Phase.RELEASE);
        c.castLook(AirMobilityVfx.scooterMount(c.feet(), c.horizontalLook(), c.charge()));
    }

    /** The living thing right in front within {@link #PASSENGER_REACH}, not already riding anything. */
    @Nullable
    static Entity passengerFor(ServerPlayer p) {
        Entity e = Targeting.raycastEntity(p, PASSENGER_REACH);
        return e instanceof LivingEntity && e.isAlive() && !e.isPassenger() && !e.isVehicle() && mayCarry(p, e) ? e : null;
    }

    /** Players only if air may affect them (or they are allied), never creative or spectator; mobs only if liftable and no boss. */
    public static boolean mayCarry(ServerPlayer p, Entity e) {
        if (e instanceof Player other) {
            if (other.isCreative() || other.isSpectator()) return false;
            return AirForce.mayAffect(p, other) || p.isAlliedTo(other);
        }
        return AirForce.liftable(e) && !e.getType().is(Tags.EntityTypes.BOSSES);
    }

    /**
     * A sneaking rider stays on the ball until the channel lets go (the wheel is cast with sneak
     * held; vanilla would dismount at once). A fresh sneak still ends the ride, through the channel.
     */
    @SubscribeEvent
    public static void onDismount(EntityMountEvent event) {
        if (event.isDismounting() && event.getEntityBeingMounted() instanceof AirScooterConstruct ball
                && ball.holdsOn(event.getEntityMounting())) {
            event.setCanceled(true);
        }
    }

    // ------------------------------------------------------------------ channel

    static final class ScooterChannel implements AirChannel {
        private final AirScooterConstruct.Mode mode;
        private final ResourceLocation abilityId;
        private final int lifeTicks;
        @Nullable private Entity passenger;
        @Nullable private AirScooterConstruct ball;
        private final BlockEditBudget cuts = AirWorldEdit.budget(WHEEL_CUT_BUDGET);
        private final HitTracker bumped = new HitTracker();
        /** Ticks the rider has been still (no input, the ball barely moving): at {@link ScooterSeat#STILL_TICKS} they sit. */
        private int still;
        private double lastX = Double.NaN, lastZ = Double.NaN;

        ScooterChannel(AirCast c, AirScooterConstruct.Mode mode, @Nullable Entity passenger) {
            this.mode = mode;
            this.abilityId = c.abilityId();
            this.lifeTicks = ticks(mode, c.charge()) + 20;
            this.passenger = passenger;
        }

        @Override public Slot slot() { return Slot.MOVEMENT; }

        /** The ball being ridden (GameTests), or null once it has gone. */
        @Nullable AirScooterConstruct ball() { return ball; }

        @Override
        public void start(ServerPlayer p) {
            ball = AirScooterConstruct.mount(p, abilityId, mode, lifeTicks, passenger);
            ball.showLook(look(p));
            p.resetFallDistance();
        }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            if (ball == null || ball.isRemoved() || p.getVehicle() != ball) return false; // got off
            if (age % 10 == 0) AirLinks.scooterActive(p); // the invention path
            if (mode == AirScooterConstruct.Mode.WHEEL) {
                cutAhead(p, age);
                if (age % REAIM_TICKS == 0) ball.showLook(look(p));
            } else {
                AirVfx.keepAlive(ball.look(), look(p), age);
                seat(p);
            }
            p.resetFallDistance();
            return true;
        }

        /**
         * The seat: a lone rider who has pushed no key and barely moved for a second sits cross-legged on the
         * ball (lowered onto its top, the sit clip for every viewer); any key or motion stands them up again
         * into the crouched ride pose.
         */
        private void seat(ServerPlayer p) {
            if (ball == null || passenger != null || mode == AirScooterConstruct.Mode.WHEEL) return;
            double speed = Double.isNaN(lastX) ? 0.0 : Math.hypot(ball.getX() - lastX, ball.getZ() - lastZ);
            lastX = ball.getX();
            lastZ = ball.getZ();
            boolean input = p.xxa != 0f || p.zza != 0f;
            still = ScooterSeat.next(still, input, speed);
            boolean sit = ScooterSeat.seated(still);
            if (sit != ball.seated()) {
                ball.setSeated(sit);
                AnimationSync.broadcastPhase(p, sit ? AirClips.SCOOTER_SIT_POSE : AirScooter.ID, AnimationPhase.LOOP);
            }
        }

        private com.avatarbending.ability.VfxSpec look(ServerPlayer p) {
            return mode == AirScooterConstruct.Mode.WHEEL ? AirMobilityVfx.scooterWheel(p.getLookAngle())
                    : AirMobilityVfx.scooterBall(mode == AirScooterConstruct.Mode.HOVER, passenger != null);
        }

        /**
         * The air wheel: {@code air_cuttable} blocks in the sphere's path go (the bender's box pushed
         * a little ahead along their heading), and living things in it are shouldered aside once a
         * half-second each.
         */
        private void cutAhead(ServerPlayer p, int age) {
            ServerLevel level = p.serverLevel();
            Vec3 h = AirMobilityVfx.flat(p.getLookAngle());
            AABB box = p.getBoundingBox().move(h.scale(0.9)).inflate(0.2, 0, 0.2);
            if (!cuts.exhausted()) {
                for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY + 0.01, box.minZ),
                        BlockPos.containing(box.maxX, box.maxY - 0.01, box.maxZ))) {
                    BlockPos at = q.immutable();
                    if (AirWorldEdit.cut(level, p, at, Direction.UP, cuts) && ball != null) {
                        ball.flash(AirMobilityVfx.wheelCut(Vec3.atCenterOf(at), h));
                    }
                    if (cuts.exhausted()) break;
                }
            }
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                    e -> e != p && e.isAlive() && e.getVehicle() != ball)) {
                if (bumped.tryHit(e.getUUID())) {
                    AirForce.push(p, e, AirForce.radial(p.position(), e.position(), 0.6, 0.2), AirLinks.Hit.SPIRAL);
                }
            }
            if (age % 10 == 0) bumped.reset();
        }

        @Override
        public void end(ServerPlayer p, ChannelRules.EndReason why) {
            if (ball != null && !ball.isRemoved()) {
                // the ball bursts into a spray of streaks as the ride ends (every end path comes through here)
                double centreY = mode == AirScooterConstruct.Mode.WHEEL ? 1.0 : AirMobilityVfx.BALL_RADIUS;
                ball.flash(AirMobilityVfx.scooterDismount(ball.position().add(0, centreY, 0), p.getLookAngle()));
                ball.release();
                ball.ejectPassengers();
                ball.discard();
            }
            ball = null;
            p.resetFallDistance();
        }
    }

    private static float clamp(float v) { return Float.isNaN(v) ? 0f : Math.max(0f, Math.min(1f, v)); }
}
