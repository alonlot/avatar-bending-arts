package com.avatarbending.core.fire;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.ChiPool;
import com.avatarbending.core.Element;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/**
 * The chili's small temporary chi buff (canon: chili is believed to help firebenders bring out
 * their talent). Eating one by a firebender (or an Avatar who bends fire) refunds
 * {@link #INSTANT_CHI} chi at once and, for {@link #DURATION_TICKS} ticks, adds
 * {@link #REGEN_BONUS} of the normal regeneration on top (read by {@link FireChiSampler#tickRegen}).
 * The expiry game time lives in the player's persistent data, so it survives relogs.
 */
public final class ChiliBuff {
    public static final String KEY = "avatarbending_chili_until";
    public static final int DURATION_TICKS = 600;
    public static final float INSTANT_CHI = 10f;
    /** Extra regeneration while active, as a fraction of the normal rate. */
    public static final float REGEN_BONUS = 0.5f;

    private ChiliBuff() {}

    /** Pure: is a buff that expires at {@code until} still running at {@code now}? */
    public static boolean isActive(long until, long now) {
        return now < until;
    }

    /** Pure: the extra chi a regeneration step of {@code baseRegen} earns while the buff runs. */
    public static float bonusRegen(float baseRegen) {
        return baseRegen * REGEN_BONUS;
    }

    public static boolean isActive(ServerPlayer player) {
        CompoundTag tag = player.getPersistentData();
        return tag.contains(KEY) && isActive(tag.getLong(KEY), player.level().getGameTime());
    }

    /** Applies the buff; returns false (no buff) for anyone who does not bend fire. */
    public static boolean apply(ServerPlayer player) {
        ChiPool chi = BenderData.of(player).resolve()
                .filter(d -> d.state().bends(Element.FIRE))
                .map(d -> d.state().chi()).orElse(null);
        if (chi == null) return false;
        chi.refund(INSTANT_CHI);
        player.getPersistentData().putLong(KEY, player.level().getGameTime() + DURATION_TICKS);
        return true;
    }
}
