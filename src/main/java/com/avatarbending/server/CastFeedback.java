package com.avatarbending.server;

import com.avatarbending.ability.CastResult;
import com.avatarbending.core.BenderState;
import com.avatarbending.primitive.RefusalMessages;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Tells a player, on the action bar, why a cast they asked for did not happen. The wording is the
 * pure {@link RefusalMessages}; the rate limit is {@code BenderState.refusalThrottle()} (one per 10
 * ticks per player). Only for real player-initiated attempts (the release and begin-charge
 * handlers), never for programmatic casts.
 */
public final class CastFeedback {
    private CastFeedback() {}

    /** @return whether a message was sent */
    public static boolean notifyRefusal(ServerPlayer player, BenderState state, CastResult result) {
        RefusalMessages.Message message = RefusalMessages.forResult(result);
        if (message == null) return false;
        // A player with no connection (mid-disconnect, or a detached GameTest player) has nobody to tell.
        if (player.connection == null) return false;
        if (!state.refusalThrottle().tryAcquire(player.server.getTickCount())) return false;

        Object[] args = message.args().stream().map(CastFeedback::toArg).toArray();
        player.displayClientMessage(Component.translatable(message.key(), args), true);
        return true;
    }

    private static Object toArg(Object arg) {
        if (arg instanceof RefusalMessages.AbilityName name) {
            return Component.translatable("ability.avatarbending." + name.translationKey());
        }
        return arg;
    }
}
