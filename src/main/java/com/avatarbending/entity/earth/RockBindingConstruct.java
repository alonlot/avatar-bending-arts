package com.avatarbending.entity.earth;

import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthEditSession;
import com.avatarbending.world.earth.EarthParticles;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The visible rock of an earth binding (earth spec #6 <i>rock cuff</i>, <i>earth sinking</i>,
 * <i>slab shackles</i>; #4's trap glyph cuffs): a construct that hugs the bound creature and is
 * drawn with its carried block's own model (P-15) by {@code RockBindingRenderer} in one of three
 * {@link Shape}s - rock plates snapped round the ankles, the ground closed round a sunken body, or
 * two triangular slabs clapped over the arms. It holds nothing itself: {@link EarthBindings} does
 * the holding; the construct lives exactly as long as the binding and then breaks apart.
 *
 * <p>Arm slabs are real ground taken from beside the target ({@link #returnsTo}); when the slabs
 * let go they settle back into those holes through {@link EarthWorldEdit} if the holes are still
 * empty, otherwise they crumble. Never saved (the binding itself does not survive a restart), never
 * pickable, never drops anything.
 */
public class RockBindingConstruct extends BendingConstruct {

    public enum Shape {
        CUFFS, SINK, SINK_DEEP, SHACKLES,
        /** Earth Gauntlet (#4): rock sheathing the bender's right fist / both fists (drawn by a player layer). */
        GAUNTLET, GAUNTLETS,
        /** A refused shackle: the slabs rise beside a free target, lean in and fall short, then crumble. */
        SHACKLES_FAIL;

        /** True for the arm slabs, clapped on a target or failing short of it. */
        public boolean slabs() { return this == SHACKLES || this == SHACKLES_FAIL; }

        /** The sinking collars stay at the surface while the body goes down; the others ride the feet. */
        public boolean atSurface() { return this == SINK || this == SINK_DEEP || this == SHACKLES_FAIL; }

        /** A gauntlet sheathes the bender's own fists: no binding holds it, its life does. */
        public boolean gauntlet() { return this == GAUNTLET || this == GAUNTLETS; }
    }

    private static final EntityDataAccessor<BlockState> DATA_STATE =
            SynchedEntityData.defineId(RockBindingConstruct.class, EntityDataSerializers.BLOCK_STATE);
    private static final EntityDataAccessor<Byte> DATA_SHAPE =
            SynchedEntityData.defineId(RockBindingConstruct.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DATA_TARGET =
            SynchedEntityData.defineId(RockBindingConstruct.class, EntityDataSerializers.INT);

    @Nullable private UUID targetId;
    private final List<BlockPos> returnsTo = new ArrayList<>();
    private String abilityPath = "avatarbending:slab_shackles";

    public RockBindingConstruct(EntityType<? extends RockBindingConstruct> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /**
     * Spawns the rock of a binding on {@code target}. For {@link Shape#SINK} the construct stays at
     * {@code surfaceY} (the ground closes at the surface round the sunken body); the other shapes
     * ride the target's feet.
     */
    public static RockBindingConstruct create(ServerLevel level, EntityType<RockBindingConstruct> type,
                                              ServerPlayer owner, String abilityId, LivingEntity target,
                                              Shape shape, BlockState state, double surfaceY, int lifeTicks) {
        double y = shape.atSurface() ? surfaceY : target.getY();
        return BendingConstruct.spawn(level, type, owner, new ResourceLocation(abilityId),
                new Vec3(target.getX(), y, target.getZ()), lifeTicks, c -> {
                    c.entityData.set(DATA_STATE, state);
                    c.entityData.set(DATA_SHAPE, (byte) shape.ordinal());
                    c.entityData.set(DATA_TARGET, target.getId());
                    c.targetId = target.getUUID();
                    c.abilityPath = abilityId;
                });
    }

    /** Ground cells this construct's rock was taken from; it settles back into them when it lets go. */
    public RockBindingConstruct returnsTo(List<BlockPos> holes) {
        returnsTo.clear();
        for (BlockPos p : holes) returnsTo.add(p.immutable());
        return this;
    }

    public BlockState carried() { return this.entityData.get(DATA_STATE); }

    public Shape shape() {
        Shape[] all = Shape.values();
        int i = this.entityData.get(DATA_SHAPE);
        return all[Math.max(0, Math.min(i, all.length - 1))];
    }

    /** Network id of the bound creature (client side: what the renderer hugs). */
    public int targetEntityId() { return this.entityData.get(DATA_TARGET); }

    @Nullable
    public UUID targetUuid() { return targetId; }

    @Nullable
    private LivingEntity target() {
        if (targetId == null || !(level() instanceof ServerLevel server)) return null;
        Entity e = server.getEntity(targetId);
        return e instanceof LivingEntity living ? living : null;
    }

    /**
     * Client side only: the live gauntlet construct on each bender (entity id -> construct), filled by
     * the construct's own client tick, read by the player layer that draws the rock on the arms.
     */
    private static final Map<Integer, RockBindingConstruct> CLIENT_GAUNTLETS = new ConcurrentHashMap<>();

    /** The gauntlet rock on the bender with this entity id, if any (client side). */
    @Nullable
    public static RockBindingConstruct clientGauntletOn(int entityId) {
        RockBindingConstruct c = CLIENT_GAUNTLETS.get(entityId);
        if (c != null && c.isRemoved()) {
            CLIENT_GAUNTLETS.remove(entityId, c);
            return null;
        }
        return c;
    }

    /** Ticks this construct has left to live (a held gauntlet is refreshed every tick of the hold). */
    public RockBindingConstruct live(int ticks) {
        this.life = Math.max(1, ticks);
        return this;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && shape().gauntlet()) CLIENT_GAUNTLETS.put(targetEntityId(), this);
    }

    @Override
    public void onRemovedFromWorld() {
        super.onRemovedFromWorld();
        CLIENT_GAUNTLETS.remove(targetEntityId(), this);
    }

    @Override
    protected void constructTick() {
        LivingEntity t = target();
        if (shape().gauntlet()) {
            if (t == null || !t.isAlive()) { letGo(); return; }
            setPos(t.getX(), t.getY(), t.getZ());
            return;
        }
        if (shape() == Shape.SHACKLES_FAIL) return; // rises and falls short on its own short life
        if (t == null || !t.isAlive() || !EarthBindings.isBound(t)) {
            letGo();
            return;
        }
        setPos(t.getX(), shape().atSurface() ? getY() : t.getY(), t.getZ());
    }

    @Override
    protected void onExpire() {
        letGoEffects();
    }

    /** The binding is over (expired, broken by earth smash, target gone): the rock breaks away. */
    private void letGo() {
        if (isRemoved()) return;
        letGoEffects();
        discard();
    }

    private void letGoEffects() {
        if (!(level() instanceof ServerLevel level)) return;
        BlockState state = carried();
        Vec3 c = position().add(0, shape().slabs() || shape().gauntlet() ? 1.1 : 0.3, 0);
        int crumbs = shape().slabs() ? 36 : 14;
        EarthParticles.crumble(level, c, state, crumbs);
        EarthParticles.dust(level, c, state, shape().slabs() ? 18 : 8, shape().slabs() ? 0.8 : 0.5);
        if (shape().slabs()) {
            EarthParticles.chips(level, c, state, 18, 0.35);
            EarthParticles.ring(level, position().add(0, 0.1, 0), state, 1.0, 12);
        }
        if (returnsTo.isEmpty()) return;
        ServerPlayer owner = owner();
        if (owner == null) return;
        try (EarthEditSession s = EarthWorldEdit.begin(level, owner, abilityPath, returnsTo.size())) {
            for (BlockPos hole : returnsTo) {
                if (!level.getBlockState(hole).isAir()) continue;
                if (s.place(hole, state, Direction.UP) == EarthEditSession.Outcome.EDITED) {
                    EarthParticles.ring(level, Vec3.atCenterOf(hole).add(0, 0.55, 0), state, 0.7, 8);
                }
            }
        }
        returnsTo.clear();
    }

    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    public boolean isPickable() { return false; }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_STATE, Blocks.STONE.defaultBlockState());
        this.entityData.define(DATA_SHAPE, (byte) Shape.CUFFS.ordinal());
        this.entityData.define(DATA_TARGET, -1);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
    }
}
