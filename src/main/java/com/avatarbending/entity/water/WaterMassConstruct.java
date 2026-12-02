package com.avatarbending.entity.water;

import com.avatarbending.core.water.WaterSoundCatalog;
import com.avatarbending.sound.water.WaterSoundPlayer;
import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.StreamTheWaterVfx;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.ability.water.WaterWorldEdit;
import com.avatarbending.core.water.HeldMassOrbit;
import com.avatarbending.core.water.WaterPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * #1 Stream the Water's held mass: "draw a mass from any source and hold it orbiting the lead
 * hand". Remembers the real source blocks it was drawn from so shift can return it (5.4: water is
 * moved, not conjured). A mass whose bender is gone collapses; one that simply times out falls
 * where it hangs, wetting the block below (hydrate / extinguish / mud via WaterWorldEdit).
 */
public class WaterMassConstruct extends WaterConstruct {
    /** The holder's entity id, synced so the client can hang the body on the holder's interpolated hand. */
    private static final EntityDataAccessor<Integer> DATA_HOLDER =
            SynchedEntityData.defineId(WaterMassConstruct.class, EntityDataSerializers.INT);
    /** The colour (0xRRGGBB) of the bent liquid this mass is still tinted with, or -1 for plain water. */
    private static final EntityDataAccessor<Integer> DATA_TINT =
            SynchedEntityData.defineId(WaterMassConstruct.class, EntityDataSerializers.INT);
    public static final int LIFE_TICKS = 1200;
    public static final int MAX_VOLUME = 8;
    /** The held mass's sloshing loop is re-played this often (spec 7: "the heavy sloshing weight of a held mass"). */
    public static final int LOOP_PERIOD_TICKS = 40;
    private static final String FAMILY = "stream_the_water";
    /** Origins are saved as a long array; a corrupt tag cannot make it unbounded. */
    private static final int MAX_ORIGINS = 64;

    private final List<Long> origins = new ArrayList<>();
    private int volume = 1;

    public WaterMassConstruct(EntityType<? extends WaterMassConstruct> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_HOLDER, -1);
        this.entityData.define(DATA_TINT, -1);
    }

    /** The liquid's colour (0xRRGGBB) a potion or stew gave this mass, or -1 when it is plain water. */
    public int tint() { return this.entityData.get(DATA_TINT); }

    public void setTint(int rgb) { this.entityData.set(DATA_TINT, rgb < 0 ? -1 : rgb & 0xFFFFFF); }

    /** The holder's entity id as the client knows it, or -1. */
    public int holderId() { return this.entityData.get(DATA_HOLDER); }

    /**
     * Where the mass's ENTITY position goes (its centre minus half its size, the convention the
     * VFX centre uses) for a holder at {@code feet} looking along {@code yawDegrees}, at
     * {@code ticks} of age: {@link HeldMassOrbit}, beside the lead hand at chest height.
     */
    public static Vec3 hoverPosition(LivingEntity holder, Vec3 feet, double yawDegrees, double ticks, float size) {
        double[] c = HeldMassOrbit.centre(yawDegrees, holder.getMainArm() != HumanoidArm.LEFT, ticks,
                HeldMassOrbit.bodyRadius(size));
        return new Vec3(feet.x + c[0], feet.y + c[1] - size * 0.5, feet.z + c[2]);
    }

    public void setVolume(int blocks) {
        volume = Math.max(1, Math.min(MAX_VOLUME, blocks));
        setSize(0.5f + 0.25f * volume);
    }

    public int volume() { return volume; }

    public void addOrigin(BlockPos pos) {
        if (origins.size() < MAX_ORIGINS) origins.add(pos.asLong());
    }

    public List<BlockPos> origins() {
        List<BlockPos> out = new ArrayList<>(origins.size());
        for (long l : origins) out.add(BlockPos.of(l));
        return out;
    }

    @Override public boolean holdsWater() { return true; }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        // An offline owner, or one in another dimension: the mass cannot follow the hand.
        if (owner == null || owner.level() != level()) {
            collapse();
            return;
        }
        if (holderId() != owner.getId()) this.entityData.set(DATA_HOLDER, owner.getId());
        setPos(hoverPosition(owner, owner.position(), owner.getYRot(), tickCount, size()));
        if (tickCount % LOOP_PERIOD_TICKS == 1 && phase() != WaterPhase.ICE && level() instanceof ServerLevel server) {
            WaterSoundCues.playFamily(server, position(), FAMILY, "loop", 0.35f);
        }
        if (tickCount % LOOP_PERIOD_TICKS == LOOP_PERIOD_TICKS / 2 + 1 && phase() != WaterPhase.ICE
                && level() instanceof ServerLevel server) {
            // the sloshing weight of the held mass answers the family loop half a period later
            WaterSoundPlayer.play(server, getX(), getY(), getZ(), WaterSoundCatalog.HOLD_SLOSH, 0.3f, 1f);
        }
    }

    /** The dense swirling sphere (liquid) or frost shell (ice): {@link StreamTheWaterVfx#heldMass}. */
    @Override
    protected VfxSpec vfxSpec() {
        return StreamTheWaterVfx.heldMass(position().add(0, size() * 0.5, 0), size(), phase(), tickCount);
    }

    /**
     * D1: Novice ice is "brittle and short-lived". A mass frozen by its owner keeps at most the
     * owner's freeze lifetime, then breaks up ({@link #onExpire}).
     */
    @Override
    protected void onPhaseChanged(WaterPhase from, WaterPhase to) {
        ServerPlayer owner = waterOwner();
        if (to == WaterPhase.ICE && owner != null) life = Math.min(life, WaterCast.freezeOf(owner).lifetimeTicks());
    }

    @Override
    protected void onExpire() {
        ServerPlayer owner = waterOwner();
        if (phase() == WaterPhase.ICE && level() instanceof ServerLevel iceLevel) {
            // The bolus breaks up where it hangs: a shatter, nothing placed.
            WaterSoundCues.play(iceLevel, position(), WaterSoundCues.Cue.ICE_SHATTER, 0.6f);
            vfx().play(StreamTheWaterVfx.freeze(position().add(0, size() * 0.5, 0), size()));
            return;
        }
        if (owner == null || phase() != WaterPhase.LIQUID || !(level() instanceof ServerLevel server)) return;
        // Fix batch I9: expiry can land on the very tick an eclipse or a koi strip starts (the
        // life check runs before constructTick's collapse); negated water falls as nothing.
        if (WaterCast.eclipseNow(server) || WaterCast.bendingNegated(owner)) return;
        BlockPos below = blockPosition().below();
        WaterWorldEdit.applyWater(server, owner, below, Direction.UP, WaterWorldEdit.budget(1),
                WaterCast.freezeOf(owner));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        volume = Math.max(1, Math.min(MAX_VOLUME, tag.getInt("Volume")));
        setTint(tag.contains("Tint") ? tag.getInt("Tint") : -1);
        origins.clear();
        for (long l : tag.getLongArray("Origins")) {
            if (origins.size() >= MAX_ORIGINS) break;
            origins.add(l);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Volume", volume);
        tag.putInt("Tint", tint());
        tag.putLongArray("Origins", origins);
    }
}
