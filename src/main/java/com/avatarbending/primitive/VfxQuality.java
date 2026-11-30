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
    // particles, ribbon segments, heat haze, bloom levels, first bloom level (1 = half size), bloom intensity, mesh detail
    LOW(0.25f, 0.25f, false, 0, 2, 0f, 0.5f),
    MEDIUM(0.55f, 0.5f, false, 2, 2, 0.5f, 0.75f),
    HIGH(1.0f, 1.0f, true, 3, 2, 0.6f, 1.0f),
    ULTRA(1.75f, 1.5f, true, 4, 1, 0.7f, 1.5f);

    private final float particleFactor;
    private final float ribbonFactor;
    private final boolean postChain;
    private final int bloomLevels;
    private final int bloomFirstLevel;
    private final float bloomIntensity;
    private final float meshDetail;

    VfxQuality(float particleFactor, float ribbonFactor, boolean postChain, int bloomLevels, int bloomFirstLevel,
               float bloomIntensity, float meshDetail) {
        this.particleFactor = particleFactor;
        this.ribbonFactor = ribbonFactor;
        this.postChain = postChain;
        this.bloomLevels = bloomLevels;
        this.bloomFirstLevel = bloomFirstLevel;
        this.bloomIntensity = bloomIntensity;
        this.meshDetail = meshDetail;
    }

    /**
     * How many blurred levels the bloom chain builds (0 = no bloom at all). Medium gets a cheap
     * two-level bloom at quarter size; High and Ultra start at half size.
     */
    public int bloomLevels() {
        return bloomLevels;
    }

    /** The size of the first bloom level as a power of two below the screen (1 = 1/2, 2 = 1/4). */
    public int bloomFirstLevel() {
        return bloomFirstLevel;
    }

    /** How strongly the bloom is added back onto the scene. */
    public float bloomIntensity() {
        return bloomIntensity;
    }

    /** Whether the heat-haze distortion pass runs (it costs a full-screen copy and pass). */
    public boolean heatHaze() {
        return postChain;
    }

    /** Scales mesh tessellation (rings, segments, layers) for this tier. Never below a usable minimum. */
    public int scaleMeshDetail(int base, int min) {
        return Math.max(min, Math.round(base * meshDetail));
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
