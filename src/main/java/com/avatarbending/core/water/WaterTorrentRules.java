package com.avatarbending.core.water;

/**
 * The charged water bullet's torrent, pure: a connected, twisting column of water from the hands to
 * the head of the blast. The column is as wide as the shot is big (a full charge is about 1.05
 * blocks), so a tap bullet never gets one.
 */
public final class WaterTorrentRules {
    /** Thinnest and thickest column in blocks. */
    public static final float MIN_WIDTH = 0.7f;
    public static final float MAX_WIDTH = 1.4f;
    /** Blocks of column per block of shot size, on top of {@link #BASE_WIDTH}. */
    public static final float BASE_WIDTH = 0.45f;
    public static final float WIDTH_PER_SIZE = 0.55f;
    /** The column never needs to stretch past this many blocks back from the head. */
    public static final float MAX_LENGTH = 40f;
    /** Foam strands wound round the column. */
    public static final int STRANDS = 3;

    private WaterTorrentRules() {}

    /** Column thickness (blocks) for a shot of the given size: about 1.05 at a full-charge blast (size 1.08). */
    public static float width(float size) {
        float s = Float.isFinite(size) ? size : 0f;
        return Math.max(MIN_WIDTH, Math.min(MAX_WIDTH, BASE_WIDTH + WIDTH_PER_SIZE * s));
    }

    /** Whether this shot is drawn as a torrent: a liquid blast (the charged shot), never the tap bullet. */
    public static boolean isTorrent(WaterBulletRules.Shot shot) { return shot == WaterBulletRules.Shot.BLAST; }

    /** Twist of the column's foam strands (radians) at {@code t} 0..1 along a column of {@code length} blocks, at {@code time}. */
    public static double twist(double t, double length, float time, int strand) {
        return time * 0.9 + t * length * 1.6 + strand * (2 * Math.PI / STRANDS);
    }
}
