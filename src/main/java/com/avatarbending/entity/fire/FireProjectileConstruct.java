package com.avatarbending.entity.fire;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.fire.FireLook;
import com.avatarbending.ability.fire.FireProjectileVfx;
import com.avatarbending.core.fire.FireDamage;
import com.avatarbending.core.sound.Beat;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import com.avatarbending.primitive.HomingMath;
import com.avatarbending.primitive.ProjectileMath;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.FireEntities;
import com.avatarbending.sound.FireCues;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The one reusable travelling fire projectile (ruling R-PROJ): Fire Fists' fireball now; Fireball
 * Barrage and Fire Stream's tracking missiles reuse it later. Canon: fire fists / fire jabs make
 * "miniature fireballs and missiles of flame" (Fire spec, ability 1).
 *
 * <p>It is configured once at spawn with {@link Params} (direction, speed, hit radius, damage,
 * ignite seconds, block-ignite radius and budget, colour ramp, visual power) and then flies
 * server-side, one {@link #constructTick()} per tick:
 * <ol>
 *   <li><b>Swept collision, no tunnelling.</b> Each tick it sweeps the segment from its position
 *       to position + velocity: a block clip ({@code ClipContext.COLLIDER}, fluids ignored) and
 *       an entity sweep over the step's box inflated by the hit radius. The sweep intersects each
 *       candidate's inflated box with the WHOLE segment ({@link ProjectileMath#segmentBoxEntry}),
 *       so a fast projectile cannot jump over a thin target, and {@code Entity.move} (which stops
 *       at walls but reports no entity hit) is deliberately not used. The NEARER of the block and
 *       entity hit resolves ({@link ProjectileMath#entityIsNearer}): walls stop it naturally.</li>
 *   <li><b>Entity hit:</b> fire damage, source {@code FireDamage.source(level, this, owner)}
 *       (direct = this fireball, causing = the owner, so kill credit, aggro and death messages name
 *       the bender), plus ignition of the entity only when that damage landed (a refused hit
 *       does nothing); then it is destroyed. It does NOT ignite blocks.</li>
 *   <li><b>Block hit:</b> ignites the block - the volume seeded at
 *       {@code hit.getBlockPos().relative(hit.getDirection())} (never {@code BlockPos.containing}),
 *       through {@link FireWorldEdit} (vetoable place event, per-position support face, budget) -
 *       then it is destroyed.</li>
 *   <li><b>Expiry:</b> once it has flown exactly {@link Params#range()} blocks - the last step is
 *       shortened to land on it, so a tap and a full charge reach the same distance - or, as a
 *       backstop, after {@code life} ticks, or on reaching an unloaded chunk or the world's height
 *       limit, it fizzles and is destroyed.</li>
 * </ol>
 * Excluded from the entity sweep: the owner (by UUID) and everything the owner is riding or
 * sharing a vehicle with, spectators, dead and non-pickable entities, other constructs, and
 * anything that is not a {@link LivingEntity}. A multi-part creature (the Ender Dragon) is hit
 * through the part in the path and counts as one target.
 *
 * <p><b>Variants of the flight</b> (hooks, all default to Fire Fists' behaviour): {@link #pierces()}
 * (cut through every creature, each hurt once - Fire Blade's disc), {@link #ignitesBlocks()} and
 * {@link #flightSpec()}; a subclass registers its own entity type and launches through
 * {@link #launchAs}.
 *
 * <p><b>Visuals</b> go through the VfxSpec seam only ({@link #vfx()}, R-C): the flight is one
 * anchored sustained effect started on the first tick (ember stream, anchor-trail ribbon, held
 * heat), the impact and the fizzle are one-shot plays; all are sent BEFORE the entity is
 * discarded, while it still has viewers. A viewer who starts tracking mid-flight sees the
 * fireball without its stream (a flight lasts under a second).
 *
 * <p><b>Homing (Fire Stream's tracking missiles, ruling R-PROJ).</b> The step velocity comes from
 * {@link #stepVelocity()}. A fireball launched with {@link #launchHoming} carries a target (its
 * UUID) and a turn rate: every tick {@code stepVelocity} turns the heading toward the target's
 * centre by at most that many degrees ({@link HomingMath#steer}, pure and unit tested), so the
 * missile visibly curves instead of snapping. It gives the lock up - and flies straight on - when
 * the target dies, unloads, or ends up more than {@link #HOMING_MAX_LOCK_DEGREES} off the nose (the
 * missile has overshot it). Nothing else in the sweep changes: the swept collision, the owner
 * immunity, the first-target rule and the block impact all see only the (bent) step vector. A
 * fireball launched with {@link #launch} has no target and flies exactly as before (Fire Fists is
 * unaffected). Homing state (target, turn rate, current heading) is saved with the entity.
 *
 * <p><b>Persistence:</b> {@link Params} are saved with the entity, so a fireball in a chunk that
 * unloads resumes flying on reload; an unreadable save (missing speed) leaves it without params
 * and it simply discards itself.
 */
public class FireProjectileConstruct extends BendingConstruct {

    /** The fireball is spawned this far in front of the eye along the look vector (blocks). */
    public static final double MUZZLE_OFFSET = 0.6;

    /** Largest homing turn rate a launch may ask for, degrees per tick (45 = near-instant). */
    public static final double MAX_TURN_DEGREES_PER_TICK = 45.0;
    /** A homing fireball drops its lock when the target is further than this off its heading. */
    public static final double HOMING_MAX_LOCK_DEGREES = 100.0;

    /**
     * How one fireball flies and hurts.
     *
     * @param direction         heading (normalised on construction; must be finite and non-zero)
     * @param speed             blocks per tick, (0, {@value #MAX_SPEED}]
     * @param range             total distance the fireball flies from where it spawns before it
     *                          fizzles, blocks, (0, {@value #MAX_RANGE}]; the last step is shortened
     *                          to land exactly on it
     * @param hitRadius         added to every side of a target's box when testing a hit
     * @param damage            fire damage dealt on an entity hit
     * @param igniteSeconds     seconds the hit entity burns
     * @param blockIgniteRadius 0 = ignite just the block in front of the hit face, 1 = the 3x3x3
     *                          volume around it (each position still needs real support)
     * @param blockBudget       cap on blocks edited per impact (master spec 5.4)
     * @param ramp              colour ramp: FIRE, or BLUE_FIRE for a Master who opted in
     * @param power             0 to 1 visual strength (size, density, brightness)
     */
    public record Params(Vec3 direction, double speed, double range, float hitRadius, float damage, int igniteSeconds,
                         int blockIgniteRadius, int blockBudget, VfxRamp ramp, float power) {

        public static final double MAX_SPEED = 8.0;
        public static final double MAX_RANGE = 128.0;

        public Params {
            if (direction == null || !Double.isFinite(direction.x) || !Double.isFinite(direction.y)
                    || !Double.isFinite(direction.z) || direction.lengthSqr() < 1e-12) {
                throw new IllegalArgumentException("direction must be finite and non-zero: " + direction);
            }
            direction = direction.normalize();
            if (!(speed > 0.0 && speed <= MAX_SPEED)) throw new IllegalArgumentException("speed " + speed);
            if (!(range > 0.0 && range <= MAX_RANGE)) throw new IllegalArgumentException("range " + range);
            if (!(hitRadius >= 0f && hitRadius <= 4f)) throw new IllegalArgumentException("hitRadius " + hitRadius);
            if (!(damage >= 0f && Float.isFinite(damage))) throw new IllegalArgumentException("damage " + damage);
            if (igniteSeconds < 0 || igniteSeconds > 60) throw new IllegalArgumentException("igniteSeconds " + igniteSeconds);
            if (blockIgniteRadius < 0 || blockIgniteRadius > 2) throw new IllegalArgumentException("blockIgniteRadius " + blockIgniteRadius);
            if (blockBudget < 0 || blockBudget > 125) throw new IllegalArgumentException("blockBudget " + blockBudget);
            if (ramp == null) throw new IllegalArgumentException("ramp");
            power = Float.isNaN(power) ? 0f : Math.max(0f, Math.min(1f, power));
        }
    }

    @Nullable private Params params;
    /** Blocks of range still to fly; starts at {@code params.range()} and shrinks by each step
     *  actually flown. Saved with the entity. */
    private double remaining;
    @Nullable private VfxHandle flight;
    /** Homing: the UUID of the locked target, or null (no homing / lock lost). Saved. */
    @Nullable private UUID homingTarget;
    /** Homing turn limit in radians per tick; 0 = this fireball does not home. Saved. */
    private double turnRadians;
    /** The current heading once homing has bent it; null = still {@code params.direction()}. Saved. */
    @Nullable private Vec3 heading;

    public FireProjectileConstruct(EntityType<? extends FireProjectileConstruct> type, Level level) {
        super(type, level);
    }

    /**
     * Spawns a fireball for {@code owner}. It starts at the eye, {@link #MUZZLE_OFFSET} blocks
     * along {@code params.direction()} - or exactly at the eye if a block is in the way within
     * that offset, so a caster pressed against a wall cannot spawn the fireball on the far side
     * of it. It cannot hit its owner.
     */
    public static FireProjectileConstruct launch(ServerPlayer owner, ResourceLocation abilityId,
                                                  Params params, int lifeTicks) {
        return launchHoming(owner, abilityId, params, lifeTicks, null, 0.0);
    }

    /**
     * {@link #launch}, plus homing: the fireball steers toward {@code target} by at most
     * {@code turnDegreesPerTick} each tick (see the class javadoc). A null target or a turn rate
     * of 0 is a plain straight fireball. Must be in (0, {@link #MAX_TURN_DEGREES_PER_TICK}] when
     * a target is given.
     */
    public static FireProjectileConstruct launchHoming(ServerPlayer owner, ResourceLocation abilityId,
                                                        Params params, int lifeTicks,
                                                        @Nullable LivingEntity target, double turnDegreesPerTick) {
        return launchAs(FireEntities.FIRE_PROJECTILE.get(), owner, abilityId, params, lifeTicks,
                target, turnDegreesPerTick);
    }

    /**
     * {@link #launch} for a subclass entity type (Fire Blade's disc): identical muzzle, wall clip
     * and set-up, only the {@link EntityType} differs.
     */
    protected static <T extends FireProjectileConstruct> T launchAs(EntityType<T> type, ServerPlayer owner,
                                                                    ResourceLocation abilityId, Params params,
                                                                    int lifeTicks) {
        return launchAs(type, owner, abilityId, params, lifeTicks, null, 0.0);
    }

    /**
     * {@link #launchAs} that starts at {@code start} instead of the eye's muzzle (a flat sheet leaves
     * the foot or the waist, not the eye): the start is used unless a block lies between {@code from}
     * (a point inside the caster's body) and it, in which case the projectile starts at {@code from}.
     */
    protected static <T extends FireProjectileConstruct> T launchFrom(EntityType<T> type, ServerPlayer owner,
                                                                      ResourceLocation abilityId, Params params,
                                                                      int lifeTicks, Vec3 from, Vec3 start) {
        return launchAs(type, owner, abilityId, params, lifeTicks, null, 0.0, from, start);
    }

    private static <T extends FireProjectileConstruct> T launchAs(EntityType<T> type, ServerPlayer owner,
                                                                  ResourceLocation abilityId, Params params,
                                                                  int lifeTicks, @Nullable LivingEntity target,
                                                                  double turnDegreesPerTick) {
        Vec3 eye = owner.getEyePosition();
        return launchAs(type, owner, abilityId, params, lifeTicks, target, turnDegreesPerTick,
                eye, eye.add(params.direction().scale(MUZZLE_OFFSET)));
    }

    private static <T extends FireProjectileConstruct> T launchAs(EntityType<T> type, ServerPlayer owner,
                                                                  ResourceLocation abilityId, Params params,
                                                                  int lifeTicks, @Nullable LivingEntity target,
                                                                  double turnDegreesPerTick, Vec3 eye, Vec3 ahead) {
        boolean homing = target != null && turnDegreesPerTick != 0.0;
        if (homing && !(turnDegreesPerTick > 0.0 && turnDegreesPerTick <= MAX_TURN_DEGREES_PER_TICK)) {
            throw new IllegalArgumentException("turnDegreesPerTick " + turnDegreesPerTick);
        }
        ServerLevel level = owner.serverLevel();
        BlockHitResult wall = level.clip(new ClipContext(eye, ahead,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        Vec3 start = wall.getType() == HitResult.Type.MISS ? ahead : eye;
        return BendingConstruct.spawn(level, type, owner, abilityId,
                start, lifeTicks, e -> {
                    FireProjectileConstruct p = e;
                    p.params = params;
                    p.remaining = params.range();
                    if (homing) {
                        p.homingTarget = target.getUUID();
                        p.turnRadians = Math.toRadians(turnDegreesPerTick);
                    }
                    Vec3 d = params.direction();
                    p.setDeltaMovement(d.scale(params.speed()));
                    p.setRot((float) (Mth.atan2(d.x, d.z) * (180.0 / Math.PI)),
                            (float) (Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * (180.0 / Math.PI)));
                });
    }

    @Nullable
    public Params params() { return params; }

    /** The UUID of the creature this fireball is homing on, or null (not homing, or the lock was lost). */
    @Nullable
    public UUID homingTarget() { return homingTarget; }

    /** Homing turn rate in degrees per tick; 0 for a plain fireball. */
    public double turnDegreesPerTick() { return Math.toDegrees(turnRadians); }

    /** The heading homing has bent the flight to, or null while it still flies {@code params.direction()}. */
    @Nullable
    public Vec3 heading() { return heading; }

    /**
     * The vector this fireball travels this tick: its heading times its speed. A homing fireball
     * first turns the heading toward its target (and remembers the new heading); a plain one
     * always flies along {@code params.direction()}. Called exactly once per tick.
     */
    protected Vec3 stepVelocity() {
        Vec3 dir = heading != null ? heading : params.direction();
        if (homingTarget != null && turnRadians > 0.0) {
            dir = steered(dir);
            heading = dir;
        }
        return dir.scale(params.speed());
    }

    /** {@code dir} turned toward the locked target by at most the turn rate, or unchanged (and the
     *  lock cleared) when the target is gone, dead, or too far off the nose. */
    private Vec3 steered(Vec3 dir) {
        Entity locked = level() instanceof ServerLevel server ? server.getEntity(homingTarget) : null;
        if (!(locked instanceof LivingEntity target) || !target.isAlive()) {
            homingTarget = null;
            return dir;
        }
        Vec3 to = target.getBoundingBox().getCenter().subtract(position());
        double[] h = {dir.x, dir.y, dir.z};
        double[] v = {to.x, to.y, to.z};
        if (!HomingMath.keepsLock(HomingMath.angleBetween(h, v), Math.toRadians(HOMING_MAX_LOCK_DEGREES))) {
            homingTarget = null;
            return dir;
        }
        double[] n = HomingMath.steer(h, v, turnRadians);
        return new Vec3(n[0], n[1], n[2]);
    }

    /**
     * Extension point (Fire Blade's disc): true makes this projectile cut THROUGH every creature
     * in its path instead of stopping on the first. Each creature is still hurt at most once
     * (the shared hit tracker), the projectile still stops on a block or at the end of its
     * range, and an entity hit never ignites a block. Default false (Fire Fists' fireball).
     */
    protected boolean pierces() { return false; }

    /**
     * Extension point (flat sheets): how far the swept hit box is grown on each axis around a
     * creature's box (x, y, z). Default: {@code radius} on every side. A wide, low sheet grows
     * wide and shallow.
     */
    protected Vec3 hitInflation(float radius) { return new Vec3(radius, radius, radius); }

    /** Extension point: a landed piercing hit on {@code target} (knockback). Default nothing. */
    protected void onPierced(ServerLevel level, ServerPlayer owner, LivingEntity target) {}

    /**
     * Extension point: whether a block impact ignites blocks. A blade that "slices without
     * destroying" overrides this to false; the impact burst still plays and nothing is edited.
     */
    protected boolean ignitesBlocks() { return true; }

    /**
     * Extension point (Fireball Barrage's darts): true makes this projectile's hit ignore the
     * target's damage-immunity frames, so a rapid volley of small darts each lands its own hit
     * instead of the later ones being swallowed by the first one's 10-tick window (vanilla only
     * lets a hit through during that window if it is stronger than the last). The frames are
     * restored when the hit is refused, so a vetoed or shielded hit changes nothing. Default false
     * (Fire Fists' fireball keeps the vanilla rule).
     */
    protected boolean ignoresHurtFrames() { return false; }

    /**
     * Extension point (VFX engine upgrade): the one-shot burst where the projectile is loosed,
     * played once with the flight effect (a flash and a puff of flame thrown forward). Null for none.
     */
    @Nullable
    protected VfxSpec launchSpec() {
        // A flash and a spark burst only: flame particles carry buoyancy, so a puff of them thrown from a
        // fast ball is left hanging in the air and rises as loose candles (the show's ball never sheds flames).
        float p = Math.max(0f, Math.min(1f, params.power()));
        return VfxSpec.builder()
                .mesh(VfxSpec.Mesh.of(com.avatarbending.primitive.MeshKind.FLASH, position())
                        .radius(0.35f + 0.5f * p).lifetime(4).ramp(params.ramp()))
                .emitter(VfxSpec.Emitter.cone(position(), params.direction(), 40f)
                        .sprite(com.avatarbending.vfx.VfxSprite.SPARK.id())
                        .count(3 + Math.round(4 * p)).speed(0.35f).scale(1f).lifetime(8).ramp(params.ramp()))
                .build();
    }

    /** Extension point: the anchored flight effect started on the first tick. */
    protected VfxSpec flightSpec() {
        return FireProjectileVfx.flight(params.ramp(), params.power());
    }

    /**
     * Extension point (Lightning's bolt, Task 16): the one-shot effect played where this projectile
     * lands (an entity or a block). Defaults to the fireball burst.
     */
    protected VfxSpec impactSpec(Vec3 at) {
        return FireProjectileVfx.impact(at, params.ramp(), params.power());
    }

    /** Extension point (Lightning's bolt, Task 16): the one-shot effect played where this
     *  projectile ran out of range. Defaults to the fireball fizzle. */
    protected VfxSpec fizzleSpec() {
        return FireProjectileVfx.fizzle(position(), params.ramp(), params.power());
    }

    /** Extension point (Lightning's bolt, Task 16): the sound at the impact. Defaults to the ability's own
     *  impact cue, else the generic burn hiss. */
    protected void playImpactSound(ServerLevel level, Vec3 at) {
        FireCues.playBeatOr(level, at, abilityId().toString(), Beat.IMPACT, "fire_projectile.impact");
    }

    @Override
    protected void constructTick() {
        if (params == null || !(level() instanceof ServerLevel level)) {
            discard();
            return;
        }
        if (ProjectileMath.isSpent(remaining)) {
            onExpire(); // flew exactly its range without hitting anything: fizzle where it is
            discard();
            return;
        }
        if (flight == null) {
            flight = vfx().startAnchored(flightSpec());
            VfxSpec launch = launchSpec();
            if (launch != null) vfx().play(launch);
        }

        Vec3 from = position();
        Vec3 step = stepVelocity();
        // The last step is shortened so the total travel is exactly the range (m3), not up to one
        // whole step more.
        double scale = ProjectileMath.stepScale(remaining, step.length());
        if (scale < 1.0) step = step.scale(scale);
        Vec3 to = from.add(step);
        double length = step.length();

        BlockHitResult block = level.clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        double blockT = block.getType() == HitResult.Type.MISS
                ? ProjectileMath.MISS
                : ProjectileMath.blockHitFraction(from.distanceTo(block.getLocation()), length);

        LivingEntity target = null;
        Entity struck = null;
        double entityT = ProjectileMath.MISS;
        float radius = params.hitRadius();
        Vec3 grow = hitInflation(radius);
        AABB motion = new AABB(from, to).inflate(grow.x, grow.y, grow.z);
        boolean pierce = pierces();
        List<PierceHit> through = pierce ? new ArrayList<>() : null;
        for (Entity candidate : level.getEntities(this, motion, this::canHit)) {
            AABB box = candidate.getBoundingBox().inflate(grow.x, grow.y, grow.z);
            double t = ProjectileMath.segmentBoxEntry(from.x, from.y, from.z, to.x, to.y, to.z,
                    box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
            if (pierce) {
                // A piercing projectile collects EVERY creature it passes before a block; it
                // never stops on one (see pierces()).
                if (ProjectileMath.entityIsNearer(t, blockT)) through.add(new PierceHit(t, candidate));
                continue;
            }
            if (t >= 0 && (entityT < 0 || t < entityT)) {
                entityT = t;
                struck = candidate;
                target = (LivingEntity) resolve(candidate);
            }
        }

        if (pierce) hitThrough(level, through);
        if (target != null && ProjectileMath.entityIsNearer(entityT, blockT)) {
            hitEntity(level, target, struck);
        } else if (blockT >= 0) {
            hitBlock(level, block);
        } else if (level.hasChunkAt(BlockPos.containing(to)) && !level.isOutsideBuildHeight(BlockPos.containing(to))) {
            setPos(to);
            remaining -= length;
        } else {
            onExpire(); // would leave the loaded world: fizzle where it is
            discard();
        }
    }

    /** The creature a swept candidate belongs to: itself, or for a multi-part entity's part (the
     *  Ender Dragon's head, body, wings...) the whole creature. */
    private static Entity resolve(Entity candidate) {
        return candidate instanceof PartEntity<?> part ? part.getParent() : candidate;
    }

    /**
     * Whether the sweep may hit {@code candidate}. A {@link PartEntity} (the Ender Dragon is not
     * itself pickable; only its parts are in the entity query) is judged by the creature it
     * belongs to, as vanilla projectiles do (m2b). The owner is never hit, nor is anything the
     * owner is riding or sharing a vehicle with (m2a): the rider's eye sits just above a mount's
     * box, so a slightly downward shot would otherwise ignite the owner's own horse on the first
     * step.
     */
    private boolean canHit(Entity candidate) {
        Entity root = resolve(candidate);
        if (!(root instanceof LivingEntity) || root instanceof BendingConstruct) return false;
        if (!root.isAlive() || root.isSpectator() || isOwner(root) || isHitExempt(root)) return false;
        if (!(candidate instanceof PartEntity<?>) && !candidate.isPickable()) return false;
        return !isOwnersVehicleFamily(root);
    }

    /** Extension point: an entity this projectile passes through as if it were not there (default none). */
    protected boolean isHitExempt(Entity root) { return false; }

    /** True for the owner's root vehicle and everything sharing it (the mount, a boat's other
     *  passengers): vanilla {@code Projectile.canHitEntity} excludes the same set. */
    private boolean isOwnersVehicleFamily(Entity e) {
        ServerPlayer owner = owner();
        return owner != null && (e == owner.getRootVehicle() || owner.isPassengerOfSameVehicle(e));
    }

    private void hitEntity(ServerLevel level, LivingEntity target, Entity struck) {
        ServerPlayer owner = owner();
        // Real fire damage (avatarbending:fire_bending, in minecraft:is_fire), delivered by this
        // fireball (direct) on behalf of the bender (causing). The ignition is gated on the hit
        // LANDING (vanilla SmallFireball parity): a refused hit - PvP off / team friendly fire,
        // spawn invulnerability, a shield, a claim mod cancelling LivingAttackEvent, Fire
        // Resistance, a fire-immune mob - must not set the target alight, because burning damage
        // has no attacker and would sail past every one of those protections.
        if (owner == null) {
            // Owner offline: damage with no causing entity bypasses PvP-off / claim protection, so
            // an ownerless projectile hurts nobody; it still bursts and ends.
            conclude(level, target.getBoundingBox().getCenter());
            return;
        }
        int hurtFrames = target.invulnerableTime;
        boolean ownFrames = ignoresHurtFrames();
        if (ownFrames) target.invulnerableTime = 0; // this projectile's hit is judged on its own (see hook)
        if (damageOnce(target, struck, params.damage(), FireDamage.source(level, this, owner))) {
            target.setSecondsOnFire(params.igniteSeconds());
        } else if (ownFrames) {
            target.invulnerableTime = hurtFrames; // a refused hit leaves the target's protection as it was
        }
        Vec3 at = target.getBoundingBox().getCenter();
        conclude(level, at);
    }

    /** One creature a piercing step passes through, with how far along the step it is reached. */
    private record PierceHit(double t, Entity candidate) {}

    /**
     * The piercing hit: nearest first, each creature hurt at most once over the projectile's whole
     * life (the dedup is {@code damageOnce}'s, so a disc whose big hit radius still overlaps a
     * creature on the next tick does not hurt it again). Same damage source and landed-hit rules
     * as {@link #hitEntity}; the projectile carries on afterwards.
     */
    private void hitThrough(ServerLevel level, List<PierceHit> through) {
        if (through.isEmpty()) return;
        ServerPlayer owner = owner();
        if (owner == null) return; // no attacker, no damage (see hitEntity); the disc flies on
        through.sort(Comparator.comparingDouble(PierceHit::t));
        for (PierceHit pass : through) {
            LivingEntity target = (LivingEntity) resolve(pass.candidate());
            if (damageOnce(target, pass.candidate(), params.damage(), FireDamage.source(level, this, owner))) {
                if (params.igniteSeconds() > 0) target.setSecondsOnFire(params.igniteSeconds());
                onPierced(level, owner, target);
                // A small spark where the blade cuts through, sent while the entity still has viewers.
                vfx().play(pierceSpec(target.getBoundingBox().getCenter()));
            }
        }
    }

    /** Extension point: the effect where a piercing projectile cuts through a creature. */
    protected VfxSpec pierceSpec(Vec3 at) {
        return FireProjectileVfx.impact(at, params.ramp(), params.power() * 0.5f);
    }

    /** Extension point: what a block impact adds besides blocks lit by {@link #ignitesBlocks()}. Default nothing. */
    protected void onBlockHit(ServerLevel level, ServerPlayer owner, BlockHitResult hit) {}

    private void hitBlock(ServerLevel level, BlockHitResult hit) {
        ServerPlayer owner = owner();
        // No owner online means no actor to post the place events with (claim mods and spawn
        // protection need one), so a block impact edits nothing - the burst still plays.
        if (owner != null && ignitesBlocks()) igniteAt(level, owner, hit);
        if (owner != null) onBlockHit(level, owner, hit);
        Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
        conclude(level, hit.getLocation(), blockImpactSpec(hit.getLocation(), normal));
    }

    /**
     * Extension point (VFX engine upgrade): what a block impact adds on top of {@link #impactSpec}
     * - the scorch decal on the struck face and a shockwave in its plane. Defaults to the fireball's.
     */
    protected VfxSpec blockImpactSpec(Vec3 at, Vec3 faceNormal) {
        return FireProjectileVfx.scorch(at, faceNormal, params.ramp(), params.power());
    }

    private void conclude(ServerLevel level, Vec3 at) {
        conclude(level, at, null);
    }

    /** Plays the impact, stops the flight effect and removes the fireball, in that order: the
     *  effects must be sent while the entity still has viewers. */
    private void conclude(ServerLevel level, Vec3 at, @Nullable VfxSpec extra) {
        setPos(at);
        if (flight != null) flight.stop();
        VfxSpec impact = impactSpec(at);
        vfx().play(extra == null ? impact : impact.and(extra));
        playImpactSound(level, at);
        discard();
    }

    /**
     * Extension point (Flame Shield, Task 12): this projectile is swallowed by another bender's
     * shield. It fizzles where it is - the flight effect stops and the fizzle plays, both sent
     * while it still has viewers - and is removed. Deals no damage and ignites nothing.
     */
    public void absorb() {
        if (isRemoved()) return;
        onExpire();
        discard();
    }

    /**
     * A clash destroyed this projectile: the clash burst is the only effect, so the flight effect stops and
     * the body is removed with no fizzle puffs.
     */
    public void discardQuietly() {
        if (isRemoved()) return;
        if (flight != null) flight.stop();
        discard();
    }

    @Override
    protected void onExpire() {
        // Out of range. Also reached for a fireball that lost its params, which has nothing to draw.
        if (params == null) return;
        if (flight != null) flight.stop();
        vfx().play(fizzleSpec());
    }

    /**
     * Sets the impact alight. With a block ignite radius of 1 this scans a full 3x3x3 cube of
     * positions around the seed - {@code BaseFireBlock.canBePlacedAt} (inside
     * {@link FireWorldEdit#ignite}) then filters that cube down to the positions that really
     * have support, so far fewer than 27 ever ignite. Every position goes through
     * {@link FireWorldEdit}: {@code FireWorldEdit.mayEdit} first applies vanilla spawn protection,
     * the world border and Adventure/Spectator mode (Forge's place event does not carry those
     * checks), then Forge's place event with the bending player as actor lets claim mods veto it
     * exactly as they veto flint and steel (master spec 5.4).
     *
     * <p>The seed is derived from the hit face, not the raw hit point: a {@code BlockHitResult}
     * location sits exactly on the surface of the block it hit, so flooring it with
     * {@code BlockPos.containing} lands back inside that same solid block whenever the ray
     * travelled in a positive axis direction (wall on +Z, ceiling on +Y... the C-1 review
     * finding). Stepping off the hit block through the hit face always lands in the air the
     * fireball was flying through.
     */
    private void igniteAt(ServerLevel level, ServerPlayer owner, BlockHitResult hit) {
        BlockPos seed = hit.getBlockPos().relative(hit.getDirection());
        Direction hitFace = hit.getDirection();
        int radius = params.blockIgniteRadius();
        BlockEditBudget budget = new BlockEditBudget(params.blockBudget());

        // The block that was actually hit gets the spec 5.4 world effect even at ignite radius 0 (the
        // scan below is centred on the AIR in front of it): a fireball into an ice wall melts it, into a
        // snow bank clears it, into foliage burns it, into a campfire lights it.
        FireWorldEdit.affect(level, owner, hit.getBlockPos(), hitFace, budget);

        for (BlockPos pos : BlockPos.betweenClosed(seed.offset(-radius, -radius, -radius),
                                                   seed.offset(radius, radius, radius))) {
            // The shared vetoable routine (Plan 1D task F2): air + support check, block-entity
            // and unbendable guard, budget, capture -> set -> place event -> restore on veto.
            // Each position reports the face it actually sits against (M3): the hit face only
            // describes the seed; a scan position one block off the wall rests on the floor.
            BlockPos target = pos.immutable();
            // Spec 5.4 world effects first (ice melts, snow and foliage burn away, a candle or campfire
            // is lit) under the same budget; they need a non-air block, fire needs air, so on any one
            // cell exactly one of the two can apply and ordinary blocks behave exactly as before.
            if (FireWorldEdit.affect(level, owner, target, hitFace, budget)) continue;
            FireWorldEdit.ignite(level, owner, target, supportFace(level, target, hitFace), budget);
        }
    }

    /**
     * The face a fire at {@code pos} is placed against, for the place event's
     * {@code placedAgainst} ({@code pos.relative(face.getOpposite())}): the hit face when the
     * block behind it is real support (always true for the seed itself), otherwise UP when the
     * block below supports it (fire on the ground), otherwise the first direction whose
     * opposite neighbour does. Fire just placed earlier in this same scan is not support.
     * Falls back to the hit face (the position then has no support and {@code canBePlacedAt}
     * rejects it anyway).
     */
    public static Direction supportFace(ServerLevel level, BlockPos pos, Direction hitFace) {
        if (isSupport(level, pos.relative(hitFace.getOpposite()))) return hitFace;
        if (isSupport(level, pos.below())) return Direction.UP;
        for (Direction d : Direction.values()) {
            if (isSupport(level, pos.relative(d.getOpposite()))) return d;
        }
        return hitFace;
    }

    private static boolean isSupport(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && !(state.getBlock() instanceof BaseFireBlock);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (params == null) return;
        tag.putDouble("DirX", params.direction().x);
        tag.putDouble("DirY", params.direction().y);
        tag.putDouble("DirZ", params.direction().z);
        tag.putDouble("Speed", params.speed());
        tag.putDouble("Range", params.range());
        tag.putDouble("Remaining", remaining);
        tag.putFloat("HitRadius", params.hitRadius());
        tag.putFloat("Damage", params.damage());
        tag.putInt("IgniteSeconds", params.igniteSeconds());
        tag.putInt("BlockIgniteRadius", params.blockIgniteRadius());
        tag.putInt("BlockBudget", params.blockBudget());
        tag.putString("Ramp", params.ramp().name());
        tag.putFloat("Power", params.power());
        if (homingTarget != null && turnRadians > 0.0) {
            tag.putUUID("HomingTarget", homingTarget);
            tag.putDouble("TurnRadians", turnRadians);
        }
        if (heading != null) {
            tag.putDouble("HeadX", heading.x);
            tag.putDouble("HeadY", heading.y);
            tag.putDouble("HeadZ", heading.z);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.params = null;
        this.remaining = 0.0;
        this.flight = null; // a reloaded fireball restarts its flight effect on its next tick
        this.homingTarget = null;
        this.turnRadians = 0.0;
        this.heading = null;
        if (!tag.contains("Speed", 99)) return;
        VfxRamp ramp;
        try {
            ramp = VfxRamp.valueOf(tag.getString("Ramp"));
        } catch (IllegalArgumentException e) {
            ramp = VfxRamp.FIRE;
        }
        try {
            this.params = new Params(
                    new Vec3(tag.getDouble("DirX"), tag.getDouble("DirY"), tag.getDouble("DirZ")),
                    tag.getDouble("Speed"), tag.getDouble("Range"), tag.getFloat("HitRadius"), tag.getFloat("Damage"),
                    tag.getInt("IgniteSeconds"), tag.getInt("BlockIgniteRadius"),
                    tag.getInt("BlockBudget"), ramp, tag.getFloat("Power"));
        } catch (IllegalArgumentException e) {
            this.params = null; // corrupt save: the fireball discards itself on its first tick
        }
        readHoming(tag);
        double left = tag.getDouble("Remaining");
        this.remaining = this.params != null && tag.contains("Remaining", 99) && left >= 0.0 && left <= this.params.range()
                ? left : (this.params != null ? this.params.range() : 0.0);
    }

    /** Restores the homing fields; anything out of range is dropped (a plain straight fireball). */
    private void readHoming(CompoundTag tag) {
        if (params == null) return;
        if (tag.hasUUID("HomingTarget") && tag.contains("TurnRadians", 99)) {
            double turn = tag.getDouble("TurnRadians");
            if (turn > 0.0 && turn <= Math.toRadians(MAX_TURN_DEGREES_PER_TICK) + 1e-9) {
                this.homingTarget = tag.getUUID("HomingTarget");
                this.turnRadians = turn;
            }
        }
        if (tag.contains("HeadX", 99) && tag.contains("HeadY", 99) && tag.contains("HeadZ", 99)) {
            double x = tag.getDouble("HeadX"), y = tag.getDouble("HeadY"), z = tag.getDouble("HeadZ");
            Vec3 h = new Vec3(x, y, z);
            if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z) && h.lengthSqr() > 1e-12) {
                this.heading = h.normalize();
            }
        }
    }
}
