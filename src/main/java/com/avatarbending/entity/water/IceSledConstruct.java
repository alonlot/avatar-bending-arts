package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.IceSledVfx;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.ability.water.WaterWorldEdit;
import com.avatarbending.core.water.IceSledRules;
import com.avatarbending.core.water.PhaseChangeRules;
import com.avatarbending.registry.WaterEntities;
import com.avatarbending.core.water.WaterPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * #9 Ice Sled. Canon: <i>ice sled</i>, <i>slip over ice</i>, <i>water gliding</i>,
 * <i>mist-stepping</i>.
 * <ul>
 *   <li>{@link Kind#SLED}: a sled / surfboard of ice the bender rides (a server-driven vehicle,
 *       vanilla collision and gravity). It runs where the rider looks, slips faster over ice, and
 *       freezes the water ahead of it into a short-lived lane - Katara's surfboard at the Serpent's
 *       Pass. Running into a wall shatters it; the rider stepping off (sneak) ends it.</li>
 *   <li>{@link Kind#MIST_STEP}: rides along with the bender; whenever the bender is off the ground
 *       over air or water, a short-lived ice pillar forms under the next footfall
 *       ({@value IceSledRules#MIST_ICE_TICKS} ticks) - the waterbending derivative of the Flying Opera
 *       Company's dust-stepping.</li>
 * </ul>
 */
public class IceSledConstruct extends WaterConstruct {
    public enum Kind { SLED, MIST_STEP, PILLAR, BOAT_JET }

    private static final EntityDataAccessor<Integer> DATA_KIND =
            SynchedEntityData.defineId(IceSledConstruct.class, EntityDataSerializers.INT);

    private static final String FAMILY = "ice_sled";
    private static final double GRAVITY = 0.08;
    /**
     * Where the rider's seat sits above the sled's feet: a player is drawn 0.35 below its seat, so the rider's feet end
     * on the top face of the board the client draws (about 0.22 up), standing on it rather than sunk in the floor.
     */
    public static final double RIDE_HEIGHT = 0.57;

    private double fall;
    private int steps;
    /** Where the last mist-step platform formed (x, z), so footfalls are spaced out. */
    private Vec3 lastStep;
    private static final double MIST_STEP_SPACING = 1.3;

    public IceSledConstruct(EntityType<? extends IceSledConstruct> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_KIND, Kind.SLED.ordinal());
    }

    public void setup(Kind kind) { this.entityData.set(DATA_KIND, (kind == null ? Kind.SLED : kind).ordinal()); }

    /** The kind, synced so the client draws a mist-step pillar as ice and the sled as a board. */
    public Kind kind() { return Kind.values()[Math.max(0, Math.min(Kind.values().length - 1, this.entityData.get(DATA_KIND)))]; }

    /** Ice pillars placed by mist-stepping so far. */
    public int steps() { return steps; }

    /** The sled is a flat ice board (drawn as ice); mist-stepping is only cold vapour. */
    @Override public boolean rendersAsBlock() { return kind() == Kind.SLED; }

    /** A pillar is drawn by the client only; it carries no cold vapour of its own. */
    @Override protected boolean usesConstructVfx() { return kind() != Kind.PILLAR && kind() != Kind.BOAT_JET; }

    @Override
    public double getPassengersRidingOffset() { return RIDE_HEIGHT; }

    @Override
    protected boolean canAddPassenger(Entity passenger) { return kind() == Kind.SLED && getPassengers().isEmpty(); }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        if (owner == null || owner.level() != level()) {
            collapse();
            return;
        }
        if (kind() == Kind.PILLAR) return; // stands for its life, then melts with the ice under it
        if (kind() == Kind.MIST_STEP) mistStep((ServerLevel) level(), owner);
        else if (kind() == Kind.BOAT_JET) boatJet((ServerLevel) level(), owner);
        else sled((ServerLevel) level(), owner);
    }

    /**
     * The water jet of a boat ride: while the caster still sits in a vanilla boat, the boat is pushed along the caster's
     * heading at {@link IceSledRules#BOAT_SPEED} with a white wake jet streaming from its stern. A boat that runs into
     * something ends the push with a clean splash; the caster leaving the boat ends it quietly.
     * <p>A boat carrying a connected player is driven by that player's client, so the server only hands it the motion
     * (a vanilla motion packet, applied each tick); a boat whose rider has no connection (a test player) is moved here.
     */
    private void boatJet(ServerLevel level, ServerPlayer owner) {
        if (!(owner.getVehicle() instanceof Boat boat) || !boat.isAlive()) {
            discard();
            return;
        }
        setPos(boat.getX(), boat.getY(), boat.getZ());
        // The effects hang on the boat itself (the entity the rider's client always tracks), not on this marker.
        com.avatarbending.ability.VfxEmitter jet = com.avatarbending.network.ServerVfxEmitter.forEntity(boat, owner, abilityId());
        double speed = IceSledRules.BOAT_SPEED;
        double[] step = IceSledRules.boatStep(owner.getYRot(), speed);
        Vec3 heading = new Vec3(step[0], 0, step[1]).normalize();
        boat.setYRot(owner.getYRot());
        if (tickCount > 2 && boat.horizontalCollision) {
            jet.play(IceSledVfx.boatBurst(boat.position().add(heading.scale(0.9)).add(0, 0.3, 0), heading.reverse(), 0.8f));
            WaterSoundCues.play(level, boat.position(), WaterSoundCues.Cue.SLED, 0.8f);
            discard();
            return;
        }
        if (isDriven(owner)) {
            boat.setDeltaMovement(step[0], boat.getDeltaMovement().y, step[1]);
            boat.hurtMarked = true;
        } else {
            boat.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(step[0], boat.isInWater() ? 0 : -0.05, step[1]));
        }
        owner.fallDistance = 0;
        if (tickCount % 2 == 0) jet.play(IceSledVfx.boatJet(boat.position(), heading, speed));
        if (tickCount % 20 == 1) WaterSoundCues.play(level, boat.position(), WaterSoundCues.Cue.SLED, 0.6f);
    }

    private static boolean isDriven(ServerPlayer owner) {
        return owner.connection != null && owner.connection.connection != null && owner.connection.connection.isConnected();
    }

    private void sled(ServerLevel level, ServerPlayer owner) {
        if (tickCount > 2 && !hasPassenger(owner)) {
            crack(level);
            return;
        }
        PhaseChangeRules.Freeze freeze = WaterCast.freezeOf(owner);
        Vec3 heading = Vec3.directionFromRotation(0, owner.getYRot());
        BlockState under = level.getBlockState(blockPosition().below());
        double speed = IceSledRules.speed(under.is(BlockTags.ICE));
        // Freeze the water ahead and under the sled into a lane before moving onto it.
        for (BlockPos p : new BlockPos[] {blockPosition().below(), BlockPos.containing(position().add(heading.scale(1.2))).below()}) {
            BlockState s = level.getBlockState(p);
            if (s.is(Blocks.WATER) && s.getFluidState().isSource() && level.getBlockState(p.above()).isAir()) {
                WaterWorldEdit.placeIce(level, owner, p, Direction.UP, WaterWorldEdit.budget(1), freeze, false,
                        IceSledRules.LANE_ICE_TICKS);
            }
        }
        fall = onGround() ? 0 : Math.max(-2, fall - GRAVITY);
        Vec3 move = heading.scale(speed).add(0, onGround() ? -0.05 : fall, 0);
        moveByDelta(move);
        owner.fallDistance = 0;
        if (horizontalCollision) {
            crack(level);
            return;
        }
        if (tickCount % 2 == 0) vfx().play(IceSledVfx.spray(position(), heading, speed));
        if (tickCount % 20 == 1) WaterSoundCues.play(level, position(), WaterSoundCues.Cue.SLED, 0.6f);
        if (tickCount % 40 == 1) WaterSoundCues.playFamily(level, position(), FAMILY, "loop", 0.4f);
    }

    /**
     * One small ice platform under a footfall, only where the caster is in the air over open water: the nearest water
     * source straight below (ground below ends the search), frozen in place at the water's own level. Ice is a solid,
     * so the next footfall in the same column finds ice and places nothing: the ice never stacks upward, and a new
     * platform waits until the caster has moved on past the last one.
     */
    private void mistStep(ServerLevel level, ServerPlayer owner) {
        setPos(owner.getX(), owner.getY(), owner.getZ());
        if (owner.onGround()) return;
        if (lastStep != null && lastStep.distanceToSqr(owner.getX(), 0, owner.getZ()) < MIST_STEP_SPACING * MIST_STEP_SPACING) return;
        Vec3 heading = Vec3.directionFromRotation(0, owner.getYRot());
        boolean placed = false;
        // The footfall under the caster and the one it is about to land on, a stride ahead: one small slab each.
        for (double ahead : new double[] {0.0, 1.4}) {
            placed |= freezeBelow(level, owner, BlockPos.containing(owner.getX() + heading.x * ahead, owner.getY(),
                    owner.getZ() + heading.z * ahead));
        }
        if (placed) lastStep = new Vec3(owner.getX(), 0, owner.getZ());
    }

    /** Freezes the water source below {@code top} (searching down through air); ground or ice below ends the search. */
    private boolean freezeBelow(ServerLevel level, ServerPlayer owner, BlockPos top) {
        for (int dy = 0; dy <= 3; dy++) {
            BlockPos p = top.below(dy);
            BlockState s = level.getBlockState(p);
            if (s.isAir()) continue;
            if (!(s.is(Blocks.WATER) && s.getFluidState().isSource())) return false;
            if (!WaterWorldEdit.placeIce(level, owner, p, Direction.UP, WaterWorldEdit.budget(1), WaterCast.freezeOf(owner),
                    false, IceSledRules.MIST_ICE_TICKS)) return false;
            steps++;
            IceSledConstruct pillar = WaterConstruct.spawnFor(level, WaterEntities.ICE_SLED.get(), owner, abilityId(),
                    new Vec3(p.getX() + 0.5, p.getY() + 1.0, p.getZ() + 0.5), IceSledRules.MIST_ICE_TICKS, WaterPhase.ICE, 0.5f);
            pillar.setup(Kind.PILLAR);
            vfx().play(IceSledVfx.step(Vec3.atCenterOf(p).add(0, 0.5, 0)));
            WaterSoundCues.play(level, Vec3.atCenterOf(p), WaterSoundCues.Cue.ICE_FREEZE, 0.4f);
            return true;
        }
        return false;
    }

    private void crack(ServerLevel level) {
        vfx().play(IceSledVfx.crash(position().add(0, 0.2, 0)));
        WaterSoundCues.play(level, position(), WaterSoundCues.Cue.ICE_SHATTER, 0.8f);
        ejectPassengers();
        discard();
    }

    @Override
    protected void onExpire() {
        if (kind() == Kind.SLED && level() instanceof ServerLevel server) {
            vfx().play(IceSledVfx.crash(position().add(0, 0.2, 0)));
            WaterSoundCues.play(server, position(), WaterSoundCues.Cue.ICE_SHATTER, 0.6f);
            ejectPassengers();
        }
    }

    @Override
    protected VfxSpec vfxSpec() {
        return IceSledVfx.mist(position()); // MIST_STEP (VAPOR); the block-drawn sled sends its own spray
    }

    @Override
    public void tick() {
        ServerPlayer owner = level().isClientSide ? null : waterOwner();
        if (owner != null && kind() == Kind.SLED) setYRot(owner.getYRot());
        super.tick();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setup(Kind.values()[Math.max(0, Math.min(Kind.values().length - 1, tag.getInt("Kind")))]);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", kind().ordinal());
    }
}
