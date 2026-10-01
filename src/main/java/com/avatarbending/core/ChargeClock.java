package com.avatarbending.core;

/**
 * Server-authoritative charge (Plan 1C Task 5, amendment C / ruling P12). Pure: no Minecraft
 * types, so it is JUnit-tested without a game.
 *
 * <p>The server stamps a {@link Start} when {@code CBeginChargePacket} arrives and computes the
 * charge from its OWN tick clock when {@code CUseAbilityPacket} arrives. The charge value the
 * client sends is never trusted: a modified client could otherwise claim a full charge on every
 * tap and remove both halves of the time-for-power trade (master spec 5.3).
 *
 * <p>Also the single home of {@link #MAX_CHARGE_TICKS}, shared by the client's hold counter
 * ({@code KeyBinds}) and the server (ruling P10).
 */
public final class ChargeClock {
    /** Ticks of holding for a full charge (1.5 s at 20 Hz). */
    public static final int MAX_CHARGE_TICKS = 30;

    /** When (server tick) a charge of {@code abilityId} began. */
    public record Start(String abilityId, int tick) {}

    private ChargeClock() {}

    /**
     * {@code min(1, (now - start) / MAX_CHARGE_TICKS)}; 0 when there is no start, when the start
     * names another ability, or when the elapsed time is zero or negative.
     *
     * <p>The elapsed time is an {@code int} subtraction on purpose: two's-complement wrap makes
     * {@code now - start} correct across {@code MinecraftServer#getTickCount()} overflowing from
     * {@code Integer.MAX_VALUE} to {@code Integer.MIN_VALUE}.
     */
    public static float chargeAt(Start start, String abilityId, int nowTick) {
        if (start == null || abilityId == null || !abilityId.equals(start.abilityId())) return 0f;
        int elapsed = nowTick - start.tick();
        if (elapsed <= 0) return 0f;
        if (elapsed >= MAX_CHARGE_TICKS) return 1f;
        return elapsed / (float) MAX_CHARGE_TICKS;
    }
}
