package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.earth.DustCloudDustStepping;
import com.avatarbending.client.anim.PlayerAnimDriver;
import com.avatarbending.core.earth.DustCloudRules;
import com.avatarbending.core.earth.EarthStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The sustained dust-stepping poses (earth spec #10: "upright, chin level, an unhurried walking
 * cadence with each foot landing on nothing, arms floating at the sides"), played on every visible
 * player whose synced earth statuses ({@link ClientEarthStatuses}) carry
 * {@link EarthStatus#DUST_STEPPING}: once the cast's climb ({@link DustCloudRules#CLIMB_TICKS}) has
 * played out, {@code dust_cloud_step_walk} while they walk on air and {@code dust_cloud_step_float}
 * while they stand on it; back to neutral when the status ends. Its own class (not a case in
 * {@code ClientEarthStatuses.poseFor}), so later statuses never edit a shared switch. Client thread only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class ClientDustStepping {
    /** Horizontal blocks per tick above which a dust-stepper is walking (with hysteresis below). */
    static final double WALKING = 0.04;
    static final double STOPPED = 0.015;

    private static final class Track {
        int ticks;
        boolean walking;
        @Nullable String playing;
    }

    private static final Map<Integer, Track> TRACKS = new HashMap<>();

    private ClientDustStepping() {}

    /** The pose for a dust-stepper {@code ticks} after the status was first seen, or null (the cast clip plays). */
    @Nullable
    static String poseFor(int ticks, boolean walking) {
        if (ticks < DustCloudRules.CLIMB_TICKS) return null;
        return walking ? DustCloudDustStepping.WALK_CLIP : DustCloudDustStepping.FLOAT_CLIP;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            TRACKS.clear();
            return;
        }
        Set<Integer> seen = new HashSet<>();
        for (AbstractClientPlayer player : level.players()) {
            int id = player.getId();
            seen.add(id);
            Track t = TRACKS.get(id);
            if (!ClientEarthStatuses.has(id, EarthStatus.DUST_STEPPING)) {
                if (t != null) {
                    TRACKS.remove(id);
                    if (t.playing != null) PlayerAnimDriver.recoverToNeutral(player);
                }
                continue;
            }
            if (t == null) {
                t = new Track();
                TRACKS.put(id, t);
            }
            t.ticks++;
            double dx = player.getX() - player.xo;
            double dz = player.getZ() - player.zo;
            double speed = Math.sqrt(dx * dx + dz * dz);
            if (speed > WALKING) t.walking = true;
            else if (speed < STOPPED) t.walking = false;
            String want = poseFor(t.ticks, t.walking);
            if (want != null && !want.equals(t.playing)) {
                t.playing = want;
                PlayerAnimDriver.play(player, new ResourceLocation(want), false);
            }
        }
        TRACKS.keySet().retainAll(seen);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        TRACKS.clear();
    }
}
