package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.ability.water.WaterProjectileVfx;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.ability.water.WaterWorldEdit;
import com.avatarbending.core.water.BigWaterRules;
import com.avatarbending.core.water.CounterOrbit;
import com.avatarbending.core.water.WaterCrescentRules;
import com.avatarbending.core.water.PhaseChangeRules;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.core.water.WaterProjectileRules;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.ProjectileMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

/**
 * A thrown body of water or ice - the base every water projectile builds on: #2's water bullet,
 * water blast, ice slug and snowball now; #5's ice darts, #7's ice spear and discs later (add a
 * {@link Kind}). Canon: <i>water bullet</i>, <i>water blast</i>, <i>snowball</i>, <i>ice
 * projectiles</i>.
 *
 * <p><b>Use:</b> spawn it with {@link WaterConstruct#spawnFor} (pass {@link #LIFE_TICKS} as a
 * backstop life; {@link #muzzle} gives the guarded spawn point) and then call
 * {@link #launch(Kind, Vec3, float)} once. {@link #redirect} re-aims it (counter-phase).
 *
 * <p><b>Flight</b> (1D's projectile template {@code FireProjectileConstruct}, ruling R-PROJ):
 * <ol>
 *   <li><b>Swept collision, no tunnelling.</b> Each tick it sweeps the segment position ->
 *       position + velocity: a block clip ({@code COLLIDER}, fluids ignored: it flies through
 *       water) and an entity sweep whose candidates are intersected with the WHOLE segment
 *       ({@link ProjectileMath#segmentBoxEntry}); the nearer of the two resolves.</li>
 *   <li><b>Exact range.</b> It flies exactly its kind's range ({@link ProjectileMath#stepScale});
 *       {@code launch} sets the life to {@link ProjectileMath#lifeTicksFor} (m3). Liquid arcs
 *       under its own gravity; ice flies truer.</li>
 *   <li><b>Who it can hit</b> (m2): living creatures only; never the owner, the owner's mount or
 *       anyone sharing it, spectators, the dead, non-pickable entities or other constructs. A
 *       multi-part creature (the Ender Dragon) is hit through the part in the path and counts
 *       once ({@code damageOnce(parent, part, ...)}).</li>
 *   <li><b>Entity hit</b>: water-bending damage (direct = this projectile, causing = the owner).
 *       Every side effect - knockback, slowness, the snowball's chill, extinguishing - is gated on
 *       the hit LANDING (M1): a refused hit does nothing. A blast also splashes the creatures
 *       around its target (each gated the same way). An owner who is offline hurts nobody.</li>
 *   <li><b>Block hit</b>: liquid splashes the world around the struck face
 *       ({@link WaterWorldEdit#splash}: extinguish, hydrate, mud...); ice shatters brittle blocks
 *       (the {@code avatarbending:water_shatterable} tag) and - slug, spear, a bullet frozen in
 *       flight - leaves real ice seeded on the STRUCK FACE,
 *       {@code hit.getBlockPos().relative(hit.getDirection())} (CONTROLLER_RULES 7), never inside
 *       a creature; a snowball wets / lays snow there.</li>
 * </ol>
 * Its phase can change in flight (Phase Change): ice hits as ice, vapour puffs away.
 *
 * <p><b>Visuals and sound</b>: one anchored flight effect from {@link WaterProjectileVfx} (dense
 * droplets or frost sparkle, restarted when the phase changes) and a one-shot splash / shatter on
 * impact, all sent before the entity is discarded. Impact plays the casting family's
 * {@code impact} beat ({@code WaterSoundCues.playFamily}) and, for ice, the shatter.
 */
public class WaterProjectileConstruct extends WaterConstruct {
    /** Backstop life passed to {@code spawnFor}; {@link #launch} replaces it with the exact range life. */
    public static final int LIFE_TICKS = 60;
    /** 1D's muzzle offset: spawned this far ahead of the eye (blocks), then a little below it (the hands). */
    public static final double MUZZLE_OFFSET = FireProjectileConstruct.MUZZLE_OFFSET;
    public static final double MUZZLE_DROP = 0.2;
    /** Spare ticks of life past the exact flight time. */
    private static final int LIFE_MARGIN = 5;

