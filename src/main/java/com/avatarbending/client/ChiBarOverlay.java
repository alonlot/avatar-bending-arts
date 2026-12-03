package com.avatarbending.client;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.primitive.ChiBarMath;
import com.avatarbending.vfx.VfxConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The chi bar: a thin flame-coloured bar just above the health/armor row (left half of the hotbar),
 * with the whole-number chi to its left. Deliberately unlike the XP bar (green, on the hotbar, no
 * number): thin, orange, above the hearts. Shown only to benders; hidden with F1, in spectator mode
 * and when {@code showChiBar} is off. Display only: it reads the client-synced {@code BenderState}
 * (the server syncs chi every 10 ticks while it changes, see {@code ChiSyncGate}); the layout maths
 * are the pure {@link ChiBarMath}.
 *
 * <p>The client also counts the local cooldowns down once per client tick so the key-hint panel's
 * "recharging" seconds move between syncs; the next sync overwrites them with the server's values.
 */
public final class ChiBarOverlay {
    private ChiBarOverlay() {}

    private static final int WIDTH = 81;     // the width of the health row it sits above
    private static final int HEIGHT = 5;
    private static final int ROW = 8;        // vertical space claimed above the health/armor row

    private static final int BORDER = 0xFF2A0E00;
    private static final int TRACK = 0xCC1A0A02;
    private static final int FILL = 0xFFFF6A14;
    private static final int FILL_GLOW = 0xFFFFC24A;
    private static final int LABEL = 0xFFFFC866;

    /** The eased fill fraction on screen; follows the synced chi. */
    private static float displayed = -1f;

    @Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD,
            value = Dist.CLIENT)
    public static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void register(RegisterGuiOverlaysEvent event) {
            // Above FOOD_LEVEL: health and armor have already advanced gui.leftHeight past their rows.
            event.registerAbove(VanillaGuiOverlay.FOOD_LEVEL.id(), "chi_bar", ChiBarOverlay::render);
        }
    }

    @Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
    public static final class Ticker {
        private Ticker() {}

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) { displayed = -1f; return; }
            BenderState state = BenderData.of(mc.player).resolve().map(BenderData::state).orElse(null);
            if (state == null || !state.getElement().isBender()) { displayed = -1f; return; }
            if (mc.isPaused()) return;
            state.cooldowns().tick();
            float target = ChiBarMath.fraction(state.chi().get(), state.chi().getMax());
            displayed = displayed < 0f ? target : ChiBarMath.approach(displayed, target);
        }
    }

    private static void render(ForgeGui gui, GuiGraphics graphics, float partialTick,
                               int screenWidth, int screenHeight) {
        if (Minecraft.getInstance().screen instanceof RadialScreen) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator() || !VfxConfig.showChiBar()) return;
        // Creative mode bends for free (no chi spent), so the bar is hidden there like vanilla's hunger bar.
        if (mc.player.getAbilities().instabuild) return;
        BenderState state = BenderData.of(mc.player).resolve().map(BenderData::state).orElse(null);
        if (state == null || !state.getElement().isBender()) return;

        float fraction = displayed >= 0f ? displayed
                : ChiBarMath.fraction(state.chi().get(), state.chi().getMax());
        int x = screenWidth / 2 - 91;
        int y = screenHeight - gui.leftHeight - HEIGHT + ROW; // sits in the slot just above the armor row
        gui.leftHeight += ROW + 2;

        graphics.fill(x - 1, y - 1, x + WIDTH + 1, y + HEIGHT + 1, BORDER);
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, TRACK);
        int filled = Math.round(WIDTH * fraction);
        if (filled > 0) {
            graphics.fill(x, y, x + filled, y + HEIGHT, FILL);
            graphics.fill(x, y, x + filled, y + 1, FILL_GLOW); // lit top edge
        }

        String label = ChiBarMath.label(state.chi().get());
        graphics.pose().pushPose();
        float scale = 0.75f;
        float textX = x - 4 - mc.font.width(label) * scale;
        float textY = y + HEIGHT / 2f - mc.font.lineHeight * scale / 2f;
        graphics.pose().translate(textX, textY, 0);
        graphics.pose().scale(scale, scale, 1f);
        graphics.drawString(mc.font, label, 0, 0, LABEL, true);
        graphics.pose().popPose();
    }
}
