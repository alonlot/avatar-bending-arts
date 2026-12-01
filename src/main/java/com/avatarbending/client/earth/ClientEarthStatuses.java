package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.earth.Metalbending;
import com.avatarbending.ability.earth.RockGloves;
import com.avatarbending.ability.earth.SeismicSenseToggle;
import com.avatarbending.client.anim.PlayerAnimDriver;
import com.avatarbending.core.earth.EarthGrip;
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
 * Client copy of every visible player's earth statuses and grip ({@code SEarthStatusPacket}), and
 * the sustained Dai Li poses that follow from them: a bender held on a wall or ceiling by rock
 * shoes hangs still (spine straight, head level), one held by magnetization walks the wall level
 * out from it or stands on the ceiling upside down. The pose loops until the grip ends, then fades
 * back to neutral. A bender whose seismic sense is on and who stands still holds the breathing
 * stillness of {@code seismic_sense_still} (earth spec #12). Client thread only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class ClientEarthStatuses {
    private record Entry(int mask, EarthGrip grip) {}

    private static final Map<Integer, Entry> BY_ENTITY = new HashMap<>();
    /** The pose clip this class is playing on each player (entity id), so it only ends its own. */
    private static final Map<Integer, String> POSING = new HashMap<>();
    /** Client ticks each player's seismic sense has been on (entity id), for the stillness pose. */
    private static final Map<Integer, Integer> SEISMIC_TICKS = new HashMap<>();
    /** The toe-tap release clip runs this long before the breathing stillness takes over. */
    static final int SEISMIC_STILL_AFTER = 22;

    private ClientEarthStatuses() {}

    public static void accept(int entityId, int mask, EarthGrip grip) {
        if (mask == 0 && grip == EarthGrip.NONE) BY_ENTITY.remove(entityId);
        else BY_ENTITY.put(entityId, new Entry(mask, grip));
    }

    public static boolean has(int entityId, EarthStatus status) {
        Entry e = BY_ENTITY.get(entityId);
        return e != null && status.in(e.mask());
    }

    public static EarthGrip grip(int entityId) {
        Entry e = BY_ENTITY.get(entityId);
        return e == null ? EarthGrip.NONE : e.grip();
    }

    /** The sustained pose for a player's statuses and grip, or null. */
    @Nullable
    static String poseFor(int mask, EarthGrip grip) {
        if (EarthStatus.LINE_SKATING.in(mask)) return Metalbending.LINE_SKATING_CLIP;
        if (grip == EarthGrip.NONE) return null;
        if (EarthStatus.MAGNETIZATION.in(mask)) {
            return grip == EarthGrip.CEILING ? RockGloves.CEILING_WALK_CLIP : RockGloves.WALL_WALK_CLIP;
        }
        if (EarthStatus.ROCK_SHOES.in(mask)) {
            return grip == EarthGrip.CEILING ? RockGloves.CEILING_HANG_CLIP : RockGloves.WALL_HANG_CLIP;
        }
        return null;
    }

    /**
     * Seismic sense (earth spec #12): "thereafter only the breathing moves" - once the toe-tap has
     * played, a bender with the sense on who is standing still holds the breathing stillness loop;
     * walking (or the sense ending) lets it go.
     */
    @Nullable
    static String seismicPose(int mask, int ticksOn, boolean standingStill) {
        return EarthStatus.SEISMIC_SENSE.in(mask) && ticksOn >= SEISMIC_STILL_AFTER && standingStill
                ? SeismicSenseToggle.STILL_CLIP : null;
    }

    private static boolean standingStill(AbstractClientPlayer player) {
        double dx = player.getX() - player.xo;
        double dz = player.getZ() - player.zo;
        return player.onGround() && dx * dx + dz * dz < 1.0E-4 && !player.isShiftKeyDown();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            clear();
            return;
        }
        Set<Integer> seen = new HashSet<>();
        for (AbstractClientPlayer player : level.players()) {
            int id = player.getId();
            seen.add(id);
            Entry e = BY_ENTITY.get(id);
            String want = e == null ? null : poseFor(e.mask(), e.grip());
            if (e != null && EarthStatus.SEISMIC_SENSE.in(e.mask())) {
                int on = SEISMIC_TICKS.merge(id, 1, Integer::sum);
                if (want == null) want = seismicPose(e.mask(), on, standingStill(player));
            } else {
                SEISMIC_TICKS.remove(id);
            }
            String now = POSING.get(id);
            if (want == null) {
                if (now != null) {
                    POSING.remove(id);
                    PlayerAnimDriver.recoverToNeutral(player);
                }
            } else if (!want.equals(now)) {
                POSING.put(id, want);
                PlayerAnimDriver.play(player, new ResourceLocation(want), false);
            }
        }
        POSING.keySet().retainAll(seen);
        SEISMIC_TICKS.keySet().retainAll(seen);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    @SubscribeEvent
    public static void onRespawnOrDimensionChange(ClientPlayerNetworkEvent.Clone event) {
        clear();
    }

    private static void clear() {
        BY_ENTITY.clear();
        POSING.clear();
        SEISMIC_TICKS.clear();
    }
}
