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

    public static EarthConfig.WorldEditMode mode() {
        return EarthConfig.worldEdits(); // 3A accessor: falls back to PERMANENT before the config loads
    }

    static String path(String id) {
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }
}
