package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.ability.water.WaterVfx;
import com.avatarbending.core.water.HeldWaterTracker;
import com.avatarbending.core.water.WaterDamage;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.BendingConstruct;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Base of every waterbending construct: 1D's {@link BendingConstruct} plus what every water
 * construct shares. Server logic runs in {@link #waterTick} (called from the base's server-side
 * {@code constructTick}); the client only reads the synced phase and size to pick a model.
 *
 * <ul>
 *   <li><b>Synced phase and size</b>: LIQUID / ICE / VAPOR drives the renderer and the VFX.</li>
 *   <li><b>Owner</b>: entirely 1D's. {@link #waterOwner()} is the base's {@code owner()}, which
 *       prefers the live player reference, so a detached GameTest player resolves; the UUID is
 *       the base's {@code ownerId()} (saved as {@code Owner}). This class has no owner fields.</li>
 *   <li><b>D1 set time</b>: {@link #requestPhase} - the phase "sets" over the caster's
 *       {@code Freeze.setTicks()}; Novice ice is brittle ({@link #iceDamage}).</li>
 *   <li><b>Eclipse collapse</b> (water spec 2.1): a lunar eclipse, or an owner stripped by koi
 *       harm, collapses every construct.</li>
 *   <li><b>Held water</b>: constructs where {@link #holdsWater()} is true keep Plan A's
 *       {@link HeldWaterTracker} (the Conductivity passive) in step with their phase.</li>
 *   <li><b>Sustained VFX</b>: LIQUID and VAPOR stream {@code water_drop} particles through the
 *       construct emitter every 2 ticks; ICE stops the stream. The client draws the body itself
 *       ({@code client/water/WaterConstructRenderer}): a glossy wobbling water body, or a
 *       faceted translucent ice mesh sized by {@link #size()} (master 5.4 construct tier).</li>
 * </ul>
 */
public abstract class WaterConstruct extends BendingConstruct {
    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(WaterConstruct.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE =
            SynchedEntityData.defineId(WaterConstruct.class, EntityDataSerializers.FLOAT);

    public static final float MIN_SIZE = 0.1f;
    public static final float MAX_SIZE = 4f;
    /** A construct handed to a new owner (counter-phase) lives at least this long. */
    public static final int TRANSFER_MIN_LIFE = 40;
    /** Longest D1 set a save may carry (the slowest real set is a Novice's 20 ticks). */
    public static final int MAX_PENDING_TICKS = 200;
    /** The sustained effect is re-sent this often (1D leases it for 10 s). */
    private static final int VFX_PERIOD_TICKS = 2;

    @Nullable private WaterPhase pendingPhase;
    private int pendingTicks;
    @Nullable private VfxHandle vfx;
    /** D1: Novice ice is brittle - ice damage is scaled by (1 - brittleness / 2). */
    protected float brittleness;

    protected WaterConstruct(EntityType<? extends WaterConstruct> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_PHASE, WaterPhase.LIQUID.ordinal());
        this.entityData.define(DATA_SIZE, 1f);
    }

    /**
     * Spawns through 1D's {@link BendingConstruct#spawn}; brittleness, size and phase are set
     * before the entity joins the level so its first add-entity packet already carries them (and
     * a construct that starts as ICE never plays the freeze cue or fires {@link #onPhaseChanged}).
     *
     * @param abilityId the casting ability (callers pass {@code ctx.abilityId()})
     */
    public static <T extends WaterConstruct> T spawnFor(ServerLevel level, EntityType<T> type, ServerPlayer owner,
                                                        ResourceLocation abilityId, Vec3 pos, int lifeTicks,
                                                        WaterPhase phase, float size) {
        return BendingConstruct.spawn(level, type, owner, abilityId, pos, lifeTicks, construct -> {
            construct.brittleness = WaterCast.freezeOf(owner).brittleness();
            construct.setSize(size);
            construct.entityData.set(DATA_PHASE, phase.ordinal());
            ((WaterConstruct) construct).syncHeld();
        });
    }

    /**
     * The live owner (1D's {@code owner()}: the live reference first, then the player list), or
     * null when the owner is offline.
     */
    @Nullable
    public ServerPlayer waterOwner() { return owner(); }

    /** Public alias of the base's {@code isOwner}: by UUID, so it survives a relog. */
    public boolean isOwnedBy(Entity entity) { return isOwner(entity); }

    public WaterPhase phase() {
        WaterPhase[] all = WaterPhase.values();
        return all[Math.max(0, Math.min(all.length - 1, this.entityData.get(DATA_PHASE)))];
    }

    public float size() { return this.entityData.get(DATA_SIZE); }

    public void setSize(float size) {
        float s = Float.isFinite(size) ? size : 1f;
        this.entityData.set(DATA_SIZE, Math.max(MIN_SIZE, Math.min(MAX_SIZE, s)));
    }

    /** True while a D1 phase change is still setting. */
    public boolean isSetting() { return pendingPhase != null; }

    /** Changes phase now (Phase Change, counter-phase, a finished D1 set). */
    public void setPhaseNow(WaterPhase phase) {
        pendingPhase = null;
        WaterPhase old = phase();
        this.entityData.set(DATA_PHASE, phase.ordinal());
        syncHeld();
        if (old != phase && level() instanceof ServerLevel server) {
            WaterSoundCues.play(server, position(), switch (phase) {
                case ICE -> WaterSoundCues.Cue.ICE_FREEZE;
                case VAPOR -> WaterSoundCues.Cue.STEAM;
                case LIQUID -> WaterSoundCues.Cue.IMPACT;
            }, 0.7f);
            onPhaseChanged(old, phase);
        }
    }

    /** D1: the phase "sets" over {@code setTicks} (Novice freeze is slow; 0 = instant). */
    public void requestPhase(WaterPhase phase, int setTicks) {
        if (setTicks <= 0) {
            setPhaseNow(phase);
        } else {
            pendingPhase = phase;
            pendingTicks = setTicks;
        }
    }

    /** Counter-phase (#13 R): the construct now belongs to {@code newOwner}. */
    public void transferTo(ServerPlayer newOwner) {
        UUID previous = ownerId();
        ServerPlayer previousPlayer = waterOwner();
        configure(newOwner, abilityId(), Math.max(life, TRANSFER_MIN_LIFE));
        stopVfx(); // the sustained effect is re-created against the new owner
        if (level() instanceof ServerLevel server && previous != null && holdsWater()) {
            WaterConstructs.refreshHeld(server, previous, previousPlayer);
        }
        syncHeld();
    }

    /**
     * True for a construct that is the spirits' doing, not bending (the Ocean Spirit's tendril): the owner's bending
     * being stripped, and an eclipse, do not collapse it.
     */
    protected boolean spiritBorn() { return false; }

    /** True for constructs the owner is "holding" (conductivity, Plan A's HeldWaterTracker). */
    public boolean holdsWater() { return false; }

    /**
     * Whether the ICE phase is drawn as a solid faceted ice mesh (master 5.4 construct tier).
     * Diffuse ice - frozen rain, ice-spear tendril tips - stays particles instead.
     */
    public boolean rendersAsBlock() { return true; }

    protected void onPhaseChanged(WaterPhase from, WaterPhase to) {}

    /**
     * Whether the base streams {@link #vfxSpec()} as a world-space sustained effect every 2 ticks.
     * A construct that runs its own effect (the water projectile's anchored flight trail, which
     * must also show while ICE) returns false.
     */
    protected boolean usesConstructVfx() { return true; }

    /** Per-tick server logic; {@code owner} is null when the owner is offline. Not called once collapsed. */
    protected abstract void waterTick(@Nullable ServerPlayer owner);

    /** The sustained effect for LIQUID / VAPOR phases; ICE renders as an ice mesh instead. */
    protected VfxSpec vfxSpec() {
        return WaterVfx.burst(position().add(0, size() * 0.5, 0), phase(), (int) (6 + 6 * size()), 0.3 * size());
    }

    protected DamageSource damageSource() {
        return WaterDamage.source((ServerLevel) level(), this, waterOwner());
    }

    /** D1: brittle ice hits softer. */
    public float iceDamage(float base) { return base * (1f - brittleness * 0.5f); }

    @Override
    protected final void constructTick() {
        ServerLevel level = (ServerLevel) level();
        ServerPlayer owner = waterOwner();
        // bendingNegated (not WaterCast.stripped): no block scan on a per-tick, per-construct path.
        if (!spiritBorn() && (WaterCast.eclipseNow(level) || (owner != null && WaterCast.bendingNegated(owner)))) {
            collapse();
            return;
        }
        if (pendingPhase != null && --pendingTicks <= 0) setPhaseNow(pendingPhase);
        waterTick(owner);
        if (!isRemoved()) tickVfx();
    }

    private void tickVfx() {
        if (!usesConstructVfx() || (phase() == WaterPhase.ICE && rendersAsBlock())) {
            stopVfx();
            return;
        }
        if (tickCount % VFX_PERIOD_TICKS != 0) return;
        VfxSpec spec = vfxSpec();
        if (vfx == null) vfx = vfx().start(spec);
        else vfx.update(spec);
    }

    private void stopVfx() {
        if (vfx != null) {
            vfx.stop();
            vfx = null;
        }
    }

    private void syncHeld() {
        UUID owner = ownerId();
        if (holdsWater() && owner != null) HeldWaterTracker.set(owner, phase());
    }

    /** Spec 2.1 lunar eclipse: "existing constructs collapse". Also used when a mass loses its bender. */
    public void collapse() {
        if (level() instanceof ServerLevel server) {
            WaterSoundCues.play(server, position(),
                    phase() == WaterPhase.ICE ? WaterSoundCues.Cue.ICE_SHATTER : WaterSoundCues.Cue.IMPACT, 0.6f);
        }
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        stopVfx(); // before super.remove: once removed the entity has no viewers
        ServerPlayer livingOwner = waterOwner();
        super.remove(reason);
        // Fix batch I8: only a construct that is gone for good gives up its held water. Unloading
        // with a chunk or changing dimension keeps it (the same mass lives on elsewhere).
        UUID owner = ownerId();
        if (reason.shouldDestroy() && level() instanceof ServerLevel server && holdsWater() && owner != null) {
            WaterConstructs.refreshHeld(server, owner, livingOwner);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        WaterPhase[] all = WaterPhase.values();
        this.entityData.set(DATA_PHASE, Math.max(0, Math.min(all.length - 1, tag.getInt("WaterPhase"))));
        setSize(tag.contains("WaterSize") ? tag.getFloat("WaterSize") : 1f);
        float b = tag.getFloat("Brittleness");
        brittleness = Float.isFinite(b) ? Math.max(0f, Math.min(1f, b)) : 1f; // corrupt: the most brittle
        pendingPhase = null;
        if (tag.contains("PendingPhase")) {
            pendingPhase = all[Math.max(0, Math.min(all.length - 1, tag.getInt("PendingPhase")))];
            pendingTicks = Math.max(1, Math.min(MAX_PENDING_TICKS, tag.getInt("PendingTicks")));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("WaterPhase", phase().ordinal());
        tag.putFloat("WaterSize", size());
        tag.putFloat("Brittleness", brittleness);
        if (pendingPhase != null) {
            tag.putInt("PendingPhase", pendingPhase.ordinal());
            tag.putInt("PendingTicks", pendingTicks);
        }
    }
}
