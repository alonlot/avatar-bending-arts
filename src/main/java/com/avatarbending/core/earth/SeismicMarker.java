package com.avatarbending.core.earth;

/**
 * One thing seismic sense felt (earth spec #12): a creature's body, a fuzzy blob (on sand), a
 * cavity cell, a metal block, or the subject of a heartbeat read. Pure value; the packet codec
 * enforces the bounds below.
 *
 * <p>{@code x/z} is the centre and {@code y} the bottom of the marked box. {@code entityId} is the
 * felt creature's network id when the sense has entity detail (the client then draws the live
 * creature's own silhouette), {@link #NO_ENTITY} otherwise (cells, sand blobs).
 */
public record SeismicMarker(byte kind, float x, float y, float z, float width, float height, int entityId) {
    public static final byte PLAYER = 0;
    public static final byte HOSTILE = 1;
    public static final byte PASSIVE = 2;
    public static final byte FUZZY = 3;
    public static final byte CAVITY = 4;
    public static final byte METAL = 5;
    /** The subject of a truth-seeing read: its silhouette beats at the read heart rate. */
    public static final byte HEART = 6;

    public static final int NO_ENTITY = -1;
    public static final int MAX_MARKERS = 192;
    public static final int MAX_LIFE_TICKS = 200;
    /** Largest marked box edge, in blocks (an entity box bigger than this is clamped by the scanner). */
    public static final float MAX_SIZE = 16f;

    /** A marker with no creature behind it (a cell or a blob). */
    public SeismicMarker(byte kind, float x, float y, float z, float width, float height) {
        this(kind, x, y, z, width, height, NO_ENTITY);
    }

    public static boolean validKind(int kind) {
        return kind >= PLAYER && kind <= HEART;
    }

    /** A creature marker (its colour is the creature's, and it may carry an entity id). */
    public static boolean isCreature(int kind) {
        return kind == PLAYER || kind == HOSTILE || kind == PASSIVE || kind == FUZZY || kind == HEART;
    }

    /** Finite coordinates, a sane positive size, and a non-negative id or {@link #NO_ENTITY}. */
    public boolean finite() {
        return Float.isFinite(x) && Float.isFinite(y) && Float.isFinite(z)
                && Float.isFinite(width) && Float.isFinite(height)
                && width > 0f && height > 0f && width <= MAX_SIZE && height <= MAX_SIZE
                && entityId >= NO_ENTITY;
    }

    /** Deterministic sand-fuzz offset in [-1.2, 1.2] for an entity id and axis. */
    public static float jitter(int entityId, int axis) {
        int k = Math.floorMod(entityId * 31 + axis * 17, 7) - 3;
        return k * 0.4f;
    }
}
