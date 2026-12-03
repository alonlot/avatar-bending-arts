package com.avatarbending.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Opens the loadout screen. Placeholder until the screen exists: shows an action-bar notice. Client only. */
public final class LoadoutScreenOpener {
    private LoadoutScreenOpener() {}

    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.translatable("message.avatarbending.loadout_coming"), true);
        }
    }
}
