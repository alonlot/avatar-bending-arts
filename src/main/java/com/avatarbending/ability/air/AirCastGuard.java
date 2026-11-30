package com.avatarbending.ability.air;

import com.avatarbending.ability.ServerAbility;
import com.avatarbending.core.BenderState;
import com.avatarbending.server.CastGates;
import net.minecraft.server.level.ServerPlayer;

/**
 * The AIR element cast gate (drift E7), registered by {@link AirAbilities#bootstrap}. Its one job:
 * the channel re-press release guard. Creative never checks cooldowns, so the cooldown guard alone
 * cannot stop the key-up after a re-press from restarting a channel; this gate refuses that release
 * silently (null key: no message, RECOVER broadcast, nothing spent) while
 * {@link AirChannels#releaseGuarded} says so. Everything else is allowed at full cost.
 */
public final class AirCastGuard implements CastGates.Gate {
    @Override
    public CastGates.Verdict check(ServerPlayer player, BenderState state, ServerAbility ability, float charge) {
        return AirChannels.releaseGuarded(player, ability.family())
                ? CastGates.Verdict.deny(null)
                : CastGates.Verdict.ALLOW;
    }
}
