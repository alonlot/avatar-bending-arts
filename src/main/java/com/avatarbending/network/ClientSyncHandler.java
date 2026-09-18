package com.avatarbending.network;

import com.avatarbending.core.BenderData;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

/** Isolated so the packet class never touches client-only types on a dedicated server. */
public final class ClientSyncHandler {
    private ClientSyncHandler() {}

    public static void apply(CompoundTag tag) {
        if (tag == null) return;
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        BenderData.of(player).ifPresent(data -> data.deserializeNBT(tag));
    }
}
