package com.avatarbending.client.air;

import com.avatarbending.core.air.AirData;
import com.avatarbending.network.air.SSyncAirPacket;
import net.minecraft.client.Minecraft;

/** Applies SSyncAirPacket. Only reachable through the Dist.CLIENT gate in the packet. */
public final class AirClientHandler {
    private AirClientHandler() {}

    public static void applySync(SSyncAirPacket msg) {
        AirAppearanceCache.put(msg.entityId(),
                new AirAppearanceCache.Appearance(msg.tattooed(), msg.headStyle(), msg.gliding()));
        if (!msg.self()) return;
        var player = Minecraft.getInstance().player;
        if (player == null || player.getId() != msg.entityId()) return;
        AirData.of(player).ifPresent(d -> {
            d.state().setTattooed(msg.tattooed());
            d.state().setHeadStyle(msg.headStyle());
            d.state().setGliding(msg.gliding());
            d.state().restoreTierMask(msg.tierMask());
            d.state().setStrictVow(msg.strictVow());
            d.state().setTempleBarred(msg.templeBarred());
        });
    }
}
