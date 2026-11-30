package com.avatarbending.entity.creatures;

import net.minecraft.world.entity.player.Player;

/**
 * The vertical keys of a rider steering a flying or swimming mount (creatures spec 3.1, ruling C-3).
 * Vanilla has no "ascend/descend" input a server could read for a passenger, and in 1.20 a mount
 * steered by a player is simulated by THAT player's client anyway, so the client installs a
 * {@link Source} that reads its own keys (jump and the mount descend key) for its local player,
 * and the shared mount code asks this class. On a dedicated server the default source answers
 * false (the server never simulates a player-steered mount). GameTests drive mounts through the
 * mount's own test seam instead.
 */
public final class RiderInput {
    /** Where the keys come from. */
    public interface Source {
        boolean ascend(Player rider);

        boolean descend(Player rider);
    }

    private static final Source NONE = new Source() {
        @Override public boolean ascend(Player rider) { return false; }

        @Override public boolean descend(Player rider) { return false; }
    };

    private static volatile Source source = NONE;

    private RiderInput() {}

    /** Called once by the client setup. */
    public static void install(Source s) {
        source = s == null ? NONE : s;
    }

    public static boolean ascend(Player rider) {
        return source.ascend(rider);
    }

    public static boolean descend(Player rider) {
        return source.descend(rider);
    }
}
