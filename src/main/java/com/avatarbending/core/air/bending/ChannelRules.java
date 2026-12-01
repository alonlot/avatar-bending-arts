package com.avatarbending.core.air.bending;

/** Why a channel ends (ruling R4B-CHANNEL), in priority order. Pure. */
public final class ChannelRules {
    /**
     * {@code UNEQUIPPED}: the player switched the equipped ability away from the one the channel
     * started under - the key that would end it now belongs to another family, so it ends at once.
     */
    public enum EndReason { NONE, DEAD, UNEQUIPPED, REPRESSED, SNEAK, CHI_OUT, EXPIRED, FINISHED, REPLACED, LOGOUT, DIMENSION, NOT_AIR }

    private ChannelRules() {}

    /** {@link #check(boolean, int, int, float, float, boolean, boolean, boolean)} with the equipped ability unchanged. */
    public static EndReason check(boolean alive, int age, int maxTicks, float drainPerTick, float chi,
                                  boolean repressed, boolean sneakEdge) {
        return check(alive, age, maxTicks, drainPerTick, chi, repressed, sneakEdge, false);
    }

    /**
     * @param age           ticks the channel has run, counting this one (1 on its first tick)
     * @param maxTicks      the channel's length; it runs while {@code age <= maxTicks}
     * @param drainPerTick  what this tick costs ({@link #drainFor}: 0 in creative)
     * @param repressed     a new BEND press of the same family since the channel began
     * @param sneakEdge     a fresh sneak press on a movement channel ("dismount")
     * @param unequipped    the equipped ability is no longer the one the channel started under
     */
    public static EndReason check(boolean alive, int age, int maxTicks, float drainPerTick, float chi,
                                  boolean repressed, boolean sneakEdge, boolean unequipped) {
        if (!alive) return EndReason.DEAD;
        if (unequipped) return EndReason.UNEQUIPPED;
        if (repressed) return EndReason.REPRESSED;
        if (sneakEdge) return EndReason.SNEAK;
        if (drainPerTick > 0f && !(chi >= drainPerTick)) return EndReason.CHI_OUT;
        if (age > maxTicks) return EndReason.EXPIRED;
        return EndReason.NONE;
    }

    /**
     * The chi one channel tick costs. Creative bends for free (user rule; drift E8): no drain, and
     * so no chi-out end either. A negative or NaN drain is no drain.
     */
    public static float drainFor(float drainPerTick, boolean creative) {
        if (creative || !(drainPerTick > 0f)) return 0f;
        return drainPerTick;
    }

    /** {@link #drainFor(float, boolean)}; the Avatar State spends no chi either (review M5). */
    public static float drainFor(float drainPerTick, boolean creative, boolean avatarState) {
        return avatarState ? 0f : drainFor(drainPerTick, creative);
    }
}
