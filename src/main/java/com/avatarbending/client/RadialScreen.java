package com.avatarbending.client;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.BenderData;
import com.avatarbending.network.CEquipAbilityPacket;
import com.avatarbending.network.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Hold the wheel key to open; the slice under the cursor is equipped on release. */
public class RadialScreen extends Screen {
    private static final int RADIUS = 70;
    private static final int RING = 26;

    private List<Ability> options = List.of();
    private int hovered = -1;

    public RadialScreen() {
        super(Component.translatable("screen.avatarbending.radial"));
    }

    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        BenderData.of(mc.player).ifPresent(data -> {
            if (!data.state().getElement().isBender()) return;
            if (Abilities.REGISTRY.available(data.state()).isEmpty()) return;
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
            String key = "ability.avatarbending." + shortName(ability.id());
            g.drawCenteredString(font, Component.translatable(key), x, y - 4, 0xFFFFFF);
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    /** Called by KeyBinds when the wheel key is released. */
    public void confirmAndClose() {
        if (hovered >= 0 && hovered < options.size()) {
            Net.sendToServer(new CEquipAbilityPacket(options.get(hovered).id()));
        }
        onClose();
    }

    private static String shortName(String id) {
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }
}
