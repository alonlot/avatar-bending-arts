package com.avatarbending.ability.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Lands a water technique on its animation's <b>strike</b> beat instead of the instant the cast
 * packet arrives. The release clip (the controller's {@link WaterAnimations}) reaches the strike
 * {@code strikeSeconds} after the cast, and the client already holds the cast's effect until then;
 * a technique that ALSO acts on the world at once (a whip that hits, a wall that rises) would land
 * before the arm moves. Families whose effect is a strike - #3 Water Whip, #4 Water Shield - queue
 * their server work here for {@link #strikeTicks} and do it, and draw it, on the beat.
 *
 * <p>Server thread only; the queue is bounded ({@value #MAX_PENDING}, overflow runs at once rather
 * than dropping a paid-for cast) and discarded when the server stops. A queued strike whose bender
 * died, left or changed dimension in the meantime is dropped, and its cost refunded.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class WaterStrikes {
    static final int MAX_PENDING = 256;
    /** No strike waits longer than this (a mis-authored clip time cannot freeze a cast). */
    public static final int MAX_DELAY_TICKS = 40;

    private record Pending(ServerPlayer player, ServerLevel level, long due, Runnable task, Runnable onDropped) {}

    private static final List<Pending> QUEUE = new ArrayList<>();

    private WaterStrikes() {}

    /** Ticks from the cast to the strike of {@code abilityId}'s release clip (0 when it has none). */
    public static int strikeTicks(String abilityId) {
        return Math.max(0, Math.min(MAX_DELAY_TICKS, Abilities.ANIMATIONS.strikeTicks(abilityId)));
    }

    /** Runs {@code task} on the strike of {@code abilityId}, or now when it has no strike delay. */
    public static void onStrike(ServerPlayer player, String abilityId, Runnable task) {
        onStrike(player, abilityId, task, () -> {});
    }

    /**
     * As {@link #onStrike(ServerPlayer, String, Runnable)}, and {@code onDropped} runs INSTEAD of
     * {@code task} when the strike is dropped (the bender died, was removed or changed dimension
     * before the beat): the cast already cost chi and cooldown, so the caller gives them back
     * ({@link WaterAbility#refundOnDrop}). Exactly one of the two runs, once.
     */
    public static void onStrike(ServerPlayer player, String abilityId, Runnable task, Runnable onDropped) {
        int delay = strikeTicks(abilityId);
        if (delay <= 0) {
            task.run();
            return;
        }
        synchronized (QUEUE) {
            if (QUEUE.size() < MAX_PENDING) {
                QUEUE.add(new Pending(player, player.serverLevel(), player.serverLevel().getGameTime() + delay, task, onDropped));
                return;
            }
        }
        AvatarBending.LOGGER.warn("Water strike queue is full ({}): {} lands without waiting for its beat",
                MAX_PENDING, abilityId);
        task.run();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        List<Pending> due = new ArrayList<>();
        synchronized (QUEUE) {
            for (Iterator<Pending> it = QUEUE.iterator(); it.hasNext(); ) {
                Pending p = it.next();
                if (p.level().getGameTime() >= p.due()) {
                    it.remove();
                    due.add(p);
                }
            }
        }
        for (Pending p : due) {
            if (p.player().isRemoved() || !p.player().isAlive() || p.player().level() != p.level()) {
                try {
                    p.onDropped().run();
                } catch (RuntimeException e) {
                    AvatarBending.LOGGER.error("A dropped water strike could not be refunded", e);
                }
                continue;
            }
            try {
                p.task().run();
            } catch (RuntimeException e) {
                AvatarBending.LOGGER.error("A water strike failed", e);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        synchronized (QUEUE) {
            QUEUE.clear();
        }
    }
}
