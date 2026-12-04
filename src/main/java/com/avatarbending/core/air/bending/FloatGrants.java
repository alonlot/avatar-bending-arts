package com.avatarbending.core.air.bending;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Who asked for a player's {@code mayfly} (ruling R4B-FLOAT): vanilla kicks a survival player who
 * floats for 80 ticks unless mayfly or Levitation, so every air hover grants it per reason, and 4B
 * only ever turns off a mayfly that 4B turned on. Pure.
 */
public final class FloatGrants {
    public enum Reason { SPOUT, SCOOTER, BOARD, TORNADO_RIDE, FLIGHT, AVATAR_STATE }

    private final Map<UUID, EnumSet<Reason>> reasons = new HashMap<>();
    private final Set<UUID> turnedOnByUs = new HashSet<>();

    /** @return true when the caller must now set mayfly ON (first reason, and it was off). */
    public boolean grant(UUID player, Reason reason, boolean mayflyAlreadyOn) {
        EnumSet<Reason> set = reasons.computeIfAbsent(player, k -> EnumSet.noneOf(Reason.class));
        boolean first = set.isEmpty();
        set.add(reason);
        if (first && !mayflyAlreadyOn) {
            turnedOnByUs.add(player);
            return true;
        }
        return false;
    }

    /** @return true when the caller must now set mayfly OFF (the last reason went and 4B had turned it on). */
    public boolean revoke(UUID player, Reason reason) {
        EnumSet<Reason> set = reasons.get(player);
        if (set == null || !set.remove(reason)) return false;
        if (!set.isEmpty()) return false;
        reasons.remove(player);
        return turnedOnByUs.remove(player);
    }

    public boolean has(UUID player, Reason reason) {
        EnumSet<Reason> set = reasons.get(player);
        return set != null && set.contains(reason);
    }

    public boolean any(UUID player) { return reasons.containsKey(player); }

    /** Drops every reason. @return true when mayfly must be turned off. */
    public boolean clear(UUID player) {
        reasons.remove(player);
        return turnedOnByUs.remove(player);
    }

    /** Forgets everyone (a stopping server). */
    public void clearAll() {
        reasons.clear();
        turnedOnByUs.clear();
    }
}
