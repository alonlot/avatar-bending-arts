package com.avatarbending.entity.water;

import com.avatarbending.core.water.HeldWaterTracker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Owner-side lookups for water constructs (entities are the source of truth - no static maps). */
public final class WaterConstructs {
    public static final double SEARCH_RADIUS = 32;

    private WaterConstructs() {}

    public static <T extends WaterConstruct> List<T> ownedBy(ServerPlayer owner, Class<T> type) {
        return owner.serverLevel().getEntitiesOfClass(type, owner.getBoundingBox().inflate(SEARCH_RADIUS),
                c -> c.isAlive() && c.isOwnedBy(owner));
    }

    @Nullable
    public static WaterMassConstruct heldMass(ServerPlayer owner) {
        return ownedBy(owner, WaterMassConstruct.class).stream()
                .min(Comparator.comparingDouble(c -> c.distanceToSqr(owner))).orElse(null);
    }

    /** Re-derives Plan A's HeldWaterTracker for {@code owner} from the constructs still alive. */
    public static void refreshHeld(ServerLevel level, UUID owner, Vec3 near) {
        List<WaterConstruct> held = level.getEntitiesOfClass(WaterConstruct.class,
                new AABB(near, near).inflate(SEARCH_RADIUS),
                c -> c.isAlive() && c.holdsWater() && owner.equals(c.ownerId()));
        if (held.isEmpty()) HeldWaterTracker.clear(owner);
        else HeldWaterTracker.set(owner, held.get(0).phase());
    }
}
