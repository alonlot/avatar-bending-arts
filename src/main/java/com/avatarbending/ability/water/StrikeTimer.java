package com.avatarbending.ability.water;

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
 * Runs a world change on the tick the bender's release clip strikes ({@link WaterAnimations} strike
 * seconds), so what happens to the world lands with the arms and with the VfxSpec the client delays
 * to the same beat (e.g. plants wither as the drain's punch lands, Huu's vine construct heaves up
 * on the step-forward punch). Server thread only; bounded; a server stop drops what is left.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class StrikeTimer {
    static final int MAX_PENDING = 256;
    /** The longest wait a strike may ask for (the slowest water strike is 1.2 s). */
    public static final int MAX_DELAY_TICKS = 40;

    private record Pending(ServerLevel level, long dueTick, Runnable task) {}

    private static final List<Pending> QUEUE = new ArrayList<>();

    private StrikeTimer() {}

    /** Ticks into the release clip of the ability {@code name} (id path) at which it strikes. */
    public static int strikeTicks(String name) {
        return Math.round(WaterAnimations.strikeSeconds(name) * 20f);
    }

    /** Runs {@code task} {@code delayTicks} from now (at once when 0 or less). */
    public static synchronized void schedule(ServerLevel level, int delayTicks, Runnable task) {
        if (delayTicks <= 0) {
            task.run();
            return;
        }
        if (QUEUE.size() >= MAX_PENDING) {
            AvatarBending.LOGGER.error("Water strike queue is full ({}): running a strike at once", MAX_PENDING);
            task.run();
            return;
        }
        int bounded = Math.min(MAX_DELAY_TICKS, delayTicks);
        QUEUE.add(new Pending(level, level.getServer().getTickCount() + (long) bounded, task));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        List<Runnable> due = new ArrayList<>();
        synchronized (StrikeTimer.class) {
            if (QUEUE.isEmpty()) return;
            long now = event.getServer().getTickCount();
            for (Iterator<Pending> it = QUEUE.iterator(); it.hasNext(); ) {
                Pending p = it.next();
                if (p.level().getServer() != event.getServer()) continue;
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
                AvatarBending.LOGGER.error("A water strike failed", e);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        synchronized (StrikeTimer.class) {
            QUEUE.removeIf(p -> p.level().getServer() == event.getServer());
        }
    }
}
