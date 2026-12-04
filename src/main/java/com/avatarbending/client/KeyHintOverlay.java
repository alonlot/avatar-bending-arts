package com.avatarbending.client;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.ChargeClock;
import com.avatarbending.client.anim.PlayerAnimDriver;
import com.avatarbending.primitive.TextCase;
import com.avatarbending.primitive.ChargeTracker;
import com.avatarbending.primitive.KeyHintLines;
import com.avatarbending.vfx.VfxConfig;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The bottom-right key-hint panel: when a bender has an ability equipped it lists what each input
 * does for that ability's family (tap, hold, and the modifier / sneak variants) and the result.
 * Client-only; the line layout itself is the pure {@link KeyHintLines}. Key names are read from
 * the live {@link KeyMapping}s, so rebinding updates the panel. Hidden with F1, while any screen
 * is open, in spectator mode and when {@code showAbilityHints} is off in the client config.
 *
 * <p>Descriptions come from {@code hint.avatarbending.<id>} (tap / main effect) and
 * {@code hint.avatarbending.<id>.charged}; an absent key shows no description, never the raw key.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD,
        value = Dist.CLIENT)
public final class KeyHintOverlay {
    private KeyHintOverlay() {}

    private static final float SCALE = 0.8f;
    private static final int MARGIN = 6;
    private static final int PAD = 4;
    private static final int LINE_HEIGHT = 11;
    private static final int BAR_HEIGHT = 3;
    private static final int BAR_GAP = 2;

    private static final int BACKGROUND = 0x66000000;
    private static final int HIGHLIGHT_BACKGROUND = 0x99B85A10;
    private static final int HEADER_COLOR = 0xFFFFAA33;
    private static final int KEYS_COLOR = 0xFFFFE08A;
    private static final int BODY_COLOR = 0xFFD8D8D8;
    private static final int HOT_COLOR = 0xFFFFFFFF;
    private static final int BAR_TRACK = 0x55FFFFFF;
    private static final int BAR_FILL = 0xFFFF8A1F;
    private static final int BAR_FULL = 0xFFFFE066;
    private static final int GREYED_COLOR = 0xFF7A7A7A;
    private static final int NO_CHI_COLOR = 0xFFFF5555;

    /** Registered by BendingBarOverlay.BarRegistration right above the bending bar (gui.rightHeight is final then). */
    static void render(ForgeGui gui, GuiGraphics graphics, float partialTick,
                               int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null || mc.player.isSpectator()
                || !VfxConfig.showAbilityHints()) {
            return;
        }
        String equipped = BenderData.of(mc.player).resolve()
                .filter(data -> data.state().getElement().isBender())
                .map(data -> data.state().getEquipped()).orElse("");
        if (equipped.isEmpty()) return;
        Optional<Ability> rootOpt = Abilities.REGISTRY.familyRoot(equipped);
        if (rootOpt.isEmpty()) return;
        Ability root = rootOpt.get();

        BenderState benderState = BenderData.of(mc.player).resolve().orElseThrow().state();
        List<KeyHintLines.Line> lines = buildLines(root, benderState);
        Font font = mc.font;
        String header = I18n.get("ability.avatarbending." + root.translationKey());

        // Charge state of the local hold (client ticks of the BEND key held; 0..1).
        boolean holdLine = root.usesCharge();
        boolean charging = holdLine && KeyBinds.isLocalHoldCharging();
        float charge = 0f;
        if (charging) {
            ChargeTracker.State state = PlayerAnimDriver.chargeOf(mc.player);
            if (state != null && state.abilityId().equals(root.id())) {
                charge = Math.min(1f, (state.heldTicks() + partialTick) / ChargeClock.MAX_CHARGE_TICKS);
            }
        }

        int textWidth = font.width(header);
        for (KeyHintLines.Line line : lines) textWidth = Math.max(textWidth, font.width(line.plain()));
        int width = textWidth + PAD * 2;
        int height = PAD * 2 + LINE_HEIGHT * (1 + lines.size()) + (charging ? BAR_GAP + BAR_HEIGHT : 0);

        graphics.pose().pushPose();
        float bottom = screenHeight - (Math.max(gui.leftHeight, gui.rightHeight) + 4); // the bar sits above the taller side
        float scale = SCALE;
        if (height * scale > bottom - MARGIN) scale = Math.max(0.3f, (bottom - MARGIN) / height);
        float scaledW = width * scale;
        float scaledH = height * scale;
        graphics.pose().translate(screenWidth - MARGIN - scaledW, bottom - scaledH, 0);
        graphics.pose().scale(scale, scale, 1f);

