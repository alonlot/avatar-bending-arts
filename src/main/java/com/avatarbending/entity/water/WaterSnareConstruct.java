package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterLook;
import com.avatarbending.ability.water.WaterProjectileVfx;
import com.avatarbending.ability.water.WaterSoundCues;
import com.avatarbending.core.water.WaterSnareRules;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Pakku's snare ring (round-2 item 01, a variant of Water Rings): one big tilted tube of water, centred on the
 * TARGET instead of the bender. A hold of L aimed at a creature within {@link WaterSnareRules#RANGE} blocks spawns it.
 * <ul>
 *   <li><b>Holds</b> for {@link WaterSnareRules#HOLD_TICKS}: the target is slowed (Slowness IV) and cannot leave the
 *       ring ({@link WaterSnareRules#confine}); the ring stays where it was raised, tilted 40 degrees and precessing
 *       once per 1.2 s.</li>
 *   <li><b>Closes</b> on the owner's next tap of L ({@link #closeNow}) or when the hold runs out: it tightens to
 *       {@link WaterSnareRules#CLOSE_RADIUS} over {@link WaterSnareRules#CLOSE_TICKS} ticks, then hurts the target
 *       and knocks it down (a shove away from the bender and a hop, Slowness IV for 2 s).</li>
 *   <li>Ends at once if the target dies or leaves the level.</li>
 * </ul>
 * The client draws the tube from the synced close age and its own tick count ({@code WaterBodyRenderer.snareRing}).
 */
public class WaterSnareConstruct extends WaterConstruct {
    /** Ticks since the ring began to close, -1 while it holds (client too: the renderer tightens it). */
    private static final EntityDataAccessor<Integer> DATA_CLOSE =
            SynchedEntityData.defineId(WaterSnareConstruct.class, EntityDataSerializers.INT);

    @Nullable private UUID targetId;
    @Nullable private LivingEntity targetRef;
    private boolean knockedDown;

    public WaterSnareConstruct(EntityType<? extends WaterSnareConstruct> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_CLOSE, -1);
    }

    /** Raises the ring round {@code target}, centred at the height of its body. */
    public void setup(LivingEntity target) {
        this.targetRef = target;
        this.targetId = target.getUUID();
        setPos(target.getX(), target.getY() + WaterSnareRules.CENTRE_HEIGHT, target.getZ());
    }

    @Nullable
    public LivingEntity target() {
        if (targetRef != null && targetRef.isAlive() && targetRef.level() == level()) return targetRef;
        if (targetId == null || !(level() instanceof ServerLevel server)) return null;
        Entity e = server.getEntity(targetId);
        return e instanceof LivingEntity living && living.isAlive() ? (targetRef = living) : null;
    }

    /** Ticks since it began to close, -1 while it holds. */
    public int closeAge() { return this.entityData.get(DATA_CLOSE); }

    public boolean isClosing() { return closeAge() >= 0; }

    /** True once the knockdown has landed. */
    public boolean hasKnockedDown() { return knockedDown; }

    /** The ring's radius now (server and client). */
    public double radiusNow(float partialTicks) {
        int c = closeAge();
        return WaterSnareRules.radiusAt(tickCount + partialTicks, c < 0 ? -1 : c + partialTicks);
    }

    /** The owner let go (a tap of L): the ring tightens now. False when it was already closing. */
    public boolean closeNow() {
        if (isClosing()) return false;
        this.entityData.set(DATA_CLOSE, 0);
        if (level() instanceof ServerLevel server) {
            WaterSoundCues.playFamily(server, position(), "water_rings", "release", 0.9f);
        }
        return true;
    }

    @Override public boolean rendersAsBlock() { return false; }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        LivingEntity target = target();
        if (target == null) {
            discard();
            return;
        }
        if (!isClosing() && tickCount >= WaterSnareRules.HOLD_TICKS) closeNow();
        int close = closeAge();
        double radius = WaterSnareRules.radiusAt(tickCount, close < 0 ? -1 : close);

        double dx = target.getX() - getX(), dz = target.getZ() - getZ();
        double[] fixed = WaterSnareRules.confine(dx, dz, radius);
        if (Math.abs(fixed[0] - dx) > 1e-6 || Math.abs(fixed[1] - dz) > 1e-6) pull(target, getX() + fixed[0], getZ() + fixed[1]);
        if (tickCount % 5 == 0) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, WaterSnareRules.HOLD_SLOWNESS, false, false));
        }
        ServerLevel level = (ServerLevel) level();
        if (tickCount == 1) WaterSoundCues.playFamily(level, position(), "water_rings", "windup", 0.9f);
        if (tickCount % 30 == 2 && !isClosing()) WaterSoundCues.playFamily(level, position(), "water_rings", "loop", 0.5f);

        if (isClosing()) {
            this.entityData.set(DATA_CLOSE, close + 1);
            if (WaterSnareRules.closed(close + 1)) {
                knockDown(level, target, owner);
                discard();
            }
        }
    }

    /** Moves the held creature back inside the ring (a player through its connection, so the client agrees). */
    private static void pull(LivingEntity target, double x, double z) {
        Vec3 v = target.getDeltaMovement();
        if (target instanceof ServerPlayer player && player.connection != null) {
            player.connection.teleport(x, player.getY(), z, player.getYRot(), player.getXRot());
        } else {
            target.setPos(x, target.getY(), z);
        }
        target.setDeltaMovement(0, v.y, 0);
        target.hurtMarked = true;
    }

    /** The close: damage, a shove away from the bender, a hop and a long slow. */
    private void knockDown(ServerLevel level, LivingEntity target, @Nullable ServerPlayer owner) {
        knockedDown = true;
        Vec3 away = owner != null ? target.position().subtract(owner.position()) : new Vec3(0, 0, 1);
        away = new Vec3(away.x, 0, away.z);
        away = away.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : away.normalize();
        boolean landed = owner != null && damageOnce(target, WaterSnareRules.CLOSE_DAMAGE, damageSource());
        if (landed) {
            target.setDeltaMovement(away.x * WaterSnareRules.KNOCKDOWN_PUSH, WaterSnareRules.KNOCKDOWN_LIFT,
                    away.z * WaterSnareRules.KNOCKDOWN_PUSH);
            target.hurtMarked = true;
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, WaterSnareRules.DOWN_SLOWNESS_TICKS,
                    WaterSnareRules.HOLD_SLOWNESS));
            target.clearFire();
        }
        Vec3 at = target.getBoundingBox().getCenter();
        vfx().play(WaterProjectileVfx.impact(at, away.reverse(), com.avatarbending.core.water.WaterPhase.LIQUID, 1.4f, true));
        WaterSoundCues.playFamily(level, at, "water_rings", "impact", 1f);
    }

    @Override
    protected void onExpire() {
        if (level() instanceof ServerLevel server && !knockedDown) {
            vfx().play(WaterProjectileVfx.fizzle(position(), com.avatarbending.core.water.WaterPhase.LIQUID, 2f));
        }
    }

    /** Spray and mist shed off the whole circle of the ring (the tube itself is the mesh the renderer draws). */
    @Override
    protected VfxSpec vfxSpec() {
        double[] n = WaterSnareRules.normalAt(tickCount);
        Vec3 normal = new Vec3(n[0], n[1], n[2]);
        float r = (float) radiusNow(0f);
        if (r < 0.2f) return VfxSpec.builder().build();
        return VfxSpec.builder()
                .emitter(WaterLook.spray(VfxSpec.Emitter.ring(position(), normal, r), VfxRamp.WATER, WaterLook.SPRAY_SCALE)
                        .count(6).speed(0.04f).lifetime(10))
                .emitter(WaterLook.spray(VfxSpec.Emitter.ring(position(), normal, r), VfxRamp.VAPOR, WaterLook.SPRAY_SCALE * 0.8f)
                        .count(3).speed(0.03f).lifetime(8))
                .emitter(WaterLook.mist(VfxSpec.Emitter.ring(position(), normal, r), WaterLook.MIST_SCALE)
                        .count(1).speed(0.01f).lifetime(12))
                .build();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Target")) targetId = tag.getUUID("Target");
        this.entityData.set(DATA_CLOSE, Math.max(-1, Math.min(WaterSnareRules.CLOSE_TICKS, tag.getInt("Close"))));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (targetId != null) tag.putUUID("Target", targetId);
        tag.putInt("Close", closeAge());
    }
}
