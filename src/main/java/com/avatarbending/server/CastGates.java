package com.avatarbending.server;

import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * Per-element cast gates consulted by {@link AbilityCaster#tryCast} (Phase 2 ruling R-D1). The
 * generic checks (bender, registered, learned family, cooldown, element, tier) stay in
 * AbilityCaster; an element's gate adds its canon conditions - water's lunar eclipse, arm
 * binding, sources, bloodbending - refuses before any chi is spent, scales the cost, and names a
 * commit action that runs only once the chi spend succeeded. Elements without a gate are
 * unaffected ({@link Verdict#ALLOW}).
 */
public final class CastGates {
    public interface Gate {
        Verdict check(ServerPlayer player, BenderState state, ServerAbility ability, float charge);

        /**
         * Rare exception to "the family must be learned and equipped" (water: the Spirit Oasis
         * rite's counter, R-D2 / R-T1-3). Server and GameTest seam only; a real client cannot reach it.
         */
        default boolean permitsUnlearned(ServerPlayer player, BenderState state, ServerAbility ability) {
            return false;
        }
    }

    public record Verdict(boolean allowed, float costMultiplier, @Nullable String denyKey, Runnable onCommit) {
        public static final Verdict ALLOW = new Verdict(true, 1f, null, () -> {});

        public static Verdict deny(String key) { return new Verdict(false, 1f, key, () -> {}); }
    }

    private static final Map<Element, Gate> GATES = new EnumMap<>(Element.class);

    private CastGates() {}

    /** Registers (or replaces) the gate for an element. Called from the element's registration hook. */
    public static synchronized void register(Element element, Gate gate) { GATES.put(element, gate); }

    /** Removes an element's gate (test hygiene: a GameTest that installs a probe gate restores state). */
    public static synchronized void unregister(Element element) { GATES.remove(element); }

    @Nullable
    private static synchronized Gate gateFor(Element element) { return GATES.get(element); }

    public static Verdict check(ServerPlayer player, BenderState state, ServerAbility ability, float charge) {
        Gate gate = gateFor(ability.element());
        return gate == null ? Verdict.ALLOW : gate.check(player, state, ability, charge);
    }

    public static boolean permitsUnlearned(ServerPlayer player, BenderState state, ServerAbility ability) {
        Gate gate = gateFor(ability.element());
        return gate != null && gate.permitsUnlearned(player, state, ability);
    }
}
