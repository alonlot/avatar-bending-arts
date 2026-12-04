package com.avatarbending.entity.water;

import com.avatarbending.ability.water.IcePrisonVfx;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import com.avatarbending.ability.water.ArmBinding;
import com.avatarbending.ability.water.WaterSoundCues;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The smooth look of #8 Ice Prison, standing over the real ice blocks that do the gameplay: a rendered shell that
 * the client draws from its own tick count ({@code client/water/IceShellRenderer}).
 * <ul>
 *   <li>{@link Kind#DOME}: a water envelope rises around the target and closes over it, then freezes from the
 *       bottom up into a smooth glassy ice dome; it fades as the blocks melt.</li>
 *   <li>{@link Kind#ENCASE}: a fitted faceted ice shell climbs the prisoner's body from feet to head.</li>
 * </ul>
 * The server only places it, spends frost particles at the rising edge of an encasement, and lets it expire.
 */
public class IceShellConstruct extends WaterConstruct {
    public enum Kind { DOME, ENCASE }

    /** The shell fades out over this many ticks before it expires. */
    public static final int FADE_TICKS = 16;

    private static final EntityDataAccessor<Integer> DATA_KIND =
            SynchedEntityData.defineId(IceShellConstruct.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_RX =
            SynchedEntityData.defineId(IceShellConstruct.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_RY =
            SynchedEntityData.defineId(IceShellConstruct.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_WATER =
            SynchedEntityData.defineId(IceShellConstruct.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_RISE =
            SynchedEntityData.defineId(IceShellConstruct.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TOTAL =
            SynchedEntityData.defineId(IceShellConstruct.class, EntityDataSerializers.INT);

    @Nullable private UUID heldTarget;
    /** Joint flash-freeze: the held creature is the caster, who breaks out of the shell at this age (0 = a normal encasement). */
    private int breakOutAt;

    public IceShellConstruct(EntityType<? extends IceShellConstruct> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_KIND, 0);
        this.entityData.define(DATA_RX, 1f);
        this.entityData.define(DATA_RY, 1f);
        this.entityData.define(DATA_WATER, 0);
        this.entityData.define(DATA_RISE, 8);
        this.entityData.define(DATA_TOTAL, 100);
    }

    /**
     * @param rx horizontal radius of the shell, ry its height (the encasement hugs the body; the dome is an ellipsoid)
     * @param waterTicks ticks the water envelope shows before the freeze starts climbing
     * @param riseTicks ticks the freeze takes to climb from the bottom to the top
     * @param totalTicks how long the shell stands (it fades out over the last {@link #FADE_TICKS})
     */
    public void setup(Kind kind, float rx, float ry, int waterTicks, int riseTicks, int totalTicks) {
        this.entityData.set(DATA_KIND, kind.ordinal());
        this.entityData.set(DATA_RX, Math.max(0.2f, Math.min(8f, rx)));
        this.entityData.set(DATA_RY, Math.max(0.4f, Math.min(10f, ry)));
        this.entityData.set(DATA_WATER, Math.max(0, Math.min(60, waterTicks)));
        this.entityData.set(DATA_RISE, Math.max(1, Math.min(60, riseTicks)));
        this.entityData.set(DATA_TOTAL, Math.max(FADE_TICKS + 1, totalTicks));
    }

    public Kind kind() { return this.entityData.get(DATA_KIND) == 1 ? Kind.ENCASE : Kind.DOME; }
    public float shellRadius() { return this.entityData.get(DATA_RX); }
    public float shellHeight() { return this.entityData.get(DATA_RY); }
    public int waterTicks() { return this.entityData.get(DATA_WATER); }
    public int riseTicks() { return this.entityData.get(DATA_RISE); }
    public int totalTicks() { return this.entityData.get(DATA_TOTAL); }

    @Override public boolean rendersAsBlock() { return false; }

    @Override protected boolean usesConstructVfx() { return false; }

    /** The encased creature: the shell rides it and ends early when its binding ends, it burns or it dies. */
    public void holdTarget(LivingEntity target) { this.heldTarget = target.getUUID(); }

    /** The held creature is the caster of a joint freeze: at {@code age} ticks she breaks out (binding lifted, steam puff) and the shell goes. */
    public void breakOutAt(int age) { this.breakOutAt = age; }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        if (kind() != Kind.ENCASE) return;
        if (heldTarget != null && level() instanceof net.minecraft.server.level.ServerLevel server) {
            net.minecraft.world.entity.Entity found = owner != null && owner.getUUID().equals(heldTarget) ? owner : server.getEntity(heldTarget);
            if (breakOutAt > 0 && tickCount >= breakOutAt && found instanceof LivingEntity free) {
                ArmBinding.release(free);
                free.removeEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN);
                free.removeEffect(net.minecraft.world.effect.MobEffects.JUMP);
                WaterSoundCues.play(server, position(), WaterSoundCues.Cue.ICE_SHATTER, 0.9f);
                WaterSoundCues.play(server, position(), WaterSoundCues.Cue.STEAM, 0.8f);
                vfx().play(IcePrisonVfx.breakOutSteam(position().add(0, shellHeight() * 0.5, 0)));
                discard();
                return;
            }
            boolean over = !(found instanceof LivingEntity t) || !t.isAlive() || t.isOnFire()
                    || (tickCount > 2 && !ArmBinding.isBound(t));
            if (over) {
                vfx().play(IcePrisonVfx.frostBurst(position().add(0, shellHeight() * 0.5, 0), shellHeight()));
                WaterSoundCues.play(server, position(), WaterSoundCues.Cue.ICE_SHATTER, 0.9f);
                discard();
                return;
            }
            setPos(found.getX(), found.getY(), found.getZ());
        }
        int t = tickCount - waterTicks();
        if (t < 0 || t > riseTicks()) return;
        // Frost spraying off the rising edge of the encasement.
        double y = shellHeight() * Math.min(1.0, t / (double) riseTicks());
        vfx().play(IcePrisonVfx.risingEdge(position().add(0, y, 0), shellRadius()));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ShellKind", this.entityData.get(DATA_KIND));
        tag.putFloat("ShellRx", shellRadius());
        tag.putFloat("ShellRy", shellHeight());
        tag.putInt("ShellWater", waterTicks());
        tag.putInt("ShellRise", riseTicks());
        tag.putInt("ShellTotal", totalTicks());
        if (heldTarget != null) tag.putUUID("ShellTarget", heldTarget);
        if (breakOutAt > 0) tag.putInt("ShellBreakOut", breakOutAt);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        heldTarget = tag.hasUUID("ShellTarget") ? tag.getUUID("ShellTarget") : null;
        breakOutAt = tag.getInt("ShellBreakOut");
        if (!tag.contains("ShellKind")) return;
        setup(tag.getInt("ShellKind") == 1 ? Kind.ENCASE : Kind.DOME, tag.getFloat("ShellRx"), tag.getFloat("ShellRy"),
                tag.getInt("ShellWater"), tag.getInt("ShellRise"), tag.getInt("ShellTotal"));
    }
}
