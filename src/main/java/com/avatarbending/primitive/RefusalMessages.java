package com.avatarbending.primitive;

import com.avatarbending.ability.CastResult;
import com.avatarbending.core.MasteryTier;

import java.util.List;
import java.util.Locale;

/**
 * Maps a refused cast to the action-bar message shown to the player: a lang key plus its
 * arguments. Pure (no Minecraft types), so the wording rules are JUnit-testable; the server
 * adapter ({@code server.CastFeedback}) turns the {@link Message} into a translatable component.
 * Reasons nobody can act on (dead or spectating, unknown id, wrong element, not a bender) map to
 * no message at all.
 */
public final class RefusalMessages {
    public static final String PREFIX = "message.avatarbending.cast.";

    private RefusalMessages() {}

    /**
     * An argument that is an ability's display name: the adapter resolves
     * {@code "ability.avatarbending." + translationKey} (the client translates it, so the player
     * sees the name in their language).
     */
    public record AbilityName(String translationKey) {}

    /** A lang key and its %s arguments: {@link AbilityName} or {@link String}. */
    public record Message(String key, List<Object> args) {}

    /** The message for {@code result}, or null when this refusal is not shown (including a success). */
    public static Message forResult(CastResult result) {
        AbilityName name = new AbilityName(result.abilityKey());
        boolean known = !result.abilityKey().isEmpty();
        return switch (result.refusal()) {
            case NOT_ENOUGH_CHI -> new Message(PREFIX + "not_enough_chi",
                    List.of(chiNeeded(result.chiNeeded()), chiHave(result.chiHave())));
            case ON_COOLDOWN -> known
                    ? new Message(PREFIX + "on_cooldown", List.of(name, seconds(result.cooldownTicks()))) : null;
            case ECLIPSE -> new Message(PREFIX + "eclipse", List.of());
            case TIER_TOO_LOW -> {
                MasteryTier tier = result.requiredTier();
                yield known && tier != null && tier != MasteryTier.NOVICE
                        ? new Message(PREFIX + "tier_too_low." + tier.getSerializedName(), List.of(name)) : null;
            }
            case NOT_LEARNED -> known ? new Message(PREFIX + "not_learned", List.of(name)) : null;
            case NOT_EQUIPPED -> known ? new Message(PREFIX + "not_equipped", List.of(name)) : null;
            case GATE_DENIED -> result.gateKey() == null || result.gateKey().isEmpty()
                    ? null : new Message(result.gateKey(), List.of());
            case NONE, NOT_A_BENDER, WRONG_ELEMENT, CANNOT_ACT, UNKNOWN_ABILITY -> null;
        };
    }

    /** Ticks as seconds with one decimal, rounded UP so a cooldown never reads "0.0s" while it blocks: 24 -> "1.2s". */
    public static String seconds(int ticks) {
        int tenths = (Math.max(0, ticks) + 1) / 2; // 20 ticks = 10 tenths; ceil(ticks / 2)
        return String.format(Locale.ROOT, "%d.%ds", tenths / 10, tenths % 10);
    }

    /** The chi a cast needs, rounded UP to one decimal (so "need" is never below the real cost). */
    static String chiNeeded(float needed) {
        return trim(Math.ceil(needed * 10f - 1e-3f) / 10.0);
    }

    /** The chi the player has, rounded DOWN to one decimal (so "have" never reads >= "need" when refused). */
    static String chiHave(float have) {
        return trim(Math.floor(Math.max(0f, have) * 10f + 1e-3f) / 10.0);
    }

    private static String trim(double v) {
        String s = String.format(Locale.ROOT, "%.1f", v);
        return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s;
    }
}
