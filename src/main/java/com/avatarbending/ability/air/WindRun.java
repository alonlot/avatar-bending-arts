package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.VfxEmitter;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.core.air.bending.AirDamage;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.primitive.AnimationBinding;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Air spec ability 6, Wind Run (Adept). Canon: <i>enhanced speed / wind run</i>; <i>smooth
 * stride</i>; <i>cannonball</i>. A MOVEMENT channel (R4B-CHANNEL) that does NOT end on a re-press:
 * casting Wind Run again while running is the cannonball (ruling R4B-CANNONBALL - the spec's
 * double-tap; the engine casts on release only).
 * <ul>
 *   <li>PRIMARY - sprint far past normal speed with a smooth stride (+step height): 3 s tapped,
 *       up to 8 s held.</li>
 *   <li>MODIFIER {@link #WALL} - run up vertical surfaces: while the runner presses into a wall
 *       they climb it.</li>
 *   <li>SHIFT {@link #WATER} (Master; canon: a master can cross water briefly) - run across water:
 *       the feet never sink while the surface is under them.</li>
 *   <li>Recast while running - the cannonball: the runner balls up and is thrown along the look
 *       inside a sphere of wind; the first creature in the way takes the hit and is thrown on.
 *       It is the one offensive part of the family (ends the passive "reed" state).</li>
 * </ul>
 * Looks ({@link AirMobilityVfx}): the push-off throws grit and wind BACK from the heels and hips;
 * while running a wind current streams behind the runner (spec: "a wind current generated behind
 * the runner"), spray on water, down the wall on a wall. Animation: body pitched forward past the
 * point of falling, arms trailing back and low; on a wall the arms cut down and back each stride.
 * Sound: {@code wind_run_start} at the push-off and the launch, {@code wind_run_loop} while running,
 * the gust impact where the cannonball lands.
 */
public final class WindRun {
    public static final String ID = "avatarbending:wind_run";
    public static final String WALL = "avatarbending:wind_run_wall";
    public static final String WATER = "avatarbending:wind_run_water";
    /** CONSTANT: movement-speed bonus while running (x2 speed), on a wall, across water. */
    public static final double RUN_SPEED_BONUS = 1.0;
    public static final double WALL_SPEED_BONUS = 0.6;
    public static final double WATER_SPEED_BONUS = 0.8;
    /** CONSTANT: the smooth stride (step height added). */
    public static final double STRIDE = 0.6;
    /** CONSTANT: climbing speed up a wall (blocks/tick). */
    public static final double WALL_CLIMB = 0.32;
    /** CONSTANT: the fastest the water run lifts a sunk runner back onto the surface (blocks/tick). */
    public static final double WATER_LIFT = 0.35;
    /** CONSTANT: how far ahead of the body the wall run feels for a wall (blocks). */
    static final double WALL_REACH = 0.3;
    /** CONSTANT: a tapped run lasts 3 s, a full hold 8 s. */
    public static final int RUN_BASE_TICKS = 60;
    public static final int RUN_HELD_TICKS = 100;
    /** CONSTANT: the cannonball's speed (blocks/tick), held for {@link #CANNONBALL_DRIVE_TICKS}, then it coasts. */
    public static final double CANNONBALL_SPEED = 1.2;
    public static final double CANNONBALL_HELD_SPEED = 0.4;
    public static final int CANNONBALL_DRIVE_TICKS = 8;
    public static final int CANNONBALL_TICKS = 15;
    public static final float CANNONBALL_DAMAGE = 4f;
    /** CONSTANT: re-aim the trail every this many ticks. */
    static final int REAIM_TICKS = 4;

    private WindRun() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        AirAbilities.add(registry, animations, ID, WindRun::run);
        AirAbilities.add(registry, animations, WALL, c -> start(c, Mode.WALL));
        AirAbilities.add(registry, animations, WATER, c -> start(c, Mode.WATER));
    }

    enum Mode { RUN, WALL, WATER }

    // ------------------------------------------------------------------ numbers (pure)

    static int runTicks(float charge) { return RUN_BASE_TICKS + Math.round(RUN_HELD_TICKS * clamp(charge)); }

    static double speedBonus(Mode mode) {
        return switch (mode) {
            case RUN -> RUN_SPEED_BONUS;
            case WALL -> WALL_SPEED_BONUS;
            case WATER -> WATER_SPEED_BONUS;
        };
    }

    /**
     * The water run's vertical speed at feet height {@code feetY} over water whose surface the
     * runner stands on at {@code surfaceY} (the top of the water block, as if it were ice): below
     * it the runner is lifted back up (at most {@link #WATER_LIFT}), on it they never fall in, and a
     * jump still rises.
     */
    static double waterVertical(double feetY, double surfaceY, double vy) {
        if (!Double.isFinite(vy) || !Double.isFinite(feetY) || !Double.isFinite(surfaceY)) return 0.0;
        double sunk = surfaceY - feetY;
        if (sunk > 0.02) return Math.max(vy, Math.min(WATER_LIFT, sunk * 0.6 + 0.04));
        return Math.max(0.0, vy);
    }

    /**
     * The horizontal step from {@code (lastX, lastZ)} to {@code p}'s position, capped at the run's top speed (blocks/tick);
     * zero when there is no last position yet.
     */
    static Vec3 ownStep(ServerPlayer p, double lastX, double lastZ) {
        if (Double.isNaN(lastX) || Double.isNaN(lastZ)) return Vec3.ZERO;
        Vec3 step = new Vec3(p.getX() - lastX, 0, p.getZ() - lastZ);
        double max = 0.9;
        return step.lengthSqr() > max * max ? step.normalize().scale(max) : step;
    }

    static double cannonballSpeed(float charge) { return CANNONBALL_SPEED + CANNONBALL_HELD_SPEED * clamp(charge); }

    // ------------------------------------------------------------------ bodies

    static void run(AirCast c) {
        if (AirChannels.find(c.player(), RunChannel.class).isPresent()) {
            cannonball(c);
            return;
        }
        start(c, Mode.RUN);
    }

    static void start(AirCast c, Mode mode) {
        c.startChannel(new RunChannel(c, mode), runTicks(c.charge()));
        c.cue(AirLinks.Phase.RELEASE);
        c.castLook(AirMobilityVfx.windRunStart(c.feet(), c.horizontalLook(), c.charge()));
    }

    static void cannonball(AirCast c) {
        AirLinks.markAttacked(c.player()); // the one offensive part of the family
        Vec3 dir = c.horizontalLook();
        c.startChannel(new CannonballChannel(c, dir, cannonballSpeed(c.charge())), CANNONBALL_TICKS); // replaces the run
        c.cue(AirLinks.Phase.RELEASE);
        c.castLook(AirMobilityVfx.cannonballLaunch(c.feet(), dir, c.charge()));
    }

    /**
     * The y the water runner stands at: the top of the water block under (or around) the feet, or
     * NaN when there is no water there.
     */
    static double waterSurface(ServerPlayer p) {
        for (double dy : new double[] {-0.1, 0.4}) {
            BlockPos at = BlockPos.containing(p.getX(), p.getY() + dy, p.getZ());
            if (p.level().getFluidState(at).is(FluidTags.WATER) && !p.level().getFluidState(at.above()).is(FluidTags.WATER)) {
                return at.getY() + 1.0;
            }
        }
        return Double.NaN;
    }

    // ------------------------------------------------------------------ channels

    static final class RunChannel implements AirChannel {
        /** Where the runner stood at the end of the last tick (NaN before the first): the water run echoes its own step. */
        private double lastX = Double.NaN, lastZ = Double.NaN;
        private final Mode mode;
        private final VfxEmitter emitter;
        @Nullable private VfxHandle trail;

        RunChannel(AirCast c, Mode mode) {
            this.mode = mode;
            this.emitter = c.ctx().vfx();
        }

        Mode mode() { return mode; }

        @Override public Slot slot() { return Slot.MOVEMENT; }
        @Override public boolean endsOnRepress() { return false; }

        @Override
        public void start(ServerPlayer p) {
            AirMotion.speed(p, speedBonus(mode));
            AirMotion.step(p, STRIDE); // smooth stride
            trail = emitter.startAnchored(look(p, mode == Mode.WATER, false));
        }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            Vec3 v = p.getDeltaMovement();
            boolean climbing = false;
            boolean onWater = false;
            if (mode == Mode.WALL && (p.horizontalCollision || AirMotion.wallAhead(p, p.getLookAngle(), WALL_REACH))) {
                AirMotion.velocity(p, new Vec3(v.x, WALL_CLIMB, v.z));
                p.resetFallDistance();
                climbing = true;
            }
            if (mode == Mode.WATER && !p.isUnderWater()) {
                double surface = waterSurface(p);
                if (!Double.isNaN(surface)) {
                    AirMotion.gravity(p, 0.0);
                    // The runner's own step this tick, not the server's stale velocity: a client-moved player's server-side
                    // velocity is zero, so echoing it back would stop the client's run dead each tick (treading water).
                    Vec3 own = ownStep(p, lastX, lastZ);
                    AirMotion.velocity(p, new Vec3(own.x, waterVertical(p.getY(), surface, v.y), own.z));
                    p.resetFallDistance();
                    onWater = true;
                } else {
                    AirMotion.clearGravity(p);
                }
            }
            lastX = p.getX();
            lastZ = p.getZ();
            if (trail != null && age % REAIM_TICKS == 0) {
                trail.update(look(p, onWater, climbing, age / REAIM_TICKS)); // also renews the lease
            }
            return true;
        }

        private com.avatarbending.ability.VfxSpec look(ServerPlayer p, boolean water, boolean wall) {
            return look(p, water, wall, 0);
        }

        private com.avatarbending.ability.VfxSpec look(ServerPlayer p, boolean water, boolean wall, int step) {
            return AirMobilityVfx.windRunTrail(p.getLookAngle(), water, wall, step);
        }

        @Override
        public void end(ServerPlayer p, ChannelRules.EndReason why) {
            AirMotion.clearSpeedAndStep(p);
            if (mode == Mode.WATER) AirMotion.clearGravity(p);
        }

        @Nullable @Override public VfxHandle sustained() { return trail; }
    }

    /** The cannonball: driven along {@code dir} for a few ticks, then coasting; one impact ends it. */
    static final class CannonballChannel implements AirChannel {
        private final Vec3 dir;
        private final double speed;
        private final VfxEmitter emitter;
        private final String familyId;
        private final float damage;
        @Nullable private VfxHandle vfx;

        CannonballChannel(AirCast c, Vec3 dir, double speed) {
            this.dir = dir;
            this.speed = speed;
            this.emitter = c.ctx().vfx();
            this.familyId = c.family();
            this.damage = c.damage(CANNONBALL_DAMAGE);
        }

        @Override public Slot slot() { return Slot.MOVEMENT; }
        @Override public boolean endsOnRepress() { return false; }

        @Override
        public void start(ServerPlayer p) {
            AirMotion.velocity(p, dir.scale(speed).add(0, 0.2, 0));
            vfx = emitter.startAnchored(AirMobilityVfx.cannonball(dir));
        }

        @Override
        public boolean tick(ServerPlayer p, int age) {
            if (age <= CANNONBALL_DRIVE_TICKS) {
                AirMotion.velocity(p, new Vec3(dir.x * speed, p.getDeltaMovement().y, dir.z * speed));
            }
            p.resetFallDistance();
            for (LivingEntity t : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(0.8),
                    e -> e != p && e.isAlive() && !e.isSpectator() && AirForce.mayAffect(p, e))) {
                t.hurt(AirDamage.source(p), damage);
                AirForce.push(p, t, AirForce.along(dir, 1.5, 0.4), AirLinks.Hit.GUST);
                Vec3 at = t.getBoundingBox().getCenter();
                emitter.play(AirMobilityVfx.cannonballImpact(at, dir));
                AirLinks.playCue(p.level(), at, AirBlast.ID, familyId, AirLinks.Phase.IMPACT);
                // The runner stops dead against the target.
                AirMotion.velocity(p, new Vec3(0, Math.max(0.0, p.getDeltaMovement().y), 0));
                return false; // one impact ends the charge
            }
            return true;
        }

        @Nullable @Override public VfxHandle sustained() { return vfx; }
    }

    private static float clamp(float v) { return Float.isNaN(v) ? 0f : Math.max(0f, Math.min(1f, v)); }
}
