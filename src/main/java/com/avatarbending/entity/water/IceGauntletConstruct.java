package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.water.IceClawsVfx;
import com.avatarbending.ability.water.WaterSoundCues;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The ice sheath of #5 shift (<i>ice gauntlet</i>, "a hand sheath that parries"): a small block of
 * ice that rides the bender's lead (right) hand while the parry is armed. The parry itself lives in
 * {@code WaterDefenseHandler} (an expiry and a parry count in the bender's persistent data); this
 * construct is what the world sees, and it cracks apart ({@link #crack}) when the sheath is spent
 * or the time runs out. Spawned as ICE, so the renderer draws it as ice.
 */
public class IceGauntletConstruct extends WaterConstruct {
    /** The anchored frost is renewed well inside 1D's 10-second lease. */
    private static final int FROST_RENEW_TICKS = 60;
    @Nullable private VfxHandle frost;
    /** What this construct draws: the gauntlet's fist shell, or the talons of ice claws on both hands. */
    private static final EntityDataAccessor<Integer> DATA_CLAWS =
            SynchedEntityData.defineId(IceGauntletConstruct.class, EntityDataSerializers.INT);
    /** The owner's entity id, so the client can draw the ice on the owner's (interpolated) hands. */
    private static final EntityDataAccessor<Integer> DATA_OWNER_ID =
            SynchedEntityData.defineId(IceGauntletConstruct.class, EntityDataSerializers.INT);
    /** How long the talons stay on the hands after the press: through the chamber, the rake and the follow-through. */
    public static final int CLAWS_TICKS = 34;

    public IceGauntletConstruct(EntityType<? extends IceGauntletConstruct> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_CLAWS, 0);
        this.entityData.define(DATA_OWNER_ID, -1);
    }

    /** Marks this construct as the talons of ice claws (both hands) rather than the gauntlet's fist shell. */
    public void setClaws() { this.entityData.set(DATA_CLAWS, 1); }

    public int ownerEntityId() { return this.entityData.get(DATA_OWNER_ID); }

    public boolean isClaws() { return this.entityData.get(DATA_CLAWS) == 1; }

    /** The lead hand, in front of and below the right shoulder, following the look. */
    public static Vec3 leadHand(ServerPlayer owner) {
        Vec3 look = owner.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1e-6) flat = Vec3.directionFromRotation(0, owner.getYRot());
        flat = flat.normalize();
        Vec3 right = new Vec3(-flat.z, 0, flat.x);
        return owner.position().add(0, owner.getBbHeight() * 0.62, 0).add(flat.scale(0.55)).add(right.scale(0.38));
    }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        if (owner == null || owner.level() != level() || !owner.isAlive()) {
            discard();
            return;
        }
        Vec3 hand = leadHand(owner);
        setPos(hand.x, hand.y - size() * 0.5, hand.z);
        if (ownerEntityId() != owner.getId()) this.entityData.set(DATA_OWNER_ID, owner.getId());
        if (isClaws()) return; // the talons are drawn by the renderer; no frost cloud
        if (frost == null) frost = vfx().startAnchored(IceClawsVfx.gauntletFrost(size()));
        else if (tickCount % FROST_RENEW_TICKS == 0) frost.update(IceClawsVfx.gauntletFrost(size()));
    }

    /** It runs its own anchored frost (the base stops world-space VFX for block-drawn ice). */
    @Override
    protected boolean usesConstructVfx() { return false; }

    @Override
    public void remove(RemovalReason reason) {
        if (frost != null) {
            frost.stop();
            frost = null;
        }
        super.remove(reason);
    }

    /** The sheath breaks: shards and the shatter cue, then gone. */
    public void crack() {
        if (isClaws()) {
            discard();
            return;
        }
        if (level() instanceof ServerLevel server) {
            vfx().play(IceClawsVfx.gauntletCrack(position().add(0, size() * 0.5, 0)));
            WaterSoundCues.play(server, position(), WaterSoundCues.Cue.ICE_SHATTER, 0.7f);
        }
        discard();
    }

    @Override
    protected void onExpire() {
        if (isClaws()) discard();
        else crack();
    }
}
