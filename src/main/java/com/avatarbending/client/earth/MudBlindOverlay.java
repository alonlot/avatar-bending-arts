package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.MudBlindMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The mud on the screen when a mud bolus hits the local player. The blinding itself is the vanilla
 * blindness effect (the bolus applies it); mud applies it as an ambient, particle-less instance,
 * which is the mark this overlay looks for, so it only adds the look: a darkened brown wash and
 * wet blobs splattered over the view that fade out with the last second and a half of the effect.
 * Display only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MudBlindOverlay {
    private MudBlindOverlay() {}

    private static final int WASH = 0x2A1D12;
    private static final int MUD = 0x4B3622;
    private static final int GLOSS = 0x7A5E42;

    @SubscribeEvent
    public static void register(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("mud_blind", MudBlindOverlay::render);
    }

    private static void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        MobEffectInstance blind = mc.player.getEffect(MobEffects.BLINDNESS);
        if (blind == null || !blind.isAmbient()) return; // only mud blinds ambiently
        float alpha = MudBlindMath.alpha(blind.getDuration());
        if (alpha <= 0f) return;
        g.fill(0, 0, width, height, argb(alpha * 0.45f, WASH));
        int seed = mc.player.getId();
        for (int i = 0; i < MudBlindMath.BLOBS; i++) {
            float[] b = MudBlindMath.blob(i, seed);
            int cx = (int) (b[0] * width), cy = (int) (b[1] * height);
            int r = (int) (b[2] * width);
            // a round blob from three stacked rectangles, a glossy highlight on its upper left
            g.fill(cx - r, cy - r / 2, cx + r, cy + r / 2, argb(alpha, MUD));
            g.fill(cx - r / 2, cy - r, cx + r / 2, cy + r, argb(alpha, MUD));
            g.fill(cx - (int) (r * 0.85f), cy - (int) (r * 0.85f), cx + (int) (r * 0.85f), cy + (int) (r * 0.85f), argb(alpha, MUD));
            g.fill(cx - r / 2, cy - r / 2, cx - r / 4, cy - r / 4, argb(alpha * 0.8f, GLOSS));
            // a drip running down from the bottom
            g.fill(cx - 2, cy + r, cx + 2, cy + r + r / 2 + (int) (alpha * 8), argb(alpha, MUD));
        }
    }

    private static int argb(float alpha, int rgb) {
        int a = Math.max(0, Math.min(255, (int) (alpha * 255f)));
        return (a << 24) | (rgb & 0xFFFFFF);
    }
}
