package com.avatarbending.client;

import com.avatarbending.core.AbilityLoadout;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.network.CSelectSlotPacket;
import com.avatarbending.network.Net;
import com.avatarbending.primitive.SlotPrediction;
import net.minecraft.client.Minecraft;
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
        int seq = PREDICTION.nextSeq();
        PREDICTION.predict(slot, seq, nowTick());
        Net.sendToServer(new CSelectSlotPacket(slot, seq));
        return true;
    }
}
