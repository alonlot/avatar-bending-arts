package com.avatarbending.client;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderData;
import com.avatarbending.network.CUseAbilityPacket;
import com.avatarbending.network.Net;
import com.avatarbending.primitive.WheelInput;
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

    /**
     * The modifier variant key (spec 5.3's "right click", ruling R-INPUT). Holding it when
     * {@link #BEND} is released sends the equipped family's MODIFIER variant; vanilla sneak sends
     * its SHIFT variant. See {@link VariantInput}.
     */
    public static final KeyMapping MODIFIER = new KeyMapping(
            "key.avatarbending.modifier", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "key.categories.avatarbending");

    private static int heldTicks = 0;

    /**
     * True from the moment the wheel opens until the wheel key is genuinely released (see
     * {@link WheelInput#nextLatch}). Blocks the wheel reopening after it was dismissed some other
     * way (e.g. Escape) while the key is still physically held.
     */
    private static boolean wheelConsumed = false;

    @Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD,
            value = Dist.CLIENT)
    public static class Registration {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(BEND);
            event.register(WHEEL);
            event.register(MODIFIER);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) { heldTicks = 0; return; }

        // The tick handler only ever OPENS the wheel. Closing on release is RadialScreen's job
        // (keyReleased / its own tick poll): Minecraft.setScreen calls KeyMapping.releaseAll()
        // and key events go to the open screen, so WHEEL.isDown() is false the instant the wheel
        // opens even while R is still held - using it to detect the release closed the wheel on
        // the very next tick.
        //
        // Opening is gated on `mc.screen == null` so the wheel can never hijack a screen that is
        // already open (chat, a sign, an anvil...) - e.g. a player typing the letter R into chat.
        boolean wheelOpen = mc.screen instanceof RadialScreen;
        if (!wheelOpen) {
            boolean physKnown = isPhysicalStateKnown(WHEEL);
            boolean physDown = physKnown && isPhysicallyDown(WHEEL);
            boolean mappingDown = WHEEL.isDown();
            boolean opened = false;
            if (WheelInput.decide(mc.screen == null, false, mappingDown, physKnown, physDown,
                    false, wheelConsumed) == WheelInput.Action.OPEN) {
                RadialScreen.open();
                opened = true;
            }
            wheelConsumed = WheelInput.nextLatch(wheelConsumed, opened, mappingDown,
                    physKnown, physDown);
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
                    String id = Abilities.REGISTRY.resolve(equipped, VariantInput.current());
                    Net.sendToServer(new CUseAbilityPacket(id, charge));
                }
            });
        }
    }

    /** True if the raw (GLFW) state of this mapping's bound key can be read. */
    static boolean isPhysicalStateKnown(KeyMapping mapping) {
        InputConstants.Key key = mapping.getKey();
        if (key.getValue() == InputConstants.UNKNOWN.getValue()) return false;
        return key.getType() == InputConstants.Type.KEYSYM
                || key.getType() == InputConstants.Type.MOUSE;
    }

    /**
     * Raw physical state of the bound key, read straight from GLFW. Unlike
     * {@link KeyMapping#isDown()} this is not cleared by {@code KeyMapping.releaseAll()} on screen
     * changes and keeps working while a screen has focus. Only valid if
     * {@link #isPhysicalStateKnown} is true.
     */
    static boolean isPhysicallyDown(KeyMapping mapping) {
        InputConstants.Key key = mapping.getKey();
        long window = Minecraft.getInstance().getWindow().getWindow();
        if (key.getType() == InputConstants.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
        }
        return InputConstants.isKeyDown(window, key.getValue());
    }
}
