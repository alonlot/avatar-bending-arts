package com.avatarbending.entity.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.air.AirForce;
import com.avatarbending.ability.air.AirVfx;
import com.avatarbending.ability.air.Aircupressure;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.air.bending.AirDamage;
import com.avatarbending.core.air.bending.AirLinks;
import com.avatarbending.core.air.bending.ChannelLoop;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.primitive.AirWorldEdit;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.HitTracker;
import com.avatarbending.primitive.ProjectileMath;
import com.avatarbending.registry.AirAbilityEntities;
import com.avatarbending.sound.AirCues;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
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
 * Every travelling air current (Plan 4B Task 5, modelled on ruling R-PROJ's FireProjectileConstruct):
 * Air Blast's packets, the kick and the heavy pulse, Aircupressure's bullets, Air Ball, Air Swipe's
 * crescent, Air Blades, Concussive Wake. Configured once by {@link Params}, then flown server-side:
 * <ol>
 *   <li><b>Swept, no tunnelling</b> - a block clip and an entity sweep over the WHOLE step,
 *       {@link ProjectileMath#segmentBoxEntry}; candidate boxes are inflated by hit radius plus the
 *       current's half width/height, so a crescent or a body-shaped wake is wide. Approximation: the
 *       width is applied on both horizontal axes, not rotated to the heading.</li>
 *   <li><b>Living targets</b> - air damage ({@link AirDamage}, causing = the bender) and a push along
 *       the heading through {@link AirForce#push} (temple hooks, knockback resistance, encounters); a
 *       refused hit (PvP off, shield, claim) neither knocks back nor staggers. Non-piercing currents
 *       are spent by the first; piercing ones strike each once.</li>
 *   <li><b>Loose things</b> - items, vanilla projectiles, falling blocks are pushed. A DEFLECTING
 *       current (the crescent) sends projectiles along its heading as the bender's, and, per drift
 *       E21 via {@link AirForce#redirectAlong}: another bender's air current is turned, a fireball is
 *       swallowed ({@code absorb}); every other element's construct is left alone.</li>
 *   <li><b>Blocks</b> - a cutting current removes {@code air_cuttable} blocks and flies on (budget);
 *       a shearing one shears plants it meets; otherwise the block stops it: the temple hook
 *       ({@link AirLinks#templeBlock}), then gust edits (extinguish / snow) at the hit, all through
 *       {@link AirWorldEdit} (mobGriefing, claims, spawn protection, caps).</li>
 *   <li><b>Path effects</b> - shearing and gusting currents also act on non-colliding plants, fires
 *       and snow layers they pass through, up to (never beyond) the block that stops them:
 *       volumetric samples of the swept path.</li>
 *   <li><b>Range</b> - exactly {@link Params#range()} (last step shortened), then a fizzle.</li>
 * </ol>
 * Visuals via the VfxSpec seam only ({@link AirVfx#flight}: a swirling packet of wind with streak
 * trails, re-aimed on a redirect); all effects are sent before {@code discard()}.
 */
public class AirProjectileConstruct extends BendingConstruct {

    /** The silhouettes of a travelling current: each has its own look ({@link AirVfx#flight}). SWEEP is the air kick's
     *  packet: a ground-hugging gust at ankle height that rakes up a tan dust trail. */
    public enum Shape { PACKET, BULLET, BALL, CRESCENT, BLADE, WAKE, SWEEP }

    public record Params(Vec3 direction, double speed, double range, float hitRadius, float halfWidth,
                         float halfHeight, float damage, float knockback, float lift, boolean pierce,
                         int editBudget, boolean cuts, boolean shears, boolean gusts, boolean deflects,
                         int offBalanceTicks, AirLinks.Hit hit, Shape shape, float power) {
        public static final double MAX_SPEED = 6.0;
        public static final double MAX_RANGE = 64.0;

        public Params {
            if (direction == null || !Double.isFinite(direction.x) || !Double.isFinite(direction.y)
                    || !Double.isFinite(direction.z) || direction.lengthSqr() < 1e-12) {
                throw new IllegalArgumentException("direction must be finite and non-zero: " + direction);
            }
            direction = direction.normalize();
            if (!(speed > 0 && speed <= MAX_SPEED)) throw new IllegalArgumentException("speed " + speed);
            if (!(range > 0 && range <= MAX_RANGE)) throw new IllegalArgumentException("range " + range);
            if (!(hitRadius >= 0 && hitRadius <= 4)) throw new IllegalArgumentException("hitRadius " + hitRadius);
            if (!(halfWidth >= 0 && halfWidth <= 4) || !(halfHeight >= 0 && halfHeight <= 4)) {
                throw new IllegalArgumentException("size " + halfWidth + "x" + halfHeight);
            }
            if (!(damage >= 0 && Float.isFinite(damage))) throw new IllegalArgumentException("damage " + damage);
            if (!(knockback >= 0 && knockback <= 6) || !(Math.abs(lift) <= 3)) throw new IllegalArgumentException("push");
            if (editBudget < 0 || editBudget > AirWorldEdit.MAX_EDITS_PER_CAST) {
                throw new IllegalArgumentException("editBudget " + editBudget);
            }
            if (offBalanceTicks < 0 || offBalanceTicks > 200) throw new IllegalArgumentException("offBalanceTicks");
            if (hit == null || shape == null) throw new IllegalArgumentException("hit/shape");
            power = Float.isNaN(power) ? 0f : Math.max(0f, Math.min(1f, power));
        }

        public Params withDirection(Vec3 d) {
            return new Params(d, speed, range, hitRadius, halfWidth, halfHeight, damage, knockback, lift, pierce,
                    editBudget, cuts, shears, gusts, deflects, offBalanceTicks, hit, shape, power);
        }

        public static Builder builder(Vec3 direction) { return new Builder(direction); }

        /** Defaults: a small knockback packet - speed 1.5, range 16, radius 0.25, 0.2x0.2, no damage, GUST. */
        public static final class Builder {
            private final Vec3 direction;
            private double speed = 1.5, range = 16;
            private float hitRadius = 0.25f, halfWidth = 0.2f, halfHeight = 0.2f, damage = 0f, knockback = 0.6f,
                    lift = 0.15f, power = 0f;
            private boolean pierce, cuts, shears, gusts, deflects;
            private int editBudget, offBalanceTicks;
            private AirLinks.Hit hit = AirLinks.Hit.GUST;
            private Shape shape = Shape.PACKET;

            private Builder(Vec3 direction) { this.direction = direction; }

            public Builder speed(double v) { speed = v; return this; }
            public Builder range(double v) { range = v; return this; }
            public Builder hitRadius(float v) { hitRadius = v; return this; }
            public Builder size(float halfW, float halfH) { halfWidth = halfW; halfHeight = halfH; return this; }
            public Builder damage(float v) { damage = v; return this; }
            public Builder knockback(float strength, float up) { knockback = strength; lift = up; return this; }
            public Builder pierce(boolean v) { pierce = v; return this; }
            public Builder editBudget(int v) { editBudget = v; return this; }
            public Builder cuts(boolean v) { cuts = v; return this; }
            public Builder shears(boolean v) { shears = v; return this; }
            public Builder gusts(boolean v) { gusts = v; return this; }
            public Builder deflects(boolean v) { deflects = v; return this; }
            public Builder offBalance(int ticks) { offBalanceTicks = ticks; return this; }
            public Builder hit(AirLinks.Hit v) { hit = v; return this; }
            public Builder shape(Shape v) { shape = v; return this; }
            public Builder power(float v) { power = v; return this; }

            public Params build() {
                return new Params(direction, speed, range, hitRadius, halfWidth, halfHeight, damage, knockback, lift,
                        pierce, editBudget, cuts, shears, gusts, deflects, offBalanceTicks, hit, shape, power);
            }
        }
    }

    private static final int LIFE_MARGIN = 5;
    /** The look the client body renderer needs (shape, power, half-width); the rest stays on the server. */
    private static final EntityDataAccessor<Byte> DATA_SHAPE =
            SynchedEntityData.defineId(AirProjectileConstruct.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> DATA_POWER =
            SynchedEntityData.defineId(AirProjectileConstruct.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HALF_WIDTH =
            SynchedEntityData.defineId(AirProjectileConstruct.class, EntityDataSerializers.FLOAT);

    @Nullable private Params params;
    private double remaining;
    @Nullable private VfxHandle flight;
    @Nullable private UUID carried;
    /** Whether the carried thing floated on its own before the ball took it (restored on release). */
    private boolean carriedNoGravity;
    /** How far the sphere has flown with its load, and for how long it has hovered once it stopped (levitation). */
    private double carryRun;
    private int hover;
    /** Persistent-data key on a carried thing: the gravity it had before any sphere took it (review M6). */
    public static final String CARRY_KEY = "avatarbending.air_carry_nogravity";
    /** Whether the caster paid chi for this current (review M3): a catch refunds only what was paid. */
    private boolean paidChi = true;
    /** The flight LOOP cue ({@link AirLinks#flightLoopCue}), its re-play period, and the ticks flown. */
    @Nullable private String loopCue;
    private int loopPeriod;
    private int flown;
    private final HitTracker pushed = new HitTracker();
    private BlockEditBudget edits = new BlockEditBudget(0);
    /** The lava a full-hold crescent may cool on its way (Breath of Wind's cap; the show's sweep that parts a lava wave). */
    private BlockEditBudget lava = new BlockEditBudget(0);

    public AirProjectileConstruct(EntityType<? extends AirProjectileConstruct> type, Level level) {
        super(type, level);
    }

    /**
     * Launches a current from {@code origin} (the fist, foot or mouth); from the eye if a block lies
     * between the eye and the origin, so nothing is cast through a wall the bender is pressed against.
     */
    public static AirProjectileConstruct launch(ServerPlayer owner, ResourceLocation abilityId, Vec3 origin, Params params) {
        ServerLevel level = owner.serverLevel();
        Vec3 eye = owner.getEyePosition();
        BlockHitResult wall = level.clip(new ClipContext(eye, origin, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        Vec3 start = wall.getType() == HitResult.Type.MISS ? origin : eye;
        int life = ProjectileMath.lifeTicksFor(params.range(), params.speed(), LIFE_MARGIN);
        boolean paid = paysChi(owner);
        AirProjectileConstruct current = BendingConstruct.spawn(level, AirAbilityEntities.AIR_PROJECTILE.get(), owner, abilityId, start, life, e -> {
            e.params = params;
            e.paidChi = paid;
            e.remaining = params.range();
            e.edits = AirWorldEdit.budget(params.editBudget());
            if (params.shape() == Shape.CRESCENT && params.power() >= LAVA_CHARGE) {
                e.lava = AirWorldEdit.budget(com.avatarbending.ability.air.BreathOfWind.LAVA_BUDGET);
            }
            e.syncLook();
            e.face(params.direction());
        });
        com.avatarbending.ability.air.AirClash.register(level, current);
        return current;
    }

    /** Creative and Avatar State casters spend no chi, so what they throw carries none (review M3). */
    private static boolean paysChi(ServerPlayer owner) {
        return !owner.getAbilities().instabuild
                && !BenderData.of(owner).resolve().map(d -> d.state().avatar().inAvatarState()).orElse(false);
    }

    @Nullable public Params params() { return params; }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_SHAPE, (byte) Shape.PACKET.ordinal());
        entityData.define(DATA_POWER, 0f);
        entityData.define(DATA_HALF_WIDTH, 0f);
    }

    private void syncLook() {
        if (params == null) return;
        entityData.set(DATA_SHAPE, (byte) params.shape().ordinal());
        entityData.set(DATA_POWER, params.power());
        entityData.set(DATA_HALF_WIDTH, params.halfWidth());
    }

    /** Client and server: the current's silhouette, for its body renderer. */
    public Shape lookShape() {
        int i = entityData.get(DATA_SHAPE);
        Shape[] all = Shape.values();
        return i >= 0 && i < all.length ? all[i] : Shape.PACKET;
    }

    /** Client and server: the current's power 0..1, for its body renderer. */
    public float lookPower() { return entityData.get(DATA_POWER); }

    /** Client and server: the current's half-width in blocks, for its body renderer. */
    public float lookHalfWidth() { return entityData.get(DATA_HALF_WIDTH); }

    /** The trailing wisps and streaks are drawn up to a few blocks behind the body: do not cull them with it. */
    @Override
    public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(3.0); }

    /**
     * Air Ball's levitation: {@code entity} rides inside this current until it ends. It floats while
     * carried (no gravity between the ball's steps) and is synced to clients every tick, so a carried
     * pie or creature is seen riding the sphere, not stuttering after it.
     */
    public void carry(Entity entity) { tryCarry(entity); }

    /**
     * {@link #carry} that refuses a thing another sphere already carries (review M6: two spheres would
     * record each other's no-gravity and leave it floating forever). The thing's own gravity is kept in
     * its persistent data until a sphere lets it go. @return whether this sphere took it.
     */
    public boolean tryCarry(Entity entity) {
        if (carried != null || entity.getPersistentData().contains(CARRY_KEY)) return false;
        this.carried = entity.getUUID();
        this.carriedNoGravity = entity.isNoGravity();
        entity.getPersistentData().putBoolean(CARRY_KEY, carriedNoGravity);
        entity.setNoGravity(true);
        if (params != null) { // fly a short way, then hold the load up in the sphere (AirBall.HOVER_TICKS)
            life = Math.max(life, ProjectileMath.lifeTicksFor(com.avatarbending.ability.air.AirBall.CARRY_RUN, params.speed(), LIFE_MARGIN)
                    + com.avatarbending.ability.air.AirBall.HOVER_TICKS);
        }
        moveCarried();
        return true;
    }

    /** Whether the caster paid chi for this current: only then may a catch refund it (review M3). */
    public boolean paidChi() { return paidChi; }

    /** The thing riding this current (Air Ball's levitation), if it is still in the level. */
    @Nullable public Entity carriedEntity() {
        return carried != null && level() instanceof ServerLevel l ? l.getEntity(carried) : null;
    }

    /**
     * Sends this current a new way, on behalf of {@code newOwner} when given (swipe, shield, returning
     * wind). Its range and life restart; the flight effect is re-aimed.
     */
    public void redirect(Vec3 direction, @Nullable ServerPlayer newOwner) {
        if (params == null || !(direction.lengthSqr() >= 1e-12) || !Double.isFinite(direction.lengthSqr())) return;
        params = params.withDirection(direction);
        remaining = params.range();
        int life = ProjectileMath.lifeTicksFor(params.range(), params.speed(), LIFE_MARGIN);
        if (newOwner != null) {
            paidChi = false; // now someone else's: it carries no chi to refund
            ResourceLocation id = abilityId() != null ? abilityId() : new ResourceLocation(AvatarBending.MODID, "air_blast");
            configure(newOwner, id, life);
        } else {
            this.life = life;
        }
        face(params.direction());
        if (flight != null && !flight.isStopped()) flight.update(flightSpec());
    }

    /**
     * Aircupressure's catch: the current is taken out of the air by a palm - its flight effect stops,
     * anything it carried is let go, and it is removed without a fizzle (the catcher plays its own look).
     */
    public void swallow() {
        if (isRemoved()) return;
        releaseCarried();
        if (flight != null) flight.stop();
        discard();
    }

    private void face(Vec3 d) {
        setDeltaMovement(d.scale(params.speed()));
        setRot((float) (Mth.atan2(d.x, d.z) * (180.0 / Math.PI)),
                (float) (Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * (180.0 / Math.PI)));
    }

    private com.avatarbending.ability.VfxSpec flightSpec() {
        if (params.shape() == Shape.CRESCENT) {
            return AirVfx.swipeFlight(params.halfWidth(), params.direction(), params.power()); // the crescent blade itself
        }
        if (params.shape() == Shape.BLADE) {
            return AirVfx.bladeFlight(params.halfWidth(), params.direction(), params.power()); // a thin razor crescent
        }
        if (params.shape() == Shape.BULLET) {
            return AirVfx.acuFlight(params.direction(), params.power()); // a thin fast bullet, a tight streak
        }
        return AirVfx.flight(params.shape(), params.power(), params.halfWidth(), params.direction());
    }

    @Override
    protected void constructTick() {
        if (params == null || !(level() instanceof ServerLevel level)) {
            discard();
            return;
        }
        if (ProjectileMath.isSpent(remaining)) {
            onExpire();
            discard();
            return;
        }
        if (flight == null) flight = vfx().startAnchored(flightSpec());
        humInFlight(level);
        if (carried != null && carryRun >= com.avatarbending.ability.air.AirBall.CARRY_RUN && carriedEntity() != null) {
            hoverTick();
            return;
        }
        ServerPlayer owner = owner();

        Vec3 from = position();
        Vec3 step = params.direction().scale(params.speed());
        double scale = ProjectileMath.stepScale(remaining, step.length());
        if (scale < 1.0) step = step.scale(scale);
        Vec3 to = from.add(step);
        double length = step.length();

        BlockHitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        double blockT = block.getType() == HitResult.Type.MISS ? ProjectileMath.MISS
                : ProjectileMath.blockHitFraction(from.distanceTo(block.getLocation()), length);

        // Path effects up to the block in the way, never through it.
        if (owner != null && (params.shears() || params.gusts())) {
            sweepPath(level, owner, from, blockT >= 0 ? from.add(step.scale(blockT)) : to);
        }

        for (Touch t : sweepEntities(level, from, to)) {
            if (blockT >= 0 && t.t() > blockT) break; // behind the wall
            if (t.living() != null) {
                strike(level, owner, t.living(), t.struck());
                if (!params.pierce()) {
                    conclude(level, t.living().getBoundingBox().getCenter());
                    return;
                }
            } else {
                pushLoose(owner, t.struck());
            }
        }

        if (blockT >= 0) {
            if (owner != null && passThrough(level, owner, block)) {
                advance(from.add(step.scale(blockT)), length * blockT);
                return;
            }
            hitBlock(level, owner, block);
            return;
        }
        BlockPos toPos = BlockPos.containing(to);
        if (level.hasChunkAt(toPos) && !level.isOutsideBuildHeight(toPos)) {
            advance(to, length);
        } else {
            onExpire();
            discard();
        }
    }

    private record Touch(double t, Entity struck, @Nullable LivingEntity living) {}

    private List<Touch> sweepEntities(ServerLevel level, Vec3 from, Vec3 to) {
        double rx = params.hitRadius() + params.halfWidth();
        double ry = params.hitRadius() + params.halfHeight();
        AABB motion = new AABB(from, to).inflate(rx, ry, rx);
        List<Touch> out = new ArrayList<>();
        for (Entity candidate : level.getEntities(this, motion, this::canTouch)) {
            AABB box = candidate.getBoundingBox().inflate(rx, ry, rx);
            double t = ProjectileMath.segmentBoxEntry(from.x, from.y, from.z, to.x, to.y, to.z,
                    box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
            if (t < 0) continue;
            Entity root = candidate instanceof PartEntity<?> part ? part.getParent() : candidate;
            out.add(new Touch(t, candidate, root instanceof LivingEntity l ? l : null));
        }
        out.sort(Comparator.comparingDouble(Touch::t));
        return out;
    }

    /**
     * Never the owner, the owner's vehicle family, the carried thing, the dead or spectators. Other
     * constructs only for a deflecting current, and only the travelling ones it may turn (drift E21).
     */
    private boolean canTouch(Entity candidate) {
        Entity root = candidate instanceof PartEntity<?> part ? part.getParent() : candidate;
        if (!root.isAlive() || root.isSpectator() || isOwner(root)) return false;
        if (root instanceof BendingConstruct) {
            if (splitsRocks() && isThrownRock(root)) return true; // the show's beat: a crescent splits a thrown boulder
            // A shot in flight is a clash body: the clash registry settles it by strength (swipe fan vs fire shot).
            if (root instanceof BendingConstruct other && com.avatarbending.ability.air.AirClash.leavesToClash(other)) return false;
            return params.deflects() && (root instanceof AirProjectileConstruct || AirForce.absorbable(root));
        }
        if (carried != null && carried.equals(root.getUUID())) return false;
        if (root instanceof LivingEntity) {
            if (!(candidate instanceof PartEntity<?>) && !candidate.isPickable()) return false;
            ServerPlayer owner = owner();
            if (owner == null) return !(root instanceof Player); // an ownerless current never touches a player (m1)
            return (root != owner.getRootVehicle() && !owner.isPassengerOfSameVehicle(root));
        }
        return true; // items, projectiles, falling blocks: pushed, never struck
    }

    private void strike(ServerLevel level, @Nullable ServerPlayer owner, LivingEntity target, Entity struck) {
        if (!pushed.tryHit(target.getUUID())) return;
        // Every bullet of a burst lands (Tagah): its damage type bypasses the hurt cooldown (review M2).
        DamageSource source = params.shape() == Shape.BULLET ? AirDamage.bulletSource(level, this, owner)
                : AirDamage.source(level, this, owner);
        if (params.damage() > 0f && !damageOnce(target, struck, params.damage(), source)) {
            return; // a refused hit neither knocks back nor staggers
        }
        AirForce.push(owner, target, AirForce.along(params.direction(), params.knockback(), params.lift()), params.hit());
        if (params.offBalanceTicks() > 0) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, params.offBalanceTicks(), 1, false, false));
        }
        if (params.shape() == Shape.BULLET) Aircupressure.pressurePoint(target, level.getGameTime()); // Tagah's pressure points
    }

    /** CONSTANT: the charge at which a swipe's crescent cools the lava it crosses (a full hold). */
    static final float LAVA_CHARGE = 0.9f;

    /** The blade and the crescent cut a boulder in the air (the show: Aang's crescent meets a thrown rock). */
    private boolean splitsRocks() {
        return params.shape() == Shape.BLADE || params.shape() == Shape.CRESCENT;
    }

    /** A rock in flight: thrown or falling, not a held slab, a shield, a hand or a platform. */
    private static boolean isThrownRock(Entity e) {
        return e instanceof com.avatarbending.entity.earth.EarthBlockConstruct rock && !rock.isHand() && !rock.isChunk()
                && (rock.mode() == com.avatarbending.entity.earth.EarthBlockConstruct.Mode.FLY
                || rock.mode() == com.avatarbending.entity.earth.EarthBlockConstruct.Mode.FALL)
                && !rock.heldUnreleased();
    }

    /**
     * The rock is cut into 2-4 thrown slabs that fly apart (the earth lane's chunk debris) with a small flat dust puff, and
     * deleted (never dropped); the crescent flies on.
     */
    private void splitRock(com.avatarbending.entity.earth.EarthBlockConstruct rock) {
        vfx().play(AirVfx.rockSplit(rock.getBoundingBox().getCenter(), params.direction()));
        rock.splitAcross(params.direction());
    }

    private void pushLoose(@Nullable ServerPlayer owner, Entity e) {
        if (!pushed.tryHit(e.getUUID())) return;
        if (splitsRocks() && isThrownRock(e)) {
            splitRock((com.avatarbending.entity.earth.EarthBlockConstruct) e);
            return;
        }
        if (params.deflects() && (e instanceof Projectile || e instanceof BendingConstruct)) {
            AirForce.redirectAlong(owner, e, params.direction());
            return;
        }
        AirForce.push(owner, e, AirForce.along(params.direction(), params.knockback() * 0.8, params.lift()), params.hit());
    }

    /** Cut (or shear) the block in the way and keep flying; a wide blade also cuts its neighbours. */
    private boolean passThrough(ServerLevel level, ServerPlayer owner, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        Direction face = hit.getDirection();
        boolean opened = (params.cuts() && cutAndChip(level, owner, pos, face, true))
                || (params.shears() && cutAndChip(level, owner, pos, face, false));
        if (opened && params.cuts() && params.halfWidth() >= 1f) {
            Vec3 side = new Vec3(-params.direction().z, 0, params.direction().x);
            if (side.lengthSqr() > 1e-6) {
                side = side.normalize();
                int reach = Math.round(params.halfWidth());
                for (int k = 1; k <= reach; k++) {
                    // Whole-block offsets from the cut block's centre: volumetric, not a ray seed.
                    cutAndChip(level, owner, BlockPos.containing(Vec3.atCenterOf(pos).add(side.scale(k))), face, true);
                    cutAndChip(level, owner, BlockPos.containing(Vec3.atCenterOf(pos).subtract(side.scale(k))), face, true);
                }
            }
        }
        return opened;
    }

    /**
     * One cut ({@code cut}) or shear of the block in the way, through {@link AirWorldEdit}; when it
     * goes, a cutting current shows the cut: its slash ({@link AirVfx#bladeCut}) and the block's own
     * chips (wood chips, leaf bits) flung along the heading.
     */
    private boolean cutAndChip(ServerLevel level, ServerPlayer owner, BlockPos pos, Direction face, boolean cut) {
        BlockState state = level.getBlockState(pos);
        boolean done = cut ? AirWorldEdit.cut(level, owner, pos, face, edits) : AirWorldEdit.shear(level, owner, pos, face, edits);
        if (done && params.cuts()) {
            Vec3 at = Vec3.atCenterOf(pos);
            Vec3 d = params.direction();
            vfx().play(AirVfx.bladeCut(at, d));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z, 12,
                    0.3 + Math.abs(d.x) * 0.2, 0.3, 0.3 + Math.abs(d.z) * 0.2, 0.15);
        }
        return done;
    }

    private void hitBlock(ServerLevel level, @Nullable ServerPlayer owner, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        Direction face = hit.getDirection();
        if (owner != null) {
            AirLinks.templeBlock(level, pos, owner, params.power(), params.hit(), params.direction());
            if (params.gusts()) {
                AirWorldEdit.extinguish(level, owner, pos, face, edits);                // a campfire / candle hit
                AirWorldEdit.extinguish(level, owner, pos.relative(face), face, edits); // fire on the face (hit-face seed)
                AirWorldEdit.scatterSnow(level, owner, pos.relative(face), face, edits);
            }
        }
        conclude(level, hit.getLocation());
    }

    /** Volumetric samples of the swept path (every half block, across the width and height). */
    private void sweepPath(ServerLevel level, ServerPlayer owner, Vec3 from, Vec3 to) {
        if (edits.exhausted() && lava.exhausted()) return;
        Vec3 d = to.subtract(from);
        int samples = Math.max(1, (int) Math.ceil(d.length() / 0.5));
        Vec3 side = new Vec3(-params.direction().z, 0, params.direction().x);
        side = side.lengthSqr() < 1e-6 ? Vec3.ZERO : side.normalize();
        int across = (int) Math.floor(params.halfWidth());
        int up = (int) Math.floor(params.halfHeight());
        for (int i = 1; i <= samples && !(edits.exhausted() && lava.exhausted()); i++) {
            Vec3 p = from.add(d.scale(i / (double) samples));
            for (int k = -across; k <= across; k++) {
                for (int j = -up; j <= up; j++) {
                    BlockPos pos = BlockPos.containing(p.add(side.scale(k)).add(0, j, 0)); // path sample, not a ray seed
                    if (!lava.exhausted() && AirWorldEdit.coolLava(level, owner, pos, Direction.UP, lava)) {
                        vfx().play(AirVfx.lavaCooled(Vec3.atCenterOf(pos), params.direction()));
                    }
                    if (edits.exhausted()) continue;
                    if (params.shears()) AirWorldEdit.shear(level, owner, pos, Direction.UP, edits);
                    if (params.gusts()) {
                        AirWorldEdit.extinguish(level, owner, pos, Direction.UP, edits);
                        AirWorldEdit.scatterSnow(level, owner, pos, Direction.UP, edits);
                    }
                }
            }
        }
    }

    /** The levitation holds its load in place and lifts it a little, for {@code AirBall.HOVER_TICKS}, then lets go. */
    private void hoverTick() {
        hover++;
        if (hover > com.avatarbending.ability.air.AirBall.HOVER_TICKS) {
            onExpire();
            discard();
            return;
        }
        double rise = hover <= com.avatarbending.ability.air.AirBall.HOVER_RISE_TICKS
                ? com.avatarbending.ability.air.AirBall.HOVER_LIFT / com.avatarbending.ability.air.AirBall.HOVER_RISE_TICKS : 0;
        setPos(getX(), getY() + rise, getZ());
        setDeltaMovement(Vec3.ZERO);
        moveCarried();
    }

    private void advance(Vec3 to, double travelled) {
        setPos(to);
        remaining -= travelled;
        if (carried != null) carryRun += travelled;
        moveCarried();
    }

    /**
     * The flight LOOP cue (Air Ball's hum), attached to this current so it moves with it and the
     * client ends it when the current is removed; re-played every {@link ChannelLoop#period} ticks
     * because a server-sent sound cannot loop. Currents with no loop row of their own are silent here.
     */
    private void humInFlight(ServerLevel level) {
        if (flown == 0) {
            ResourceLocation id = abilityId();
            loopCue = id == null ? null : AirLinks.flightLoopCue(id.toString()).orElse(null);
            loopPeriod = loopCue == null ? 0 : ChannelLoop.period(loopCue);
            if (loopCue != null) AirCues.playAttached(level, this, loopCue, SoundSource.PLAYERS);
        } else if (loopCue != null && ChannelLoop.reEmitDue(flown, loopPeriod)) {
            AirCues.playAttached(level, this, loopCue, SoundSource.PLAYERS);
        }
        flown++;
    }

    private void moveCarried() {
        Entity e = carriedEntity();
        if (e == null) return;
        e.setPos(getX(), getY() - e.getBbHeight() * 0.5, getZ());
        e.setDeltaMovement(Vec3.ZERO);
        e.resetFallDistance();
        e.hasImpulse = true; // position sent this tick even for slow-tracked items
        e.hurtMarked = true;
    }

    private void releaseCarried() {
        Entity e = carriedEntity();
        if (e != null) {
            e.setNoGravity(carriedNoGravity);
            e.getPersistentData().remove(CARRY_KEY);
            if (params != null) {
                e.setDeltaMovement(params.direction().scale(params.speed() * 0.4));
                e.hasImpulse = true;
                e.hurtMarked = true;
            }
        }
        carried = null;
    }

    /** A sphere that is killed or removed for good lets go of its load; a chunk unload saves it still carrying (review M6). */
    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && !reason.shouldSave()) releaseCarried();
        super.remove(reason);
    }

    /** Impact effects, stop the flight effect, release the carried thing, remove - effects first. */
    private void conclude(ServerLevel level, Vec3 at) {
        setPos(at);
        releaseCarried();
        if (flight != null) flight.stop();
        // Burst on the near face, not inside the struck body (where the model hides it).
        Vec3 face = at.subtract(params.direction().scale(0.5));
        vfx().play(params.shape() == Shape.BULLET ? AirVfx.acuImpact(face, params.direction()) // a small burst at the point
                : params.shape() == Shape.BLADE ? AirVfx.bladeImpact(face, params.direction(), params.power()) // a sharp cut
                : AirVfx.impact(face, params.power(), params.direction()));
        ResourceLocation id = abilityId();
        if (id != null) {
            String ability = id.toString();
            AirLinks.playCue(level, at, ability, AirLinks.familyOf(ability), AirLinks.Phase.IMPACT);
        }
        discard();
    }

    @Override
    protected void onExpire() {
        if (params == null) return;
        releaseCarried();
        if (flight != null) flight.stop();
        vfx().play(AirVfx.fizzle(position()));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (params == null) return;
        Vec3 d = params.direction();
        tag.putDouble("DirX", d.x); tag.putDouble("DirY", d.y); tag.putDouble("DirZ", d.z);
        tag.putDouble("Speed", params.speed()); tag.putDouble("Range", params.range()); tag.putDouble("Remaining", remaining);
        tag.putFloat("HitRadius", params.hitRadius()); tag.putFloat("HalfWidth", params.halfWidth()); tag.putFloat("HalfHeight", params.halfHeight());
        tag.putFloat("Damage", params.damage()); tag.putFloat("Knockback", params.knockback()); tag.putFloat("Lift", params.lift());
        tag.putBoolean("Pierce", params.pierce()); tag.putInt("EditBudget", params.editBudget());
        tag.putBoolean("Cuts", params.cuts()); tag.putBoolean("Shears", params.shears()); tag.putBoolean("Gusts", params.gusts());
        tag.putBoolean("Deflects", params.deflects()); tag.putInt("OffBalance", params.offBalanceTicks());
        tag.putString("Hit", params.hit().name()); tag.putString("Shape", params.shape().name()); tag.putFloat("Power", params.power());
        tag.putInt("EditsSpent", edits.spent()); // a chunk reload must not refill the budget (m7)
        if (carried != null) {
            tag.putUUID("Carried", carried); tag.putBoolean("CarriedNoGravity", carriedNoGravity);
            tag.putDouble("CarryRun", carryRun); tag.putInt("Hover", hover);
        }
        tag.putBoolean("PaidChi", paidChi);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        params = null;
        flight = null;
        carried = null;
        paidChi = !tag.contains("PaidChi") || tag.getBoolean("PaidChi");
        if (!tag.contains("Speed", 99)) return;
        try {
            params = new Params(new Vec3(tag.getDouble("DirX"), tag.getDouble("DirY"), tag.getDouble("DirZ")),
                    tag.getDouble("Speed"), tag.getDouble("Range"), tag.getFloat("HitRadius"), tag.getFloat("HalfWidth"),
                    tag.getFloat("HalfHeight"), tag.getFloat("Damage"), tag.getFloat("Knockback"), tag.getFloat("Lift"),
                    tag.getBoolean("Pierce"), tag.getInt("EditBudget"), tag.getBoolean("Cuts"), tag.getBoolean("Shears"),
                    tag.getBoolean("Gusts"), tag.getBoolean("Deflects"), tag.getInt("OffBalance"),
                    AirLinks.Hit.valueOf(tag.getString("Hit")), Shape.valueOf(tag.getString("Shape")), tag.getFloat("Power"));
        } catch (IllegalArgumentException e) {
            params = null; // corrupt save: discards itself on its first tick
            return;
        }
        double left = tag.getDouble("Remaining");
        remaining = left > 0 && left <= params.range() ? left : params.range();
        if (tag.hasUUID("Carried")) { // a reloaded levitation still lets go of its load (and its gravity)
            carried = tag.getUUID("Carried");
            carriedNoGravity = tag.getBoolean("CarriedNoGravity");
            carryRun = tag.getDouble("CarryRun");
            hover = tag.getInt("Hover");
        }
        syncLook();
        edits = AirWorldEdit.budget(params.editBudget());
        for (int i = Math.min(tag.getInt("EditsSpent"), params.editBudget()); i > 0; i--) edits.take();
    }
}
