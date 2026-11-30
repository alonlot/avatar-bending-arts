package com.avatarbending.client.vfx;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.fire.FirePassives;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/**
 * What this client knows about other players' fire colour (from {@code SFireLookPacket}), so the
 * cues it draws by itself - the windup glow at a charging hand - burn blue for a blue-fire Master
 * it is watching. The local player reads their own synced state instead. Client only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class RemoteFireLook {

    private static final Map<Integer, Boolean> BLUE = new HashMap<>();

    private RemoteFireLook() {}

    public static void set(int entityId, boolean blueFire) {
        if (blueFire) BLUE.put(entityId, true);
        else BLUE.remove(entityId);
    }

    /** The fire ramp {@code player} burns with, as far as this client knows. */
    public static VfxRamp rampOf(Player player) {
        if (player == Minecraft.getInstance().player) {
            return BenderData.of(player).resolve().map(d -> FirePassives.rampFor(d.state())).orElse(VfxRamp.FIRE);
        }
        return BLUE.containsKey(player.getId()) ? VfxRamp.BLUE_FIRE : VfxRamp.FIRE;
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        BLUE.clear();
    }
}
