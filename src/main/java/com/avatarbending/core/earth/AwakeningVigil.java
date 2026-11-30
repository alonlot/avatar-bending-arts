package com.avatarbending.core.earth;

/**
 * The earth awakening rule, Minecraft-free (P-20). A non-bender standing on the academy's
 * awakening stone, barefoot and still, for {@link #REQUIRED_TICKS} consecutive ticks awakens.
 * Canon inputs (earth spec 1 and 3): bare feet let an earthbender feel the earth; neutral jing is
 * waiting and listening. Any broken condition restarts the count.
 */
public final class AwakeningVigil {
    public enum Outcome { IDLE, VIGIL, AWAKENED }

    /** Ten seconds at 20 ticks per second. */
    public static final int REQUIRED_TICKS = 200;

    private int ticks;

    public Outcome tick(boolean nonBender, boolean onStone, boolean barefoot, boolean still) {
        if (!(nonBender && onStone && barefoot && still)) {
            ticks = 0;
            return Outcome.IDLE;
        }
        ticks++;
        if (ticks >= REQUIRED_TICKS) {
            ticks = 0;
            return Outcome.AWAKENED;
        }
        return Outcome.VIGIL;
    }

    public int ticks() {
        return ticks;
    }

    public float progress() {
        return ticks / (float) REQUIRED_TICKS;
    }
}
