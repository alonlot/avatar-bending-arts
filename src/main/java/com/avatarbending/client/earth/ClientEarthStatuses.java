package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.earth.RockGloves;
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
 * back to neutral. Client thread only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class ClientEarthStatuses {
    private record Entry(int mask, EarthGrip grip) {}

    private static final Map<Integer, Entry> BY_ENTITY = new HashMap<>();
    /** The pose clip this class is playing on each player (entity id), so it only ends its own. */
    private static final Map<Integer, String> POSING = new HashMap<>();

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
        if (grip == EarthGrip.NONE) return null;
        if (EarthStatus.MAGNETIZATION.in(mask)) {
            return grip == EarthGrip.CEILING ? RockGloves.CEILING_WALK_CLIP : RockGloves.WALL_WALK_CLIP;
        }
        if (EarthStatus.ROCK_SHOES.in(mask)) {
            return grip == EarthGrip.CEILING ? RockGloves.CEILING_HANG_CLIP : RockGloves.WALL_HANG_CLIP;
        }
        return null;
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
    }
}
