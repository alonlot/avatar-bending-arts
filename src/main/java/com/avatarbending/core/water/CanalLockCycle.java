package com.avatarbending.core.water;

/**
 * The canal lock's cycle (water spec section 3): "A boat enters, the gate closes, and the water
 * level rises -- no redstone. Opening it is a bending-only interaction." Pure.
 *
 * <p>LOW (lower gate open) --bend--> RISING: the lower gate closes, then one layer fills per step
 * until {@link CanalLockGeometry#LAYERS} are full, then the upper gate opens: HIGH. HIGH --bend-->
 * FALLING: the upper gate closes, one layer drains per step, then the lower gate opens: LOW.
 * A bend while the water is moving does nothing.
 */
public final class CanalLockCycle {

    /** One layer every half second. */
    public static final int STEP_TICKS = 10;

    public enum Stage { LOW, RISING, HIGH, FALLING }

    public enum Action { NONE, FILL_LAYER, DRAIN_LAYER, OPEN_UPPER, OPEN_LOWER }

    /** What one scheduled step does, and the stone's stage and level afterwards. */
    public record Step(Stage stage, int level, Action action, int layer) {}

    private CanalLockCycle() {}

    /** The stage a bend moves the lock into; unchanged while the water is already moving. */
    public static Stage onBend(Stage stage) {
        return switch (stage) {
            case LOW -> Stage.RISING;
            case HIGH -> Stage.FALLING;
            default -> stage;
        };
    }

    /** One scheduled step from ({@code stage}, {@code level} = layers currently risen). */
    public static Step step(Stage stage, int level) {
        switch (stage) {
            case RISING:
                if (level < CanalLockGeometry.LAYERS) {
                    return new Step(Stage.RISING, level + 1, Action.FILL_LAYER, level);
                }
                return new Step(Stage.HIGH, level, Action.OPEN_UPPER, -1);
            case FALLING:
                if (level > 0) {
                    return new Step(Stage.FALLING, level - 1, Action.DRAIN_LAYER, level - 1);
                }
                return new Step(Stage.LOW, 0, Action.OPEN_LOWER, -1);
            default:
                return new Step(stage, level, Action.NONE, -1);
        }
    }

    /** True while scheduled steps must keep coming. */
    public static boolean moving(Stage stage) {
        return stage == Stage.RISING || stage == Stage.FALLING;
    }
}
