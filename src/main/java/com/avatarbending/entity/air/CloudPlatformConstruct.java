package com.avatarbending.entity.air;

import com.avatarbending.ability.VfxHandle;
import com.avatarbending.ability.air.AirMobilityVfx;
import com.avatarbending.ability.air.AirVfx;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.registry.AirAbilityEntities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Cloudbending's platform (air spec ability 12, shift: "lay a cloud platform others can stand
 * on"). A solid entity, like a boat or a shulker: {@link #canBeCollidedWith()} is true, so players
 * and mobs stand on it and walk across it (vanilla entity collision). It never edits a block, it
 * hangs where it was laid (no gravity, no pushing), and it dissolves into cloud when its life ends.
 * Its look is a slab of cloud puffs ({@link AirMobilityVfx#cloudPlatform}), anchored to it.
 */
public class CloudPlatformConstruct extends BendingConstruct {
    /** CONSTANT: half the platform's width (the entity type is 3 x 0.5). */
    public static final float HALF_WIDTH = 1.5f;

    @Nullable private VfxHandle vfx;

    public CloudPlatformConstruct(EntityType<? extends CloudPlatformConstruct> type, Level level) { super(type, level); }

    /** Lays a cloud whose base centre is {@code bottomCentre}. */
    public static CloudPlatformConstruct place(ServerPlayer owner, ResourceLocation abilityId, Vec3 bottomCentre, int lifeTicks) {
        return BendingConstruct.spawn(owner.serverLevel(), AirAbilityEntities.CLOUD_PLATFORM.get(), owner, abilityId,
                bottomCentre, lifeTicks);
    }

    @Override public boolean canBeCollidedWith() { return true; }

    @Override public boolean isPushable() { return false; }

    @Override public boolean canCollideWith(Entity other) { return false; }

    @Override
    protected void constructTick() {
        if (vfx == null) vfx = vfx().startAnchored(AirMobilityVfx.cloudPlatform(HALF_WIDTH));
        AirVfx.keepAlive(vfx, AirMobilityVfx.cloudPlatform(HALF_WIDTH), tickCount);
    }

    @Override
    protected void onExpire() {
        vfx().play(AirMobilityVfx.cloudDissolve(position().add(0, 0.25, 0), HALF_WIDTH));
        if (vfx != null) vfx.stop();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (vfx != null) vfx.stop();
        super.remove(reason);
    }
}
