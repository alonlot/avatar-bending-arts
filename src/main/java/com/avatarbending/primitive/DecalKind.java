package com.avatarbending.primitive;

/**
 * What a {@code VfxSpec.Decal} leaves on a block face. Element neutral: each element picks its
 * mark; the client owns the textures. {@link #SCORCH} glows like embers before it cools.
 */
public enum DecalKind {
    SCORCH(0), FROST(1), WET(2), CRACK(3);

    private final int wireId;

    DecalKind(int wireId) { this.wireId = wireId; }

    public int wireId() { return wireId; }

    public static DecalKind byWireId(int id) {
        for (DecalKind k : values()) if (k.wireId == id) return k;
        return null;
    }
}