    /**
     * What is thrown. Append new kinds at the end (saves store the NAME, so reordering is safe too).
     *
     * @param baseDamage the damage before the caster's power ({@code Power.damage(baseDamage())})
     * @param speed      blocks per tick
     * @param knockback  shove on a landed hit, scaled by size
     * @param radius     hit radius added around a target's box, scaled by size
     * @param range      blocks flown before it fizzles
     * @param gravity    blocks/tick^2 of its own fall
     * @param leavesIce  an ICE impact on a block leaves real ice on the struck face
     * @param splashRadius liquid impact splash radius around the struck face (blocks)
     */
    public enum Kind {
        BULLET(4f, 1.6, 0.4f, 0.35, 24, 0.03, true, 1),
        /** About 16 blocks a second (0.8 a tick): the torrent stays a visible connected column for most of a second. */
        BLAST(6f, 0.8, 1.2f, 0.9, 16, 0.02, true, 2),
        ICE_SLUG(7f, 1.8, 0.5f, 0.35, 28, 0.012, true, 1),
        SNOWBALL(1f, 1.5, 0.15f, 0.25, 20, 0.025, false, 1),
        /** About 12 blocks a second (0.6 a tick): slow enough to read as separate daggers (the show's swarm). */
        ICE_DART(3f, 0.6, 0.1f, 0.2, 24, 0.0, false, 1),
        /** A visual-only dagger of the ice-claws swarm: no damage, no knockback, no world edit, only chips on arrival. */
        ICE_SHARD(0f, 0.6, 0f, 0.15, 24, 0.0, false, 1),
        ICE_SPEAR(8f, 2.2, 0.3f, 0.3, 32, 0.006, true, 1),
        ICE_DISC(5f, 0.55, 0.3f, 0.4, 24, 0.002, false, 1),
        /**
         * A big-source ground wave (round-2 item 02): a foam-crested wall of water that hugs the floor, climbs steps
         * and sweeps everything in its width off its feet. 6 blocks a second for 12 blocks; hits are swept, not
         * single, so it keeps running through the crowd.
         */
        GROUND_WAVE(BigWaterRules.WAVE_DAMAGE, BigWaterRules.WAVE_SPEED, BigWaterRules.WAVE_KNOCKBACK, 0.9,
                BigWaterRules.WAVE_RANGE, 0.0, false, 1),
        /**
         * The crescent water blade (round-1 item 03): the ring launched by a tap of water rings. A thin 120 degree arc
         * flying at 2 blocks a tick ({@link WaterCrescentRules}); it hurts everything its arc sweeps through, cuts the
         * soft blocks in its way within a budget and stops on anything else solid.
         */
        CRESCENT(WaterCrescentRules.DAMAGE, WaterCrescentRules.SPEED, WaterCrescentRules.KNOCKBACK, 0.15,
                WaterCrescentRules.RANGE, 0.0, false, 1);

        private final float baseDamage;
        private final double speed;
        private final float knockback;
        private final double radius;
        private final double range;
        private final double gravity;
        private final boolean leavesIce;
        private final int splashRadius;

        Kind(float baseDamage, double speed, float knockback, double radius, double range, double gravity,
             boolean leavesIce, int splashRadius) {
            this.baseDamage = baseDamage;
            this.speed = speed;
            this.knockback = knockback;
            this.radius = radius;
            this.range = range;
            this.gravity = gravity;
            this.leavesIce = leavesIce;
            this.splashRadius = splashRadius;
        }

        public float baseDamage() { return baseDamage; }
        public double speed() { return speed; }
        public float knockback() { return knockback; }
        public double radius() { return radius; }
        public double range() { return range; }
        public double gravity() { return gravity; }
        public boolean leavesIce() { return leavesIce; }
        public int splashRadius() { return splashRadius; }

        static Kind byName(String name) {
            for (Kind k : values()) if (k.name().equals(name)) return k;
            return null;
        }
    }

    /** The kind's ordinal (-1 before launch), synced so the client can shape the body per kind. */
    private static final EntityDataAccessor<Integer> DATA_KIND =
            SynchedEntityData.defineId(WaterProjectileConstruct.class, EntityDataSerializers.INT);

    @Nullable private Kind kind;
    private Vec3 velocity = Vec3.ZERO;
    private float damage;
    /** Blocks of range still to fly (saved). */
    private double remaining;
    @Nullable private VfxHandle flight;
    /** Ticks the torrent column is held at its target after the hit (-1: not landed). */
    private int linger = -1;
    private static final EntityDataAccessor<org.joml.Vector3f> DATA_ORIGIN =
            SynchedEntityData.defineId(WaterProjectileConstruct.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_LINGER =
            SynchedEntityData.defineId(WaterProjectileConstruct.class, EntityDataSerializers.INT);
    /** How long a landed torrent column stays drawn, connecting the hands to the splash. */
    public static final int TORRENT_LINGER_TICKS = 10;

    public WaterProjectileConstruct(EntityType<? extends WaterProjectileConstruct> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_KIND, -1);
        this.entityData.define(DATA_LINGER, -1);
        this.entityData.define(DATA_ORIGIN, new org.joml.Vector3f());
    }

    /** The kind on either side (the client reads the synced copy), or null before launch. */
    @Nullable
    public Kind syncedKind() {
        int i = this.entityData.get(DATA_KIND);
        Kind[] all = Kind.values();
        return i < 0 || i >= all.length ? null : all[i];
    }

    /** Ticks of the landed torrent column left (client too), or -1 while the shot is still flying. */
    public int lingerLeft() { return entityData.get(DATA_LINGER); }

    private void syncKind() {
        this.entityData.set(DATA_KIND, kind == null ? -1 : kind.ordinal());
    }

    /**
     * The guarded spawn point for a shot along {@code direction}: {@link #MUZZLE_OFFSET} ahead of the
     * eye and {@link #MUZZLE_DROP} below it - or the eye itself when a block is in the way, so a
     * bender pressed against a wall never spawns the shot on its far side (1D test 4f591eb).
     */
    public static Vec3 muzzle(ServerPlayer owner, Vec3 direction) {
        Vec3 eye = owner.getEyePosition();
        Vec3 ahead = eye.add(direction.normalize().scale(MUZZLE_OFFSET)).subtract(0, MUZZLE_DROP, 0);
        return clearOf(owner, eye, ahead);
    }

