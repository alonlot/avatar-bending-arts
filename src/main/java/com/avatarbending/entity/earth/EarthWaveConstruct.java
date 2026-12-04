package com.avatarbending.entity.earth;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.combat.HitReaction;
import com.avatarbending.server.combat.HitReactions;
import com.avatarbending.core.earth.EarthWavePalisade;
import com.avatarbending.core.earth.EarthWaveRules;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.registry.EarthEntities;
import com.avatarbending.world.earth.EarthDamage;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthPulseKind;
import com.avatarbending.world.earth.EarthPulses;
import com.avatarbending.world.earth.EarthSoundCues;
import com.avatarbending.world.earth.EarthTargets;
import com.avatarbending.world.earth.EarthWaveVfx;
import com.avatarbending.world.earth.EarthWorldEdit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Earth Wave's moving earth (earth spec #8), one entity in three modes:
 * <ul>
 *   <li>{@link Mode#WAVE} - canon <i>earth wave / earth skating</i>: a churning crest of the
 *       ground's own blocks rises under the bender and carries them along their look over the
 *       terrain (rolls up one block, follows drops of up to three, breaks against anything taller
 *       or a ceiling). It costs enormous energy - chi every tick - and the slightest distraction
 *       loses control: any damage to the rider collapses it ({@code EarthWaveEvents}). Creatures
 *       in its path are bumped aside. The ground is left as it was (the crest is a construct).</li>
 *   <li>{@link Mode#SURGE} - General Fong's outward surge: a riderless, three-wide crest forced
 *       away along the ground, throwing back every creature it meets, crashing into a two-high
 *       berm of real earth where it ends.</li>
 *   <li>{@link Mode#ELEVATOR} - canon <i>earth elevator</i>: the chunk of ground the bender stood
 *       on, grinding up a vertical face with them on it; at the top it sets into the face as a
 *       real ledge block flush with its top.</li>
 * </ul>
 * The position is driven entirely by the server (no controlling passenger); the rider is moved
 * by vanilla's passenger positioning on both sides, standing on the crest's top
 * ({@link #crestTop()}).
 */
public class EarthWaveConstruct extends BendingConstruct {
    public enum Mode { WAVE, SURGE, ELEVATOR }

    private static final EntityDataAccessor<BlockState> DATA_STATE =
            SynchedEntityData.defineId(EarthWaveConstruct.class, EntityDataSerializers.BLOCK_STATE);
    /** The ground the crest rolled off last: drawn as the chunks churning behind it. */
    private static final EntityDataAccessor<BlockState> DATA_TRAIL =
            SynchedEntityData.defineId(EarthWaveConstruct.class, EntityDataSerializers.BLOCK_STATE);
    private static final EntityDataAccessor<Byte> DATA_MODE =
            SynchedEntityData.defineId(EarthWaveConstruct.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> DATA_SCALE =
            SynchedEntityData.defineId(EarthWaveConstruct.class, EntityDataSerializers.FLOAT);
    /** Current speed (blocks per tick), for the renderer's churn rate. */
    private static final EntityDataAccessor<Float> DATA_SPEED =
            SynchedEntityData.defineId(EarthWaveConstruct.class, EntityDataSerializers.FLOAT);

    /** Surge drawn as the Dai Li palisade (a fence of planks) instead of three low crests. */
    private static final EntityDataAccessor<Boolean> DATA_PALISADE =
            SynchedEntityData.defineId(EarthWaveConstruct.class, EntityDataSerializers.BOOLEAN);

    public static final float CHI_PER_TICK = 0.4f;
    static final float BUMP_DAMAGE = 2f;
    static final double SURGE_SPEED = 0.7;
    static final int SURGE_BERM = 2;
    static final int LOOP_EVERY = 12;
    /** Ticks between two camera rumbles while riding or climbing. */
    static final int RUMBLE_EVERY = 6;
    /** How fast the drawn crest follows a step up or down (blocks per tick). */
    private static final double CLIMB_PER_TICK = 0.34;
    private static final double DROP_PER_TICK = 0.5;
    /** Heading follows the rider's look with this much of the difference per tick (a carve, not a snap). */
    private static final double TURN = 0.3;

    private Vec3 heading = new Vec3(0, 0, 1);
    private double topSpeed = EarthWaveRules.TAP_TOP_SPEED;
    private int ridden;
    private int starved;
    private int groundTop;
    @Nullable private BlockPos lastGround;
    private String earthAbilityId = "avatarbending:earth_wave";
    // surge
    private Vec3 surgeEnd = Vec3.ZERO;
    private double surgeLength;
    private double travelled;
    private float surgeDamage;
    // elevator
    private double baseY;
    private int liftTotal;
    private double risen;
    private Direction face = Direction.NORTH;
    @Nullable private BlockPos ledge;
    /** Elevator: the cell the chunk was taken from (where it goes back to when it is not set as a ledge). */
    @Nullable private BlockPos source;

    public EarthWaveConstruct(EntityType<? extends EarthWaveConstruct> type, Level level) {
        super(type, level);
    }

    // ---------------------------------------------------------------- launchers

    /** Raises a wave under {@code rider} (standing on {@code groundTop}) and puts them on it. */
    public static EarthWaveConstruct ride(ServerLevel level, ServerPlayer rider, BlockState ground, int groundTop,
                                          int life, float charge, String abilityId) {
        Vec3 dir = EarthTargets.horizontalLook(rider);
        EarthWaveConstruct wave = BendingConstruct.spawn(level, EarthEntities.EARTH_WAVE.get(), rider,
                new ResourceLocation(abilityId), new Vec3(rider.getX(), groundTop, rider.getZ()), life, w -> {
                    w.setMode(Mode.WAVE);
                    w.setCarried(ground);
                    w.entityData.set(DATA_TRAIL, ground);
                    w.entityData.set(DATA_SCALE, EarthWaveRules.crestScale(charge));
                    w.heading = dir;
                    w.topSpeed = EarthWaveRules.topSpeed(charge);
                    w.groundTop = groundTop;
                    w.earthAbilityId = abilityId;
                    w.face(dir);
                });
        rider.startRiding(wave, true);
        return wave;
    }

    /** Forces a riderless three-wide crest {@code length} blocks along {@code dir} from {@code start}. */
    public static EarthWaveConstruct surge(ServerLevel level, ServerPlayer owner, BlockState ground, Vec3 start,
                                           Vec3 dir, int length, float damage, String abilityId) {
        return surge(level, owner, ground, start, dir, length, damage, abilityId, false);
    }

    /** As {@link #surge(ServerLevel, ServerPlayer, BlockState, Vec3, Vec3, int, float, String)}; {@code palisade} draws a fence of planks. */
    public static EarthWaveConstruct surge(ServerLevel level, ServerPlayer owner, BlockState ground, Vec3 start,
                                           Vec3 dir, int length, float damage, String abilityId, boolean palisade) {
        Vec3 from = start.add(dir);
        BlockPos g = EarthTargets.groundBelow(level, BlockPos.containing(from.x, start.y + 0.5, from.z),
                EarthWaveRules.MAX_STEP_DOWN);
        int top = g == null ? (int) Math.floor(start.y) : g.getY() + 1;
        int life = (int) Math.ceil(length / SURGE_SPEED) + 10;
        return BendingConstruct.spawn(level, EarthEntities.EARTH_WAVE.get(), owner, new ResourceLocation(abilityId),
                new Vec3(from.x, top, from.z), life, w -> {
                    w.setMode(Mode.SURGE);
                    w.setCarried(g == null ? ground : level.getBlockState(g));
                    w.entityData.set(DATA_TRAIL, ground);
                    w.entityData.set(DATA_SCALE, 1.2f);
                    w.entityData.set(DATA_PALISADE, palisade);
                    w.heading = dir;
                    w.groundTop = top;
                    w.surgeLength = length;
                    w.surgeEnd = start.add(dir.scale(length + 1));
                    w.surgeDamage = damage;
                    w.earthAbilityId = abilityId;
                    w.face(dir);
                });
    }

    /**
     * Grinds the chunk taken out of {@code chunkCell} (the block the rider stood on) up the face
     * in direction {@code face}, {@code height} blocks, with the rider on top.
     */
    public static EarthWaveConstruct elevator(ServerLevel level, ServerPlayer rider, BlockState chunk, BlockPos chunkCell,
                                              Direction face, int height, String abilityId) {
        double top = chunkCell.getY() + 1.0;
        double y = top - EarthWaveRules.CREST_HEIGHT;
        int life = 40 + height * 12;
        EarthWaveConstruct lift = BendingConstruct.spawn(level, EarthEntities.EARTH_WAVE.get(), rider,
                new ResourceLocation(abilityId), new Vec3(chunkCell.getX() + 0.5, y, chunkCell.getZ() + 0.5), life, w -> {
                    w.setMode(Mode.ELEVATOR);
                    w.setCarried(chunk);
                    w.entityData.set(DATA_TRAIL, chunk);
                    w.entityData.set(DATA_SCALE, 1f);
                    w.baseY = y;
                    w.liftTotal = height;
                    w.face = face;
                    w.ledge = chunkCell.above(height);
                    w.source = chunkCell.immutable();
                    w.earthAbilityId = abilityId;
                    w.face(new Vec3(face.getStepX(), 0, face.getStepZ()));
                });
        rider.startRiding(lift, true);
        return lift;
    }

    // ---------------------------------------------------------------- state

    public BlockState carried() { return this.entityData.get(DATA_STATE); }

    public BlockState trail() { return this.entityData.get(DATA_TRAIL); }

    public Mode mode() {
        Mode[] all = Mode.values();
        return all[Math.max(0, Math.min(this.entityData.get(DATA_MODE), all.length - 1))];
    }

    public float crestScale() { return this.entityData.get(DATA_SCALE); }

    public float speed() { return this.entityData.get(DATA_SPEED); }

    /** True for a surge drawn as the Dai Li palisade (a fence of thin planks). */
    public boolean palisade() { return this.entityData.get(DATA_PALISADE); }

    /** Height of the crest's top above the entity's feet: where the rider stands. */
    public double crestTop() {
        return mode() == Mode.ELEVATOR ? EarthWaveRules.CREST_HEIGHT : EarthWaveRules.CREST_HEIGHT * crestScale();
    }

    /** The unit direction the crest is travelling (server; the client reads the entity's yaw). */
    public Vec3 heading() { return heading; }

    /** Elevator: blocks still to climb. */
    public double remainingLift() { return Math.max(0, liftTotal - risen); }

    private void setMode(Mode mode) { this.entityData.set(DATA_MODE, (byte) mode.ordinal()); }

    private void setCarried(BlockState state) { this.entityData.set(DATA_STATE, state); }

    private void face(Vec3 dir) {
        float yaw = (float) (Mth.atan2(-dir.x, dir.z) * Mth.RAD_TO_DEG);
        setYRot(yaw);
        this.yRotO = yaw;
    }

    // ---------------------------------------------------------------- tick

    @Override
    protected void constructTick() {
        ServerLevel level = (ServerLevel) level();
        switch (mode()) {
            case WAVE -> tickWave(level);
            case SURGE -> tickSurge(level);
            case ELEVATOR -> tickElevator(level);
        }
    }

    private void tickWave(ServerLevel level) {
        if (!(getFirstPassenger() instanceof ServerPlayer rider) || !rider.isAlive()) {
            collapse();
            return;
        }
        if (!pay(rider)) {
            collapse();
            return;
        }
        ridden++;
        Vec3 look = EarthTargets.horizontalLook(rider);
        Vec3 turned = heading.add(look.subtract(heading).scale(TURN));
        heading = turned.lengthSqr() < 1.0E-4 ? look : turned.normalize();
        face(heading);
        double speed = EarthWaveRules.speedAt(ridden, topSpeed);
        this.entityData.set(DATA_SPEED, (float) speed);
        if (!advance(level, speed, true, rider)) return;
        EarthWaveVfx.crest(level, position(), heading, carried(), trail(), crestScale(), speed, ridden);
        if (ridden % RUMBLE_EVERY == 1) EarthWaveVfx.rumble(vfx(), position(), speed);
        if (ridden == 1 || ridden % LOOP_EVERY == 0) {
            EarthSoundCues.play(level, position(), "earth_wave", "loop", 0.8f, EarthWaveRules.loopPitch(speed));
        }
        if (ridden % (LOOP_EVERY * 2) == 6) {
            EarthSoundCues.hero(level, position(), "earth_grind_loop", 0.5f, EarthWaveRules.loopPitch(speed));
        }
        Vec3 side = new Vec3(heading.z, 0, -heading.x);
        AABB ahead = getBoundingBox().inflate(0.3, 1.0, 0.3).move(heading.x * 0.9, 0, heading.z * 0.9);
        for (LivingEntity hit : hitOnce(ahead, BUMP_DAMAGE, EarthDamage.source(level, this, rider))) {
            double s = hit.position().subtract(position()).dot(side) >= 0 ? 1 : -1;
            // the crest bumps them aside: a skid (no raw push)
            HitReactions.overrideQueued(hit, HitReaction.SKID);
            EarthWaveVfx.bump(level, hit.position().add(0, 0.6, 0), carried());
        }
    }

    private void tickSurge(ServerLevel level) {
        double speed = SURGE_SPEED;
        this.entityData.set(DATA_SPEED, (float) speed);
        ridden++;
        if (!advance(level, speed, false, null)) return;
        travelled += speed;
        boolean fence = palisade();
        if (fence) EarthWaveVfx.palisade(level, position(), heading, carried(), ridden);
        else EarthWaveVfx.surge(level, position(), heading, carried(), ridden);
        ServerPlayer owner = owner();
        Vec3 across = new Vec3(heading.z, 0, -heading.x);
        double half = fence ? EarthWavePalisade.REACH_HALF : 1.6;
        AABB box = new AABB(position().add(across.scale(half)), position().subtract(across.scale(half)))
                .inflate(0.5, 0, 0.5).expandTowards(0, fence ? 2.2 : 1.8, 0).move(heading.scale(0.6));
        boolean struck = false;
        for (LivingEntity hit : hitOnce(box, surgeDamage, EarthDamage.source(level, this, owner))) {
            struck = true;
            strike(level, hit);
        }
        if (fence && struck) {
            // The planks break apart on the first creature: everything in the flying splinters' path is struck too.
            for (LivingEntity hit : hitOnce(box.move(heading.scale(1.6)), surgeDamage, EarthDamage.source(level, this, owner))) {
                strike(level, hit);
            }
            breakPalisade(level);
            discard();
            return;
        }
        if (travelled >= surgeLength) berm(level, surgeEnd);
    }

    private void strike(ServerLevel level, LivingEntity hit) {
        // the surge is a heavy hit: knockdown along its travel (the reaction replaces the raw knockback)
        HitReactions.overrideQueued(hit, HitReaction.KNOCKDOWN);
        EarthWaveVfx.impact(level, hit.position().add(0, 0.8, 0), carried());
        EarthWaveVfx.slam(vfx(), hit.position(), 0.4f, null);
        EarthSoundCues.play(level, hit.position(), "earth_wave", "impact", 1.0f, 1.0f);
    }

    /** The palisade breaks apart: each plank is flung up and outward as two tumbling chunks, with a burst of splinters. */
    private void breakPalisade(ServerLevel level) {
        if (!palisade()) return;
        ServerPlayer owner = owner();
        Vec3 across = new Vec3(heading.z, 0, -heading.x);
        RandomSource r = level.random;
        for (int i = 0; i < EarthWavePalisade.PLANKS; i++) {
            float off = EarthWavePalisade.offset(i);
            Vec3 foot = position().add(across.scale(off)).add(heading.scale(EarthWavePalisade.topLean(i) * 0.5));
            EarthWaveVfx.impact(level, foot.add(0, EarthWavePalisade.height(i) * 0.5, 0), carried());
            if (owner == null) continue;
            for (int c = 0; c < 2; c++) {
                Vec3 v = heading.scale(0.35 + 0.25 * r.nextDouble())
                        .add(across.scale(off * 0.22 + (r.nextDouble() - 0.5) * 0.25))
                        .add(0, 0.55 + 0.35 * r.nextDouble() + 0.15 * c, 0);
                EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), owner,
                        foot.add(0, 0.5 + 0.9 * c, 0), carried(), earthAbilityId, EarthBlockConstruct.CHUNK_LIFE)
                        .drawScale(0.5f, 0.6f, 0.4f).flung(v);
            }
        }
        EarthSoundCues.play(level, position(), "earth_wave", "impact", 1.0f, 0.7f);
    }

    private void tickElevator(ServerLevel level) {
        double step = EarthWaveRules.elevatorSpeed(risen, liftTotal);
        this.entityData.set(DATA_SPEED, (float) step);
        risen = Math.min(liftTotal, risen + step);
        setPos(getX(), baseY + risen, getZ());
        ridden++;
        BlockPos faceCell = BlockPos.containing(getX() + face.getStepX(), getY() + crestTop() - 0.5, getZ() + face.getStepZ());
        EarthWaveVfx.grind(level, faceCell, face, level.getBlockState(faceCell), carried(), getY() + crestTop(), ridden);
        if (ridden % RUMBLE_EVERY == 1) EarthWaveVfx.grindRumble(vfx(), position());
        if (ridden == 1 || ridden % 6 == 0) {
            EarthSoundCues.play(level, position(), "earth_wave", "loop", 0.9f, 0.85f + 0.35f * (float) (risen / Math.max(1, liftTotal)));
        }
        if (risen >= liftTotal) arrive(level);
    }

    /**
     * Moves the crest {@code speed} blocks along the heading over the terrain. Returns false when
     * it broke (against a wall, off a cliff, or starved of earth) and is gone.
     */
    private boolean advance(ServerLevel level, double speed, boolean ridden, @Nullable ServerPlayer rider) {
        double nx = getX() + heading.x * speed;
        double nz = getZ() + heading.z * speed;
        BlockPos probe = BlockPos.containing(nx, groundTop + EarthWaveRules.MAX_STEP_UP + 0.5, nz);
        BlockPos ground = EarthTargets.groundBelow(level, probe,
                EarthWaveRules.MAX_STEP_UP + EarthWaveRules.MAX_STEP_DOWN);
        Integer rise = ground == null ? null : ground.getY() + 1 - groundTop;
        boolean clear = ground != null && headroom(level, ground, ridden ? 3 : 1);
        if (ground != null && !level.getFluidState(ground.above()).isEmpty()) clear = false;
        EarthWaveRules.Step step = EarthWaveRules.step(rise, clear);
        if (step == EarthWaveRules.Step.BLOCKED || step == EarthWaveRules.Step.CLIFF) {
            if (mode() == Mode.SURGE) {
                berm(level, position().add(heading.scale(step == EarthWaveRules.Step.BLOCKED ? 0.0 : -0.5)));
            } else {
                crash(level, rider, step == EarthWaveRules.Step.BLOCKED);
            }
            return false;
        }
        if (!ground.equals(lastGround)) {
            lastGround = ground.immutable();
            BlockState under = level.getBlockState(ground);
            if (EarthTargets.bendableAt(level, ground)) {
                starved = 0;
                if (under != carried()) {
                    this.entityData.set(DATA_TRAIL, carried());
                    setCarried(under);
                }
            } else if (++starved > EarthWaveRules.MAX_STARVED) {
                crash(level, rider, false);
                return false;
            }
            if (rider != null) EarthPulses.deliver(level, ground, rider, EarthPulseKind.WAVE);
            EarthWaveVfx.churn(level, ground, under);
        }
        groundTop = ground.getY() + 1;
        double y = getY();
        double ny = y < groundTop ? Math.min(groundTop, y + CLIMB_PER_TICK) : Math.max(groundTop, y - DROP_PER_TICK);
        setPos(nx, ny, nz);
        return true;
    }

    private static boolean headroom(ServerLevel level, BlockPos ground, int cells) {
        for (int i = 1; i <= cells; i++) {
            BlockPos p = ground.above(i);
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) return false;
        }
        return true;
    }

    private boolean pay(ServerPlayer rider) {
        if (rider.getAbilities().instabuild) return true;
        BenderState state = BenderData.of(rider).resolve().map(BenderData::state).orElse(null);
        if (state == null) return false;
        if (state.avatar().inAvatarState()) return true;
        return state.chi().spend(CHI_PER_TICK);
    }

    // ---------------------------------------------------------------- endings

    /** The wave breaks (a wall ahead, a drop, no earth left): it crumbles and the rider is thrown off. */
    private void crash(ServerLevel level, @Nullable ServerPlayer rider, boolean againstWall) {
        Vec3 front = position().add(heading.scale(0.8)).add(0, 0.5, 0);
        EarthWaveVfx.impact(level, front, carried());
        if (againstWall) EarthWaveVfx.slam(vfx(), front, 0.5f, lastGround);
        EarthSoundCues.play(level, front, "earth_wave", "impact", 1.0f, againstWall ? 0.8f : 1.0f);
        if (againstWall) EarthSoundCues.hero(level, front, "earthquake_thud", 0.6f, 1.3f);
        ejectPassengers();
        if (rider != null) {
            rider.setDeltaMovement(heading.scale(againstWall ? -0.2 : 0.3).add(0, 0.3, 0));
            rider.hurtMarked = true;
        }
        EarthWaveVfx.collapse(level, position(), carried(), trail(), crestScale());
        discard();
    }

    /**
     * The bender loses control (Concentration: any damage; or no chi left, or the rider stepped
     * off): the crest falls apart and the rider is dropped where they are. An elevator's chunk
     * drops as a falling rock that settles back into the ground.
     */
    public void collapse() {
        if (isRemoved()) return;
        ejectPassengers();
        if (level() instanceof ServerLevel level) {
            if (mode() == Mode.ELEVATOR) dropChunk(level);
            EarthWaveVfx.collapse(level, position(), carried(), trail(), crestScale());
            EarthSoundCues.play(level, position(), "earth_wave", "impact", 0.7f, 1.2f);
        }
        discard();
    }

    /**
     * The elevator's chunk goes back: a falling rock that settles into the ground while the bender is
     * about, and straight back into the hole it was taken from when they are gone (logged out, removed).
     */
    private void dropChunk(ServerLevel level) {
        ServerPlayer owner = owner();
        if (owner == null) {
            putBack(level);
            return;
        }
        EarthBlockConstruct.create(level, EarthEntities.EARTH_BLOCK.get(), owner,
                new Vec3(getX(), getY() + crestTop() - 1.0, getZ()), carried(), earthAbilityId, 200);
    }

    /** Ownerless restore of the taken chunk: its source cell, or the first free cell above it. */
    private void putBack(ServerLevel level) {
        if (source == null) return;
        for (int up = 0; up <= 3; up++) {
            if (EarthWorldEdit.restoreUnowned(level, source.above(up), carried())) return;
        }
    }

    /** Surge end: it crashes into a two-high berm of real earth, three wide, across its path. */
    private void berm(ServerLevel level, Vec3 at) {
        breakPalisade(level);
        ServerPlayer owner = owner();
        Direction across = Direction.getNearest(heading.z, 0, -heading.x);
        Direction back = Direction.getNearest(-heading.x, 0, -heading.z);
        BlockPos centre = BlockPos.containing(at.x, groundTop + 0.5, at.z);
        int raised = 0;
        if (owner != null) {
            try (EarthEditSession s = EarthWorldEdit.begin(level, owner, earthAbilityId, 24)) {
                for (int w = -1; w <= 1; w++) {
                    BlockPos col = EarthTargets.groundBelow(level, centre.relative(across, w), EarthWaveRules.MAX_STEP_DOWN);
                    if (col == null || !s.canBend(col)) continue;
                    BlockState state = level.getBlockState(col);
                    int got = s.raise(col, Direction.UP, SURGE_BERM);
                    if (got < SURGE_BERM && s.writesAllowed()) got += topUp(s, col, got, back);
                    if (got > 0) {
                        raised++;
                        EarthWaveVfx.berm(level, col, got, state, heading);
                    }
                }
            }
        }
        Vec3 c = Vec3.atBottomCenterOf(centre);
        EarthWaveVfx.impact(level, c.add(0, 1.0, 0), carried());
        EarthWaveVfx.slam(vfx(), c, raised > 0 ? 1f : 0.5f, raised > 0 ? centre.below().relative(Direction.getNearest(-heading.x, 0, -heading.z)) : null);
        EarthSoundCues.play(level, c, "earth_wave", "impact", 1.0f, raised > 0 ? 0.75f : 1.1f);
        if (raised > 0) EarthSoundCues.hero(level, c, "earthquake_thud", 0.7f, 1.2f);
        discard();
    }

    /**
     * Shallow ground (the raise needs a segment one deeper than the height): the rest of the berm
     * column is drawn out of the ground just in front of it on the bender's side and stacked on
     * top, conserving. Returns the blocks added.
     */
    private static int topUp(EarthEditSession s, BlockPos col, int raised, Direction back) {
        int added = 0;
        BlockPos trench = col.relative(back);
        for (int depth = 0; depth < 3 && raised + added < SURGE_BERM && s.writesAllowed(); depth++) {
            BlockPos src = trench.below(depth);
            if (!s.canBend(src)) break;
            BlockPos dest = col.above(raised + added + 1);
            if (!s.isPlaceable(dest)) break;
            EarthEditSession.Take take = s.take(src, Direction.UP);
            if (take.outcome() != EarthEditSession.Outcome.EDITED) break;
            if (s.place(dest, take.state(), Direction.UP) != EarthEditSession.Outcome.EDITED) {
                s.place(src, take.state(), Direction.UP);
                break;
            }
            added++;
        }
        return added;
    }

    /** Elevator top: the chunk sets into the face as a ledge flush with its top; the rider steps off. */
    private void arrive(ServerLevel level) {
        ServerPlayer owner = owner();
        boolean placed = false;
        if (ledge != null) {
            if (owner != null) {
                try (EarthEditSession s = EarthWorldEdit.begin(level, owner, earthAbilityId, 4)) {
                    placed = s.place(ledge, carried(), Direction.UP) == EarthEditSession.Outcome.EDITED;
                }
            } else {
                placed = EarthWorldEdit.restoreUnowned(level, ledge, carried());
            }
        }
        if (!placed) putBack(level); // never leave the hole the chunk was taken from
        Entity rider = getFirstPassenger();
        ejectPassengers();
        Vec3 top = new Vec3(getX(), baseY + liftTotal + crestTop(), getZ());
        if (rider != null) {
            if (placed) {
                rider.teleportTo(top.x, top.y, top.z);
            } else {
                // No ledge: step onto the face's top instead of dropping back down.
                rider.teleportTo(top.x + face.getStepX(), top.y, top.z + face.getStepZ());
            }
            rider.setDeltaMovement(Vec3.ZERO);
            rider.hurtMarked = true;
        }
        if (!placed) EarthWaveVfx.collapse(level, top.subtract(0, 0.5, 0), carried(), carried(), 1f);
        EarthWaveVfx.arrive(level, top, face, carried());
        EarthSoundCues.play(level, top, "earth_wave", "impact", 0.9f, 0.9f);
        discard();
    }

    @Override
    protected void onExpire() {
        if (!(level() instanceof ServerLevel level)) return;
        switch (mode()) {
            case WAVE -> {
                // The ride runs out: the crest settles back into the ground under the rider.
                ejectPassengers();
                EarthWaveVfx.collapse(level, position(), carried(), trail(), crestScale());
                EarthSoundCues.play(level, position(), "earth_wave", "impact", 0.6f, 1.1f);
            }
            case SURGE -> {
                if (!isRemoved()) berm(level, surgeEnd);
            }
            case ELEVATOR -> {
                if (risen >= liftTotal) arrive(level);
                else {
                    ejectPassengers();
                    dropChunk(level);
                }
            }
        }
    }

    // ---------------------------------------------------------------- riding

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return mode() != Mode.SURGE && getPassengers().isEmpty() && passenger instanceof Player;
    }

    /** Riders stand on the crest's top (cancelling the player's own -0.35 sitting offset). */
    @Override
    public double getPassengersRidingOffset() {
        return crestTop() + 0.35;
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    /** Dropped where they are (on the crest), never teleported to a "safe" spot beside it. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return new Vec3(getX(), getY() + crestTop(), getZ());
    }

    @Override
    public boolean isPickable() { return false; }

    // ---------------------------------------------------------------- sync + save

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_STATE, Blocks.DIRT.defaultBlockState());
        this.entityData.define(DATA_TRAIL, Blocks.DIRT.defaultBlockState());
        this.entityData.define(DATA_MODE, (byte) Mode.WAVE.ordinal());
        this.entityData.define(DATA_SCALE, 1f);
        this.entityData.define(DATA_SPEED, 0f);
        this.entityData.define(DATA_PALISADE, false);
    }

    /** A wave cannot survive a reload: its rider (and the bender's concentration) is gone. */
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.life = 0;
    }
}
