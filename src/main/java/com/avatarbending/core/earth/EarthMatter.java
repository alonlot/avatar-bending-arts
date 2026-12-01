package com.avatarbending.core.earth;

/**
 * What an earthbender can move — earth spec 2.3 ("What can be bent") and phase ruling P-13.
 * Canon: <i>variety of bendable matter</i> — earthbenders have the widest range of material of
 * the four arts; metal only for the rare metalbender; platinum (netherite) for no one.
 * Pure: the Minecraft side ({@code world.earth.EarthBlockTags}) feeds in the tag booleans.
 */
public final class EarthMatter {
    /** Family id of Metalbending (interfaces.md, fixed). A metalbender has learned it. */
    public static final String METALBENDING_FAMILY = "avatarbending:metalbending";

    public enum Bendability { BENDABLE, METAL, NEVER }

    private EarthMatter() {}

    /**
     * Rule order (P-13): a block entity is never bent (a storage room can never be dissolved);
     * platinum is never bent by anyone; unbendable never; metal only by metalbenders; bendable yes;
     * anything untagged no.
     */
    public static Bendability classify(boolean hasBlockEntity, boolean platinum, boolean unbendable,
                                       boolean metal, boolean bendable) {
        if (hasBlockEntity) return Bendability.NEVER;
        if (platinum) return Bendability.NEVER;
        if (unbendable) return Bendability.NEVER;
        if (metal) return Bendability.METAL;
        if (bendable) return Bendability.BENDABLE;
        return Bendability.NEVER;
    }

    public static boolean canBend(Bendability b, boolean metalbender) {
        return switch (b) {
            case BENDABLE -> true;
            case METAL -> metalbender;
            case NEVER -> metalbender;
        };
    }
}
