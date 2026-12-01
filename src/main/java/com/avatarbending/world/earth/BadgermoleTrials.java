package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.BadgermoleTrialControllerBlockEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Which controller each badgermole-trial student belongs to, so that "any attack, any bending"
 * can fail the right trial (earth spec 3, beat 2). The controller registers a student when the
 * trial begins and drops them when it ends. Attacks come from {@link AttackEntityEvent}; casts from
 * {@link EarthCastBus} (seeded listener there). Server thread only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class BadgermoleTrials {
    private static final Map<UUID, BadgermoleTrialControllerBlockEntity> STUDENTS = new HashMap<>();

    private BadgermoleTrials() {}

    public static void enrol(ServerPlayer player, BadgermoleTrialControllerBlockEntity controller) {
        STUDENTS.put(player.getUUID(), controller);
    }

    public static void release(UUID player, BadgermoleTrialControllerBlockEntity controller) {
        STUDENTS.remove(player, controller);
    }

    /** Fails {@code player}'s trial, if they are in one. Returns whether a trial failed. */
    public static boolean interrupt(ServerPlayer player) {
        BadgermoleTrialControllerBlockEntity controller = STUDENTS.get(player.getUUID());
        if (controller == null) return false;
        if (controller.isRemoved()) {
            STUDENTS.remove(player.getUUID());
            return false;
        }
        return controller.interrupt(player);
    }

    /** EarthCastBus listener: bending in the den fails the trial. */
    static void onEarthCast(ServerPlayer player, String abilityId) {
        interrupt(player);
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) interrupt(player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STUDENTS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        STUDENTS.clear();
    }
}
