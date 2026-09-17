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

    /**
     * True once the wheel has been closed while WHEEL is still physically held (e.g. dismissed
     * with Escape). Blocks the wheel from reopening until the key is genuinely released and
     * pressed again, so an Escape-dismiss can't immediately reopen it on the very next tick.
     */
    private static boolean wheelConsumed = false;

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

        if (!WHEEL.isDown()) {
            // The latch only exists to stop the wheel reopening while the key is still
            // physically held after it was dismissed some other way (e.g. Escape); once the
            // key is genuinely released there is nothing left to guard against.
            wheelConsumed = false;
        }

        // Must run before the `mc.screen != null` guard below: RadialScreen itself makes
        // mc.screen non-null while open, so releasing the key while that guard short-circuits
        // first would mean the wheel can never be closed.
        //
        // Gated on `mc.screen == null` (not just `!(mc.screen instanceof RadialScreen)`) so the
        // wheel can never hijack a screen that is already open. KeyMapping#isDown() reflects
        // the raw physical key state, which stays true while chat/a sign/an anvil/an inventory
        // has keyboard focus - e.g. a player typing the letter R into chat - so excluding only
        // RadialScreen itself isn't enough; any other open screen must also block it.
        if (mc.screen == null && WHEEL.isDown() && !wheelConsumed) {
            RadialScreen.open();
        } else if (mc.screen instanceof RadialScreen radial) {
            if (!WHEEL.isDown()) {
                radial.confirmAndClose();
            }
            // Whether it just closed above or is still open, the wheel is "spent" for this
            // press: if something else closes it while WHEEL is still held (e.g. Escape), this
            // stops it reopening on the very next tick purely because mc.screen went back to
            // null - the key must be released and pressed again first.
            wheelConsumed = true;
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
