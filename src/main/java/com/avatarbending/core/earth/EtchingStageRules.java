package com.avatarbending.core.earth;

/** What the showcase recorder wipes from the etching stage before a take (a sigil left by an earlier take). */
public final class EtchingStageRules {
    private EtchingStageRules() {}

    /** True for a block id that is an etched sigil or an armed glyph: it must not be on the stage before the cast. */
    public static boolean leftover(String blockId) {
        return blockId != null && (EarthConversions.isEtched(blockId) || EarthConversions.GLYPH_ID.equals(blockId));
    }
}
