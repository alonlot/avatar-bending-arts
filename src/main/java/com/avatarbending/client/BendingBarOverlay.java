package com.avatarbending.client;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.config.BendingUiConfig;
import com.avatarbending.core.AbilityLoadout;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.primitive.BendingBarMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The bending bar: five ability slots (family icons) with the active slot framed in the element
 * colour, a clockwise cooldown sweep with whole seconds, slot numbers, the stance underline plus a
 * dimmed vanilla hotbar, and the switch toast. Reads the locally predicted state, so a switch shows
 * on the frame of the input. Client only; the maths are {@link BendingBarMath}.
 */
public final class BendingBarOverlay {
    private BendingBarOverlay() {}

    private static final int STANCE_DIM = 0xC8000000;
    private static final int SHADE = 0xB4000000;
    private static final int SLOT_BG = 0x99101010;
    private static final int NUMBER = 0x88FFFFFF;

    private static final Map<String, Integer> REMEMBERED = new HashMap<>();
    private static String toastId = "";
    private static long toastStartMs;

    /** Starts the toast for a family (called on every successful switch). */
    public static void showToast(String familyId) {
        toastId = familyId == null ? "" : familyId;
        toastStartMs = System.currentTimeMillis();
    }

    @Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD,
            value = Dist.CLIENT)
    public static final class BarRegistration {
        private BarRegistration() {}

        @SubscribeEvent
        public static void register(RegisterGuiOverlaysEvent event) {
            event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "bending_hotbar_dim", BendingBarOverlay::renderDim);
            // After health, armor, food, chi and air have claimed their rows (gui.leftHeight / rightHeight).
            event.registerAbove(VanillaGuiOverlay.AIR_LEVEL.id(), "bending_bar", BendingBarOverlay::render);
            event.registerAbove(new ResourceLocation(AvatarBending.MODID, "bending_bar"), "ability_key_hints",
                    KeyHintOverlay::render);
        }
    }

    private static BenderState visibleState(Minecraft mc) {
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator()) return null;
        if (mc.screen instanceof RadialScreen) return null; // the wheel owns the screen
        BenderState s = BenderData.of(mc.player).resolve().map(BenderData::state).orElse(null);
        return s != null && s.getElement().isBender() ? s : null;
    }

    private static void renderDim(ForgeGui gui, GuiGraphics g, float partialTick, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (visibleState(mc) == null || !BendingInput.stanceActive()) return;
        // The 182x22 hotbar, its selected-item frame (one px wider and taller) and the item counts.
        // Items and their counts are drawn with a z offset, so lift the dim above them.
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        g.fill(w / 2 - 92, h - 23, w / 2 + 92, h, STANCE_DIM);
        g.pose().popPose();
    }

    private static ResourceLocation icon(String id) {
        String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        return new ResourceLocation(AvatarBending.MODID, "textures/gui/abilities/" + path + ".png");
    }

    private static void render(ForgeGui gui, GuiGraphics g, float partialTick, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        BenderState state = visibleState(mc);
        if (state == null) return;
        boolean left = BendingUiConfig.barPosition() == BendingUiConfig.BarPosition.LEFT;
        int bottomOffset = Math.max(gui.leftHeight, gui.rightHeight) + 2;
        if (!left) {
            gui.leftHeight += BendingBarMath.SLOT + 6;
            gui.rightHeight += BendingBarMath.SLOT + 6;
        }

        AbilityLoadout lo = state.loadout();
        Element bar = state.effectiveBarElement();
        int accent = BendingBarMath.elementColor(bar);
        Font font = mc.font;
        BendingBarMath.Rect first = BendingBarMath.slotRect(left, 0, w, h, bottomOffset);
        BendingBarMath.Rect last = BendingBarMath.slotRect(left, AbilityLoadout.SLOTS - 1, w, h, bottomOffset);

        for (int i = 0; i < AbilityLoadout.SLOTS; i++) {
            BendingBarMath.Rect r = BendingBarMath.slotRect(left, i, w, h, bottomOffset);
            String id = lo.get(bar, i);
            boolean active = i == lo.activeSlot() && !id.isEmpty();
            g.fill(r.x(), r.y(), r.x() + r.w(), r.y() + r.h(), SLOT_BG);
            if (active) {
                g.fill(r.x() - 1, r.y() - 1, r.x() + r.w() + 1, r.y() + r.h() + 1, (accent & 0xFFFFFF) | 0x55000000);
                g.fill(r.x(), r.y(), r.x() + r.w(), r.y() + r.h(), SLOT_BG);
                frame(g, r, accent);
            }
            if (!id.isEmpty()) {
                g.blit(icon(id), r.x() + 2, r.y() + 2, 16, 16, 0, 0, 32, 32, 32, 32);
                drawCooldown(g, font, state, id, r);
            }
            g.pose().pushPose();
            g.pose().translate(r.x() + 2, r.y() + 2, 0);
            g.pose().scale(0.5f, 0.5f, 1f);
            g.drawString(font, Integer.toString(i + 1), 0, 0, NUMBER, false);
            g.pose().popPose();
        }

        if (BendingInput.stanceActive()) {
            g.drawString(font, Component.translatable("gui.avatarbending.stance"), first.x(), first.y() - 10, accent, true);
            if (left) g.fill(last.x() + last.w() + 2, first.y(), last.x() + last.w() + 4, last.y() + last.h(), accent);
            else g.fill(first.x(), first.y() + first.h() + 2, last.x() + last.w(), first.y() + first.h() + 4, accent);
        }

        drawToast(g, font, left, first, last, lo.activeSlot());
    }

    private static void frame(GuiGraphics g, BendingBarMath.Rect r, int color) {
        g.fill(r.x(), r.y(), r.x() + r.w(), r.y() + 1, color);
        g.fill(r.x(), r.y() + r.h() - 1, r.x() + r.w(), r.y() + r.h(), color);
        g.fill(r.x(), r.y(), r.x() + 1, r.y() + r.h(), color);
        g.fill(r.x() + r.w() - 1, r.y(), r.x() + r.w(), r.y() + r.h(), color);
    }

    private static void drawCooldown(GuiGraphics g, Font font, BenderState state, String familyId, BendingBarMath.Rect r) {
        int remaining = 0;
        int abilityCd = 0;
        for (AbilityVariant v : new AbilityVariant[]{AbilityVariant.PRIMARY, AbilityVariant.MODIFIER, AbilityVariant.SHIFT}) {
            String vid = Abilities.REGISTRY.resolve(familyId, v);
            int rem = state.cooldowns().remaining(vid);
            if (rem > remaining) {
                remaining = rem;
                abilityCd = Abilities.REGISTRY.get(vid).map(Ability::cooldownTicks).orElse(0);
            }
        }
        int mem = BendingBarMath.rememberMax(REMEMBERED.getOrDefault(familyId, 0), remaining);
        if (mem == 0) REMEMBERED.remove(familyId); else REMEMBERED.put(familyId, mem);
        if (remaining <= 0) return;
        float f = BendingBarMath.sweepFraction(remaining, mem, abilityCd);
        List<int[]> runs = BendingBarMath.sweepRuns(r.w(), f);
        for (int[] run : runs) {
            g.fill(r.x() + run[1], r.y() + run[0], r.x() + run[2], r.y() + run[0] + 1, SHADE);
        }
        String label = BendingBarMath.secondsLabel(remaining);
        g.pose().pushPose();
        float scale = 1.0f;
        g.pose().translate(r.x() + r.w() / 2f - font.width(label) * scale / 2f + 0.5f,
                r.y() + r.h() / 2f - font.lineHeight * scale / 2f + 0.5f, 10);
        g.pose().scale(scale, scale, 1f);
        g.drawString(font, label, 0, 0, 0xFFFFFFFF, true);
        g.pose().popPose();
    }

    private static void drawToast(GuiGraphics g, Font font, boolean left, BendingBarMath.Rect first,
                                  BendingBarMath.Rect last, int activeSlot) {
        if (toastId.isEmpty() || !BendingUiConfig.switchToast()) return;
        float age = (System.currentTimeMillis() - toastStartMs) / 50f;
        float alpha = BendingBarMath.toastAlpha(age);
        if (alpha <= 0.02f) return;
        Component name = Component.translatable("ability.avatarbending." + Abilities.REGISTRY.get(toastId)
                .map(Ability::translationKey).orElse(toastId));
        int tw = font.width(name);
        int total = 16 + 4 + tw;
        int x, y;
        if (left) {
            BendingBarMath.Rect a = BendingBarMath.slotRect(true, activeSlot, 0, g.guiHeight(), 0);
            x = a.x() + a.w() + 6;
            y = a.y() + 2;
        } else {
            x = (first.x() + last.x() + last.w()) / 2 - total / 2;
            y = first.y() - 20;
        }
        int a255 = Math.max(4, (int) (alpha * 255));
        g.fill(x - 3, y - 2, x + total + 3, y + 18, ((int) (alpha * 0x66) << 24));
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.setColor(1f, 1f, 1f, alpha);
        g.blit(icon(toastId), x, y, 16, 16, 0, 0, 32, 32, 32, 32);
        g.setColor(1f, 1f, 1f, 1f);
        g.drawString(font, name, x + 20, y + 4, (a255 << 24) | 0xFFFFFF, true);
    }
}