    private static Vec3 clearOf(ServerPlayer owner, Vec3 eye, Vec3 point) {
        BlockHitResult wall = owner.serverLevel().clip(new ClipContext(eye, point,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        return wall.getType() == HitResult.Type.MISS ? point : eye;
    }

    /**
     * Sends it on its way: kind, heading (normalised; a zero or non-finite heading becomes the
     * owner's look, else +Z) and damage (non-finite or negative becomes 0). Sets the life to exactly
     * the kind's range at its speed ({@link ProjectileMath#lifeTicksFor}) and re-applies the wall
     * guard against the owner's eye, so a caller that picked its own spawn point cannot start it
     * behind a wall either.
     */
    public void launch(Kind kind, Vec3 direction, float damage) {
        this.kind = kind == null ? Kind.BULLET : kind;
        syncKind();
        this.damage = Float.isFinite(damage) ? Math.max(0f, damage) : 0f;
        this.remaining = this.kind.range();
        this.life = ProjectileMath.lifeTicksFor(this.kind.range(), this.kind.speed() * speedScale, LIFE_MARGIN);
        ServerPlayer owner = waterOwner();
        if (owner != null && level() == owner.level()) {
            Vec3 p = clearOf(owner, owner.getEyePosition(), position());
            if (!p.equals(position())) setPos(p);
        }
        aim(direction);
        Vec3 o = position();
        entityData.set(DATA_ORIGIN, new org.joml.Vector3f((float) o.x, (float) o.y, (float) o.z));
    }

    /** Where the shot left the hands (client too): the tail of a torrent column. */
    public Vec3 launchOrigin() {
        org.joml.Vector3f o = entityData.get(DATA_ORIGIN);
        return new Vec3(o.x(), o.y(), o.z());
    }

    /**
     * {@link #launch} for the ice-claws swarm: the piece first spreads from where it stands to
     * {@code cloud} over {@code gather} ticks, hangs there (drifting a little along {@code direction}) until
     * {@code release} ticks after the launch, then flies at {@code speedScale} times the kind's speed.
     */
    public void launchSwarm(Kind kind, Vec3 direction, float damage, Vec3 cloud, int gather, int release,
                            double speedScale) {
        this.speedScale = Double.isFinite(speedScale) ? Math.max(0.5, Math.min(2.0, speedScale)) : 1.0;
        launch(kind, direction, damage);
        int wait = Math.max(0, release);
        this.hangFrom = position();
        this.hangTo = cloud == null ? position() : cloud;
        this.gatherTicks = Math.max(1, Math.min(gather, wait));
        this.releaseAt = wait;
        this.hangAge = wait > 0 ? 0 : -1;
        this.life += wait;
    }

    /** True for the visual-only daggers of the swarm (they deal nothing). */
    public boolean isVisualOnly() { return kind == Kind.ICE_SHARD; }

    private void tickHang() {
        hangAge++;
        if (hangAge >= releaseAt) {
            hangAge = -1;
            setPos(hangSpot(releaseAt));
            setDeltaMovement(velocity);
            return;
        }
        if (hangAge <= gatherTicks) {
            double t = hangAge / (double) gatherTicks;
            double e = 1 - Math.pow(1 - t, 3);
            setPos(hangFrom.lerp(hangTo, e));
        } else {
            setPos(hangSpot(hangAge));
        }
        setDeltaMovement(Vec3.ZERO);
    }

    /** Where the piece hovers {@code age} ticks into the hang: a slow forward drift plus a lazy bob, out of step per piece. */
    private Vec3 hangSpot(int age) {
        double t = age - gatherTicks;
        double ph = getId() * 1.7;
        Vec3 bob = new Vec3(0.05 * Math.sin(t * 0.21 + ph), 0.07 * Math.sin(t * 0.17 + ph * 1.3),
                0.05 * Math.cos(t * 0.19 + ph * 0.7));
        return hangTo.add(velocity.normalize().scale(0.02 * t)).add(bob);
    }

    /** The swarm's flight is a loose weave: each visual dagger sways side to side and up and down about its line. */
    private void weave() {
        double sp = velocity.length();
        if (sp < 1e-6) return;
        double ph = getId() * 2.1;
        double t = tickCount * 0.35 + ph;
        Vec3 v = velocity.yRot((float) (0.11 * Math.cos(t)));
        v = new Vec3(v.x, v.y + sp * 0.07 * Math.cos(t * 0.8 + 1.0), v.z).normalize().scale(sp);
        velocity = v;
        setRot((float) (Mth.atan2(v.x, v.z) * (180.0 / Math.PI)),
                (float) (Mth.atan2(v.y, v.horizontalDistance()) * (180.0 / Math.PI)));
    }

    /** Counter-phase (#13 R) sends a stolen projectile back where its new owner looks; the range restarts. */
    public void redirect(Vec3 direction) {
        if (kind == null) return;
        heldTicks = -1;
        remaining = kind.range();
        life = Math.max(life, ProjectileMath.lifeTicksFor(kind.range(), kind.speed(), LIFE_MARGIN));
        aim(direction);
    }

    private void aim(Vec3 direction) {
        Vec3 d = direction;
        if (d == null || !Double.isFinite(d.lengthSqr()) || d.lengthSqr() < 1e-12) {
            ServerPlayer owner = waterOwner();
            d = owner != null ? owner.getLookAngle() : new Vec3(0, 0, 1);
        }
        velocity = d.normalize().scale(kind.speed() * speedScale);
        setDeltaMovement(velocity);
        setRot((float) (Mth.atan2(velocity.x, velocity.z) * (180.0 / Math.PI)),
                (float) (Mth.atan2(velocity.y, velocity.horizontalDistance()) * (180.0 / Math.PI)));
    }

    /** Counter-phase carries a seized construct round its new bender for at most this many ticks. */
    public static final int MAX_HOLD_TICKS = 45;
    /** Ticks of the sweep itself (the rest is a settle while the bender's palm finishes). */
    public static final int HOLD_SWEEP_TICKS = 20;

    private int heldTicks = -1;

    // The swarm's hang: formed at the hands, spread into a cloud, held, then released (not saved: a reloaded
    // shard simply flies on).
    private int hangAge = -1;
    private int gatherTicks;
    private int releaseAt;
    private Vec3 hangFrom = Vec3.ZERO;
    private Vec3 hangTo = Vec3.ZERO;
    private double speedScale = 1.0;
    private Vec3 heldFrom = Vec3.ZERO;

    /**
     * Counter-phase (#13 R): stops the flight and carries the construct once round its (new) owner,
     * drawing in ({@link CounterOrbit}), until {@link #redirect} sends it back or
     * {@link #MAX_HOLD_TICKS} runs out and it is released along the owner's look.
     */
    public void hold() {
        heldTicks = 0;
        heldFrom = position();
        velocity = Vec3.ZERO;
        setDeltaMovement(Vec3.ZERO);
    }

    public boolean isHeld() { return heldTicks >= 0; }

    private void tickHold(@Nullable ServerPlayer owner) {
        if (owner == null || owner.level() != level()) {
            discard();
            return;
        }
        if (++heldTicks > MAX_HOLD_TICKS) {
            redirect(owner.getLookAngle());
            return;
        }
        life = Math.max(life, MAX_HOLD_TICKS - heldTicks + 5); // the carry never spends the flight
        double[] p = CounterOrbit.position(owner.getX(), owner.getY(), owner.getZ(),
                heldFrom.x, heldFrom.y, heldFrom.z, Math.min(1.0, heldTicks / (double) HOLD_SWEEP_TICKS));
        setPos(p[0], p[1], p[2]);
        setDeltaMovement(Vec3.ZERO);
    }

    /** The kind, or null before {@link #launch}. */
    @Nullable
    public Kind kind() { return kind; }

    /** Blocks per tick, this tick's heading (gravity bends it as it flies). */
    public Vec3 velocity() { return velocity; }

    /** Blocks still to fly. */
    public double remainingRange() { return remaining; }

    /** The damage a landed direct hit deals in the CURRENT phase (ice by D1 brittleness). */
    public float hitDamage() {
        return WaterProjectileRules.impactDamage(damage, phase() == WaterPhase.ICE, brittleness);
    }

    /**
     * Every ice kind is drawn as a faceted ice mesh shaped per kind (slug, dart, spear, disc, a
     * frozen bullet or blast); the snowball is drawn as a packed snow clump by the renderer too,
     * so nothing here falls back to particles only.
     */
    @Override
    public boolean rendersAsBlock() { return true; }

    /** This projectile runs its own anchored flight effect (it must show while ICE too). */
    @Override
    protected boolean usesConstructVfx() { return false; }

    @Override
    protected void onPhaseChanged(WaterPhase from, WaterPhase to) {
        stopFlight(); // restarted in the new phase's look on the next tick
        if (to == WaterPhase.VAPOR) {
            vfx().play(WaterProjectileVfx.fizzle(position(), WaterPhase.VAPOR, size()));
            discard();
        }
    }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        if (kind == null) {
            discard(); // never launched, or an unreadable save
            return;
        }
        if (ProjectileMath.isSpent(remaining)) {
            onExpire();
            discard();
            return;
        }
        if (hangAge >= 0) {
            tickHang();
            return;
        }
        if (flight == null && kind != Kind.ICE_SHARD) {
            flight = vfx().startAnchored(kind == Kind.SNOWBALL ? WaterProjectileVfx.snowFlight(size())
                    : kind == Kind.ICE_DISC ? WaterProjectileVfx.discFlight()
                    : kind == Kind.ICE_DART ? WaterProjectileVfx.dartFlight()
                    : kind == Kind.CRESCENT ? WaterProjectileVfx.crescentFlight(velocity)
                    : kind == Kind.GROUND_WAVE ? WaterProjectileVfx.groundWave(Vec3.ZERO, velocity, BigWaterRules.waveWidth(size()),
                            BigWaterRules.waveHeight(size()))
                    : kind == Kind.BLAST && phase() == WaterPhase.LIQUID ? WaterProjectileVfx.torrentFlight(size())
                    : kind == Kind.BULLET ? WaterProjectileVfx.bulletFlight(phase(), size())
                    : WaterProjectileVfx.flight(phase(), size()));
            // the spear's whistling flight, once at launch (its flight is shorter than the 3 s clip)
            if (kind == Kind.ICE_SPEAR) WaterSoundCues.playFamily(level, position(), "ice_spear", "loop", 0.5f);
        }
        if (heldTicks >= 0) {
            tickHold(owner);
            return;
        }

        if (kind == Kind.GROUND_WAVE) {
            tickGroundWave(level, owner);
            return;
        }
        if (kind == Kind.CRESCENT) {
            tickCrescent(level, owner);
            return;
        }
        if (kind == Kind.ICE_SHARD) weave();
        Vec3 from = position();
        Vec3 step = velocity;
        double scale = ProjectileMath.stepScale(remaining, step.length());
        if (scale < 1.0) step = step.scale(scale);
        Vec3 to = from.add(step);
        double length = step.length();

        BlockHitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        double blockT = block.getType() == HitResult.Type.MISS ? ProjectileMath.MISS
                : ProjectileMath.blockHitFraction(from.distanceTo(block.getLocation()), length);

        double radius = WaterProjectileRules.hitRadius(kind.radius(), size());
        LivingEntity target = null;
        Entity struck = null;
        double entityT = ProjectileMath.MISS;
        for (Entity candidate : level.getEntities(this, new AABB(from, to).inflate(radius), this::canHit)) {
            AABB box = candidate.getBoundingBox().inflate(radius);
            double t = ProjectileMath.segmentBoxEntry(from.x, from.y, from.z, to.x, to.y, to.z,
                    box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
            if (t >= 0 && (entityT < 0 || t < entityT)) {
                entityT = t;
                struck = candidate;
                target = (LivingEntity) resolve(candidate);
            }
        }

        if (target != null && ProjectileMath.entityIsNearer(entityT, blockT)) {
            hitEntity(level, owner, target, struck);
        } else if (blockT >= 0) {
            hitBlock(level, owner, block);
        } else if (level.hasChunkAt(BlockPos.containing(to)) && !level.isOutsideBuildHeight(BlockPos.containing(to))) {
            setPos(to);
            remaining -= length;
            velocity = new Vec3(velocity.x, WaterProjectileRules.fall(velocity.y, kind.gravity()), velocity.z);
            setDeltaMovement(velocity);
        } else {
            onExpire();
            discard();
        }
    }

    // ---- the crescent water blade ------------------------------------------------------------------

    /** Creatures the blade has already cut (it hurts each once and flies on). */
    private final java.util.Set<Integer> cut = new java.util.HashSet<>();
    @Nullable private BlockEditBudget cutBudget;
    private int blocksCut;

    /** Soft blocks this blade has removed so far. */
    public int blocksCut() { return blocksCut; }

    /**
     * One step of the crescent: cut the soft blocks the arc sweeps through (within the budget), stop at the first
     * other solid block any point of the arc meets, hurt every creature the arc sweeps through once, and fly on.
     */
    private void tickCrescent(ServerLevel level, @Nullable ServerPlayer owner) {
        Vec3 dir = velocity.normalize();
        double length = Math.min(kind.speed() * speedScale, remaining);
        Vec3 from = position();
        Vec3 step = dir.scale(length);
        double[][] arc = WaterCrescentRules.arcPoints(dir.x, dir.y, dir.z);
        if (owner != null) cutSoftBlocks(level, owner, from, step, arc);

        // The first non-cut block any point of the arc meets stops the whole blade.
        double blockT = ProjectileMath.MISS;
        BlockHitResult wall = null;
        for (double[] o : arc) {
            Vec3 a = from.add(o[0], o[1], o[2]);
            BlockHitResult hit = level.clip(new ClipContext(a, a.add(step), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, this));
            if (hit.getType() == HitResult.Type.MISS) continue;
            double t = ProjectileMath.blockHitFraction(a.distanceTo(hit.getLocation()), length);
            if (t >= 0 && (blockT < 0 || t < blockT)) {
                blockT = t;
                wall = hit;
            }
        }
        double reach = blockT >= 0 ? blockT : 1.0;
        Vec3 usedStep = step.scale(reach);

        if (owner != null) {
            double[] tip = {from.x, from.y, from.z};
            double[] s = {usedStep.x, usedStep.y, usedStep.z};
            AABB broad = new AABB(from, from.add(usedStep)).inflate(WaterCrescentRules.chord() * 0.5 + 0.6);
            for (Entity candidate : level.getEntities(this, broad, this::canHit)) {
                LivingEntity target = (LivingEntity) resolve(candidate);
                if (cut.contains(target.getId())) continue;
                AABB box = candidate.getBoundingBox();
                double t = WaterCrescentRules.entryFraction(arc, tip, s,
                        new double[]{box.minX, box.minY, box.minZ}, new double[]{box.maxX, box.maxY, box.maxZ});
                if (t < 0) continue;
                cut.add(target.getId());
                if (damageOnce(target, candidate, hitDamage(), damageSource())) {
                    afterLandedHit(target, 1f);
                    vfx().play(WaterProjectileVfx.crescentImpact(box.getCenter(), dir.reverse()));
                    WaterSoundCues.playFamily(level, target.position(), "water_bullet", "impact", 0.7f);
                }
            }
        }

        if (wall != null) {
            Vec3 at = from.add(usedStep);
            conclude(level, at, Vec3.atLowerCornerOf(wall.getDirection().getNormal()));
            return;
        }
        Vec3 to = from.add(step);
        if (level.hasChunkAt(BlockPos.containing(to)) && !level.isOutsideBuildHeight(BlockPos.containing(to))) {
            setPos(to);
            remaining -= length;
            setDeltaMovement(velocity);
        } else {
            onExpire();
            discard();
        }
    }

    /** Removes the soft blocks ({@code avatarbending:water_cuttable}) the arc sweeps through this step, within the edit budget. */
    private void cutSoftBlocks(ServerLevel level, ServerPlayer owner, Vec3 from, Vec3 step, double[][] arc) {
        if (cutBudget == null) cutBudget = WaterWorldEdit.budget(WaterCrescentRules.EDIT_BUDGET);
        java.util.Set<BlockPos> seen = new java.util.LinkedHashSet<>();
        int sub = 4;
        for (double[] o : arc) {
            for (int k = 0; k <= sub; k++) {
                seen.add(BlockPos.containing(from.x + o[0] + step.x * k / sub, from.y + o[1] + step.y * k / sub,
                        from.z + o[2] + step.z * k / sub));
            }
        }
        int cutNow = 0;
        for (BlockPos pos : seen) {
            if (cutBudget.exhausted()) break;
            net.minecraft.world.level.block.state.BlockState state = level.getBlockState(pos);
            if (state.isAir() || !state.is(WaterWorldEdit.Tags.CUTTABLE)) continue;
            if (com.avatarbending.primitive.FireWorldEdit.breakBlock(level, owner, pos, state, cutBudget)) {
                blocksCut++;
                cutNow++;
                com.avatarbending.ability.water.PlantbendingVfx.debris(level, Vec3.atCenterOf(pos), state, 6, 0.25);
            }
        }
        if (cutNow > 0) WaterSoundCues.playFamily(level, position(), "water_rings", "impact", 0.5f);
    }

    // ---- the big-source ground wave ----------------------------------------------------------------

    /** Entities the wave has already swept (it hits each once and runs on). */
    private final java.util.Set<Integer> swept = new java.util.HashSet<>();

    /** Top of the floor under {@code (x, z)} within a few blocks of {@code refY}, or NaN when there is none. */
    public static double floorAt(Level level, double x, double refY, double z) {
        int bx = Mth.floor(x), bz = Mth.floor(z);
        int top = Mth.floor(refY) + 2;
        for (int y = top; y >= Mth.floor(refY) - 3; y--) {
            BlockPos below = new BlockPos(bx, y - 1, bz);
            var shape = level.getBlockState(below).getCollisionShape(level, below);
            if (!shape.isEmpty()) return below.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
        }
        return Double.NaN;
    }

    private void tickGroundWave(ServerLevel level, @Nullable ServerPlayer owner) {
        Vec3 dir = new Vec3(velocity.x, 0, velocity.z);
        if (dir.lengthSqr() < 1e-9) {
            discard();
            return;
        }
        dir = dir.normalize();
        double step = Math.min(kind.speed() * speedScale, remaining);
        Vec3 here = position();
        Vec3 ahead = here.add(dir.scale(step));
        double groundHere = floorAt(level, here.x, here.y + 0.3, here.z);
        // The wave's front edge is probed half its body ahead: a wall taller than a step stops it.
        Vec3 probe = here.add(dir.scale(0.6 + step));
        double groundAhead = floorAt(level, probe.x, here.y + 0.3, probe.z);
        if (Double.isFinite(groundAhead) && BigWaterRules.blocked(Double.isFinite(groundHere) ? groundHere : here.y, groundAhead)) {
            breakWave(level, here, dir);
            return;
        }
        double nextY = Double.isFinite(groundAhead) ? BigWaterRules.followHeight(here.y, groundAhead) : here.y - BigWaterRules.DROP_PER_TICK;
        if (!level.hasChunkAt(BlockPos.containing(ahead)) || level.isOutsideBuildHeight(BlockPos.containing(ahead))) {
            breakWave(level, here, dir);
            return;
        }
        setPos(ahead.x, nextY, ahead.z);
        remaining -= step;
        velocity = new Vec3(dir.x * kind.speed() * speedScale, 0, dir.z * kind.speed() * speedScale);
        setDeltaMovement(velocity);
        sweep(level, owner, dir);
        if (tickCount % 12 == 1) WaterSoundCues.play(level, position(), WaterSoundCues.Cue.RELEASE, 0.35f);
    }

    /** Everything in the wave's width and height this tick is shoved along it, lifted and drenched, once. */
    private void sweep(ServerLevel level, @Nullable ServerPlayer owner, Vec3 dir) {
        if (owner == null) return;
        float width = BigWaterRules.waveWidth(size());
        float height = BigWaterRules.waveHeight(size());
        Vec3 side = new Vec3(-dir.z, 0, dir.x);
        Vec3 c = position();
        AABB box = new AABB(c, c).inflate(width * 0.5 + 1.0, 0, width * 0.5 + 1.0).expandTowards(0, height + 0.6, 0).expandTowards(0, -0.6, 0);
        boolean flood = damage <= 0f;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, this::canHit)) {
            if (swept.contains(e.getId())) continue;
            Vec3 rel = e.position().subtract(c);
            double lateral = Math.abs(rel.dot(side)) - e.getBbWidth() * 0.5;
            double forward = Math.abs(rel.dot(dir)) - e.getBbWidth() * 0.5;
            if (lateral > width * 0.5 || forward > 1.0 || e.getY() > c.y + height || e.getBoundingBox().maxY < c.y - 0.4) continue;
            swept.add(e.getId());
            boolean landed = flood || damageOnce(e, hitDamage(), damageSource());
            if (!landed) continue;
            float scale = Math.min(1.5f, size() / BigWaterRules.WAVE_REF_SIZE) * (flood ? 0.55f : 1f);
            e.knockback(kind.knockback() * scale, -dir.x, -dir.z);
            e.setDeltaMovement(e.getDeltaMovement().add(0, BigWaterRules.WAVE_LIFT * (flood ? 0.6 : 1.0), 0));
            e.hurtMarked = true;
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
            e.clearFire();
            vfx().play(WaterProjectileVfx.impact(e.getBoundingBox().getCenter(), dir.reverse(), WaterPhase.LIQUID, 1f, false));
            WaterSoundCues.playFamily(level, e.position(), "water_bullet", "impact", 0.8f);
        }
    }

