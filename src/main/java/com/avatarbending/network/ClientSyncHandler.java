package com.avatarbending.network;

import com.avatarbending.client.LoadoutClient;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

/** Isolated so the packet class never touches client-only types on a dedicated server. */
public final class ClientSyncHandler {
    private ClientSyncHandler() {}

    public static void apply(CompoundTag tag) {
        if (tag == null) return;
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        BenderData.of(player).ifPresent(data -> {
            var lo = data.state().loadout();
            int slot = lo.activeSlot();
            String equipped = data.state().getEquipped();
            Element bar = lo.barElement();
            data.deserializeNBT(tag);
            // A sync older than our own pending switch must not snap the bar back.
            if (LoadoutClient.PREDICTION.keepPrediction(lo.ackSeq(), LoadoutClient.nowTick())) {
                lo.setActiveSlot(slot);
                lo.setBarElement(bar);
                data.state().restoreEquipped(equipped);
            }
        });
    }
}
