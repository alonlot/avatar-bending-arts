package com.avatarbending.core.earth;

/** What an earthbender is standing on — earth spec 1 chi conditions and the Ground contact passive. */
public enum GroundKind {
    NATURAL, SAND, WOOD, METAL, ICE, WOOL, GLASS, WATER, OTHER, AIR;

    /** Precedence: in water, then airborne, then sand (bendable but "imprecise, not weak"), then
     *  bendable earth, then the named weak surfaces, else OTHER. */
    public static GroundKind classify(boolean inWater, boolean onGround, boolean sand, boolean bendable,
                                      boolean metal, boolean ice, boolean wood, boolean wool, boolean glass) {
        if (inWater) return WATER;
        if (!onGround) return AIR;
        if (sand) return SAND;
        if (bendable) return NATURAL;
        if (metal) return METAL;
        if (ice) return ICE;
        if (wood) return WOOD;
        if (wool) return WOOL;
        if (glass) return GLASS;
        return OTHER;
    }
}
