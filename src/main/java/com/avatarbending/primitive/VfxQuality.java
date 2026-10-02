package com.avatarbending.primitive;

import java.util.Locale;

/**
 * The Low/Medium/High/Ultra slider from master spec section 6. Pure logic: no Minecraft types,
 * so the scaling factors are unit-testable without a game. Medium is the documented default.
 *
 * The dev machine is 16GB and runs at 82-96% memory commit (master spec section 6's performance
 * constraint) - LOW and MEDIUM must stay cheap, not just "cheaper than Ultra".
 */
public enum VfxQuality {
    LOW(0.25f, 0.25f, false),
    MEDIUM(0.55f, 0.5f, false),
    HIGH(1.0f, 1.0f, true),
    ULTRA(1.75f, 1.5f, true);

    private final float particleFactor;
    private final float ribbonFactor;
    private final boolean postChain;

    VfxQuality(float particleFactor, float ribbonFactor, boolean postChain) {
        this.particleFactor = particleFactor;
        this.ribbonFactor = ribbonFactor;
        this.postChain = postChain;
    }

    /** The raw particle multiplier for this tier. Sustained emitters spread it over time with
     *  {@link EmissionCarry} rather than rounding it per tick (Plan 1D task F4). */
    public float particleFactor() {
        return particleFactor;
    }

    /** Scales a designer-authored particle count for this tier. Never rounds a positive base to zero. */
    public int scaleParticles(int base) {
        if (base <= 0) return 0;
        return Math.max(1, Math.round(base * particleFactor));
    }

    /** Scales the number of quads a ribbon spline is sampled into. */
    public int scaleRibbonSegments(int base) {
        if (base <= 0) return 0;
        return Math.max(2, Math.round(base * ribbonFactor));
    }

    /** Whether the bloom/heat-haze post-chain is allowed to run at this tier at all. */
    public boolean postChainEnabled() {
        return postChain;
    }

    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static VfxQuality byName(String name) {
        if (name == null) return MEDIUM;
        for (VfxQuality q : values()) {
            if (q.getSerializedName().equals(name.toLowerCase(Locale.ROOT))) return q;
        }
        return MEDIUM;
    }
}