        graphics.fill(0, 0, width, height, BACKGROUND);
        int y = PAD;
        graphics.drawString(font, header, PAD, y, HEADER_COLOR, false);
        y += LINE_HEIGHT;
        for (KeyHintLines.Line line : lines) {
            boolean hot = charging && line.kind() == KeyHintLines.Kind.HOLD;
            boolean recharging = line.state() == KeyHintLines.State.COOLDOWN;
            if (hot) graphics.fill(1, y - 1, width - 1, y + LINE_HEIGHT - 1, HIGHLIGHT_BACKGROUND);
            int keysColor = recharging ? GREYED_COLOR : hot ? HOT_COLOR : KEYS_COLOR;
            int bodyColor = recharging ? GREYED_COLOR : hot ? HOT_COLOR : BODY_COLOR;
            graphics.drawString(font, line.keys(), PAD, y, keysColor, false);
            int x = PAD + font.width(line.keys() + " ");
            if (!line.body().isEmpty()) {
                graphics.drawString(font, line.body(), x, y, bodyColor, false);
                x += font.width(line.body() + " ");
            }
            if (!line.status().isEmpty()) {
                graphics.drawString(font, line.status(), x, y,
                        recharging ? GREYED_COLOR : NO_CHI_COLOR, false);
            }
            y += LINE_HEIGHT;
            if (hot) {
                int barWidth = width - PAD * 2;
                graphics.fill(PAD, y + BAR_GAP - 1, PAD + barWidth, y + BAR_GAP - 1 + BAR_HEIGHT, BAR_TRACK);
                graphics.fill(PAD, y + BAR_GAP - 1, PAD + Math.round(barWidth * charge),
                        y + BAR_GAP - 1 + BAR_HEIGHT, charge >= 1f ? BAR_FULL : BAR_FILL);
                y += BAR_GAP + BAR_HEIGHT;
            }
        }
        graphics.pose().popPose();
    }

    /** Resolves the family's variants and descriptions and hands them to the pure layout. */
    private static List<KeyHintLines.Line> buildLines(Ability root, BenderState state) {
        KeyHintLines.Keys keys = new KeyHintLines.Keys(
                keyName(KeyBinds.BEND), keyName(KeyBinds.MODIFIER),
                keyName(Minecraft.getInstance().options.keyShift));
        List<KeyHintLines.Line> lines = KeyHintLines.build(keys, hint(root.translationKey(), false),
                root.usesCharge(), root.usesCharge() ? hint(root.translationKey(), true) : "",
                variant(root, AbilityVariant.MODIFIER), variant(root, AbilityVariant.SHIFT));

        // Which ability each row casts, so a row can grey out while it recharges or go red when chi is short.
        Map<KeyHintLines.Kind, KeyHintLines.Cast> casts = new EnumMap<>(KeyHintLines.Kind.class);
        casts.put(KeyHintLines.Kind.TAP, new KeyHintLines.Cast(root.id(), root.chiCost()));
        casts.put(KeyHintLines.Kind.HOLD, new KeyHintLines.Cast(root.id(), root.chiCost()));
        putVariantCast(casts, KeyHintLines.Kind.MODIFIER, root, AbilityVariant.MODIFIER);
        putVariantCast(casts, KeyHintLines.Kind.SHIFT, root, AbilityVariant.SHIFT);
        // Creative mode casts free (no chi, no cooldown), so no row is ever greyed out or red there.
        if (Minecraft.getInstance().player != null
                && Minecraft.getInstance().player.getAbilities().instabuild) {
            return lines;
        }
        return KeyHintLines.withStatus(lines, casts, state.cooldowns()::remaining, state.chi().get());
    }

    private static void putVariantCast(Map<KeyHintLines.Kind, KeyHintLines.Cast> casts,
                                       KeyHintLines.Kind kind, Ability root, AbilityVariant which) {
        String id = Abilities.REGISTRY.resolve(root.id(), which);
        if (id.equals(root.id())) return;
        Abilities.REGISTRY.get(id).ifPresent(a -> casts.put(kind, new KeyHintLines.Cast(a.id(), a.chiCost())));
    }

    private static KeyHintLines.Variant variant(Ability root, AbilityVariant which) {
        String id = Abilities.REGISTRY.resolve(root.id(), which);
        if (id.equals(root.id())) return null; // the family has no such variant
        Optional<Ability> variant = Abilities.REGISTRY.get(id);
        if (variant.isEmpty()) return null;
        String key = variant.get().translationKey();
        String name = I18n.exists("ability.avatarbending." + key)
                ? KeyHintLines.variantName(I18n.get("ability.avatarbending." + key)) : "";
        return new KeyHintLines.Variant(name, hint(key, false));
    }

    /** The description for an ability name, or "" when the lang key is absent (never the raw key). */
    private static String hint(String translationKey, boolean charged) {
        String key = "hint.avatarbending." + translationKey + (charged ? ".charged" : "");
        return I18n.exists(key) ? TextCase.capitalizeFirst(I18n.get(key)) : "";
    }

    private static String keyName(KeyMapping mapping) {
        return mapping.getTranslatedKeyMessage().getString();
    }
}
