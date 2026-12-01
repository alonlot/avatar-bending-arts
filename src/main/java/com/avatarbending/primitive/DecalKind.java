package com.avatarbending.primitive;

/**
 * What a {@code VfxSpec.Decal} leaves on a block face. Element neutral: each element picks its
 * mark; the client owns the textures. {@link #SCORCH} glows like embers before it cools.
 */
public enum DecalKind {
    SCORCH(0), FROST(1), WET(2), CRACK(3),
    /** Dark irregular char (no glow outline of its own beyond a dull ember rim that cools in about 1.5 s). */
    CHAR(4),
    /** A heated spot: a hot core and halo that cool from yellow-white to dull red over its life. */
    HEAT(5);

    private final int wireId;

    DecalKind(int wireId) { this.wireId = wireId; }

    public int wireId() { return wireId; }

    public static DecalKind byWireId(int id) {
        for (DecalKind k : values()) if (k.wireId == id) return k;
        return null;
    }
}
