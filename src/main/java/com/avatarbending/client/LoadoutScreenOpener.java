package com.avatarbending.client;

import com.avatarbending.core.BenderData;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Opens the loadout screen (a notice instead for a player who is not a bender yet). Client only. */
public final class LoadoutScreenOpener {
    private LoadoutScreenOpener() {}

    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        boolean bender = BenderData.of(mc.player).resolve()
                .map(d -> d.state().getElement().isBender()).orElse(false);
        if (!bender) {
            mc.player.displayClientMessage(Component.translatable("message.avatarbending.wheel_not_bender"), true);
            return;
        }
        mc.setScreen(new LoadoutScreen());
    }
}
