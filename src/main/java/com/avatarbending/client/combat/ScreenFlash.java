package com.avatarbending.client.combat;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.combat.ImpactFlash;
import com.avatarbending.vfx.CombatClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The flat full-screen flash of heavy hits and lightning (fight-feel SPEC 1.4): one solid colour
 * over the whole screen, brightest on the first frame, gone in 2-7 ticks. The alpha is scaled by
 * the client's {@code flashStrength} (0 = never drawn). The fire lane calls
 * {@code trigger(0xFFFFFF, 2, 1f)} (or the server helper {@code ScreenFlashes.whiteNear}) on a
 * lightning release. Client thread only.
 */
public final class ScreenFlash {
    private static int rgb;
    private static int total;
    /** Client ticks since the flash began. */
    private static int age;
    private static float strength;
    private static boolean active;

    private ScreenFlash() {}

    /**
     * Starts a flash.
     *
     * @param color 0xRRGGBB
     * @param ticks 1-20 (the show's flashes are 2-7)
     * @param strength 0-1, multiplied by the player's {@code flashStrength}
     */
    public static void trigger(int color, int ticks, float strength) {
        if (!CombatClientConfig.flashesOn()) return;
        float incoming = ImpactFlash.alpha(0f, Math.max(1, ticks), strength * CombatClientConfig.flashStrength());
        if (incoming <= 0f) return;
        // a running flash is only replaced by one that is at least as bright now
        if (active && currentAlpha(0f) > incoming) return;
        rgb = color & 0xFFFFFF;
        total = Math.max(1, Math.min(20, ticks));
        age = 0;
        ScreenFlash.strength = strength;
        active = true;
    }

    /**
     * A hit near the viewer (SPEC 1.4): the server sent every player within 32 blocks, this decides
     * with the CAMERA position, so a recording camera that is not at the player's body still counts.
     */
    public static void onHitCandidate(com.avatarbending.network.combat.SHitFlashPacket hit) {
        net.minecraft.world.phys.Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double distance = cam.distanceTo(new net.minecraft.world.phys.Vec3(hit.x(), hit.y(), hit.z()));
        if (!ImpactFlash.screenFlashFor(hit.heavy(), distance, hit.viewerIsTarget(), hit.damage())) return;
        com.avatarbending.AvatarBending.LOGGER.info("[combat] screen flash {} ticks, camera {} blocks from the hit",
                hit.ticks(), String.format(java.util.Locale.ROOT, "%.1f", distance));
        trigger(hit.rgb(), hit.ticks(), 1.0f);
    }

    /** Alpha now (0 when nothing runs); {@code partial} is the render partial tick. */
    public static float currentAlpha(float partial) {
        if (!active) return 0f;
        return ImpactFlash.alpha(age + partial, total, strength * CombatClientConfig.flashStrength());
    }

    public static boolean isActive() { return active; }

    static void reset() { active = false; }

    @Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void register(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("combat_flash", ScreenFlash::render);
        }
    }

    @Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
    public static final class Ticker {
        private Ticker() {}

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END || !active) return;
            if (Minecraft.getInstance().isPaused()) return;
            if (++age >= total) active = false;
        }
    }

    private static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        float alpha = currentAlpha(partialTick);
        if (alpha <= 0.004f) return;
        int a = Math.min(255, Math.round(alpha * 255f));
        graphics.fill(0, 0, width, height, (a << 24) | rgb);
    }
}
