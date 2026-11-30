package com.avatarbending.world.earth;

import net.minecraft.server.level.ServerPlayer;

/**
 * What an {@code EarthStatus} does while it is active. Each ability registers the behaviour of the
 * status it applies with {@link EarthStatuses#register} from its own block in
 * {@code EarthAbilities.bootstrap}, so adding a status never edits a shared switch.
 */
public interface StatusBehaviour {
    StatusBehaviour NONE = new StatusBehaviour() {};

    default void start(ServerPlayer player, float magnitude) {}

    default void tick(ServerPlayer player, float magnitude) {}

    default void end(ServerPlayer player) {}
}
