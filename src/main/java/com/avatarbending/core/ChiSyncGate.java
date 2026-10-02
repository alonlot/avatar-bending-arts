package com.avatarbending.core;

/**
 * When the server sends the player a bender-state sync on its own (not caused by an action):
 * the full snapshot every {@link #FULL_PERIOD} ticks, and in between every {@link #CHI_PERIOD}
 * ticks if (and only if) chi changed since the last sync, so the client chi bar moves in
 * half-second steps while chi regenerates but costs nothing at full chi. Pure.
 */
public final class ChiSyncGate {
    public static final int FULL_PERIOD = 20;
    public static final int CHI_PERIOD = 10;

    private ChiSyncGate() {}

    /**
     * @param playerTick   the player's tick counter
     * @param chi          current chi
     * @param lastSyncedChi chi at the last sync that went out (NaN if none yet)
     */
    public static boolean shouldSync(int playerTick, float chi, float lastSyncedChi) {
        if (playerTick % FULL_PERIOD == 0) return true;
        return playerTick % CHI_PERIOD == 0 && chi != lastSyncedChi;
    }
}
