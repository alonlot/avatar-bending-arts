package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.ability.water.WaterLook;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.ability.water.WaterWardVfx;
import com.avatarbending.core.water.BigWaterRules;
import com.avatarbending.core.water.CrashWaveRules;
import com.avatarbending.core.water.ShieldMath;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.entity.fire.LightningBoltConstruct;
import com.avatarbending.primitive.Targeting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Water's defensive masses: the #4 shield disc (tracks the crosshair), the #4 shift water sphere
 * enclosing the bender, and the #12 water rings (1-3 rings orbiting the body; R sharpens them into
 * razor rings). Canon: <i>water wall / water shield</i>, <i>water sphere shield</i>, <i>water
 * ring</i>. Phase Change's water pinwheel ({@link #spin()}) throws deflections back harder and
 * shoves attackers away.
 *
 * <p><b>Intercepting</b>, every tick, at most {@link #MAX_INTERCEPTS_PER_TICK}: each incoming
 * projectile's NEXT step (its position along its velocity) is tested against the shape - a real
 * disc ({@link ShieldMath#segmentCrossesDisc}) or sphere - and only one flying INTO the ward
 * counts ({@link ShieldMath#approaches}); testing the next step makes the result independent of
 * which of the two ticks first. Then, per spec #4's canon caveat, it depends on compression:
 * <ul>
 *   <li><b>Compressed</b> (a held disc, the sphere, the rings): vanilla projectiles are turned
 *       back - mirrored about the face at {@link ShieldMath#DEFLECT_RETURN} of their speed (the
 *       pinwheel: {@link ShieldMath#PINWHEEL_RETURN}) and now belong to the bender (waterbenders
 *       turn the attack around); fiery ones (ghast and blaze fireballs, another bender's fire
 *       projectiles) are swallowed into steam; another bender's water projectile is absorbed into
 *       the ward. Lightning passes (the Master ultimate is not stopped by a Novice shield). Each
 *       block or deflection opens the bender's <b>push-and-pull</b> window (spec 2.1).</li>
 *   <li><b>Uncompressed</b> (a tapped disc): the projectile only loses some speed
 *       ({@link ShieldMath#slowFactor}) and comes on through - Katara's hasty shield at the Spirit
 *       Oasis did not stop the fire.</li>
 * </ul>
 * The owner's own projectiles are never touched (the bender fires out through their own shield).
 * An owner who is offline, dead or in another dimension ends the ward.
 */
public class WaterWardConstruct extends WaterConstruct {
    public enum Kind {
        DISC, SPHERE, RINGS,
        /**
         * Round-2 item 13: a standing wall of water {@link BigWaterRules#CURTAIN_HEIGHT} tall and
         * {@link BigWaterRules#CURTAIN_WIDTH} wide raised next to a large source. It stays where it was raised
         * (facing = this entity's yaw), stops vanilla projectiles while it stands, and topples forward - on a second
         * cast, or by itself - crashing on everything in a 5 x 6 area and running on as a foam flood.
         */
        CURTAIN,
        /**
         * Round-2 item 09: the release of the water sphere. A tube ring of water, foam-crested, runs outward along
         * the ground from {@link CrashWaveRules#START_RADIUS} to {@link CrashWaveRules#END_RADIUS} blocks, hugging steps,
         * breaking on walls, and shoves everyone it passes outward once (the caster and allies are spared).
         * {@link #crashTicks()} is the ticks since the release.
         */
        CRASH
    }

    public static final float RAZOR_DAMAGE = 4f;
    public static final int MAX_INTERCEPTS_PER_TICK = 8;
    /** Projectiles already decided are remembered (a ward never handles one twice); bounded. */
    private static final int MAX_REMEMBERED = 256;
    private static final int LOOP_PERIOD_TICKS = 40;

    private static final EntityDataAccessor<Integer> DATA_KIND =
            SynchedEntityData.defineId(WaterWardConstruct.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_RINGS =
            SynchedEntityData.defineId(WaterWardConstruct.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_RAZOR =
            SynchedEntityData.defineId(WaterWardConstruct.class, EntityDataSerializers.BOOLEAN);

    /** Ticks since the curtain began to topple, -1 while it stands (client too: the renderer leans it). */
    private static final EntityDataAccessor<Integer> DATA_TOPPLE =
            SynchedEntityData.defineId(WaterWardConstruct.class, EntityDataSerializers.INT);

    private boolean crashed;
    private CrashWaveRules.Front front;
    private final CrashWaveRules.HitOnce hits = new CrashWaveRules.HitOnce();
    private float compression = 1f;
    private boolean pinwheel;
    private int deflected;
    private int slowed;
    /** The disc's facing (the owner's look), kept for the VFX. */
    private Vec3 normal = new Vec3(0, 0, 1);
    private final Set<UUID> handled = new HashSet<>();

    public WaterWardConstruct(EntityType<? extends WaterWardConstruct> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_KIND, Kind.DISC.ordinal());
        this.entityData.define(DATA_RINGS, 1);
        this.entityData.define(DATA_RAZOR, false);
        this.entityData.define(DATA_TOPPLE, -1);
    }

    /** Shape, compression (a disc's hold; clamped 0..1) and ring count (1..3, rings only). */
    public void setup(Kind kind, float compression, int rings) {
        this.entityData.set(DATA_KIND, (kind == null ? Kind.DISC : kind).ordinal());
        this.compression = Float.isFinite(compression) ? Math.max(0f, Math.min(1f, compression)) : 0f;
        this.entityData.set(DATA_RINGS, Math.max(1, Math.min(3, rings)));
        ServerPlayer owner = waterOwner();
        if (owner != null && owner.level() == level()) follow(owner);
    }

    /** Ticks since the curtain began to topple (-1 standing); on the client too. */
    public int toppleTicks() { return this.entityData.get(DATA_TOPPLE); }

    /** Ticks since the crash wave was released (the same synced counter the curtain's topple uses); -1 before. */
    public int crashTicks() { return kind() == Kind.CRASH ? this.entityData.get(DATA_TOPPLE) : -1; }

    /** Starts the crash wave (kind {@link Kind#CRASH}) running outward from where this construct stands. */
    public void startCrash() {
        this.entityData.set(DATA_TOPPLE, 0);
    }

    /** Targets the crash wave has struck (each once). */
    public int crashHits() { return hits.count(); }

    /** Whether the crash wave has struck {@code id}. */
    public boolean hasHit(UUID id) { return hits.has(id); }

    /**
     * The crash ring's sectors, advanced to the current radius against the world's floor. Both sides call it (the
     * server to decide hits, the client to draw where the ring broke), and the probe is deterministic, so they agree.
     */
    public CrashWaveRules.Front crashFront(float partial) {
        Level lvl = level();
        if (front == null) {
            double f = WaterProjectileConstruct.floorAt(lvl, getX(), getY() + 0.3, getZ());
            front = new CrashWaveRules.Front(Double.isFinite(f) ? f : getY());
        }
        CrashWaveRules.Front fr = front;
        fr.advance(CrashWaveRules.radius(Math.max(0, crashTicks()) + partial), (k, r) -> {
            double a = CrashWaveRules.angleOf(k);
            return WaterProjectileConstruct.floorAt(lvl, getX() + Math.cos(a) * r, fr.floor(k) + 0.3, getZ() + Math.sin(a) * r);
        });
        return fr;
    }

    /** True while a curtain is still standing (not yet toppling). */
    public boolean isStanding() { return kind() == Kind.CURTAIN && toppleTicks() < 0; }

    /** Faces the curtain toward {@code dir} (horizontal), the way it will fall. */
    public void face(Vec3 dir) {
        Vec3 f = new Vec3(dir.x, 0, dir.z);
        if (f.lengthSqr() < 1e-9) return;
        normal = f.normalize();
        setYRot((float) (Math.atan2(-normal.x, normal.z) * (180.0 / Math.PI)));
        yRotO = getYRot();
    }

    /** The way the curtain falls (horizontal unit vector). */
    public Vec3 facing() { return normal; }

    /** Topples a standing curtain now (the second cast); false when it already falls or is no curtain. */
    public boolean topple() {
        if (!isStanding()) return false;
        this.entityData.set(DATA_TOPPLE, 0);
        if (level() instanceof ServerLevel server) {
            WaterSoundCues.playFamily(server, position(), familyOr("water_shield"), "release", 0.9f);
        }
        return true;
    }

    public void sharpen() { this.entityData.set(DATA_RAZOR, true); }
    public void spin() { pinwheel = true; }
    public Kind kind() {
        Kind[] all = Kind.values();
        return all[Math.max(0, Math.min(all.length - 1, this.entityData.get(DATA_KIND)))];
    }
    public float compression() { return compression; }
    public int rings() { return this.entityData.get(DATA_RINGS); }
    public boolean isRazor() { return this.entityData.get(DATA_RAZOR); }

    /**
     * #12 "a firing platform": spends one ring as a shot's water; the last ring ends the ward.
     * Returns false when there is no ring to spend.
     */
    public boolean spendRing() {
        if (kind() != Kind.RINGS || rings() <= 0) return false;
        int left = rings() - 1;
        if (left <= 0) {
            onExpire(); // the last ring really ends the ward: it dissolves, it does not just vanish
            discard();
        } else {
            this.entityData.set(DATA_RINGS, left);
        }
        return true;
    }
    /**
     * #12 hold with rings already up: {@code more} rings join the orbit (never past 3) and the ward
     * lives {@code lifeTicks} more from now at the least. Returns the ring count now.
     */
    public int addRings(int more, int lifeTicks) {
        if (kind() != Kind.RINGS) return rings();
        this.entityData.set(DATA_RINGS, Math.max(1, Math.min(3, rings() + Math.max(0, more))));
        life = Math.max(life, lifeTicks);
        return rings();
    }

    public boolean isPinwheel() { return pinwheel; }
    /** Projectiles turned back, swallowed or absorbed (each one opened the push-and-pull window). */
    public int deflectedCount() { return deflected; }
    /** Projectiles that got through (slowed where they could be). */
    public int slowedCount() { return slowed; }
    /** Whether this ward turns attacks back (spec #4: a disc only when compressed). */
    public boolean blocks() { return kind() != Kind.DISC || ShieldMath.deflects(compression); }

    /** The water is held while it stands (Conductivity, spec 2.1). */
    @Override public boolean holdsWater() { return true; }

    /** A frozen ward (Phase Change) stays particles - a disc of ice block model would read wrong. */
    @Override public boolean rendersAsBlock() { return false; }

    public double radius() {
        return switch (kind()) {
            case CURTAIN -> BigWaterRules.CURTAIN_WIDTH * 0.5;
            case CRASH -> CrashWaveRules.radius(Math.max(0, crashTicks()));
            case DISC -> ShieldMath.discRadius(compression, size());
            case SPHERE -> ShieldMath.SPHERE_RADIUS;
            case RINGS -> isRazor() ? Math.max(ShieldMath.ringsRadius(rings()), WaterWardVfx.RAZOR_RING_RADIUS)
                    : ShieldMath.ringsRadius(rings());
        };
    }

    private Vec3 centerFor(ServerPlayer owner) {
        return switch (kind()) {
            case CURTAIN, CRASH -> position();
            case DISC -> owner.getEyePosition().add(owner.getLookAngle().scale(ShieldMath.DISC_DISTANCE))
                    .subtract(0, ShieldMath.DISC_DROP, 0);
            case SPHERE -> owner.position().add(0, 1.0, 0);
            case RINGS -> owner.position().add(0, 1.1, 0);
        };
    }

    private void follow(ServerPlayer owner) {
        if (kind() == Kind.CURTAIN || kind() == Kind.CRASH) return; // it stays where it was raised
        Vec3 c = centerFor(owner);
        setPos(c.x, c.y, c.z);
        Vec3 look = owner.getLookAngle();
        if (Double.isFinite(look.lengthSqr()) && look.lengthSqr() > 1e-9) normal = look.normalize();
        if (kind() == Kind.DISC) {
            // The synced rotation carries the facing to the client, which draws the sheet (getViewVector).
            setYRot((float) (Math.atan2(-normal.x, normal.z) * (180.0 / Math.PI)));
            setXRot((float) -Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, normal.y)))));
        }
    }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        if (owner == null || !owner.isAlive() || owner.level() != level()) {
            collapse();
            return;
        }
        ServerLevel level = (ServerLevel) level();
        if (kind() == Kind.CURTAIN) {
            tickCurtain(level, owner);
            return;
        }
        if (kind() == Kind.CRASH) {
            tickCrash(level, owner);
            return;
        }
        follow(owner);
        intercept(level, owner);
        if ((isRazor() || pinwheel) && tickCount % 10 == 0) sweep(level, owner);
        if (tickCount % LOOP_PERIOD_TICKS == 1) {
            String family = familyRoot();
            if (family != null) WaterSoundCues.playFamily(level, position(), family, "loop", 0.35f);
        }
    }

    // ---- the crash wave (round-2 item 09) ----------------------------------------------------------------

    private void tickCrash(ServerLevel level, ServerPlayer owner) {
        int t = crashTicks();
        if (t < 0) return;
        this.entityData.set(DATA_TOPPLE, t + 1);
        life = Math.max(life, 4);
        CrashWaveRules.Front fr = crashFront(0f);
        Vec3 c = position();
        double reach = CrashWaveRules.END_RADIUS + CrashWaveRules.REACH;
        AABB box = new AABB(c.x - reach, c.y - 2.5, c.z - reach, c.x + reach, c.y + 3.5, c.z + reach);
        float damage = CrashWaveRules.DAMAGE * Math.max(0.5f, Math.min(1.6f, size()));
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                e -> crashable(e, owner) && !WaterCast.isAlly(owner, e))) {
            double dx = e.getX() - c.x, dz = e.getZ() - c.z;
            int k = CrashWaveRules.sectorOf(dx, dz);
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (!CrashWaveRules.reached(fr.radius(k), dist)) continue;
            double floor = WaterProjectileConstruct.floorAt(level, e.getX(), Math.max(e.getY(), fr.floor(k)) + 0.3, e.getZ());
            if (!CrashWaveRules.inHeight(e.getY(), Double.isFinite(floor) ? floor : fr.floor(k))) continue;
            if (!hits.first(e.getUUID())) continue;
            e.hurt(damageSource(), damage);
            double[] out = CrashWaveRules.outward(dx, dz);
            // FIGHTFEEL-CORE: a staggered / soaked hit reaction beyond the shove belongs to the fight-feel core.
            e.knockback(CrashWaveRules.KNOCKBACK, -out[0], -out[1]);
            e.setDeltaMovement(e.getDeltaMovement().add(0, CrashWaveRules.LIFT, 0));
            e.hurtMarked = true;
            e.clearFire();
            vfx().play(WaterLook.cleanSplash(VfxSpec.builder(), e.position().add(0, 0.6, 0), new Vec3(out[0], 0.5, out[1]),
                    0.5f, false).build());
        }
        if (t == 0) {
            WaterSoundCues.playFamily(level, c, familyOr("water_shield"), "impact", 1f);
            WaterSoundCues.play(level, c, WaterSoundCues.Cue.IMPACT, 0.9f);
        }
        if (t + 1 >= CrashWaveRules.DURATION_TICKS) {
            endSplash(level, fr);
            discard();
        }
    }

    /** The run ends: a clean splash (5-10 blobs, gone within 14 ticks, nothing left on the floor) at four points of the rim. */
    private void endSplash(ServerLevel level, CrashWaveRules.Front fr) {
        Vec3 c = position();
        int step = CrashWaveRules.SECTORS / 4;
        for (int i = 0; i < 4; i++) {
            int k = (i * step + step / 2) % CrashWaveRules.SECTORS;
            double a = CrashWaveRules.angleOf(k), r = fr.radius(k);
            Vec3 at = new Vec3(c.x + Math.cos(a) * r, fr.floor(k) + 0.1, c.z + Math.sin(a) * r);
            vfx().play(WaterLook.cleanSplash(VfxSpec.builder(), at, new Vec3(0, 1, 0), 0.6f, false).build());
        }
        WaterSoundCues.play(level, c, WaterSoundCues.Cue.IMPACT, 0.6f);
    }

    // ---- the curtain (round-2 item 13) -------------------------------------------------------------------

    private void tickCurtain(ServerLevel level, ServerPlayer owner) {
        int t = toppleTicks();
        if (t < 0) {
            if (tickCount == 1) WaterSoundCues.playFamily(level, position(), familyOr("water_shield"), "windup", 0.9f);
            if (tickCount >= BigWaterRules.RISE_TICKS) stopProjectiles(level, owner);
            if (tickCount >= BigWaterRules.RISE_TICKS + BigWaterRules.STAND_TICKS) topple();
            return;
        }
        this.entityData.set(DATA_TOPPLE, t + 1);
        life = Math.max(life, 4);
        if (!crashed && t + 1 >= BigWaterRules.TOPPLE_TICKS) crash(level, owner);
        if (t + 1 >= BigWaterRules.TOPPLE_TICKS + BigWaterRules.SPREAD_TICKS) discard();
    }

    /** While it stands the wall stops other people's vanilla projectiles (they are swallowed into the water). */
    private void stopProjectiles(ServerLevel level, ServerPlayer owner) {
        Vec3 c = position();
        AABB box = new AABB(c.x - 3.0, c.y, c.z - 3.0, c.x + 3.0, c.y + BigWaterRules.CURTAIN_HEIGHT, c.z + 3.0);
        Vec3 side = new Vec3(-normal.z, 0, normal.x);
        for (Projectile p : level.getEntitiesOfClass(Projectile.class, box, q -> interceptable(q, owner))) {
            Vec3 rel = p.position().subtract(c);
            if (Math.abs(rel.dot(normal)) > 0.8 || Math.abs(rel.dot(side)) > BigWaterRules.CURTAIN_WIDTH * 0.5) continue;
            vfx().play(WaterWardVfx.parry(p.position(), normal, phase()));
            WaterSoundCues.playFamily(level, p.position(), familyOr("water_shield"), "impact", 0.8f);
            p.discard();
            blocked(owner);
        }
    }

    /**
     * The wall hits the ground: everything in the {@link BigWaterRules#inCrashZone crash zone} (5 wide, 6 forward, 3 high)
     * takes the crash, is shoved forward and lifted off its feet and slowed, and the water runs on as a 5 wide flood.
     */
    private void crash(ServerLevel level, ServerPlayer owner) {
        crashed = true;
        Vec3 c = position();
        Vec3 side = new Vec3(-normal.z, 0, normal.x);
        AABB box = new AABB(c, c).inflate(BigWaterRules.CRASH_REACH + 1.0, 0, BigWaterRules.CRASH_REACH + 1.0)
                .expandTowards(0, BigWaterRules.CRASH_HEIGHT + 1, 0).expandTowards(0, -1, 0);
        float damage = BigWaterRules.CRASH_DAMAGE * Math.max(0.5f, Math.min(1.6f, size()));
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> crashable(e, owner))) {
            Vec3 rel = e.position().subtract(c);
            if (!BigWaterRules.inCrashZone(rel.dot(normal), rel.dot(side), rel.y)) continue;
            if (e.hurt(damageSource(), damage)) {
                e.knockback(BigWaterRules.CRASH_KNOCKBACK, -normal.x, -normal.z);
                e.setDeltaMovement(e.getDeltaMovement().add(0, BigWaterRules.WAVE_LIFT, 0));
                e.hurtMarked = true;
                e.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
                e.clearFire();
            }
        }
        Vec3 foot = c.add(normal.scale(1.2));
        vfx().play(WaterWardVfx.curtainCrash(foot, normal));
        WaterSoundCues.playFamily(level, foot, familyOr("water_shield"), "impact", 1f);
        WaterSoundCues.play(level, foot, WaterSoundCues.Cue.IMPACT, 1f);
        if (owner != null) {
            com.avatarbending.ability.water.WaterBullet.fireGroundWave(owner, abilityId(), foot, normal,
                    BigWaterRules.FLOOD_SIZE, 0f);
        }
    }

    private boolean crashable(LivingEntity e, ServerPlayer owner) {
        if (!e.isAlive() || e.isSpectator()) return false;
        if (owner == null) return !isOwnedBy(e);
        return e != owner && !isOwnedBy(e) && e != owner.getRootVehicle() && !owner.isPassengerOfSameVehicle(e);
    }

    // ---- projectiles ---------------------------------------------------------------------------

    private void intercept(ServerLevel level, ServerPlayer owner) {
        Vec3 center = position();
        double r = radius();
        AABB box = new AABB(center, center).inflate(r + 3);
        int budget = MAX_INTERCEPTS_PER_TICK;

        // Another bender's fire projectiles: swallowed into steam by a blocking ward (not lightning).
        for (FireProjectileConstruct fire : level.getEntitiesOfClass(FireProjectileConstruct.class, box,
                p -> p.isAlive() && !(p instanceof LightningBoltConstruct) && !owner.getUUID().equals(p.ownerId())
                        && !handled.contains(p.getUUID()))) {
            if (budget <= 0) return;
            if (fire.params() == null) continue;
            Vec3 dir = fire.heading() != null ? fire.heading() : fire.params().direction();
            Vec3 normalAt = faceNormal(center, r, fire.position(), dir.scale(fire.params().speed()));
            if (normalAt == null) continue;
            budget--;
            remember(fire.getUUID());
            if (blocks()) {
                vfx().play(WaterWardVfx.douse(fire.position()));
                WaterSoundCues.play(level, fire.position(), WaterSoundCues.Cue.STEAM, 0.8f);
                fire.absorb();
                blocked(owner);
            } else {
                slowed++; // the hasty shield: the fire comes through
            }
        }

        // Another bender's water projectiles: absorbed into the ward.
        for (WaterProjectileConstruct water : level.getEntitiesOfClass(WaterProjectileConstruct.class, box,
                p -> p.isAlive() && !owner.getUUID().equals(p.ownerId())
                        && !handled.contains(p.getUUID()))) {
            if (budget <= 0) return;
            Vec3 normalAt = faceNormal(center, r, water.position(), water.velocity());
            if (normalAt == null) continue;
            budget--;
            remember(water.getUUID());
            if (blocks()) {
                vfx().play(WaterWardVfx.parry(water.position(), normalAt, water.phase()));
                WaterSoundCues.playFamily(level, water.position(), familyOr("water_shield"), "impact", 0.8f);
                water.discard();
                blocked(owner);
            } else {
                slowed++;
            }
        }

        // Vanilla projectiles: turned back (fiery ones swallowed) - or only slowed by a tapped disc.
        for (Projectile p : level.getEntitiesOfClass(Projectile.class, box, p -> interceptable(p, owner))) {
            if (budget <= 0) return;
            Vec3 v = p.getDeltaMovement();
            if (v.lengthSqr() < ShieldMath.MIN_PROJECTILE_SPEED * ShieldMath.MIN_PROJECTILE_SPEED) continue;
            Vec3 normalAt = faceNormal(center, r, p.position(), v);
            if (normalAt == null) continue;
            budget--;
            remember(p.getUUID());
            if (!blocks()) {
                p.setDeltaMovement(v.scale(ShieldMath.slowFactor(compression)));
                p.hasImpulse = true;
                p.hurtMarked = true;
                slowed++;
                vfx().play(WaterWardVfx.parry(p.position(), normalAt, phase()));
                continue;
            }
            if (p instanceof AbstractHurtingProjectile) {
                vfx().play(WaterWardVfx.douse(p.position()));
                WaterSoundCues.play(level, p.position(), WaterSoundCues.Cue.STEAM, 0.8f);
                p.discard();
            } else {
                double[] out = ShieldMath.reflect(v.x, v.y, v.z, normalAt.x, normalAt.y, normalAt.z,
                        pinwheel ? ShieldMath.PINWHEEL_RETURN : ShieldMath.DEFLECT_RETURN);
                p.setDeltaMovement(out[0], out[1], out[2]);
                p.setOwner(owner); // turned around: it is the bender's attack now
                p.hasImpulse = true;
                p.hurtMarked = true;
                vfx().play(WaterWardVfx.parry(p.position(), normalAt, phase()));
                WaterSoundCues.playFamily(level, p.position(), familyOr("water_shield"), "impact", 0.8f);
            }
            blocked(owner);
        }
    }

    private boolean interceptable(Projectile p, ServerPlayer owner) {
        if (!p.isAlive() || p instanceof FishingHook || handled.contains(p.getUUID())) return false;
        Entity thrower = p.getOwner();
        return thrower == null || !owner.getUUID().equals(thrower.getUUID());
    }

    /** A block or deflection: counted, and the push-and-pull window opens (spec 2.1). */
    private void blocked(ServerPlayer owner) {
        deflected++;
        WaterCast.openPushPullWindow(owner);
    }

    private void remember(UUID id) {
        if (handled.size() >= MAX_REMEMBERED) handled.clear();
        handled.add(id);
    }

    /**
     * The outward unit normal of the face a projectile at {@code at} with velocity {@code v} meets
     * on its next step, or null if that step misses the ward or flies away from it.
     */
    @Nullable
    private Vec3 faceNormal(Vec3 center, double r, Vec3 at, Vec3 v) {
        if (v == null || !Double.isFinite(v.lengthSqr()) || v.lengthSqr() < 1e-12) return null;
        Vec3 to = at.add(v);
        if (kind() == Kind.DISC) {
            if (!ShieldMath.approaches(v.x, v.y, v.z, normal.x, normal.y, normal.z)) return null;
            return ShieldMath.segmentCrossesDisc(at.x, at.y, at.z, to.x, to.y, to.z, center.x, center.y, center.z,
                    normal.x, normal.y, normal.z, r) ? normal : null;
        }
        double t = ShieldMath.sphereEntry(at.x, at.y, at.z, to.x, to.y, to.z, center.x, center.y, center.z, r);
        if (t < 0) return null;
        Vec3 entry = at.add(v.scale(t));
        Vec3 out = entry.subtract(center);
        if (out.lengthSqr() < 1e-9) out = v.reverse();
        out = out.normalize();
        // Inside already (t == 0) only an attack heading toward the bender counts.
        return ShieldMath.approaches(v.x, v.y, v.z, out.x, out.y, out.z) ? out : null;
    }

    // ---- razor rings / pinwheel ------------------------------------------------------------------

    private void sweep(ServerLevel level, ServerPlayer owner) {
        Vec3 center = position();
        for (LivingEntity e : Targeting.sphere(level, center, radius() + 0.8, owner)) {
            if (isOwnedBy(e)) continue;
            if (owner.isPassengerOfSameVehicle(e) || e == owner.getRootVehicle()) continue;
            if (isRazor()) e.hurt(damageSource(), iceDamage(RAZOR_DAMAGE));
            if (pinwheel) e.knockback(0.6, center.x - e.getX(), center.z - e.getZ());
        }
    }

    // ---- look and lifecycle ----------------------------------------------------------------------

    @Override
    protected VfxSpec vfxSpec() {
        return switch (kind()) {
            case CURTAIN -> WaterWardVfx.curtain(position(), normal, toppleTicks(), tickCount, phase());
            case CRASH -> VfxSpec.builder().build(); // the ring is the mesh the renderer draws
            case DISC -> WaterWardVfx.disc(position(), normal, radius(), compression, phase(), tickCount);
            case SPHERE -> WaterWardVfx.sphere(position(), radius(), phase(), tickCount);
            case RINGS -> WaterWardVfx.rings(position(), radius(), rings(), isRazor(), phase(), tickCount);
        };
    }

    @Override
    protected void onExpire() {
        if (kind() == Kind.CRASH) return;
        if (kind() == Kind.CURTAIN && !crashed) {
            vfx().play(WaterWardVfx.curtainCrash(position().add(normal.scale(1.2)), normal)); // time ran out: it falls anyway
            return;
        }
        vfx().play(WaterWardVfx.dissolve(position(), Math.min(radius(), 2.5), phase()));
    }

    @Nullable
    private String familyRoot() {
        if (abilityId() == null) return null;
        try {
            return WaterAbilityIds.familyOf(abilityId().getPath()).root();
        } catch (IllegalArgumentException notWater) {
            return null;
        }
    }

    private String familyOr(String fallback) {
        String f = familyRoot();
        return f != null ? f : fallback;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        Kind[] all = Kind.values();
        this.entityData.set(DATA_KIND, Math.max(0, Math.min(all.length - 1, tag.getInt("Kind"))));
        float c = tag.getFloat("Compression");
        compression = Float.isFinite(c) ? Math.max(0f, Math.min(1f, c)) : 0f;
        this.entityData.set(DATA_RINGS, Math.max(1, Math.min(3, tag.getInt("Rings"))));
        this.entityData.set(DATA_RAZOR, tag.getBoolean("Razor"));
        pinwheel = tag.getBoolean("Pinwheel");
        crashed = tag.getBoolean("Crashed");
        this.entityData.set(DATA_TOPPLE, tag.contains("Topple") ? tag.getInt("Topple") : -1);
        double nx = tag.getDouble("FaceX"), nz = tag.getDouble("FaceZ");
        if (nx * nx + nz * nz > 1e-9) normal = new Vec3(nx, 0, nz).normalize();
        handled.clear();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", kind().ordinal());
        tag.putFloat("Compression", compression);
        tag.putInt("Rings", rings());
        tag.putBoolean("Razor", isRazor());
        tag.putBoolean("Pinwheel", pinwheel);
        tag.putBoolean("Crashed", crashed);
        tag.putInt("Topple", toppleTicks());
        tag.putDouble("FaceX", normal.x);
        tag.putDouble("FaceZ", normal.z);
    }
}
