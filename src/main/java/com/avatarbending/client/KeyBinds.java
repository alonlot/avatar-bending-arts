package com.avatarbending.client;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.network.CUseAbilityPacket;
import com.avatarbending.network.Net;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public class KeyBinds {

    public static final int MAX_CHARGE_TICKS = 30;

    public static final KeyMapping BEND = new KeyMapping(
            "key.avatarbending.bend", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.avatarbending");

    public static final KeyMapping WHEEL = new KeyMapping(
            "key.avatarbending.wheel", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.avatarbending");

    private static int heldTicks = 0;

    @Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD,
            value = Dist.CLIENT)
    public static class Registration {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(BEND);
            event.register(WHEEL);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) { heldTicks = 0; return; }

        // Must run before the `mc.screen != null` guard below: RadialScreen itself makes
        // mc.screen non-null while open, so releasing the key while that guard short-circuits
        // first would mean the wheel can never be closed.
        if (WHEEL.isDown() && !(mc.screen instanceof RadialScreen)) {
            RadialScreen.open();
        } else if (!WHEEL.isDown() && mc.screen instanceof RadialScreen radial) {
            radial.confirmAndClose();
        }

        if (mc.screen != null) { heldTicks = 0; return; }

        if (BEND.isDown()) {
            if (heldTicks < MAX_CHARGE_TICKS) heldTicks++;
            return;
        }

        if (heldTicks > 0) {
            float charge = Math.min(1f, heldTicks / (float) MAX_CHARGE_TICKS);
            heldTicks = 0;
            BenderData.of(mc.player).ifPresent(data -> {
                String equipped = data.state().getEquipped();
                if (!equipped.isEmpty()) {
                    Net.sendToServer(new CUseAbilityPacket(equipped, charge));
                }
            });
        }
    }
}
