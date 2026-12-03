package com.avatarbending.client;

import com.avatarbending.core.AbilityLoadout;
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
public final class LoadoutClient {
    public static final SlotPrediction PREDICTION = new SlotPrediction();

    private LoadoutClient() {}

    /** Local game tick used to age a prediction. */
    public static int nowTick() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? 0 : mc.player.tickCount;
    }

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
     * The Avatar switches the bar element: predicts bar element, active slot (unchanged) and
     * equipped (that element's active slot) locally, then tells the server.
     * @return false if ignored (charging, element not bent, or its active slot is empty)
     */
    public static boolean selectBarElement(Element element) {
        if (KeyBinds.isLocalHoldCharging()) return false;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || element == null) return false;
        BenderState state = BenderData.of(player).resolve().map(BenderData::state).orElse(null);
        if (state == null || !state.bends(element)) return false;
        String id = state.loadout().activeId(element);
        if (id.isEmpty()) return false;
        state.loadout().setBarElement(element);
        state.restoreEquipped(id);
        int seq = PREDICTION.nextSeq(state.loadout().ackSeq());
        PREDICTION.predict(state.loadout().activeSlot(), seq, nowTick());
        Net.sendToServer(new CSetBarElementPacket(element.getSerializedName(), seq));
        feedback(id);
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
