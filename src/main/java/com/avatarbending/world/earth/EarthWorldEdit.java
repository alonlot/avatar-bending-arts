package com.avatarbending.world.earth;

import com.avatarbending.core.BenderData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Opens {@link EarthEditSession}s. The per-ability cap is {@code EarthConfig.capFor(path, dflt)};
 * the mode is the server's {@code world_edits} setting (P-11; default {@code permanent}).
 * Only {@link #beginMetal} sessions may bend metal, and only for a player who learned the
 * metalbending family (earth spec 2.3, P-13); netherite stays refused by the tags for everyone.
 */
public final class EarthWorldEdit {
    public static final String METALBENDING_ID = "avatarbending:metalbending";

    private EarthWorldEdit() {}

    public static EarthEditSession begin(ServerLevel level, ServerPlayer actor, String abilityId, int defaultCap) {
        return new EarthEditSession(level, actor, abilityId,
                EarthConfig.capFor(path(abilityId), defaultCap), false, mode());
    }

    public static EarthEditSession beginMetal(ServerLevel level, ServerPlayer actor, String abilityId, int defaultCap) {
        boolean metalbender = BenderData.of(actor).resolve()
                .map(d -> d.state().hasLearned(METALBENDING_ID)).orElse(false);
        return new EarthEditSession(level, actor, abilityId,
                EarthConfig.capFor(path(abilityId), defaultCap), metalbender, mode());
    }

    /**
     * Puts a block the bender's own earlier journalled take removed back into the world when no
     * actor is left to open a session (logged out, removed): into {@code pos} if it is free (air or
     * replaceable, no block entity). It reverses a journalled take, so it adds no journal entry of
     * its own (a REVERTING expiry of the take then finds the cell already restored and skips it).
     */
    public static boolean restoreUnowned(ServerLevel level, net.minecraft.core.BlockPos pos,
                                         net.minecraft.world.level.block.state.BlockState state) {
        if (!level.isInWorldBounds(pos) || !level.isLoaded(pos) || level.getBlockEntity(pos) != null) return false;
        net.minecraft.world.level.block.state.BlockState old = level.getBlockState(pos);
        if (!old.isAir() && !old.canBeReplaced()) return false;
        return level.setBlock(pos, state, net.minecraft.world.level.block.Block.UPDATE_ALL);
    }

    public static EarthConfig.WorldEditMode mode() {
        return EarthConfig.worldEdits(); // 3A accessor: falls back to PERMANENT before the config loads
    }

    static String path(String id) {
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }
}
