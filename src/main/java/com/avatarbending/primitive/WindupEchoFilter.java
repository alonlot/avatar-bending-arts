package com.avatarbending.primitive;

import java.util.ArrayDeque;
import java.util.Iterator;

/**
 * Stops the acting player's own client restarting a windup it already predicted (master spec
 * 5.1, ruling P13). On key-down the client plays the windup locally with zero latency and sends
 * {@code CBeginChargePacket}; the server then broadcasts WINDUP to everyone tracking the player
 * AND to the player themself. Without this filter that echo restarts the clip one round trip in,
 * a visible stutter on the actor's screen.
 *
 * <p>Each prediction swallows at most one matching echo. A prediction the server never echoes
 * (it refused the begin) expires after {@link #EXPIRY_TICKS} client ticks, so it cannot swallow
 * a genuine echo much later. Pure: no Minecraft types; tick values are the client's own counter
 * and may wrap (compared by int subtraction).
 */
public final class WindupEchoFilter {
    /** 2 s: an echo slower than this is treated as unrelated. */
    public static final int EXPIRY_TICKS = 40;
    /** Bound on outstanding predictions (a key cannot really be pressed faster than this per RTT). */
    public static final int MAX_PENDING = 4;

    private record Pending(String abilityId, int tick) {}

    private final ArrayDeque<Pending> pending = new ArrayDeque<>();

    /** The local client just predicted (played) the windup of {@code abilityId}. */
    public void predicted(String abilityId, int clientTick) {
        if (pending.size() >= MAX_PENDING) pending.removeFirst();
        pending.addLast(new Pending(abilityId, clientTick));
    }

    /**
     * A WINDUP for the local player arrived from the server. Returns true (and consumes one
     * prediction) if it is the echo of a windup this client already predicted, in which case the
     * caller must NOT restart the clip.
     */
    public boolean consumeEcho(String abilityId, int clientTick) {
        pending.removeIf(p -> clientTick - p.tick() > EXPIRY_TICKS);
        for (Iterator<Pending> it = pending.iterator(); it.hasNext(); ) {
            if (it.next().abilityId().equals(abilityId)) {
                it.remove();
                return true;
            }
        }
        return false;
    }

    /** Forget every prediction (level change, disconnect). */
    public void reset() {
        pending.clear();
    }
}
