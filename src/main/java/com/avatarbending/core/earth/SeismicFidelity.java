package com.avatarbending.core.earth;

/**
 * How well <i>seismic sense</i> works from the current footing. Earth spec passives: bare feet
 * are required for full fidelity, boots degrade it to a short radius; on sand it is fuzzy (no
 * entity detail, no heartbeat/lie detection). Master spec 7.2: it fails on wood, ice and metal.
 */
public enum SeismicFidelity {
    FULL(32, true, true),
    DEGRADED(8, true, true),
    FUZZY(16, false, false),
    NONE(0, false, false);

    private final int radius;
    private final boolean entityDetail;
    private final boolean heartbeat;

    SeismicFidelity(int radius, boolean entityDetail, boolean heartbeat) {
        this.radius = radius;
        this.entityDetail = entityDetail;
        this.heartbeat = heartbeat;
    }

    public int radius() { return radius; }
    public boolean entityDetail() { return entityDetail; }
    public boolean heartbeat() { return heartbeat; }

    public static SeismicFidelity of(EarthGround g) {
        if (EarthChiConditions.negated(g)) return NONE;
        if (g.kind() == GroundKind.SAND) return FUZZY;
        if (!g.groundIsBendable()) return NONE;
        return g.barefoot() ? FULL : DEGRADED;
    }
}
