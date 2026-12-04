package com.avatarbending.entity.earth;

import com.avatarbending.core.combat.HitReaction;
import com.avatarbending.core.earth.EarthFistsRules;
import com.avatarbending.core.earth.EarthReactionRules;
import com.avatarbending.server.combat.HitReactions;
import com.avatarbending.core.earth.EarthLookMath;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.core.earth.MetalCrumple;
import com.avatarbending.core.earth.RockShapes;
import com.avatarbending.core.earth.ShardFan;
import net.minecraft.core.particles.ParticleTypes;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.primitive.Targeting;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthDamage;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthLook;
import com.avatarbending.world.earth.EarthPulseKind;
import com.avatarbending.world.earth.EarthPulses;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * The earth construct (earth spec 2.1 Construct tier; master spec 5.2 {@code BendingConstruct}):
 * a real server entity carrying a real {@link BlockState}, drawn with that block's own model on
 * the client (P-15). Rocks in flight, levitated shields, detachable stone hands, earth bombs,
 * dust-stepping platforms and the small chunks of a compression gather are all this one class in
 * different {@link Mode}s.
 *
 * <p>No world writes while it exists; when it lands it <b>resolves into a real block</b> through
 * {@link EarthWorldEdit} (journalled, vetoable, capped). A {@link #phantom()} construct - made
 * when the rock could not be taken from the ground (caps, {@code constructs_only}) or when the
 * technique consumes it (ironshard, mud bolus, dust steps, compression chunks) - never becomes a
 * block. Breaking a construct deletes it; nothing ever drops (earth spec 2.2). Every particle it
 * emits is in {@link EarthConstructVfx}.
 */
public class EarthBlockConstruct extends BendingConstruct {

    /** HELD (appended last: saved ordinals stay valid) is a rock held in front of the bender's chest. */
    public enum Mode { RISE, FLY, FALL, SHIELD, ATTACHED, BOMB, PLATFORM, CONVERGE, HELD }

    public enum Impact { DAMAGE, GRAB, MUD_BLIND }

    private static final EntityDataAccessor<BlockState> DATA_STATE =
            SynchedEntityData.defineId(EarthBlockConstruct.class, EntityDataSerializers.BLOCK_STATE);
    private static final EntityDataAccessor<Byte> DATA_MODE =
            SynchedEntityData.defineId(EarthBlockConstruct.class, EntityDataSerializers.BYTE);
    /** Draw scale relative to the 0.98 box (compression chunks are small; a squeezed rock shrinks). */
    private static final EntityDataAccessor<Float> DATA_SCALE =
            SynchedEntityData.defineId(EarthBlockConstruct.class, EntityDataSerializers.FLOAT);

    /** Drawn as a stone hand (palm, four fingers, thumb, all of the carried block) instead of one cube. */
    private static final EntityDataAccessor<Boolean> DATA_HAND =
            SynchedEntityData.defineId(EarthBlockConstruct.class, EntityDataSerializers.BOOLEAN);

    /** Drawn as a thin, long metal shard pointing along its flight (the ironshard cloud). */
    private static final EntityDataAccessor<Boolean> DATA_SHARD =
            SynchedEntityData.defineId(EarthBlockConstruct.class, EntityDataSerializers.BOOLEAN);

    /** Drawn as a small dark round ball of stacked boxes (Sand Spout's compacted sand). */
    private static final EntityDataAccessor<Boolean> DATA_BALL =
            SynchedEntityData.defineId(EarthBlockConstruct.class, EntityDataSerializers.BOOLEAN);

    /** Per-axis draw multipliers (x wide, y tall, z thick) on top of the uniform scale: a rock shield slab is a plate. */
    private static final EntityDataAccessor<org.joml.Vector3f> DATA_STRETCH =
            SynchedEntityData.defineId(EarthBlockConstruct.class, EntityDataSerializers.VECTOR3);

    /** {@link RockShapes.Look} ordinal: a plain cube, a rough faceted rock, or a round boulder. */
    private static final EntityDataAccessor<Byte> DATA_LOOK =
            SynchedEntityData.defineId(EarthBlockConstruct.class, EntityDataSerializers.BYTE);

    /** Thickness (in blocks) of a cut slab drawn thin along its facing; 0 = an ordinary cube. */
    private static final EntityDataAccessor<Float> DATA_SLAB =
            SynchedEntityData.defineId(EarthBlockConstruct.class, EntityDataSerializers.FLOAT);

    /** Deform progress 0..1 of pulled metal (0 = a clean cube); bent metal renders as a crumpled mass. */
    private static final EntityDataAccessor<Float> DATA_BEND =
            SynchedEntityData.defineId(EarthBlockConstruct.class, EntityDataSerializers.FLOAT);
    /** While rising, the bend grows to this much; in flight it tightens to full over this many ticks. */
    static final float BEND_AT_LIFT = 0.65f;
    static final int BEND_FLIGHT_TICKS = 8;

    private static final double FLY_GRAVITY = 0.02;
    private static final double FALL_GRAVITY = 0.08;
    static final double SHIELD_DISTANCE = 1.8;
    /** A held plate: this far ahead of and to the right of the bender, its foot this far above their feet. */
    /**
     * Degrees the plate is turned off the look line (toward the bender's right) so its broad face shows to a
     * side-on viewer instead of reading as a post: held a good way round, in flight only a little.
     */
    static final float PLATE_HELD_TURN = 45f, PLATE_FLIGHT_TURN = 25f;
    static final double PLATE_FORWARD = 1.15, PLATE_SIDE = 0.8, PLATE_BOTTOM = 0.5;
    /** Blocks a rising rock climbs per tick of its rise, on average (eased out). */
    static final double RISE_PER_TICK = 0.25;
    private static final double MAX_RISE = 4.0;
    private static final float MIN_SCALE = 0.2f;
    private static final float MAX_SCALE = 2.4f;

    private Vec3 velocity = Vec3.ZERO;
    private double launchSpeed = 1.5;
    private float damage;
    private double knockback;
    /** The hit reaction this rock gives (null: derived from the knockback it was given, see {@link EarthReactionRules#choose}). */
    @Nullable private HitReaction reaction;
    /** Ticks the risen rock hangs before it launches (the show's hover: 4-6 light, 10-22 heavy). */
    private int hoverTicks;
    private boolean resolves = true;
    /** A staged prop rock in flight sheds no dust trail (the recorder shows a whole rock until it is struck). */
    private boolean quietFlight;
    /** A chunk of a broken rock shield slab: it breaks into a few chips, never a dust cloud. */
    private boolean chunk;
    private Impact impact = Impact.DAMAGE;
    private int grabTicks;
    private String abilityId = "avatarbending:earth_fists";
    private int riseTicks;
    private int riseTotal;
    private double riseHeight;
    private Vec3 riseDir = new Vec3(0, 1, 0);
    /** Ticks the rock waits before its rise begins (Earth Fists: it leaves the ground on the stamp). */
    private int riseDelay;
    /** Kick-launch: the horizontal unit direction a low, gravity-free flight follows (null: an ordinary launch). */
    @Nullable private Vec3 skimDir;
    private float squeezeFrom;
    /** Pulled metal that bends while it rises and flies (visual only). */
    private boolean crumples;
    @Nullable private UUID attachedTo;
    @Nullable private Vec3 bombTarget;
    private boolean bombArmed;
    private float bombRadius;
    @Nullable private Vec3 convergeTarget;
    private int convergeTicks;
    private int modeTicks;
    /** HELD: ticks since the holder last placed the rock; it drops when nobody holds it. */
    private int heldStale;
    /** HELD: ticks until a released rock is punched away (0 = not released yet). */
    private int launchIn;
    /** The creature the bender was looking at when the rock was punched: the launch aims at it. */
    @Nullable private UUID aimTarget;
    static final int HELD_DROP_TICKS = 5;
    /** Ticks a chunk of a broken rock shield slab lives if it has not landed. */
    static final int CHUNK_LIFE = 14;
    /** Rock gloves: where on the grabbed body the hand clamps (0/0 = at the feet, the default). */
    private double gripSide;
    private double gripHeight;
    private Vec3 gripOffset = Vec3.ZERO;

    public EarthBlockConstruct(EntityType<? extends EarthBlockConstruct> type, Level level) {
        super(type, level);
    }

    /** Spawns a construct carrying {@code state}; it falls unless a mode setter is called. */
    public static EarthBlockConstruct create(ServerLevel level, EntityType<EarthBlockConstruct> type,
                                             ServerPlayer owner, Vec3 pos, BlockState state,
                                             String abilityId, int lifeTicks) {
        return BendingConstruct.spawn(level, type, owner, new ResourceLocation(abilityId), pos, lifeTicks, c -> {
            c.setCarried(state);
            c.abilityId = abilityId;
            c.setMode(Mode.FALL);
        });
    }

    // ---------------------------------------------------------------- configuration

    /** The reaction (flinch, skid, knockdown) a hit by this rock gives; replaces any raw knockback. */
    public EarthBlockConstruct reaction(HitReaction kind) {
        this.reaction = kind;
        return this;
    }

    /** The risen rock hangs for {@code ticks} before it launches (after the rise, before the throw). */
    public EarthBlockConstruct hover(int ticks) {
        this.hoverTicks = Math.max(0, ticks);
        return this;
    }

    public EarthBlockConstruct damage(float amount, double knock) {
        this.damage = Math.max(0f, amount);
        this.knockback = Math.max(0.0, knock);
        return this;
    }

    public EarthBlockConstruct phantom() { this.resolves = false; return this; }

    /** The rock flies clean: no dust or grit trail until it breaks. */
    public EarthBlockConstruct quietFlight() { this.quietFlight = true; return this; }

    public EarthBlockConstruct grab(int ticks) {
        this.impact = Impact.GRAB;
        this.grabTicks = Math.max(1, Math.min(ticks, 200));
        return this;
    }

    public EarthBlockConstruct mud() { this.impact = Impact.MUD_BLIND; return this; }

    /**
     * A grabbing construct clamps on at {@code heightFraction} of the target's height, {@code side}
     * blocks to the right (+) or left (-) of its line of flight, instead of at the feet.
     */
    public EarthBlockConstruct grip(double side, double heightFraction) {
        this.gripSide = Double.isFinite(side) ? Math.max(-1.0, Math.min(side, 1.0)) : 0.0;
        this.gripHeight = Double.isFinite(heightFraction) ? Math.max(0.0, Math.min(heightFraction, 1.0)) : 0.0;
        return this;
    }

    /** Lifts straight up for {@code ticks}, then launches at the owner's aim (speed 0: drops instead). */
    public EarthBlockConstruct rise(int ticks, double speed) {
        return rise(ticks, speed, Direction.UP);
    }

    /**
     * Lifts out along {@code out} (UP from the ground, the face normal from a wall) for
     * {@code ticks} - fast at first, slowing as it is caught (ease-out) - then launches at the
     * owner's aim with {@code speed}; with speed 0 it drops.
     */
    public EarthBlockConstruct rise(int ticks, double speed, Direction out) {
        return rise(ticks, speed, out, RISE_PER_TICK * Math.max(1, ticks));
    }

    /** The rise starts after {@code ticks} ticks of the rock sitting still where it was torn out. */
    public EarthBlockConstruct delayRise(int ticks) {
        this.riseDelay = Math.max(0, ticks);
        return this;
    }

    /**
     * A kick-launch: when the rise ends (a rise of zero height is a rock lying still until the kick lands)
     * the rock flies along the horizontal unit direction {@code dir} at {@code EarthFistsRules.KICK_FLIGHT_HEIGHT}
     * above the floor, with no gravity, following the floor's height.
     */
    public EarthBlockConstruct skim(Vec3 dir) {
        Vec3 flat = new Vec3(dir.x, 0, dir.z);
        this.skimDir = flat.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : flat.normalize();
        return this;
    }

    /** True while this rock is a kicked, floor-hugging one. */
    public boolean skimming() { return skimDir != null; }

    /** {@link #rise(int, double, Direction)} over an explicit distance in blocks (0..4). */
    public EarthBlockConstruct rise(int ticks, double speed, Direction out, double height) {
        this.riseTicks = Math.max(1, ticks);
        this.riseTotal = this.riseTicks;
        this.riseHeight = Double.isFinite(height) ? Math.max(0.0, Math.min(height, MAX_RISE)) : 0.0;
        this.launchSpeed = speed;
        this.riseDir = Vec3.atLowerCornerOf(out.getNormal());
        this.modeTicks = 0;
        setMode(Mode.RISE);
        return this;
    }

    /** While rising, the drawn rock shrinks from {@code fromScale} to full size (compression). */
    public EarthBlockConstruct squeeze(float fromScale) {
        this.squeezeFrom = clampScale(fromScale);
        setRenderScale(this.squeezeFrom);
        return this;
    }

    /** Marks this construct as metal being bent: it crumples while it rises and in flight (visual only). */
    public EarthBlockConstruct bent() {
        this.crumples = true;
        return this;
    }

    /** Deform progress 0..1 (0 = clean cube). */
    public float bend() { return this.entityData.get(DATA_BEND); }

    private void setBend(float v) {
        float q = Math.round(MetalCrumple.clamp01(v) * 50f) / 50f;
        if (q != bend()) this.entityData.set(DATA_BEND, q);
    }

    /** Marks this construct as one shard of an ironshard cloud: drawn as a thin blade, sparks where it hits. */
    public EarthBlockConstruct shard() {
        this.entityData.set(DATA_SHARD, true);
        return this;
    }

    public boolean isShard() { return this.entityData.get(DATA_SHARD); }

    /** Draws the rock as a small dark compact ball (compacted sand) instead of a cube. */
    public EarthBlockConstruct ball() {
        if (!isBall()) this.entityData.set(DATA_BALL, true);
        return this;
    }

    public boolean isBall() { return this.entityData.get(DATA_BALL); }

    /**
     * Draws the rock as a flat slice: thin ({@code thickness} blocks) along its facing (the entity yaw, set to the cut
     * normal), the draw scale on the other two axes.
     */
    public EarthBlockConstruct slab(float thickness, float facingYawDeg) {
        float t = Float.isFinite(thickness) ? Math.max(0f, Math.min(thickness, 1f)) : 0f;
        this.entityData.set(DATA_SLAB, t);
        setYRot(facingYawDeg);
        this.yRotO = facingYawDeg;
        return this;
    }

    /** Slab thickness in blocks, or 0 when drawn as a cube. */
    public float slabThickness() { return this.entityData.get(DATA_SLAB); }

    /** Points a shard along {@code dir} (its blade is drawn along its rotation). */
    public EarthBlockConstruct aim(Vec3 dir) {
        float[] r = ShardFan.yawPitch(dir.x, dir.y, dir.z);
        setYRot(r[0]);
        setXRot(r[1]);
        return this;
    }

    /**
     * Draws a plain rising block leaning {@code leanDeg} off vertical toward the heading {@code yawDeg}
     * (atan2(x, z) of the horizontal heading); visual only.
     */
    public EarthBlockConstruct lean(float yawDeg, float leanDeg) {
        setYRot(yawDeg);
        this.yRotO = yawDeg;
        setXRot(leanDeg);
        this.xRotO = leanDeg;
        return this;
    }

    public EarthBlockConstruct fly(Vec3 v) {
        this.velocity = v;
        this.modeTicks = 0;
        setMode(Mode.FLY);
        return this;
    }

    public EarthBlockConstruct fall() {
        this.velocity = new Vec3(0, Math.min(0, velocity.y), 0);
        setMode(Mode.FALL);
        return this;
    }

    public EarthBlockConstruct shield() { setMode(Mode.SHIELD); return this; }

    /** A thrown chunk of a broken slab: tumbles with {@code v} under gravity, hits nothing, breaks where it lands. */
    private EarthBlockConstruct tumble(Vec3 v) {
        this.chunk = true;
        this.resolves = false;
        this.velocity = v;
        this.modeTicks = 0;
        setMode(Mode.FALL);
        return this;
    }

    /** A thrown chunk of a broken fence of planks: tumbles with {@code v} under gravity, hits nothing, breaks where it lands. */
    public EarthBlockConstruct flung(Vec3 v) {
        return tumble(v);
    }

    /** Draws the rock at {@code scale} times its box (a rock shield slab); the box is unchanged. */
    public EarthBlockConstruct drawScale(float scale) {
        setRenderScale(scale);
        setStretch(1f, 1f, 1f);
        return this;
    }

    /**
     * Draws the rock as a box {@code x} wide, {@code y} tall and {@code z} thick (blocks; the box itself is
     * unchanged): the uniform scale is the cube root of the volume (so mass is right) and the synced stretch
     * carries the proportions. Face it with {@link #facing(float)}.
     */
    public EarthBlockConstruct drawScale(float x, float y, float z) {
        float u = (float) Math.cbrt(Math.max(1.0E-3f, x * y * z) / 0.98 / 0.98 / 0.98);
        setRenderScale(u);
        float k = clampScale(u);
        setStretch(x / (0.98f * k), y / (0.98f * k), z / (0.98f * k));
        return this;
    }

    /** Per-axis stretch (x, y, z) applied on top of {@link #renderScale()}. */
    public org.joml.Vector3f stretch() { return new org.joml.Vector3f(this.entityData.get(DATA_STRETCH)); }

    private void setStretch(float x, float y, float z) {
        org.joml.Vector3f c = new org.joml.Vector3f(
                Float.isFinite(x) ? Math.max(0.05f, Math.min(x, 4f)) : 1f,
                Float.isFinite(y) ? Math.max(0.05f, Math.min(y, 4f)) : 1f,
                Float.isFinite(z) ? Math.max(0.05f, Math.min(z, 4f)) : 1f);
        if (!c.equals(this.entityData.get(DATA_STRETCH))) this.entityData.set(DATA_STRETCH, c);
    }

    /** True for a thin upright plate (a rock shield slab): drawn facing {@link #getYRot()}, never tumbled. */
    public boolean isPlate() {
        org.joml.Vector3f s = this.entityData.get(DATA_STRETCH);
        return s.z < 0.6f * s.y;
    }

    /** Faces a plate toward {@code yawDeg} (a Minecraft yaw: 0 looks +Z); visual only. */
    public EarthBlockConstruct facing(float yawDeg) {
        setYRot(yawDeg);
        this.yRotO = yawDeg;
        return this;
    }

    /** Draws the rock as a rough faceted rock (offset, slightly rotated boxes, taller than wide). */
    public EarthBlockConstruct rough() { return look(RockShapes.Look.ROUGH); }

    /** Draws the rock as a round boulder of stacked boxes that rolls in flight. */
    public EarthBlockConstruct boulder() { return look(RockShapes.Look.BOULDER); }

    /** Draws the rock as a thick flat disc that tumbles in flight (the earth bomb). */
    public EarthBlockConstruct disc() { return look(RockShapes.Look.DISC); }

    public EarthBlockConstruct look(RockShapes.Look look) {
        if (look() != look) this.entityData.set(DATA_LOOK, (byte) look.ordinal());
        return this;
    }

    public RockShapes.Look look() { return RockShapes.fromOrdinal(this.entityData.get(DATA_LOOK)); }

    /** Throws a held construct (rock shield retaliation) with fresh damage and lifetime. */
    public EarthBlockConstruct hurl(Vec3 v, float dmg, double knock, int lifeTicks) {
        damage(dmg, knock);
        this.life = lifeTicks;
        if (isPlate() && v.horizontalDistanceSqr() > 1.0E-6) {
            facing((float) Math.toDegrees(Math.atan2(-v.x, v.z)) + PLATE_FLIGHT_TURN);
        }
        return fly(v);
    }

    public EarthBlockConstruct bomb(Vec3 target, float radius) {
        this.bombTarget = target;
        this.bombRadius = radius;
        setMode(Mode.BOMB);
        return this;
    }

    /** A collidable step that never becomes a block (dust-stepping). */
    public EarthBlockConstruct platform() {
        this.resolves = false;
        setMode(Mode.PLATFORM);
        return this;
    }

    /**
     * A small chunk drawn at {@code scale} that glides into {@code target} over {@code ticks} and
     * merges there (compression's gather): never hits, never becomes a block.
     */
    public EarthBlockConstruct converge(Vec3 target, int ticks, float scale) {
        this.resolves = false;
        this.convergeTarget = target;
        this.convergeTicks = Math.max(1, ticks);
        setRenderScale(scale);
        setMode(Mode.CONVERGE);
        return this;
    }

    /**
     * Holds the rock with its bottom-centre at {@code bottom}, drawn at {@code scale} (compression:
     * the rock is held at chest height and squeezed). The holder calls this every tick; a rock that
     * is not held for {@link #HELD_DROP_TICKS} ticks (and was not released) drops.
     */
    public EarthBlockConstruct hold(Vec3 bottom, float scale) {
        if (mode() != Mode.HELD) {
            this.modeTicks = 0;
            setMode(Mode.HELD);
        }
        this.heldStale = 0;
        setPos(bottom.x, bottom.y, bottom.z);
        setRenderScale(scale);
        return this;
    }

    /** A held rock is punched away after {@code ticks} (the release clip's strike beat) at {@code speed}. */
    public EarthBlockConstruct launchAfter(int ticks, double speed, int lifeTicks) {
        this.launchIn = Math.max(1, ticks);
        this.launchSpeed = speed;
        this.life = Math.max(this.life, lifeTicks);
        if (mode() != Mode.HELD) setMode(Mode.HELD);
        this.heldStale = 0;
        return this;
    }

    /** Aims the launch at {@code target} (when it is still alive then) instead of the owner's look point. */
    public EarthBlockConstruct aimAt(@Nullable Entity target) {
        this.aimTarget = target == null ? null : target.getUUID();
        return this;
    }

    /** The squeezed chunks fuse: the rock becomes its denser block. */
    public EarthBlockConstruct fuse(BlockState dense) {
        setCarried(dense);
        return this;
    }

    /** Draw scale (clamped 0.2..2.4). */
    public EarthBlockConstruct scaled(float scale) {
        setRenderScale(scale);
        return this;
    }

    /** Draws this construct as a stone hand, fingers along its travel (or {@code yaw} when still). */
    public EarthBlockConstruct hand(float yaw) {
        this.entityData.set(DATA_HAND, true);
        setYRot(yaw);
        this.yRotO = yaw;
        return this;
    }

    /** A thrown chunk of a broken slab or a cut rock: it breaks into chips, and no crescent cuts it again. */
    public boolean isChunk() { return chunk; }

    public boolean isHand() { return this.entityData.get(DATA_HAND); }

    /** True while the rock is held and not yet released. */
    public boolean heldUnreleased() {
        return mode() == Mode.HELD && launchIn <= 0;
    }

    // ---------------------------------------------------------------- accessors

    public BlockState carried() { return this.entityData.get(DATA_STATE); }

    private void setCarried(BlockState state) { this.entityData.set(DATA_STATE, state); }

    public Mode mode() {
        Mode[] all = Mode.values();
        int i = this.entityData.get(DATA_MODE);
        return all[Math.max(0, Math.min(i, all.length - 1))];
    }

    private void setMode(Mode mode) { this.entityData.set(DATA_MODE, (byte) mode.ordinal()); }

    public float renderScale() { return clampScale(this.entityData.get(DATA_SCALE)); }

    /** Blocks-worth of rock this construct is (a full block 1; see EarthLookMath): sets how hard it thumps. */
    public float mass() { return EarthLookMath.massOfScale(renderScale()); }

    private void setRenderScale(float s) { this.entityData.set(DATA_SCALE, clampScale(s)); }

    private static float clampScale(float s) {
        return Float.isFinite(s) ? Math.max(MIN_SCALE, Math.min(s, MAX_SCALE)) : 1f;
    }

    public boolean resolves() { return resolves; }

    public float damageAmount() { return damage; }

    /** The casting ability id as a String (the base's {@code abilityId()} returns a ResourceLocation). */
    public String earthAbilityId() { return abilityId; }

    @Override
    @Nullable
    public ServerPlayer owner() {
        return super.owner();
    }

    public boolean ownedBy(ServerPlayer p) {
        return isOwner(p);
    }

    private Vec3 centre() {
        return position().add(0, getBbHeight() / 2.0, 0);
    }

    // ---------------------------------------------------------------- behaviour

    @Override
    protected void constructTick() {
        modeTicks++;
        switch (mode()) {
            case RISE -> tickRise();
            case FLY -> {
                if (crumples) setBend(MetalCrumple.flightProgress(BEND_AT_LIFT, modeTicks, BEND_FLIGHT_TICKS));
                tickFlight(FLY_GRAVITY, true);
            }
            case FALL -> tickFlight(FALL_GRAVITY, false);
            case SHIELD -> tickShield();
            case ATTACHED -> tickAttached();
            case BOMB -> tickBomb();
            case CONVERGE -> tickConverge();
            case HELD -> tickHeld();
            case PLATFORM -> { }
        }
    }

    private void tickRise() {
        if (riseDelay > 0) {
            riseDelay--;
            return;
        }
        if (riseTicks <= 0) {
            if (--hoverTicks <= 0) finishRise();
            return;
        }
        int done = riseTotal - riseTicks;
        double h = riseHeight;
        double step = h * (easeOut((done + 1) / (double) riseTotal) - easeOut(done / (double) riseTotal));
        setPos(getX() + riseDir.x * step, getY() + riseDir.y * step, getZ() + riseDir.z * step);
        if (squeezeFrom > 0f) {
            float t = (float) easeOut((done + 1) / (double) riseTotal);
            setRenderScale(squeezeFrom + (1f - squeezeFrom) * t);
        }
        if (crumples) setBend(MetalCrumple.riseProgress(done, riseTotal, BEND_AT_LIFT));
        if (riseHeight > 0.0) EarthConstructVfx.rising((ServerLevel) level(), position(), carried(), done);
        if (--riseTicks > 0) return;
        if (hoverTicks > 0) return;
        finishRise();
    }

    private void finishRise() {
        ServerPlayer owner = owner();
        if (owner == null || launchSpeed <= 0) {
            fall();
            return;
        }
        launch(owner);
    }

    /** Flies at the aimed creature (if it is still alive) or the owner's look point. */
    private void launch(ServerPlayer owner) {
        if (skimDir != null) {
            fly(skimDir.scale(launchSpeed));
            return;
        }
        Vec3 aim = null;
        if (aimTarget != null && ((ServerLevel) level()).getEntity(aimTarget) instanceof LivingEntity t && t.isAlive()) {
            aim = t.position().add(0, t.getBbHeight() * 0.55, 0);
        }
        if (aim == null) aim = Targeting.lookPoint(owner, 32.0);
        Vec3 dir = aim.subtract(centre());
        if (dir.lengthSqr() < 1.0E-4) dir = owner.getLookAngle();
        fly(dir.normalize().scale(launchSpeed));
    }

    private void tickHeld() {
        if (crumples) setBend(BEND_AT_LIFT * 0.8f);
        if (launchIn > 0) {
            if (--launchIn > 0) return;
            ServerPlayer owner = owner();
            if (owner == null || launchSpeed <= 0) {
                fall();
                return;
            }
            launch(owner);
            return;
        }
        if (++heldStale > HELD_DROP_TICKS) fall();
    }

    private static double easeOut(double t) {
        double c = Math.max(0.0, Math.min(1.0, t));
        return 1.0 - (1.0 - c) * (1.0 - c);
    }

    private void tickFlight(double gravity, boolean hits) {
        ServerLevel level = (ServerLevel) level();
        velocity = skimDir != null ? new Vec3(velocity.x, 0, velocity.z) : velocity.add(0, -gravity, 0);
        if (isShard() && hits) aim(velocity);
        if (!hits) velocity = new Vec3(velocity.x * 0.9, velocity.y, velocity.z * 0.9);
        if (hits) {
            if (!quietFlight) EarthConstructVfx.trail(level, centre(), velocity, carried(), modeTicks, mass());
            AABB swept = getBoundingBox().expandTowards(velocity).inflate(0.15);
            DamageSource source = EarthDamage.projectile(level, this, owner());
            List<LivingEntity> struck = hitOnce(swept, damage, source);
            if (!struck.isEmpty()) {
                for (LivingEntity t : struck) applyImpact(t);
                afterEntityHit(struck.get(0));
                return;
            }
        }
        Vec3 from = centre();
        BlockHitResult hit = level.clip(new ClipContext(from, from.add(velocity),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() == HitResult.Type.BLOCK) {
            land(hit.getBlockPos().relative(hit.getDirection()), hit.getDirection(), hit.getBlockPos());
            return;
        }
        setPos(getX() + velocity.x, getY() + velocity.y, getZ() + velocity.z);
        if (skimDir != null) {
            // a kicked rock hugs the floor: its centre stays half a block above whatever it runs over
            double floor = EarthLook.floorY(level, centre());
            setPos(getX(), floor + EarthFistsRules.KICK_FLIGHT_HEIGHT - getBbHeight() / 2.0, getZ());
        }
        if (getY() < level.getMinBuildHeight()) discard();
    }

    private void tickShield() {
        ServerPlayer owner = owner();
        if (owner == null) {
            fall();
            return;
        }
        AABB guard = getBoundingBox().inflate(0.4);
        if (isPlate()) {
            // A plate stands upright beside the bender's shoulder, its face toward where they look.
            double yaw = Math.toRadians(owner.getYRot());
            Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
            Vec3 right = new Vec3(-fwd.z, 0, fwd.x);
            Vec3 spot = owner.position().add(fwd.scale(PLATE_FORWARD)).add(right.scale(PLATE_SIDE)).add(0, PLATE_BOTTOM, 0);
            Vec3 to = spot.subtract(position());
            // The catch glides in from where the slab was torn up; once beside the shoulder it tracks exactly.
            Vec3 next = to.lengthSqr() > 2.5 * 2.5 ? position().add(to.scale(0.5)) : spot;
            setPos(next.x, next.y, next.z);
            facing(owner.getYRot() + PLATE_HELD_TURN);
            // Also stops what flies at the bender's front, not only what hits the plate itself.
            Vec3 front = owner.position().add(fwd.scale(1.3)).add(0, 1.0, 0);
            guard = guard.minmax(new AABB(front.subtract(0.7, 0.9, 0.7), front.add(0.7, 0.9, 0.7)));
        } else {
            Vec3 spot = owner.getEyePosition().add(owner.getLookAngle().scale(SHIELD_DISTANCE))
                    .subtract(0, getBbHeight() / 2.0, 0);
            setPos(spot.x, spot.y, spot.z);
        }
        for (Projectile p : level().getEntitiesOfClass(Projectile.class, guard,
                pr -> pr.getOwner() != owner)) {
            EarthConstructVfx.blocked((ServerLevel) level(), p.position(), carried());
            p.discard();
        }
    }

    private void tickAttached() {
        Entity t = attachedTo == null ? null : ((ServerLevel) level()).getEntity(attachedTo);
        if (!(t instanceof LivingEntity living) || !living.isAlive() || --grabTicks <= 0
                || !EarthBindings.isBound(living)) {
            fall();
            return;
        }
        setPos(living.getX() + gripOffset.x, living.getY() + gripOffset.y, living.getZ() + gripOffset.z);
    }

    private void tickBomb() {
        if (bombTarget == null) {
            fall();
            return;
        }
        Vec3 above = bombTarget.add(0, 4.0, 0);
        Vec3 delta = above.subtract(position());
        if (delta.length() < 0.8) {
            bombArmed = true;
            setPos(above.x, above.y, above.z); // snap over the target (the last step is under 0.8): it comes down true
            fly(new Vec3(0, -1.6, 0));
            return;
        }
        Vec3 step = delta.normalize().scale(0.8);
        setPos(getX() + step.x, getY() + step.y, getZ() + step.z);
    }

    private void tickConverge() {
        if (convergeTarget == null) {
            crumble();
            return;
        }
        Vec3 here = centre();
        Vec3 delta = convergeTarget.subtract(here);
        if (convergeTicks <= 1 || delta.lengthSqr() < 0.01) {
            EarthConstructVfx.merged((ServerLevel) level(), convergeTarget, carried());
            discard();
            return;
        }
        Vec3 step = delta.scale(1.0 / convergeTicks--);
        setPos(getX() + step.x, getY() + step.y, getZ() + step.z);
        if ((modeTicks & 3) == 0) EarthConstructVfx.trail((ServerLevel) level(), centre(), delta, carried(), modeTicks, mass());
    }

    private void applyImpact(LivingEntity target) {
        switch (impact) {
            case DAMAGE -> {
                // no raw knockback: the hit reaction (flinch, skid, knockdown) carries the body
                HitReaction kind = EarthReactionRules.choose(reaction, knockback);
                if (kind != null) HitReactions.overrideQueued(target, kind);
            }
            case GRAB -> EarthBindings.bind(target, EarthBindings.Kind.GLOVE_GRAB, grabTicks, owner());
            case MUD_BLIND -> {
                // ambient + no particles marks it as mud for the client's screen splatter (see MudBlindOverlay)
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0, true, false, false));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
            }
        }
        ServerLevel level = (ServerLevel) level();
        if (isShard()) sparks(level, target.position().add(0, target.getBbHeight() / 2.0, 0));
        if (impact == Impact.MUD_BLIND) com.avatarbending.ability.earth.MireVfx.splatOn(level, target);
        EarthConstructVfx.hitEntity(level, target.position().add(0, target.getBbHeight() / 2.0, 0), carried(), mass());
        EarthSoundCues.play(level, target.position(), EarthSoundCues.familyOf(abilityId), "impact", 0.9f, 1.0f);
    }

    private void afterEntityHit(LivingEntity first) {
        if (impact == Impact.GRAB) {
            attachedTo = first.getUUID();
            if (gripSide != 0.0 || gripHeight > 0.0) {
                Vec3 flat = new Vec3(velocity.x, 0, velocity.z);
                Vec3 right = flat.lengthSqr() < 1.0E-6 ? Vec3.ZERO : new Vec3(-flat.z, 0, flat.x).normalize();
                double y = first.getBbHeight() * gripHeight - getBbHeight() / 2.0;
                gripOffset = right.scale(gripSide).add(0, Math.max(0.0, y), 0);
            }
            setMode(Mode.ATTACHED);
            return;
        }
        if (!chunk && abilityId != null && abilityId.endsWith("earth_wall_rock_shield")) {
            breakIntoChunks();
            return;
        }
        if (bombArmed) {
            BlockPos ground = EarthTargets.groundUnder(first, 4);
            if (ground != null) {
                land(ground.above(), Direction.UP, ground);
                return;
            }
        }
        // a rock that struck a creature breaks into its chunks and leaves nothing (fight feel 2.3 / 1.7); only a rock that
        // reaches the floor unhindered lands as the real block it is (journaled terrain)
        crumble();
    }

    /** The hurled slab breaks into {@link EarthLookMath#SLAB_CHUNKS} visible rock chunks instead of a dust cloud. */
    private void breakIntoChunks() {
        ServerLevel level = (ServerLevel) level();
        ServerPlayer owner = owner();
        Vec3 at = centre();
        EarthConstructVfx.slabBroke(level, at, carried(), mass());
        if (owner != null) {
            double[][] v = EarthLookMath.chunkVelocities(velocity.x, velocity.z, EarthLookMath.SLAB_CHUNKS);
            for (double[] c : v) {
                EarthBlockConstruct piece = create(level, EarthEntities.EARTH_BLOCK.get(), owner,
                        at.subtract(0, 0.45, 0), carried(), abilityId, CHUNK_LIFE);
                piece.scaled(0.5f).tumble(new Vec3(c[0], c[1], c[2]));
            }
        }
        discard();
    }

    /** Bright metal sparks where a shard strikes. */
    private void sparks(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 14, 0.2, 0.2, 0.2, 0.4);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 4, 0.1, 0.1, 0.1, 0.3);
    }

    private void land(BlockPos landing, Direction face, BlockPos struck) {
        ServerLevel level = (ServerLevel) level();
        if (isShard()) sparks(level, centre());
        ServerPlayer owner = owner();
        if (owner != null && EarthPulses.deliver(level, struck, owner, EarthPulseKind.STRIKE)) {
            crumble();
            return;
        }
        BlockPos target = landing;
        if (bombArmed) target = detonate(level, owner, struck);
        if (resolveAt(target, face)) discard(); else crumble();
    }

    /**
     * Places the carried block at (or just above) {@code landing}, or - when a creature stands
     * there - in the nearest free cell beside it ({@link #landingCell}); false when it must crumble
     * instead.
     */
    private boolean resolveAt(BlockPos landing, Direction face) {
        ServerLevel level = (ServerLevel) level();
        ServerPlayer owner = owner();
        if (!resolves || owner == null) return false;
        try (EarthEditSession session = EarthWorldEdit.begin(level, owner, abilityId, 2)) {
            BlockPos target = landingCell(session, landing);
            if (target == null) return false;
            if (session.place(target, carried(), face) != EarthEditSession.Outcome.EDITED) return false;
            EarthConstructVfx.landed(level, Vec3.atCenterOf(target), carried(), mass());
            EarthSoundCues.play(level, Vec3.atCenterOf(target), EarthSoundCues.familyOf(abilityId), "impact", 0.8f, 0.9f);
            return true;
        }
    }

    /** How far beside a creature a landing block may be moved (cells, each horizontal axis). */
    static final int BESIDE_REACH = 2;

    /**
     * Where a landing block resolves: {@code landing} (or the cell above it when {@code landing}
     * holds a block), but never a cell that any living creature's box intersects - stone resolving
     * inside a creature entombs it (a rock-glove grip ending used to bury its target). Such a
     * landing moves to the nearest free, supported cell beside it on the same level (within
     * {@link #BESIDE_REACH}, nearest to where the construct came down); null when there is none,
     * and the construct crumbles.
     */
    @Nullable
    private BlockPos landingCell(EarthEditSession session, BlockPos landing) {
        if (freeFor(session, landing)) return landing;
        if (!session.isPlaceable(landing) && freeFor(session, landing.above())) return landing.above();
        BlockPos best = null;
        double bestDist = Double.POSITIVE_INFINITY;
        for (int dx = -BESIDE_REACH; dx <= BESIDE_REACH; dx++) {
            for (int dz = -BESIDE_REACH; dz <= BESIDE_REACH; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockPos c = landing.offset(dx, 0, dz);
                if (!freeFor(session, c)) continue;
                BlockPos below = c.below();
                if (level().getBlockState(below).getCollisionShape(level(), below).isEmpty()) continue;
                double ddx = c.getX() + 0.5 - getX();
                double ddz = c.getZ() + 0.5 - getZ();
                double d = ddx * ddx + ddz * ddz;
                if (d < bestDist) {
                    bestDist = d;
                    best = c;
                }
            }
        }
        return best;
    }

    /** Placeable, and no living creature's box reaches into the cell. */
    private boolean freeFor(EarthEditSession session, BlockPos pos) {
        return session.isPlaceable(pos)
                && level().getEntitiesOfClass(LivingEntity.class, new AABB(pos), LivingEntity::isAlive).isEmpty();
    }

    /** Earth bomb impact: area knockdown and a 3x3 crater; returns where the bomb block settles. */
    private BlockPos detonate(ServerLevel level, @Nullable ServerPlayer owner, BlockPos struck) {
        Vec3 centre = Vec3.atCenterOf(struck.above());
        DamageSource source = EarthDamage.source(level, this, owner);
        for (LivingEntity t : Targeting.sphere(level, centre, bombRadius, owner)) {
            t.hurt(source, damage);
            HitReactions.overrideQueued(t, HitReaction.KNOCKDOWN);
        }
        EarthConstructVfx.blast(level, centre, level.getBlockState(struck), bombRadius);
        EarthSoundCues.hero(level, centre, "earthquake_thud", 1.0f, 1.0f);
        bombArmed = false;
        if (owner == null) return struck.above();
        try (EarthEditSession s = EarthWorldEdit.begin(level, owner, abilityId, 9)) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) s.remove(struck.offset(dx, 0, dz), Direction.UP);
            }
        }
        return level.getBlockState(struck).isAir() ? struck : struck.above();
    }

    private void burst(ServerLevel level) {
        if (chunk) EarthConstructVfx.chunkBroke(level, centre(), carried());
        // a small phantom (a hopping ripple rock, a floor lump) is a visual only: it sinks back without a burst of its own,
        // so a ripple of 30 hops is not 30 breaks (fight feel 1.7: 3-8 puffs a burst)
        else if (!resolves && mass() < 0.25f) return;
        else EarthConstructVfx.shattered(level, centre(), carried(), mass());
    }

    /** Breaks apart: grit of its own block, deleted, never dropped. */
    public void crumble() {
        if (isRemoved()) return;
        if (level() instanceof ServerLevel level) burst(level);
        discard();
    }

    /**
     * Shattered by an earth smash: chips and a thin dust that clears in {@link EarthLookMath#SLAB_DUST_LIFE_TICKS}
     * ticks (the same short puff as a breaking slab), so the counter reads and the frame clears fast. Deleted, never dropped.
     */
    public void smash() {
        if (isRemoved()) return;
        if (level() instanceof ServerLevel level) EarthConstructVfx.shattered(level, centre(), carried(), mass());
        discard();
    }

    /**
     * Cut in two or more by an air crescent flying along {@code heading} (fight feel 2.4): the rock is replaced by
     * {@link EarthLookMath#splitSlabs} thrown slabs that tumble apart sideways ({@link EarthLookMath#splitVelocities}), drawn as flat slices
     * (thin across the cut). The small flat dust puff is {@code AirVfx#rockSplit}. Deleted, never dropped; each slab breaks into a few chips where it
     * lands. Returns the slabs spawned (empty without an owner to bill them to).
     */
    public java.util.List<EarthBlockConstruct> splitAcross(Vec3 heading) {
        java.util.List<EarthBlockConstruct> out = new java.util.ArrayList<>();
        if (isRemoved() || !(level() instanceof ServerLevel level)) return out;
        ServerPlayer owner = owner();
        Vec3 at = centre();
        // The flat beige puff comes from AirVfx#rockSplit; no chip burst here, so nothing reads as an extra cube.
        if (owner != null) {
            double[][] v = EarthLookMath.splitVelocities(heading.x, heading.z, EarthLookMath.splitSlabs(renderScale()));
            for (double[] c : v) {
                EarthBlockConstruct piece = create(level, EarthEntities.EARTH_BLOCK.get(), owner,
                        at.subtract(0, 0.3, 0), carried(), abilityId == null ? "avatarbending:air_blades" : abilityId, CHUNK_LIFE);
                float thick = EarthLookMath.slabThickness(out.size());
                // the cut normal: perpendicular to the heading in XZ, as a yaw (forward = (-sin yaw, cos yaw))
                double nx = -heading.z, nz = heading.x;
                float yaw = (nx * nx + nz * nz) < 1e-8 ? 0f : (float) Math.toDegrees(Math.atan2(-nx, nz));
                piece.scaled(EarthLookMath.SLAB_FACE).slab(thick, yaw).tumble(new Vec3(c[0], c[1], c[2]));
                out.add(piece);
            }
        }
        discard();
        return out;
    }

    @Override
    protected void onExpire() {
        if (!(level() instanceof ServerLevel level)) return;
        if (mode() == Mode.PLATFORM || mode() == Mode.CONVERGE || !resolves) {
            burst(level);
            return;
        }
        BlockPos ground = EarthTargets.groundBelow(level, blockPosition(), 8);
        if (ground == null || !resolveAt(ground.above(), Direction.UP)) burst(level);
    }

    /** Any player's blow (the owner's included) breaks the rock: it is deleted, never dropped. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved()) return false;
        if (source.getEntity() instanceof Player) {
            crumble();
            return true;
        }
        return false;
    }

    @Override
    public boolean isPickable() { return !isRemoved(); }

    /** A player's melee swing reaches {@link #hurt} only for an attackable entity. */
    @Override
    public boolean isAttackable() { return true; }

    @Override
    public boolean canBeCollidedWith() { return mode() == Mode.PLATFORM; }

    // ---------------------------------------------------------------- sync + save

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_STATE, Blocks.STONE.defaultBlockState());
        this.entityData.define(DATA_MODE, (byte) Mode.FALL.ordinal());
        this.entityData.define(DATA_SCALE, 1f);
        this.entityData.define(DATA_HAND, false);
        this.entityData.define(DATA_BEND, 0f);
        this.entityData.define(DATA_SHARD, false);
        this.entityData.define(DATA_BALL, false);
        this.entityData.define(DATA_STRETCH, new org.joml.Vector3f(1f, 1f, 1f));
        this.entityData.define(DATA_LOOK, (byte) 0);
        this.entityData.define(DATA_SLAB, 0f);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Carried")) {
            setCarried(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound("Carried")));
        }
        Mode[] all = Mode.values();
        Mode saved = all[Math.max(0, Math.min(tag.getByte("Mode"), all.length - 1))];
        // Held modes need a live owner or target a reload cannot restore: they fall instead.
        setMode(saved == Mode.FLY || saved == Mode.PLATFORM ? saved : Mode.FALL);
        velocity = new Vec3(tag.getDouble("VX"), tag.getDouble("VY"), tag.getDouble("VZ"));
        damage = tag.getFloat("Damage");
        knockback = tag.getDouble("Knockback");
        resolves = tag.getBoolean("Resolves") && saved != Mode.CONVERGE;
        if (tag.contains("EarthAbility")) abilityId = tag.getString("EarthAbility");
        setRenderScale(tag.contains("Scale") ? tag.getFloat("Scale") : 1f);
        this.entityData.set(DATA_HAND, tag.getBoolean("Hand"));
        crumples = tag.getBoolean("Bent");
        this.entityData.set(DATA_SHARD, tag.getBoolean("Shard"));
        this.entityData.set(DATA_BALL, tag.getBoolean("Ball"));
        setStretch(tag.contains("StretchX") ? tag.getFloat("StretchX") : 1f,
                tag.contains("StretchY") ? tag.getFloat("StretchY") : 1f,
                tag.contains("StretchZ") ? tag.getFloat("StretchZ") : 1f);
        this.entityData.set(DATA_LOOK, (byte) RockShapes.fromOrdinal(tag.getByte("Look")).ordinal());
        this.entityData.set(DATA_SLAB, tag.getFloat("Slab"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Carried", NbtUtils.writeBlockState(carried()));
        tag.putByte("Mode", (byte) mode().ordinal());
        tag.putDouble("VX", velocity.x);
        tag.putDouble("VY", velocity.y);
        tag.putDouble("VZ", velocity.z);
        tag.putFloat("Damage", damage);
        tag.putDouble("Knockback", knockback);
        tag.putBoolean("Resolves", resolves);
        tag.putString("EarthAbility", abilityId);
        tag.putFloat("Scale", renderScale());
        tag.putFloat("Slab", slabThickness());
        tag.putBoolean("Hand", isHand());
        tag.putBoolean("Bent", crumples);
        tag.putBoolean("Shard", isShard());
        tag.putBoolean("Ball", isBall());
        org.joml.Vector3f st = stretch();
        tag.putFloat("StretchX", st.x);
        tag.putFloat("StretchY", st.y);
        tag.putFloat("StretchZ", st.z);
        tag.putByte("Look", (byte) look().ordinal());
    }
}
