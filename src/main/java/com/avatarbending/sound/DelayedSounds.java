package com.avatarbending.sound;

import com.avatarbending.AvatarBending;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The server-side tick queue for delayed cue layers. {@code TickTask} is NOT a delay (its tick is a
 * creation stamp the server uses to defer work under load), so layers that must sound N ticks later wait
 * here and are released from {@link TickEvent.ServerTickEvent}.
 *
 * <p>Only {@link FireCues} schedules, and only for a {@link ServerLevel}: the client never does.
 * The queue is bounded ({@value #MAX_PENDING}); past that, a layer is dropped with an error rather than
 * growing without limit, and a server stop discards whatever is left (it holds level references).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class DelayedSounds {
    private DelayedSounds() {}

    static final int MAX_PENDING = 512;

    private record Pending(ServerLevel level, long dueTick, Runnable task) {}

    private static final List<Pending> QUEUE = new ArrayList<>();

    /**
     * Run {@code task} on the server thread {@code delayTicks} ticks from now. {@link FireCues} is the only
     * production caller (it bounds the delay first); public so a GameTest can drive the queue directly.
     */
    public static synchronized void schedule(ServerLevel level, int delayTicks, Runnable task) {
        if (QUEUE.size() >= MAX_PENDING) {
            AvatarBending.LOGGER.error("Delayed sound queue is full ({}): a cue layer was dropped", MAX_PENDING);
            return;
        }
        int bounded = Math.max(1, Math.min(com.avatarbending.core.sound.SoundLayer.MAX_DELAY_TICKS, delayTicks));
        QUEUE.add(new Pending(level, level.getServer().getTickCount() + (long) bounded, task));
    }

    /** Layers still waiting to sound (for tests). */
    public static synchronized int pendingCount() {
        return QUEUE.size();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        List<Runnable> due = new ArrayList<>();
        synchronized (DelayedSounds.class) {
            if (QUEUE.isEmpty()) return;
            long now = event.getServer().getTickCount();
            for (Iterator<Pending> it = QUEUE.iterator(); it.hasNext(); ) {
                Pending p = it.next();
                if (p.level().getServer() != event.getServer()) continue; // another server's entry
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
                AvatarBending.LOGGER.error("A delayed sound layer failed", e);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        synchronized (DelayedSounds.class) {
            QUEUE.removeIf(p -> p.level().getServer() == event.getServer());
        }
    }
}
