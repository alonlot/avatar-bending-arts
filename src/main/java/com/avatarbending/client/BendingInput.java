package com.avatarbending.client;

import com.avatarbending.AvatarBending;
import com.avatarbending.config.BendingUiConfig;
import com.avatarbending.core.AbilityLoadout;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.primitive.BendingBarMath;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Fast ability switching: MODIFIER (or stance) plus scroll or 1..5, and the stance key. Client only.
 * Slot changes go through {@link LoadoutClient}, which predicts on the same frame and refuses while
 * a charge is held (R-UI-1).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class BendingInput {
    private static final Element[] ORDER = {Element.FIRE, Element.WATER, Element.EARTH, Element.AIR};

    private static boolean stanceToggled;

    private BendingInput() {}

    private static BenderState benderState(Minecraft mc) {
        if (mc.player == null) return null;
        BenderState s = BenderData.of(mc.player).resolve().map(BenderData::state).orElse(null);
        return s != null && s.getElement().isBender() ? s : null;
    }

    /** Dev only (UiShotDriver): sets the toggled stance directly. */
    public static void setStanceForShots(boolean on) { stanceToggled = on; }

    /** True while the bending stance is on (never for a non-bender). */
    public static boolean stanceActive() {
        Minecraft mc = Minecraft.getInstance();
        if (benderState(mc) == null) return false;
        return BendingUiConfig.stanceMode() == BendingUiConfig.StanceMode.HOLD
                ? KeyBinds.STANCE.isDown() : stanceToggled;
    }

    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        BenderState state = benderState(mc);
        if (state == null || mc.screen != null || mc.player.isSpectator()) return;
        boolean modifier = KeyBinds.MODIFIER.isDown();
        if (!modifier && !stanceActive()) return;
        double delta = event.getScrollDelta();
        if (delta == 0) return;
        event.setCanceled(true);
        int dir = delta < 0 ? 1 : -1; // scroll down = next, like the vanilla hotbar
        AbilityLoadout lo = state.loadout();
        if (modifier && state.avatar().inAvatarState()) {
            boolean[] ok = new boolean[ORDER.length];
            int cur = -1;
            Element bar = state.effectiveBarElement();
            for (int i = 0; i < ORDER.length; i++) {
                ok[i] = state.bends(ORDER[i]) && !lo.isEmpty(ORDER[i]);
                if (ORDER[i] == bar) cur = i;
            }
            if (cur < 0) cur = 0;
            int next = BendingBarMath.step(ok, cur, dir);
            if (next >= 0) LoadoutClient.selectBarElement(ORDER[next]);
            return;
        }
        Element bar = state.effectiveBarElement();
        boolean[] filled = new boolean[AbilityLoadout.SLOTS];
        for (int i = 0; i < filled.length; i++) filled[i] = !lo.get(bar, i).isEmpty();
        int next = BendingBarMath.step(filled, lo.activeSlot(), dir);
        if (next >= 0) LoadoutClient.selectSlot(next);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getInstance();
        BenderState state = benderState(mc);
        if (state == null) {
            stanceToggled = false;
            while (KeyBinds.STANCE.consumeClick()) { }
            return;
        }
        if (BendingUiConfig.stanceMode() == BendingUiConfig.StanceMode.TOGGLE) {
            while (KeyBinds.STANCE.consumeClick()) {
                if (mc.screen == null) stanceToggled = !stanceToggled;
            }
        } else {
            while (KeyBinds.STANCE.consumeClick()) { }
            stanceToggled = false;
        }
        if (mc.screen != null || mc.player.isSpectator()) return;
        if (!KeyBinds.MODIFIER.isDown() && !stanceActive()) return;
        for (int i = 0; i < AbilityLoadout.SLOTS; i++) {
            boolean any = false;
            while (mc.options.keyHotbarSlots[i].consumeClick()) any = true;
            if (any) LoadoutClient.selectSlot(i);
        }
    }
}