    /** The wave meets a wall: it breaks into a foam flood against it. */
    private void breakWave(ServerLevel level, Vec3 at, Vec3 dir) {
        stopFlight();
        vfx().play(WaterProjectileVfx.groundWaveBreak(at.add(dir.scale(0.4)), dir, BigWaterRules.waveWidth(size())));
        playImpact(level, at);
        discard();
    }

    private static Entity resolve(Entity candidate) {
        return candidate instanceof PartEntity<?> part ? part.getParent() : candidate;
    }

    /** 1D's rule (m2): living, alive, not a spectator, not a construct, pickable (or a part), not the owner or their ride. */
    private boolean canHit(Entity candidate) {
        Entity root = resolve(candidate);
        if (!(root instanceof LivingEntity) || root instanceof BendingConstruct) return false;
        if (!root.isAlive() || root.isSpectator() || isOwner(root)) return false;
        if (!(candidate instanceof PartEntity<?>) && !candidate.isPickable()) return false;
        ServerPlayer owner = waterOwner();
        return owner == null || (root != owner.getRootVehicle() && !owner.isPassengerOfSameVehicle(root));
    }

    private void hitEntity(ServerLevel level, @Nullable ServerPlayer owner, LivingEntity target, Entity struck) {
        Vec3 at = target.getBoundingBox().getCenter();
        if (owner != null && kind != Kind.ICE_SHARD) {
            float amount = hitDamage();
            if (damageOnce(target, struck, amount, damageSource())) afterLandedHit(target, 1f);
            if (kind == Kind.BLAST && phase() != WaterPhase.ICE) splashAround(level, target, amount);
        }
        conclude(level, at, velocity.reverse());
    }

