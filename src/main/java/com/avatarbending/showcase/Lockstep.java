package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Recorder lockstep between the client's render loop and the integrated server (dev tooling).
 *
 * <p>Software GL renders far fewer than 20 frames per second, so a recording made at wall-clock
 * speed would sample each game tick once or not at all. While lockstep is active the client's
 * timer is scripted (the client {@code LockstepTimer}: one client tick every N rendered frames, at
 * partial ticks 0, 1/N, ...) and the server is gated here so it runs exactly one tick per client
 * tick: the client releases {@link #GO} after each of its ticks, the server takes one {@code GO}
 * at the start of a tick and returns {@link #DONE} at its end, and the client waits for that
 * {@code DONE} before its next tick. Game time then advances by exactly one tick per N frames
 * however slow rendering is, so the frames play back at true speed at {@code 20 * N} fps.
 *
 * <p>Only meaningful for the integrated server (both sides share this JVM). Waits are bounded so a
 * stalled side can never deadlock the game; a timeout is counted and reported in the take's meta.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class Lockstep {
    private static final Semaphore GO = new Semaphore(0);
    private static final Semaphore DONE = new Semaphore(0);
    private static volatile boolean active;
    private static volatile int serverTimeouts;
    /** Server thread only: whether the current server tick took a GO permit. */
    private static boolean gatedThisTick;

    /** How long the server waits for the client's next tick before ticking anyway. */
    private static final long SERVER_WAIT_MS = 15_000;

    private Lockstep() {}

    public static boolean isActive() { return active; }

    public static int serverTimeouts() { return serverTimeouts; }

    /** Client thread: start gating. The first client tick after this does not wait for the server. */
    public static void activate() {
        GO.drainPermits();
        DONE.drainPermits();
        serverTimeouts = 0;
        active = true;
    }

    /** Client thread: stop gating and let a waiting server tick go. */
    public static void deactivate() {
        active = false;
        GO.release(4);
    }

    /** Client thread, after a client tick: the server may run one tick. */
    public static void clientTicked() {
        if (active) GO.release();
    }

    /**
     * Client thread, before a client tick: wait until the server finished the tick the previous
     * client tick released.
     *
     * @return false if the wait timed out
     */
    public static boolean awaitServerTick(long timeoutMs) {
        if (!active) return true;
        try {
            return DONE.tryAcquire(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.getServer() == null || event.getServer().isDedicatedServer()) return;
        if (event.phase == TickEvent.Phase.START) {
            gatedThisTick = false;
            if (!active) return;
            try {
                if (GO.tryAcquire(SERVER_WAIT_MS, TimeUnit.MILLISECONDS)) {
                    gatedThisTick = active;
                } else {
                    serverTimeouts++;
                    AvatarBending.LOGGER.warn("Showcase lockstep: server ticked without the client after {} ms",
                            SERVER_WAIT_MS);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        } else if (gatedThisTick) {
            gatedThisTick = false;
            DONE.release();
        }
    }
}
