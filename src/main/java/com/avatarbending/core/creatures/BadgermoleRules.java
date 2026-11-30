package com.avatarbending.core.creatures;

/**
 * The badgermole's pure rules (creatures spec 3.3): what it hears, how its temper moves, what it
 * may tunnel through, and the shape of a tunnel slice. No Minecraft types, so every rule is
 * unit-tested; the entity and the vibration tracker feed in the facts.
 */
public final class BadgermoleRules {
    /** A player who walks, sprints, jumps or casts within this many blocks is heard. */
    public static final double HEARING_RANGE = 12.0;
    /** A heard player this close is a trespasser: rear up, growl, then charge. */
    public static final double WARN_RANGE = 6.0;
    /** Music within this many blocks pacifies every badgermole there. */
    public static final double MUSIC_RANGE = 16.0;
    /** Tranquil for five minutes after the music. */
    public static final int TRANQUIL_TICKS = 5 * 60 * 20;
    /** The rear-up and growl before a charge. */
    public static final int WARNING_TICKS = 32;
    /** A hostile badgermole that has not heard its target for this long gives up. */
    public static final int LOSE_TARGET_TICKS = 100;
    /** Movement this recent (ticks) is still heard; jumps and casts carry a little longer. */
    public static final int MOVE_MEMORY = 10;
    public static final int JUMP_MEMORY = 20;
    public static final int CAST_MEMORY = 40;
    /** Blocks this hard or harder are never tunnelled (spec: hardness < 50, so never obsidian). */
    public static final float MAX_HARDNESS = 50f;

    private BadgermoleRules() {}

    /**
     * Whether a badgermole hears a player (spec 3.3: walking, sprinting, jumping or casting within
     * 12 blocks is heard; a crouching or still player is not). Sneaking muffles footsteps only: a
     * jump or a cast still shakes the ground.
     *
     * @param ticksSinceMove ticks since the player last moved horizontally
     * @param ticksSinceJump ticks since the player last jumped
     * @param ticksSinceCast ticks since the player last bent
     */
    public static boolean isHeard(double distance, boolean crouching, long ticksSinceMove, long ticksSinceJump,
                                  long ticksSinceCast) {
        if (distance > HEARING_RANGE) return false;
        if (ticksSinceCast <= CAST_MEMORY) return true;
        if (ticksSinceJump <= JUMP_MEMORY) return true;
        return !crouching && ticksSinceMove <= MOVE_MEMORY;
    }

    /** A badgermole's temper. */
    public enum Mood { CALM, WARNING, HOSTILE, TRANQUIL }

    /**
     * One step of the temper (called each tick by a badgermole).
     *
     * @param mood        the current mood
     * @param moodTicks   ticks spent in it
     * @param tranquil    music is still pacifying it
     * @param tame        tame badgermoles are never territorial
     * @param trespasser  a heard player is within {@link #WARN_RANGE}
     * @param targetValid (warning/hostile) its target is alive, near and recently heard
     */
    public static Mood next(Mood mood, int moodTicks, boolean tranquil, boolean tame, boolean trespasser,
                            boolean targetValid) {
        if (tranquil) return Mood.TRANQUIL;
        if (tame) return Mood.CALM;
        return switch (mood) {
            case TRANQUIL, CALM -> trespasser ? Mood.WARNING : Mood.CALM;
            case WARNING -> moodTicks >= WARNING_TICKS
                    ? (trespasser || targetValid ? Mood.HOSTILE : Mood.CALM) : Mood.WARNING;
            case HOSTILE -> targetValid ? Mood.HOSTILE : Mood.CALM;
        };
    }

    /** Facts about one block in a tunnel's path. */
    public record BlockFacts(boolean air, boolean earthMatter, boolean ore, boolean hasBlockEntity,
                             boolean unbendable, float hardness) {}

    /**
     * Whether a badgermole may bend this block out of the way: earth matter only, never an ore (it
     * stays standing in the tunnel wall), never a block entity, never bedrock or obsidian
     * (unbendable, or hardness below zero or at least {@link #MAX_HARDNESS}).
     */
    public static boolean canTunnel(BlockFacts b) {
        if (b.air() || !b.earthMatter() || b.ore() || b.hasBlockEntity() || b.unbendable()) return false;
        return b.hardness() >= 0f && b.hardness() < MAX_HARDNESS;
    }

    /**
     * The cells of one 3 wide x 3 high tunnel slice {@code ahead} blocks in front of a badgermole
     * standing at (x, y, z) facing {@code yawDegrees} (Minecraft yaw: 0 = +z, 90 = -x), snapped to
     * the dominant axis. Returns {x, y, z} triples, bottom row first.
     */
    public static int[][] slice(double x, double y, double z, float yawDegrees, double ahead) {
        double rad = Math.toRadians(yawDegrees);
        double fx = -Math.sin(rad), fz = Math.cos(rad);
        int ax, az;
        if (Math.abs(fx) >= Math.abs(fz)) {
            ax = fx > 0 ? 1 : -1;
            az = 0;
        } else {
            ax = 0;
            az = fz > 0 ? 1 : -1;
        }
        int lx = -az, lz = ax; // the lateral axis
        int cx = (int) Math.floor(x + ax * ahead), cz = (int) Math.floor(z + az * ahead);
        int by = (int) Math.floor(y + 0.01);
        int[][] out = new int[9][];
        int i = 0;
        for (int dy = 0; dy < 3; dy++) {
            for (int d = -1; d <= 1; d++) out[i++] = new int[]{cx + lx * d, by + dy, cz + lz * d};
        }
        return out;
    }

    /** Whether a root vegetable tames the badgermole: only while tranquil, 1 in 4 ({@code roll} in [0, 4)). */
    public static boolean tames(boolean tranquil, int roll) {
        return tranquil && roll == 0;
    }
}
