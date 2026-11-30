package com.avatarbending.showcase.client;

import com.avatarbending.AvatarBending;
import com.avatarbending.showcase.Lockstep;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Timer;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * The client half of {@link Lockstep}: a {@link Timer} that, while scripted, ignores the wall clock
 * and advances exactly one client tick every {@code framesPerTick} rendered frames, with the
 * partial tick stepping 0, 1/N, 2/N... in between. Otherwise it is the vanilla timer.
 *
 * <p>Installed once by replacing {@code Minecraft.timer} (found by type, so it works under any
 * mapping). {@code Minecraft.runTick} calls {@link #advanceTime} once per frame, before it runs the
 * queued network tasks and the client ticks, which is where this waits for the server's tick.
 */
public final class LockstepTimer extends Timer {
    private boolean scripted;
    private int framesPerTick = 3;
    private int frame;
    private boolean firstTick;
    private boolean resync;
    private long ticks;
    private int clientTimeouts;

    private LockstepTimer() {
        super(20f, 0L);
    }

    private static LockstepTimer installed;

    /** Swaps the game's timer for a LockstepTimer (once). */
    public static LockstepTimer install() {
        if (installed != null) return installed;
        Minecraft mc = Minecraft.getInstance();
        try {
            for (Field f : Minecraft.class.getDeclaredFields()) {
                if (f.getType() == Timer.class && !Modifier.isStatic(f.getModifiers())) {
                    f.setAccessible(true);
                    Timer old = (Timer) f.get(mc);
                    LockstepTimer timer = new LockstepTimer();
                    timer.partialTick = old.partialTick;
                    timer.resync = true;
                    f.set(mc, timer);
                    installed = timer;
                    return timer;
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not install the showcase timer", e);
        }
        throw new IllegalStateException("Minecraft has no Timer field");
    }

    /** Begin scripted time: the next frame runs a client tick at partial tick 0. */
    public void script(int framesPerTick) {
        this.framesPerTick = Math.max(1, framesPerTick);
        this.frame = 0;
        this.firstTick = true;
        this.ticks = 0;
        this.clientTimeouts = 0;
        Lockstep.activate();
        scripted = true;
    }

    /** Back to the wall clock (without a burst of catch-up ticks). */
    public void release() {
        if (!scripted) return;
        scripted = false;
        Lockstep.deactivate();
        resync = true;
    }

    public boolean isScripted() { return scripted; }

    public int framesPerTick() { return framesPerTick; }

    public int clientTimeouts() { return clientTimeouts; }

    @Override
    public int advanceTime(long nowMs) {
        if (!scripted) {
            int n = super.advanceTime(nowMs);
            if (resync) { // the wall clock moved on while scripted: drop that time
                resync = false;
                partialTick = 0f;
                return Math.min(n, 1);
            }
            return n;
        }
        int phase = frame % framesPerTick;
        frame++;
        tickDelta = 1f / framesPerTick;
        partialTick = phase / (float) framesPerTick;
        if (phase != 0) return 0;
        if (firstTick) {
            firstTick = false;
        } else if (!Lockstep.awaitServerTick(20_000)) {
            clientTimeouts++;
            AvatarBending.LOGGER.warn("Showcase lockstep: client ticked without the server");
        }
        ticks++;
        return 1;
    }
}
