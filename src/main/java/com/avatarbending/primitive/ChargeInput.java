package com.avatarbending.primitive;

/**
 * Client-side hold/release decision for the BEND key, one call per client tick. Pure: no
 * Minecraft types, so the rules are unit-testable without a game (same pattern as
 * {@link WheelInput}).
 *
 * <p>Why a screen opening is an ABANDON and not a RELEASE: {@code Minecraft.setScreen} calls
 * {@code KeyMapping.releaseAll()}, so the BEND mapping reads "up" the instant any screen (the
 * ability wheel, chat, the inventory...) opens, even though the player never let go. Treating
 * that as a release would fire the ability from behind a menu. The screen check therefore comes
 * before the key check, and an abandoned hold never produces a release.
 *
 * <p>The charge reported on release is only the client's own estimate, sent on the wire for
 * compatibility; the server ignores it and uses its own clock ({@code core.ChargeClock}).
 */
public final class ChargeInput {

    public enum Action {
        NONE,
        /** The key just went down: predict the windup and tell the server. */
        BEGIN,
        /** The key came up with no screen open: send the cast. See {@link #releasedCharge()}. */
        RELEASE,
        /** A screen opened mid-hold: recover locally, never cast. */
        ABANDON
    }

    private final int maxChargeTicks;
    private boolean charging;
    private int heldTicks;
    private float releasedCharge;

    public ChargeInput(int maxChargeTicks) {
        if (maxChargeTicks <= 0) throw new IllegalArgumentException("maxChargeTicks must be > 0");
        this.maxChargeTicks = maxChargeTicks;
    }

    public Action tick(boolean playerPresent, boolean screenOpen, boolean bendDown) {
        if (!playerPresent) {
            reset();
            return Action.NONE;
        }
        if (screenOpen) {
            if (!charging) return Action.NONE;
            reset();
            return Action.ABANDON;
        }
        if (bendDown) {
            boolean began = !charging;
            charging = true;
            if (heldTicks < maxChargeTicks) heldTicks++;
            return began ? Action.BEGIN : Action.NONE;
        }
        if (!charging) return Action.NONE;
        releasedCharge = Math.min(1f, heldTicks / (float) maxChargeTicks);
        reset();
        return Action.RELEASE;
    }

    public boolean isCharging() { return charging; }

    /** The client-side charge estimate of the most recent {@link Action#RELEASE}. */
    public float releasedCharge() { return releasedCharge; }

    private void reset() {
        charging = false;
        heldTicks = 0;
    }
}
