package com.avatarbending.entity.creatures;

/**
 * Snow spray at a polar bear dog's paws: when it runs over snow or ice it kicks up white
 * powder. Pure rules (no Minecraft types) so they can be unit tested; the entity spawns the particles.
 */
public final class SnowSpray {
    /** Horizontal speed (blocks per tick) below which the paws kick up nothing. */
    public static final double MIN_SPEED = 0.12;
    /** Speed (blocks per tick) from which each paw throws a second puff. */
    public static final double FAST_SPEED = 0.3;

    /** Paw positions as {right, forward} offsets from the body centre, in blocks: front pair then back pair. */
    public static final double[][] PAWS = {{0.45, 0.85}, {-0.45, 0.85}, {0.45, -0.85}, {-0.45, -0.85}};

    private SnowSpray() {}

    /** Puffs each paw throws this tick: none off snow or when slow, one at a run, two at a sprint. */
    public static int puffsPerPaw(boolean onSnowOrIce, double horizontalSpeed) {
        if (!onSnowOrIce || horizontalSpeed < MIN_SPEED) return 0;
        return horizontalSpeed >= FAST_SPEED ? 2 : 1;
    }
}
