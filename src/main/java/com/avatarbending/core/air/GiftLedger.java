package com.avatarbending.core.air;

/**
 * Net giving (Air spec §8, detachment): only wealth that really leaves an airbender relieves
 * attachment. Units the airbender has received from other people's tosses are an open balance;
 * a later gift first pays that balance back and only the excess counts. So tossing the same
 * diamonds back and forth with a partner relieves attachment once, not on every round. Pure.
 */
public final class GiftLedger {
    /** The airbender gives {@code given} units while holding {@code received} unbalanced units. */
    public record Result(int credited, int receivedAfter) {}

    private GiftLedger() {}

    public static Result give(int given, int received) {
        int g = Math.max(0, given);
        int r = Math.max(0, received);
        int offset = Math.min(g, r);
        return new Result(g - offset, r - offset);
    }

    /** The airbender picks up {@code units} that someone else tossed. Saturates instead of overflowing. */
    public static int receive(int received, int units) {
        long sum = (long) Math.max(0, received) + Math.max(0, units);
        return (int) Math.min(Integer.MAX_VALUE, sum);
    }
}
