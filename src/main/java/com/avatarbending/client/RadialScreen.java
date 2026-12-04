package com.avatarbending.client;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.network.CEquipAbilityPacket;
import com.avatarbending.network.Net;
import com.avatarbending.primitive.TextCase;
import com.avatarbending.primitive.WheelInput;
import com.avatarbending.primitive.WheelLayout;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * Hold the wheel key to open; the slice under the cursor is equipped (into the active bar slot) on
 * release. A left click on a slice also equips it and closes. Escape closes without equipping.
 * Not-learned families are shown greyed and equip nothing.
 *
 * The release is detected here (keyReleased, plus a raw-key poll in tick() as a safety net), never
 * via {@code KeyBinds.WHEEL.isDown()}: opening this screen runs KeyMapping.releaseAll() and key
 * events go to the screen, so the mapping reads "up" while R is still held.
 */
public class RadialScreen extends Screen {
    private static final int OPEN_TICKS = 3;
    private static final float HOVER_SCALE = 1.25f;
    private static final int PANEL_WIDTH = 140;
    private static final float TEXT_SCALE = 0.75f;

    private static final int COLOR_FIRE = 0xFFF07A2A;
    private static final int COLOR_WATER = 0xFF3F8FE0;
    private static final int COLOR_EARTH = 0xFF8DB04A;
    private static final int COLOR_AIR = 0xFFE8C65A;

    /** Dev only (UiShotDriver): keep the wheel open without the key, and force the hovered slice (-1 = real cursor). */
    public static boolean holdOpenForShots = false;
    public static int hoverSliceForShots = -1;

    /** Dev only: the options (family roots) and learned flags of the open wheel, for choosing a slice. */
    public List<Ability> shotOptions() { return options; }
    public boolean shotLearned(int i) { return i >= 0 && i < learned.length && learned[i]; }

    private List<Ability> options = new ArrayList<>();
    private boolean[] learned = new boolean[0];
    private float[] scalePrev = new float[0];
    private float[] scaleCur = new float[0];
    private int hovered = -1;
    private int age = 0;
    private boolean closed = false;
    private WheelLayout layout = new WheelLayout(0, 1);

    public RadialScreen() {
        super(Component.translatable("screen.avatarbending.radial"));
    }

    /** Family roots of the elements this bender bends (the Avatar: the bar's element only). */
    private static List<Ability> optionsFor(BenderState state) {
        List<Ability> out = new ArrayList<>();
        if (state.avatar().isAvatar()) {
            out.addAll(Abilities.REGISTRY.familyRoots(state.effectiveBarElement()));
        } else {
            for (Element e : Element.values()) {
                if (state.bends(e)) out.addAll(Abilities.REGISTRY.familyRoots(e));
            }
        }
        return out;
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
        BenderData.of(minecraft.player).ifPresent(data -> {
            BenderState st = data.state();
            options = optionsFor(st);
            learned = new boolean[options.size()];
            for (int i = 0; i < learned.length; i++) learned[i] = st.hasLearned(options.get(i).id());
            scalePrev = new float[options.size()];
            scaleCur = new float[options.size()];
            java.util.Arrays.fill(scalePrev, 1f);
            java.util.Arrays.fill(scaleCur, 1f);
        });
        layout = new WheelLayout(options.size(), WheelLayout.fit(options.size(), height / 2.0 - 42));
    }

    @Override public boolean isPauseScreen() { return false; }

    /** The dim background only: no dirt, no blur. */
    @Override
    public void renderBackground(GuiGraphics g) {
        g.fill(0, 0, width, height, 0xB0000000);
    }

    private static int elementColor(Element e) {
        return switch (e) {
            case FIRE -> COLOR_FIRE;
            case WATER -> COLOR_WATER;
            case EARTH -> COLOR_EARTH;
            case AIR -> COLOR_AIR;
            default -> 0xFFB0B0B0;
        };
    }

