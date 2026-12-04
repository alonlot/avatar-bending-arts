package com.avatarbending.client;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.client.anim.ChargePrediction;
import com.avatarbending.client.anim.PlayerAnimDriver;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.network.CBeginChargePacket;
import com.avatarbending.network.CUseAbilityPacket;
import com.avatarbending.network.Net;
import com.avatarbending.primitive.ChargeInput;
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

    public static final KeyMapping BEND = new KeyMapping(
            "key.avatarbending.bend", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, com.avatarbending.primitive.BendingKeyDefaults.BEND, "key.categories.avatarbending");

    public static final KeyMapping WHEEL = new KeyMapping(
            "key.avatarbending.wheel", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, com.avatarbending.primitive.BendingKeyDefaults.WHEEL, "key.categories.avatarbending");

    /**
     * The modifier variant key (spec 5.3's "right click", ruling R-INPUT). Holding it when
     * {@link #BEND} is released sends the equipped family's MODIFIER variant; vanilla sneak sends
     * its SHIFT variant. See {@link VariantInput}.
     */
    public static final KeyMapping MODIFIER = new KeyMapping(
            "key.avatarbending.modifier", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, com.avatarbending.primitive.BendingKeyDefaults.MODIFIER, "key.categories.avatarbending");

    public static final KeyMapping STANCE = new KeyMapping(
            "key.avatarbending.stance", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, com.avatarbending.primitive.BendingKeyDefaults.STANCE,
            "key.categories.avatarbending");

    public static final KeyMapping LOADOUT = new KeyMapping(
            "key.avatarbending.loadout", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, com.avatarbending.primitive.BendingKeyDefaults.LOADOUT,
            "key.categories.avatarbending");

    /** BEND hold/release decisions (Plan 1C Task 5). MAX_CHARGE_TICKS lives in core (P10). */
    private static final ChargeInput CHARGE = new ChargeInput(ChargeClock.MAX_CHARGE_TICKS);
    /** The ability whose charge began on key-down; null when not charging or nothing equipped. */
    private static String chargingAbility = null;

    /**
     * True from the moment the wheel opens until the wheel key is genuinely released (see
     * {@link WheelInput#nextLatch}). Blocks the wheel reopening after it was dismissed some other
     * way (e.g. Escape) while the key is still physically held.
     */
    private static boolean wheelConsumed = false;

    /**
     * True while the local BEND hold is charging (key down, no screen opened over it). Client-only,
     * read by the animation handlers to ignore a late outcome of the PREVIOUS cast that would
     * otherwise stop a newly predicted charge ({@code StaleOutcomeGuard}).
     */
    public static boolean isLocalHoldCharging() {
        return CHARGE.isCharging();
    }

    @Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD,
            value = Dist.CLIENT)
    public static class Registration {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(BEND);
            event.register(WHEEL);
            event.register(MODIFIER);
            event.register(STANCE);
            event.register(LOADOUT);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) { CHARGE.tick(false, false, false); chargingAbility = null; return; }

        while (LOADOUT.consumeClick()) {
            if (mc.screen == null) LoadoutScreenOpener.open();
        }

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

        // Any open screen (including the wheel just opened above) abandons a hold: setScreen
        // calls KeyMapping.releaseAll(), so BEND reads "up" here, and that must never cast.
        switch (CHARGE.tick(true, mc.screen != null, BEND.isDown())) {
            case BEGIN -> beginCharge(mc);
            case RELEASE -> releaseCharge(CHARGE.releasedCharge());
            case ABANDON -> abandonCharge(mc);
            case NONE -> { }
        }
    }

    /** Key-down: predict the windup locally (zero latency, master spec 5.1), tell the server. */
    private static void beginCharge(Minecraft mc) {
        String equipped = BenderData.of(mc.player).resolve()
                .map(data -> data.state().getEquipped()).orElse("");
        chargingAbility = equipped.isEmpty() ? null : equipped;
        if (chargingAbility == null) return;
        ChargePrediction.predictWindup(mc.player, chargingAbility);
        Net.sendToServer(new CBeginChargePacket(chargingAbility));
    }

    /** Key-up: cast. The charge sent is only the client's estimate; the server ignores it. */
    private static void releaseCharge(float clientCharge) {
        String ability = chargingAbility;
        chargingAbility = null;
        if (ability == null) return;
        // The key is up: end the local charge state now (loop hand-off, ember cue) rather than a
        // round trip later when the server's cast arrives; a refusal comes back as RECOVER.
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) PlayerAnimDriver.stopCharging(mc.player);
        // F5 variant selection happens at RELEASE (R-INPUT): the modifier/shift state held now
        // picks the family's variant. The charge began (and the server stamped it) on the base id.
        String id = Abilities.REGISTRY.resolve(ability, VariantInput.current());
        Net.sendToServer(new CUseAbilityPacket(id, clientCharge));
    }

    /** A screen opened mid-hold: recover locally and cancel on the server (P19); send no cast. */
    private static void abandonCharge(Minecraft mc) {
        String ability = chargingAbility;
        chargingAbility = null;
        if (ability != null) ChargePrediction.abandon(mc.player, ability);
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
