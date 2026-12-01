package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;

/**
 * Runs earth effects that race across the ground over several ticks (Rock Column's rut stream,
 * Earthquake Stomp's fissure, Earth Wave's surge, Earth Fists' compression gather) - an ability
 * resolves once, at release, so a travelling effect is a chain of scheduled steps. Server thread
 * only; bounded; cleared on server stop so nothing leaks between worlds.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class EarthScheduler {
    static final int MAX_PENDING = 4096;

    private record Task(ResourceKey<Level> dimension, long runAt, @Nullable UUID owner, Runnable action) {}

    private static final List<Task> PENDING = new ArrayList<>();

    private EarthScheduler() {}

    public static void schedule(ServerLevel level, int delayTicks, Runnable action) {
        schedule(level, delayTicks, null, action);
    }

    /**
     * Schedules a step owned by {@code owner} (a caster): {@link #cancelOwner} drops it, and it is
     * dropped when the owner logs out.
     */
    public static void schedule(ServerLevel level, int delayTicks, @Nullable UUID owner, Runnable action) {
        if (PENDING.size() >= MAX_PENDING) {
            AvatarBending.LOGGER.error("EarthScheduler full ({} tasks); running a task immediately", MAX_PENDING);
            runSafely(action);
            return;
        }
        PENDING.add(new Task(level.dimension(), level.getGameTime() + Math.max(1, delayTicks), owner, action));
    }

    /** Drops every pending step owned by {@code owner}; returns how many. */
    public static int cancelOwner(UUID owner) {
        int before = PENDING.size();
        PENDING.removeIf(t -> owner.equals(t.owner()));
        return before - PENDING.size();
    }

    /** Drops every pending step (the recorder starts each take with a clean stage). */
    public static void cancelAll() {
        PENDING.clear();
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        cancelOwner(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.level.isClientSide || PENDING.isEmpty()) return;
        long now = event.level.getGameTime();
        ResourceKey<Level> dim = event.level.dimension();
        List<Runnable> due = new ArrayList<>();
        for (Iterator<Task> it = PENDING.iterator(); it.hasNext(); ) {
            Task t = it.next();
            if (t.dimension() == dim && t.runAt() <= now) {
                due.add(t.action());
                it.remove();
            }
        }
        for (Runnable r : due) runSafely(r);
    }

    private static void runSafely(Runnable r) {
        try {
            r.run();
        } catch (RuntimeException e) {
            AvatarBending.LOGGER.error("Scheduled earth effect failed", e);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        PENDING.clear();
    }
}
