package com.avatarbending.core.earth;

/**
 * One sample of an earthbender's footing (earth spec 1, passives table). {@code palmContact} is
 * the canon crouch-and-palm recovery: "the weakness can be overcome by bringing other body parts
 * into contact with the earth" — boots on, crouched on earth. It counts as contact for chi only;
 * seismic sense still wants bare feet ("a shoe sole interferes with seismic sense").
 */
public record EarthGround(GroundKind kind, boolean barefoot, boolean underground, boolean stoneBiome,
                          boolean spring, boolean enclosedInMetal, boolean enclosedInPlatinum,
                          boolean metalbender, boolean palmContact) {

    /** The fixed interfaces.md shape; palm contact defaults to false. */
    public EarthGround(GroundKind kind, boolean barefoot, boolean underground, boolean stoneBiome,
                       boolean spring, boolean enclosedInMetal, boolean enclosedInPlatinum,
                       boolean metalbender) {
        this(kind, barefoot, underground, stoneBiome, spring, enclosedInMetal, enclosedInPlatinum,
                metalbender, false);
    }

    /** Skin on the earth: bare feet, or the palm of a crouching bender. */
    public boolean earthContact() {
        return barefoot || palmContact;
    }

    /** Standing on something this bender can bend: earth, sand, or (for a metalbender) metal. */
    public boolean groundIsBendable() {
        return kind == GroundKind.NATURAL || kind == GroundKind.SAND
                || (kind == GroundKind.METAL && metalbender);
    }
}