    private static int withAlpha(int argb, float alpha) {
        int a = Math.round(((argb >>> 24) & 0xFF) * Math.max(0f, Math.min(1f, alpha)));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    private static int darken(int argb, float f) {
        int r = Math.round(((argb >> 16) & 0xFF) * f);
        int gr = Math.round(((argb >> 8) & 0xFF) * f);
        int b = Math.round((argb & 0xFF) * f);
        return (argb & 0xFF000000) | (r << 16) | (gr << 8) | b;
    }

    /** A filled circle centred on the origin of the current pose, one horizontal fill per row. */
    private static void disc(GuiGraphics g, int radius, int argb) {
        for (int dy = -radius; dy < radius; dy++) {
            double yc = dy + 0.5;
            int half = (int) Math.round(Math.sqrt(Math.max(0, (double) radius * radius - yc * yc)));
            g.fill(-half, dy, half, dy + 1, argb);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        float t = Math.min(1f, (age + partialTick) / OPEN_TICKS);
        float ease = 1f - (1f - t) * (1f - t) * (1f - t);
        float wheelScale = 0.6f + 0.4f * ease;
        float alpha = ease;

        g.fill(0, 0, width, height, withAlpha(0xB0000000, alpha));
        int cx = width / 2;
        int cy = height / 2;

        // Hit test in unscaled coordinates (the open animation is a short visual only).
        hovered = layout.hit(mouseX - cx, mouseY - cy);
        if (hovered >= options.size()) hovered = -1;
        if (hoverSliceForShots >= 0 && hoverSliceForShots < options.size()) hovered = hoverSliceForShots;

        BenderState state = minecraft != null && minecraft.player != null
                ? BenderData.of(minecraft.player).resolve().map(d -> d.state()).orElse(null) : null;

        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().scale(wheelScale, wheelScale, 1f);

        int dr = (int) Math.round(layout.iconRadius());
        for (int i = 0; i < options.size(); i++) {
            Ability ability = options.get(i);
            double[] c = layout.centre(i);
            float hs = scalePrev[i] + (scaleCur[i] - scalePrev[i]) * partialTick;
            boolean locked = !learned[i];
            int color = elementColor(ability.element());

            g.pose().pushPose();
            g.pose().translate((float) c[0], (float) c[1], 0);
            g.pose().scale(hs, hs, 1f);
            if (i == hovered) disc(g, dr + 2, withAlpha(0xFFFFFFFF, alpha));
            disc(g, dr, withAlpha(locked ? darken(color, 0.45f) : color, alpha));

            RenderSystem.enableBlend();
            float tint = locked ? 0.35f : 1f;
            RenderSystem.setShaderColor(tint, tint, tint, alpha);
            ResourceLocation tex = new ResourceLocation("avatarbending",
                    "textures/gui/abilities/" + ability.translationKey() + ".png");
            g.blit(tex, -12, -12, 24, 24, 0f, 0f, 32, 32, 32, 32);
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            if (locked) drawLock(g, dr, alpha);
            g.pose().popPose();
        }

        drawPanel(g, state, alpha);
        g.pose().popPose();
        RenderSystem.disableBlend();
    }

    private static void drawLock(GuiGraphics g, int dr, float alpha) {
        int x = dr - 10;
        int y = dr - 11;
        int body = withAlpha(0xFFD0D0D0, alpha);
        int edge = withAlpha(0xFF202020, alpha);
        g.fill(x - 1, y + 3, x + 8, y + 11, edge);
        g.fill(x, y + 4, x + 7, y + 10, body);
        g.fill(x + 1, y, x + 2, y + 4, body);
        g.fill(x + 5, y, x + 6, y + 4, body);
        g.fill(x + 1, y, x + 6, y + 1, body);
    }

    private static String hintOrDesc(Ability a) {
        String hint = "hint.avatarbending." + a.translationKey();
        if (I18n.exists(hint)) return TextCase.capitalizeFirst(I18n.get(hint));
        String desc = "ability.avatarbending." + a.translationKey() + ".desc";
        if (!I18n.exists(desc)) return "";
        String text = I18n.get(desc).strip();
        int dot = text.indexOf(". ");
        return TextCase.capitalizeFirst(dot > 0 ? text.substring(0, dot + 1) : text);
    }

    private static String keyName(KeyMapping m) {
        return m.getTranslatedKeyMessage().getString();
    }

    private static String variantName(Ability root, AbilityVariant which) {
        String id = Abilities.REGISTRY.resolve(root.id(), which);
        if (id.equals(root.id())) return null;
        return Abilities.REGISTRY.get(id).map(v -> {
            String key = "ability.avatarbending." + v.translationKey();
            return I18n.exists(key) ? com.avatarbending.primitive.KeyHintLines.variantName(I18n.get(key)) : "";
        }).orElse(null);
    }

    private static String seconds(int ticks) {
        return String.format(java.util.Locale.ROOT, "%.1f", ticks / 20.0);
    }

    private record Row(String text, int color) {}

    private List<Row> panelRows(BenderState state) {
        List<Row> rows = new ArrayList<>();
        int white = 0xFFFFFFFF;
        int grey = 0xFFB8B8B8;
        if (hovered < 0 || hovered >= options.size()) {
            if (state != null) {
                Element bar = state.effectiveBarElement();
                String active = state.loadout().activeId(bar);
                Ability a = active.isEmpty() ? null : Abilities.REGISTRY.get(active).orElse(null);
                if (a != null) {
                    rows.add(new Row(I18n.get("ability.avatarbending." + a.translationKey()), elementColor(a.element())));
                }
                rows.add(new Row(I18n.get("gui.avatarbending.wheel.release_hint",
                        state.loadout().activeSlot() + 1), grey));
            }
            return rows;
        }
        Ability a = options.get(hovered);
        int ec = elementColor(a.element());
        rows.add(new Row(I18n.get("ability.avatarbending." + a.translationKey()), ec));
        String desc = hintOrDesc(a);
        if (!desc.isEmpty()) rows.add(new Row(desc, grey));
        if (!learned[hovered]) {
            String tier = I18n.get("tier.avatarbending." + a.requiredTier().getSerializedName());
            rows.add(new Row(I18n.get("gui.avatarbending.wheel.locked", tier), 0xFFFF8A7A));
            rows.add(new Row(I18n.get("gui.avatarbending.wheel.locked_how"), grey));
            return rows;
        }
        String bend = keyName(KeyBinds.BEND);
        rows.add(new Row(I18n.get("gui.avatarbending.wheel.tap_hold", bend), white));
        String mod = variantName(a, AbilityVariant.MODIFIER);
        if (mod != null) {
            rows.add(new Row(I18n.get("gui.avatarbending.wheel.variant", keyName(KeyBinds.MODIFIER), bend, mod), white));
        }
        String shift = variantName(a, AbilityVariant.SHIFT);
        if (shift != null) {
            rows.add(new Row(I18n.get("gui.avatarbending.wheel.variant",
                    I18n.get("gui.avatarbending.wheel.sneak"), bend, shift), white));
        }
        rows.add(new Row(I18n.get("gui.avatarbending.wheel.cost",
                seconds(a.cooldownTicks()), String.format(java.util.Locale.ROOT, "%.0f", a.chiCost())), grey));
        if (state != null) {
            int left = state.cooldowns().remaining(a.id());
            for (AbilityVariant v : new AbilityVariant[] {AbilityVariant.MODIFIER, AbilityVariant.SHIFT}) {
                String id = Abilities.REGISTRY.resolve(a.id(), v);
                left = Math.max(left, state.cooldowns().remaining(id));
            }
            if (left > 0) rows.add(new Row(I18n.get("gui.avatarbending.wheel.ready_in", seconds(left)), ec));
        }
        return rows;
    }

    private void drawPanel(GuiGraphics g, BenderState state, float alpha) {
        List<Row> rows = panelRows(state);
        if (rows.isEmpty()) return;
        int wrapWidth = Math.round((PANEL_WIDTH - 12) / TEXT_SCALE);
        List<FormattedCharSequence> lines = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        for (Row r : rows) {
            for (FormattedCharSequence l : font.split(FormattedText.of(r.text()), wrapWidth)) {
                lines.add(l);
                colors.add(r.color());
            }
        }
        int lineH = 10;
        int h = Math.round(lines.size() * lineH * TEXT_SCALE) + 12;
        int x0 = -PANEL_WIDTH / 2;
        int y0 = -h / 2;
        g.fill(x0 + 2, y0, x0 + PANEL_WIDTH - 2, y0 + h, withAlpha(0xDD101014, alpha));
        g.fill(x0, y0 + 2, x0 + PANEL_WIDTH, y0 + h - 2, withAlpha(0xDD101014, alpha));
        g.fill(x0 + 1, y0 + 1, x0 + PANEL_WIDTH - 1, y0 + h - 1, withAlpha(0xDD101014, alpha));
        g.pose().pushPose();
        g.pose().translate(x0 + 6, y0 + 6, 0);
        g.pose().scale(TEXT_SCALE, TEXT_SCALE, 1f);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), 0, i * lineH, withAlpha(colors.get(i), alpha), false);
        }
        g.pose().popPose();
    }

    @Override
    public void tick() {
        super.tick();
        age++;
        for (int i = 0; i < scaleCur.length; i++) {
            scalePrev[i] = scaleCur[i];
            float target = i == hovered ? HOVER_SCALE : 1f;
            float step = (HOVER_SCALE - 1f) / 3f;
            scaleCur[i] = scaleCur[i] < target ? Math.min(target, scaleCur[i] + step)
                    : Math.max(target, scaleCur[i] - step);
        }
        if (holdOpenForShots) return;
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
        if (button == 0 && hovered >= 0 && hovered < options.size() && learned[hovered]) {
            confirmAndClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** Equips the hovered slice (if any) and closes. Safe to call more than once. */
    public void confirmAndClose() {
        if (closed) return;
        closed = true;
        if (hovered >= 0 && hovered < options.size() && learned[hovered]) {
            String id = options.get(hovered).id();
            Net.sendToServer(new CEquipAbilityPacket(id));
            // Instant HUD: apply to the client copy too; the server's sync reconciles.
            if (minecraft != null && minecraft.player != null) {
                BenderData.of(minecraft.player).ifPresent(d -> d.state().equip(id));
            }
        }
        onClose();
    }
}
