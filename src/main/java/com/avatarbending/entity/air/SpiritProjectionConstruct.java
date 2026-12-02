package com.avatarbending.entity.air;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.air.AirMobilityVfx;
import com.avatarbending.ability.air.AirVfx;
import com.avatarbending.core.air.bending.ProjectionMath;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.primitive.TargetingMath;
import com.avatarbending.registry.AirAbilityEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/**
 * The projected spirit (air spec ability 16; Jinora exploring the ruins under Lake Laogai). Passes
 * through solid matter ({@code noPhysics}, positions set directly), drifting where its owner looks -
 * or, seeking, toward a bonded creature - never more than {@link #LEASH} blocks from the body. Its
 * owner's UUID is synced: the owner's client looks through it (client.air.SpiritCameraHandler) and
 * every client draws it as a translucent, glowing copy of its owner (client.air.SpiritProjectionRenderer).
 * Never saved: a reloaded world has no projection to resume.
 */
public class SpiritProjectionConstruct extends BendingConstruct {
    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(SpiritProjectionConstruct.class, EntityDataSerializers.OPTIONAL_UUID);
    /** CONSTANT: the drift along the look and toward a bond (blocks/tick); the leash to the body. */
    public static final double SPEED = 0.22;
    public static final double SEEK_SPEED = 0.45;
    public static final double LEASH = 48;
    /** CONSTANT: how close to the bond the seeking spirit settles (blocks). */
    public static final double SEEK_STOP = 0.3;

    private Vec3 anchor = Vec3.ZERO;
    @Nullable private UUID seek;
    @Nullable private VfxHandle vfx;

    public SpiritProjectionConstruct(EntityType<? extends SpiritProjectionConstruct> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(OWNER, Optional.empty());
    }

    /** The spirit rises out of the seated body at the chest and starts drifting. */
    public static SpiritProjectionConstruct spawn(ServerPlayer owner, ResourceLocation abilityId, int lifeTicks, @Nullable UUID seek) {
        return BendingConstruct.spawn(owner.serverLevel(), AirAbilityEntities.SPIRIT_PROJECTION.get(), owner, abilityId,
                owner.position().add(0, 0.3, 0), lifeTicks, e -> {
                    e.anchor = owner.position();
                    e.seek = seek;
                    e.setYRot(owner.getYRot());
                    e.entityData.set(OWNER, Optional.of(owner.getUUID()));
                });
    }

    /** Server side: true when this spirit was sent toward a bonded creature. */
    public boolean isSeeking() { return seek != null; }

    /** Works on both sides (synced): whose spirit this is. */
    public boolean isProjectionOf(UUID player) { return entityData.get(OWNER).map(player::equals).orElse(false); }

    /** Works on both sides (synced): the owner's UUID, if any. */
    public Optional<UUID> projectionOwner() { return entityData.get(OWNER); }

    @Override
    protected void constructTick() {
        ServerPlayer owner = owner();
        if (owner == null || !(level() instanceof ServerLevel level)) {
            discard();
            return;
        }
        if (vfx == null) vfx = vfx().startAnchored(AirMobilityVfx.spiritAura());
        AirVfx.keepAlive(vfx, AirMobilityVfx.spiritAura(), tickCount);
        Vec3 next;
        Entity target = seek != null ? level.getEntity(seek) : null;
        if (target != null && target.isAlive()) {
            Vec3 goal = target.position().add(0, target.getBbHeight() + 0.3, 0);
            Vec3 to = goal.subtract(position());
            next = to.length() < SEEK_STOP ? position() : position().add(to.normalize().scale(Math.min(SEEK_SPEED, to.length())));
            if (to.horizontalDistanceSqr() > 1e-4) setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
        } else {
            Vec3 l = owner.getLookAngle();
            TargetingMath.Vec d = ProjectionMath.drift(new TargetingMath.Vec(l.x, l.y, l.z));
            next = position().add(d.x() * SPEED, d.y() * SPEED, d.z() * SPEED);
            setYRot(owner.getYRot());
        }
        TargetingMath.Vec held = ProjectionMath.leash(new TargetingMath.Vec(anchor.x, anchor.y, anchor.z),
                new TargetingMath.Vec(next.x, next.y, next.z), LEASH);
        setPos(held.x(), held.y(), held.z());
    }

    @Override
    protected void onExpire() {
        if (vfx != null) vfx.stop();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (vfx != null) vfx.stop();
        super.remove(reason);
    }

    @Override public boolean shouldBeSaved() { return false; }

    /** The spirit sees from where a body's eyes would be. */
    @Override
    protected float getEyeHeight(net.minecraft.world.entity.Pose pose, net.minecraft.world.entity.EntityDimensions dims) { return 1.5f; }
}
