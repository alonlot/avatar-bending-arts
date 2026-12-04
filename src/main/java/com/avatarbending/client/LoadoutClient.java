package com.avatarbending.client;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.AbilityLoadout;
import com.avatarbending.core.LoadoutRules;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.config.BendingUiConfig;
import com.avatarbending.core.Element;
import com.avatarbending.network.CSelectSlotPacket;
import com.avatarbending.network.CSetBarElementPacket;
import com.avatarbending.network.Net;
import com.avatarbending.primitive.SlotPrediction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.player.LocalPlayer;

/** Client side of the ability bar: instant local slot switch with server reconciliation. Client only. */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class LoadoutClient {
    public static final SlotPrediction PREDICTION = new SlotPrediction();

    private LoadoutClient() {}

    private static int clientTicks;

    /** Monotonic client tick (never resets with the world) used to age a prediction. */
    public static int nowTick() { return clientTicks; }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) clientTicks++;
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) { PREDICTION.clear(); }

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) { PREDICTION.clear(); }

    /** @return true if the switch was applied locally and sent; false if ignored (charging or empty slot). */
    public static boolean selectSlot(int slot) {
        if (!AbilityLoadout.validSlot(slot)) return false;
        if (KeyBinds.isLocalHoldCharging()) return false;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return false;
        BenderState state = BenderData.of(player).resolve().map(BenderData::state).orElse(null);
        if (state == null) return false;
        String id = state.loadout().get(state.effectiveBarElement(), slot);
        if (id.isEmpty()) return false;
        state.loadout().setActiveSlot(slot);
        state.restoreEquipped(id);
        int seq = PREDICTION.nextSeq(state.loadout().ackSeq());
        PREDICTION.predict(slot, seq, nowTick());
        Net.sendToServer(new CSelectSlotPacket(slot, seq));
        feedback(id);
        return true;
    }

    /**
     * The Avatar switches the bar element: applies the shared rule locally (target's active slot,
     * else its first non-empty slot, else equipped "") and tells the server.
     * @return false if ignored (charging or element not bent)
     */
    public static boolean selectBarElement(Element element) {
        if (KeyBinds.isLocalHoldCharging()) return false;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || element == null) return false;
        BenderState state = BenderData.of(player).resolve().map(BenderData::state).orElse(null);
        if (state == null || !LoadoutRules.setBarElement(state, element)) return false;
        int seq = PREDICTION.nextSeq(state.loadout().ackSeq());
        PREDICTION.predict(state.loadout().activeSlot(), seq, nowTick());
        Net.sendToServer(new CSetBarElementPacket(element.getSerializedName(), seq));
        if (!state.getEquipped().isEmpty()) feedback(state.getEquipped());
        return true;
    }

    /** Click sound and toast for a successful switch (both configurable). */
    private static void feedback(String familyId) {
        if (BendingUiConfig.switchSound()) {
            Minecraft.getInstance().getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.get(), 1.6f, 0.35f));
        }
        BendingBarOverlay.showToast(familyId);
    }
}
