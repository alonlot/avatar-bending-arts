package com.avatarbending.client;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.BenderData;
import com.avatarbending.network.CEquipAbilityPacket;
import com.avatarbending.network.Net;
import com.avatarbending.primitive.WheelInput;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Hold the wheel key to open; the slice under the cursor is equipped on release. A left click on a
 * slice also equips it and closes. Escape closes without equipping.
 *
 * The release is detected here (keyReleased, plus a raw-key poll in tick() as a safety net), never
 * via {@code KeyBinds.WHEEL.isDown()}: opening this screen runs KeyMapping.releaseAll() and key
 * events go to the screen, so the mapping reads "up" while R is still held.
 */
public class RadialScreen extends Screen {
    private static final int RADIUS = 70;
    private static final int RING = 26;

    private List<Ability> options = List.of();
    private int hovered = -1;
    private boolean closed = false;

    public RadialScreen() {
        super(Component.translatable("screen.avatarbending.radial"));
    }

    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        BenderData.of(mc.player).ifPresent(data -> {
            // An empty wheel used to fail silently, which read as "R does nothing": say why.
            if (!data.state().getElement().isBender()) {
                mc.player.displayClientMessage(
                        Component.translatable("message.avatarbending.wheel_not_bender"), true);
                return;
            }
            if (Abilities.REGISTRY.available(data.state()).isEmpty()) {
                mc.player.displayClientMessage(
                        Component.translatable("message.avatarbending.wheel_empty"), true);
                return;
            }
            mc.setScreen(new RadialScreen());
        });
    }

    @Override
    protected void init() {
        if (minecraft == null || minecraft.player == null) return;
        BenderData.of(minecraft.player).ifPresent(data ->
                options = Abilities.REGISTRY.available(data.state()));
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int cx = width / 2;
        int cy = height / 2;

        double dx = mouseX - cx;
        double dy = mouseY - cy;
        double dist = Math.sqrt(dx * dx + dy * dy);

        hovered = -1;
        if (dist > 18 && !options.isEmpty()) {
            double angle = Math.atan2(dy, dx) + Math.PI / 2.0;
            if (angle < 0) angle += Math.PI * 2;
            hovered = (int) (angle / (Math.PI * 2) * options.size()) % options.size();
        }

        for (int i = 0; i < options.size(); i++) {
            double a = (i + 0.5) / options.size() * Math.PI * 2 - Math.PI / 2.0;
            int x = cx + (int) (Math.cos(a) * RADIUS);
            int y = cy + (int) (Math.sin(a) * RADIUS);

            int bg = (i == hovered) ? 0xCCE8A33D : 0x99202020;
            g.fill(x - RING, y - 12, x + RING, y + 12, bg);

            Ability ability = options.get(i);
            String key = "ability.avatarbending." + ability.translationKey();
            g.drawCenteredString(font, Component.translatable(key), x, y - 4, 0xFFFFFF);
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void tick() {
        super.tick();
        boolean known = KeyBinds.isPhysicalStateKnown(KeyBinds.WHEEL);
        boolean down = known && KeyBinds.isPhysicallyDown(KeyBinds.WHEEL);
        if (WheelInput.decide(false, true, KeyBinds.WHEEL.isDown(), known, down, false, true)
                == WheelInput.Action.CONFIRM_AND_CLOSE) {
            confirmAndClose();
        }
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (InputConstants.getKey(keyCode, scanCode).equals(KeyBinds.WHEEL.getKey())) {
            confirmAndClose();
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (InputConstants.Type.MOUSE.getOrCreate(button).equals(KeyBinds.WHEEL.getKey())) {
            confirmAndClose();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && hovered >= 0 && hovered < options.size()) {
            confirmAndClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** Equips the hovered slice (if any) and closes. Safe to call more than once. */
    public void confirmAndClose() {
        if (closed) return;
        closed = true;
        if (hovered >= 0 && hovered < options.size()) {
            Net.sendToServer(new CEquipAbilityPacket(options.get(hovered).id()));
        }
        onClose();
    }
}
