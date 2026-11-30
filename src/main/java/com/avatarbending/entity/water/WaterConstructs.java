package com.avatarbending.entity.water;

import com.avatarbending.core.water.HeldWaterTracker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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

    /**
     * How far from its owner a held construct is looked for. A held mass orbits the lead hand
     * (1.6 blocks in front of the eye, WaterMassConstruct.waterTick), so 8 blocks covers it with
     * room for a tick of lag or a teleport; it replaces the old 32-block box around the removed
     * construct.
     */
    public static final double HELD_RADIUS = 8;

    /**
     * Re-derives Plan A's HeldWaterTracker for {@code owner} from the held constructs still alive
     * around the owner. An owner who is not in this level holds nothing here: the tracker is cleared.
     *
     * @param known the owner's live player object when the caller has it (a construct's own
     *              reference), else it is looked up in the player list
     */
    public static void refreshHeld(ServerLevel level, UUID owner, @Nullable ServerPlayer known) {
        ServerPlayer player = known != null && !known.isRemoved() && owner.equals(known.getUUID()) ? known
                : level.getServer() == null ? null : level.getServer().getPlayerList().getPlayer(owner);
        List<WaterConstruct> held = player == null || player.level() != level ? List.of()
                : level.getEntitiesOfClass(WaterConstruct.class, player.getBoundingBox().inflate(HELD_RADIUS),
                        c -> c.isAlive() && c.holdsWater() && owner.equals(c.ownerId()));
        if (held.isEmpty()) HeldWaterTracker.clear(owner);
        else HeldWaterTracker.set(owner, held.get(0).phase());
    }
}
