package com.avatarbending.culture.water;

import com.avatarbending.AvatarBending;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Forge wiring for ice dodging: the per-tick observer, damage tally, mark riders and mark sync. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class IceDodgingEvents {
    private IceDodgingEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.getVehicle() instanceof Boat || IceDodgingRuns.isRunning(player.getUUID())) {
            IceDodgingRuns.observe(player, player.getVehicle());
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) IceDodgingRuns.recordDamage(player, event.getAmount());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            IceDodgingMarks.applyRider(player);
            IceDodgingMarks.sync(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            IceDodgingMarks.applyRider(player);
            IceDodgingMarks.sync(player);
        }
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            IceDodgingMarks.applyRider(player);
            IceDodgingMarks.sync(player);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer) {
            IceDodgingMarks.sendTo(target, viewer);
        }
    }

    /** A run dies with the player's session. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        IceDodgingRuns.forget(event.getEntity().getUUID());
    }

    /** Runs are in-memory statics: a stopping server (or a singleplayer world swap) must not leak them. */
    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        IceDodgingRuns.clearAll();
    }
}
