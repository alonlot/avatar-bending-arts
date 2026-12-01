package com.avatarbending.ability.air;

import com.avatarbending.AvatarBending;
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
 * The server half of ruling R-AIR-STRIKE: a technique's effect (the packet leaving the fist, the
 * gust, the knockback) happens on the release clip's strike keyframe, not when the key comes up.
 * The client holds the cast-moment VFX for the same {@code strikeTicks} ({@code CastAnimations}),
 * so the anticipation of the release clip is seen first and the blow, its puff and the current
 * all land on the same beat.
 *
 * <p>A strike belongs to its bender: it is dropped if the bender has died, logged out (removed) or
 * changed dimension before it is due - a punch that never landed sends nothing. Chi and cooldown
 * were already settled by the cast. Server thread only; bounded ({@value #MAX_PENDING}, an
 * overflowing strike is dropped with an error rather than queued without limit); a server stop
 * drops whatever is left (entries hold level and player references).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AirStrikes {
    /** Upper bound on pending strikes on one server. */
    public static final int MAX_PENDING = 256;
    /** No release clip strikes later than this (AirClips: 2.5 s clips, strike at most 40% in). */
    public static final int MAX_DELAY_TICKS = 40;

    private record Pending(ServerPlayer bender, ServerLevel level, long dueTick, Runnable strike) {}

    private static final List<Pending> QUEUE = new ArrayList<>();

    private AirStrikes() {}

    /**
     * Runs {@code strike} {@code delayTicks} server ticks from now (at once for 0 or less) if
     * {@code bender} is still there to throw it.
     */
    public static void schedule(ServerPlayer bender, int delayTicks, Runnable strike) {
        if (delayTicks <= 0) {
            strike.run();
            return;
        }
        ServerLevel level = bender.serverLevel();
        synchronized (AirStrikes.class) {
            if (QUEUE.size() >= MAX_PENDING) {
                AvatarBending.LOGGER.error("Air strike queue is full ({}): a strike was dropped", MAX_PENDING);
                return;
            }
            long due = level.getServer().getTickCount() + (long) Math.min(MAX_DELAY_TICKS, delayTicks);
            QUEUE.add(new Pending(bender, level, due, strike));
        }
    }

    /** Strikes still waiting (tests). */
    public static synchronized int pendingCount() { return QUEUE.size(); }

    /** True while the bender can still deliver a strike scheduled in {@code level}. */
    static boolean present(ServerPlayer bender, ServerLevel level) {
        return bender.isAlive() && !bender.isRemoved() && bender.level() == level;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        List<Pending> due = new ArrayList<>();
        synchronized (AirStrikes.class) {
            if (QUEUE.isEmpty()) return;
            long now = event.getServer().getTickCount();
            for (Iterator<Pending> it = QUEUE.iterator(); it.hasNext(); ) {
                Pending p = it.next();
                if (p.level().getServer() != event.getServer()) continue; // another server's entry
                if (p.dueTick() <= now) {
                    due.add(p);
                    it.remove();
                }
            }
        }
        for (Pending p : due) {
            if (!present(p.bender(), p.level())) continue;
            try {
                p.strike().run();
            } catch (RuntimeException e) {
                AvatarBending.LOGGER.error("An air strike failed", e);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        synchronized (AirStrikes.class) {
            QUEUE.removeIf(p -> p.level().getServer() == event.getServer());
        }
    }
}