    /** M1: everything here happens only because the hit landed. */
    private void afterLandedHit(LivingEntity target, float strength) {
        boolean ice = phase() == WaterPhase.ICE;
        float kb = WaterProjectileRules.knockback(kind.knockback(), size()) * strength;
        if (kb > 0f) target.knockback(kb, -velocity.x, -velocity.z);
        if (kind == Kind.SNOWBALL) {
            target.setTicksFrozen(WaterProjectileRules.snowballChill(target.getTicksFrozen(),
                    target.getTicksRequiredToFreeze()));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0));
        } else if (ice) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
        }
        if (!ice) target.clearFire(); // water puts the fire out
    }

    /** The blast is wave-like: every other creature near the struck one is drenched and shoved too. */
    private void splashAround(ServerLevel level, LivingEntity target, float impact) {
        double reach = WaterProjectileRules.splashReach(size());
        float splash = WaterProjectileRules.splashDamage(impact);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(reach),
                e -> e != target && canHit(e))) {
            if (damageOnce(e, splash, damageSource())) afterLandedHit(e, 0.8f);
        }
    }

    private void hitBlock(ServerLevel level, @Nullable ServerPlayer owner, BlockHitResult hit) {
        Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
        if (owner != null && kind != Kind.ICE_SHARD) editWorld(level, owner, hit);
        conclude(level, hit.getLocation(), normal);
    }

    private void editWorld(ServerLevel level, ServerPlayer owner, BlockHitResult hit) {
        PhaseChangeRules.Freeze freeze = WaterCast.freezeOf(owner);
        Direction face = hit.getDirection();
        BlockPos struck = hit.getBlockPos();
        // CONTROLLER_RULES 7: the seed is the air in front of the struck face, never containing(hit).
        BlockPos seed = struck.relative(face);
        if (phase() != WaterPhase.ICE) {
            WaterWorldEdit.splash(level, owner, hit, kind.splashRadius(),
                    WaterWorldEdit.budget(kind.splashRadius() > 1 ? 16 : 6), freeze);
            return;
        }
        if (WaterWorldEdit.notifyTarget(level, struck, owner, WaterPhase.ICE)) return;
        BlockEditBudget budget = WaterWorldEdit.budget(4);
        WaterWorldEdit.shatterBrittle(level, owner, struck, budget);
        if (kind == Kind.SNOWBALL) {
            WaterWorldEdit.applyWater(level, owner, seed, face, budget, freeze);
        } else if (kind.leavesIce() && !occupied(level, seed)) {
            WaterWorldEdit.placeIce(level, owner, seed, face, budget, freeze, kind == Kind.ICE_SPEAR, WaterWorldEdit.NO_CAP);
        }
    }

    /** Never entomb a creature (the caster pressed against the wall included) in the ice it leaves. */
    private static boolean occupied(ServerLevel level, BlockPos pos) {
        return !level.getEntitiesOfClass(LivingEntity.class, new AABB(pos), LivingEntity::isAlive).isEmpty();
    }

    /** Impact effects and sound, sent while the entity still has viewers, then gone. */
    private void conclude(ServerLevel level, Vec3 at, Vec3 away) {
        setPos(at);
        stopFlight();
        if (kind == Kind.ICE_DART) { // small chips, not a haze: the struck creature stays visible
            vfx().play(com.avatarbending.ability.water.IceClawsVfx.shardBurst(at, away));
            playImpact(level, at);
            discard();
            return;
        }
        if (kind == Kind.ICE_SHARD) { // a chip burst, no sound
            vfx().play(com.avatarbending.ability.water.IceClawsVfx.shardBurst(at, away));
            discard();
            return;
        }
        if (kind == Kind.BLAST && phase() == WaterPhase.LIQUID) {
            vfx().play(WaterProjectileVfx.torrentImpact(at, away, size()));
            playImpact(level, at);
            velocity = Vec3.ZERO;
            setDeltaMovement(Vec3.ZERO);
            linger = TORRENT_LINGER_TICKS; // the column stays up while the splash plays
            entityData.set(DATA_LINGER, linger);
            return;
        }
        vfx().play(kind == Kind.CRESCENT ? WaterProjectileVfx.crescentImpact(at, away)
                : kind == Kind.SNOWBALL ? WaterProjectileVfx.snowImpact(at, away)
                : kind == Kind.BULLET ? WaterProjectileVfx.bulletImpact(at, away, phase(), size())
                : WaterProjectileVfx.impact(at, away, phase(), size(), kind == Kind.BLAST || kind == Kind.ICE_SLUG));
        playImpact(level, at);
        discard();
    }

    private void playImpact(ServerLevel level, Vec3 at) {
        String family = familyRoot();
        if (family != null) WaterSoundCues.playFamily(level, at, family, "impact", 0.9f);
        else WaterSoundCues.play(level, at, WaterSoundCues.Cue.IMPACT, 0.9f);
        if (phase() == WaterPhase.ICE) WaterSoundCues.play(level, at, WaterSoundCues.Cue.ICE_SHATTER, 0.9f);
    }

    /** The casting family's root ({@code water_bullet} for all three of #2's shots), or null. */
    @Nullable
    private String familyRoot() {
        if (abilityId() == null) return null;
        try {
            return WaterAbilityIds.familyOf(abilityId().getPath()).root();
        } catch (IllegalArgumentException notWater) {
            return null;
        }
    }

    @Override
    protected void onExpire() {
        stopFlight();
        if (kind == Kind.GROUND_WAVE) {
            vfx().play(WaterProjectileVfx.groundWaveBreak(position(), velocity, BigWaterRules.waveWidth(size())));
        } else if (kind != null && kind != Kind.ICE_SHARD) {
            vfx().play(WaterProjectileVfx.fizzle(position(), phase(), size()));
        }
    }

    private void stopFlight() {
        if (flight != null) {
            flight.stop();
            flight = null;
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        kind = Kind.byName(tag.getString("ProjKind"));
        flight = null;
        double vx = tag.getDouble("ProjVX"), vy = tag.getDouble("ProjVY"), vz = tag.getDouble("ProjVZ");
        velocity = Double.isFinite(vx) && Double.isFinite(vy) && Double.isFinite(vz)
                && new Vec3(vx, vy, vz).length() <= 8.0 ? new Vec3(vx, vy, vz) : Vec3.ZERO;
        float d = tag.getFloat("ProjDamage");
        damage = Float.isFinite(d) ? Math.max(0f, Math.min(1000f, d)) : 0f;
        double left = tag.getDouble("ProjRemaining");
        remaining = kind == null ? 0.0 : Double.isFinite(left) ? Math.max(0.0, Math.min(kind.range(), left)) : 0.0;
        if (velocity.lengthSqr() < 1e-12) kind = null; // nothing to fly: discards on its next tick
        syncKind();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (kind == null) return;
        tag.putString("ProjKind", kind.name());
        tag.putDouble("ProjVX", velocity.x);
        tag.putDouble("ProjVY", velocity.y);
        tag.putDouble("ProjVZ", velocity.z);
        tag.putFloat("ProjDamage", damage);
        tag.putDouble("ProjRemaining", remaining);
    }
}
