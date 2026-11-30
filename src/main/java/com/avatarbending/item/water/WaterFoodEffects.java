package com.avatarbending.item.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Water Tribe cuisine (water spec 5): minor cold resistance and chi regeneration. Warmth is a
 * game-time deadline in the player's Forge data (saved with the player, so it survives a relog;
 * not carried over a death); while it lasts, freezing never accumulates (powder snow, frozen
 * biomes). Chi goes only to players who bend water (the Avatar included).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class WaterFoodEffects {
    public static final String WARMTH_KEY = "avatarbending_water_warmth_until";

    private WaterFoodEffects() {}

    public static void apply(ServerPlayer player, float chi, int warmthTicks) {
        if (chi > 0f) {
            BenderData.of(player).ifPresent(data -> {
                if (data.state().bends(Element.WATER)) {
                    data.state().chi().refund(chi);
                    BenderCapability.sync(player);
                }
            });
        }
        if (warmthTicks > 0) {
            long until = player.level().getGameTime() + warmthTicks;
            long before = player.getPersistentData().getLong(WARMTH_KEY);
            player.getPersistentData().putLong(WARMTH_KEY, Math.max(before, until));
            player.setTicksFrozen(0);
        }
    }

    /** Game ticks of warmth left from the player's meals (0 when none). */
    public static long warmthLeft(ServerPlayer player) {
        return Math.max(0L, player.getPersistentData().getLong(WARMTH_KEY) - player.level().getGameTime());
    }

    /** Thaws the player while their meal's warmth lasts. Returns true if it thawed anything. */
    public static boolean keepWarm(ServerPlayer player) {
        if (warmthLeft(player) <= 0L) return false;
        if (player.getTicksFrozen() <= 0) return false;
        player.setTicksFrozen(0);
        return true;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) keepWarm(player);
    }
}
