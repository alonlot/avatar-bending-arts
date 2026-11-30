package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

/**
 * "A successful earth cast happened." Plan 3B's cast hook calls {@link #fire} once per successful
 * cast. The neutral-jing interrupt is seeded here as the first listener, so it is wired without
 * any registration hook and before any cast can happen; so is the badgermole trial's
 * "any bending fails it" (earth spec 3, master gate).
 */
public final class EarthCastBus {
    private static final List<BiConsumer<ServerPlayer, String>> LISTENERS = new CopyOnWriteArrayList<>();

    static {
        LISTENERS.add(EarthPlayerTracker::onEarthCast);
        LISTENERS.add(BadgermoleTrials::onEarthCast);   // bending fails the badgermole trial
    }

    private EarthCastBus() {}

    public static void addListener(BiConsumer<ServerPlayer, String> listener) {
        LISTENERS.add(Objects.requireNonNull(listener, "listener"));
    }

    public static void fire(ServerPlayer caster, String abilityId) {
        for (BiConsumer<ServerPlayer, String> l : LISTENERS) {
            try {
                l.accept(caster, abilityId);
            } catch (RuntimeException e) {
                AvatarBending.LOGGER.error("Earth cast listener failed for {} cast by {}", abilityId,
                        caster.getGameProfile().getName(), e);
            }
        }
    }
}
