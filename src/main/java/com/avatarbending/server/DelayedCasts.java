package com.avatarbending.server;

import com.avatarbending.AvatarBending;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Server-side tick queue for the part of a cast that must happen a few ticks AFTER the cast was
 * resolved, on the beat of the caster's animation: Fire Fists' fireball leaves the fist on the
 * release clip's strike keyframe ({@code FireFistsAnimation.STRIKE_SECONDS}), not on the key
 * release. Chi, cooldown and the charge are settled in the cast tick ({@code AbilityCaster}); only
 * the spawn waits. Same shape as {@code DelayedSounds} ({@code TickTask} is not a delay).
 *
 * <p>Bounded ({@value #MAX_PENDING} entries, {@value #MAX_DELAY_TICKS} ticks); a server stop
 * discards what is left. A task that throws is logged and dropped; the rest still run.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class DelayedCasts {
    private DelayedCasts() {}

    static final int MAX_PENDING = 512;
    /** A cast beat is part of one animation: never more than a second away. */
    public static final int MAX_DELAY_TICKS = 20;

    private record Pending(MinecraftServer server, long dueTick, Object owner, Runnable task) {}

    private static final List<Pending> QUEUE = new ArrayList<>();

    /**
     * Runs {@code task} on the server thread {@code delayTicks} server ticks from now (clamped to
     * 0..{@link #MAX_DELAY_TICKS}); 0 runs it immediately, inline. {@code owner} (the caster) only
     * scopes {@link #runAllPendingNow}.
     */
    public static void schedule(MinecraftServer server, int delayTicks, Object owner, Runnable task) {
        int bounded = Math.max(0, Math.min(MAX_DELAY_TICKS, delayTicks));
        if (bounded == 0) {
            task.run();
            return;
        }
        synchronized (DelayedCasts.class) {
            if (QUEUE.size() >= MAX_PENDING) {
                AvatarBending.LOGGER.error("Delayed cast queue is full ({}): a cast beat was dropped", MAX_PENDING);
                return;
            }
            // Run at the END of the tick that is delayTicks after this one.
            QUEUE.add(new Pending(server, server.getTickCount() + (long) bounded, owner, task));
        }
    }

    /**
     * GameTests only: runs every task {@code owner} still has waiting now, as if its beat had come
     * (scoped to the owner: GameTests of one batch run side by side on one server). Tests about WHAT a cast does (damage, counts, homing) use it to skip the animation beat;
     * {@code FireFistsGameTests.theFireballLeavesOnTheStrikeBeatNotAtTheCast} tests WHEN.
     */
    public static void runAllPendingNow(Object owner) {
        List<Runnable> due = new ArrayList<>();
        synchronized (DelayedCasts.class) {
            for (Iterator<Pending> it = QUEUE.iterator(); it.hasNext(); ) {
                Pending p = it.next();
                if (p.owner() == owner) {
                    due.add(p.task());
                    it.remove();
                }
            }
        }
        due.forEach(Runnable::run);
    }

    /** Tasks still waiting (for tests). */
    public static synchronized int pendingCount() {
        return QUEUE.size();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        List<Runnable> due = new ArrayList<>();
        synchronized (DelayedCasts.class) {
            if (QUEUE.isEmpty()) return;
            long now = event.getServer().getTickCount();
            for (Iterator<Pending> it = QUEUE.iterator(); it.hasNext(); ) {
                Pending p = it.next();
                if (p.server() != event.getServer()) continue;
                if (p.dueTick() <= now) {
                    due.add(p.task());
                    it.remove();
                }
            }
        }
        for (Runnable task : due) {
            try {
                task.run();
            } catch (RuntimeException e) {
                AvatarBending.LOGGER.error("A delayed cast beat failed", e);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        synchronized (DelayedCasts.class) {
            QUEUE.removeIf(p -> p.server() == event.getServer());
        }
    }
}
