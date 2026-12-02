package com.avatarbending.primitive;

/**
 * The volume primitives a {@code VfxSpec.Mesh} can ask for. Element neutral: fire, water, earth
 * and air pick a kind and a colour ramp; the client decides textures and layers per ramp. How each
 * kind reads the mesh's fields:
 * <ul>
 *   <li>{@link #ORB} - a glowing ball at the origin (layered billboards + a scrolling noise shell,
 *       hot core, soft rim, flicker). {@code radius} = body radius; {@code axis} = travel
 *       direction and {@code length} = how far its comet tail streams back (0 = round).</li>
 *   <li>{@link #CONE} - an open cone from the origin along {@code axis}: {@code length} long,
 *       {@code radius} wide at the far end (breath, jets, sprays, funnels).</li>
 *   <li>{@link #SHELL} - a sphere or dome centred on the origin, pole on {@code axis};
 *       {@code arcDegrees} is the cap angle (180 = whole sphere, 90 = hemisphere).</li>
 *   <li>{@link #WALL} - an upright curtain centred on the origin, facing {@code axis} (horizontal);
 *       {@code radius} = half its width, {@code length} = its height.</li>
 *   <li>{@link #RING} - an upright band round a circle of {@code radius} in the plane normal to
 *       {@code axis}, {@code length} tall (a ring of fire, a whirlpool rim).</li>
 *   <li>{@link #CRESCENT} - a flat crescent of outer {@code radius} and width {@code length},
 *       spanning {@code arcDegrees}, in the plane normal to {@code axis}, its middle pointing at
 *       {@code side}; it turns {@code spin} times a second (a thrown disc).</li>
 *   <li>{@link #BOLT} - branching jagged lightning from the origin along {@code axis} for
 *       {@code length} blocks, {@code radius} wide, re-shaped every few ticks. ANCHORED (a
 *       flying strike), it instead reaches from the anchor back toward where the anchor was when
 *       the bolt first appeared, at most {@code length} blocks: the channel behind the tip.</li>
 *   <li>{@link #SHOCKWAVE} - a flat ring in the plane normal to {@code axis} that expands from the
 *       origin to {@code radius} over the mesh's life; {@code length} = band width.</li>
 *   <li>{@link #FLASH} - a brief camera-facing starburst of {@code radius} at the origin.</li>
 *   <li>{@link #POOL} - a flat patch of surface of half-width {@code radius} lying in the horizontal plane
 *       at the origin (a molten cell, a puddle): a rim, a body and a hot, slowly crawling skin.</li>
 * </ul>
 */
public enum MeshKind {
    ORB(0), CONE(1), SHELL(2), WALL(3), RING(4), CRESCENT(5), BOLT(6), SHOCKWAVE(7), FLASH(8), POOL(9);

    private final int wireId;

    MeshKind(int wireId) { this.wireId = wireId; }

    public int wireId() { return wireId; }

    public static MeshKind byWireId(int id) {
        for (MeshKind k : values()) if (k.wireId == id) return k;
        return null;
    }
}
