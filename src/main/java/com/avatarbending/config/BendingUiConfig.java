package com.avatarbending.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ModConfig;

/**
 * Client settings of the ability bar, in {@code config/avatarbending-ui-client.toml}. Like
 * {@code VfxConfig} it lives in a common package (the mod constructor registers it on both sides)
 * and imports no client type; the getters fall back to defaults while the config is not loaded.
 */
public final class BendingUiConfig {
    public enum BarPosition { ABOVE_HOTBAR, LEFT }
    public enum StanceMode { TOGGLE, HOLD }

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    private static final ForgeConfigSpec.ConfigValue<String> BAR_POSITION = BUILDER
            .comment("Where the bending bar is drawn: ABOVE_HOTBAR or LEFT.")
            .define("barPosition", BarPosition.ABOVE_HOTBAR.name());

    private static final ForgeConfigSpec.ConfigValue<String> STANCE_MODE = BUILDER
            .comment("Bending stance key: TOGGLE (press to switch on and off) or HOLD.")
            .define("stanceMode", StanceMode.TOGGLE.name());

    private static final ForgeConfigSpec.BooleanValue SWITCH_TOAST = BUILDER
            .comment("Show the ability name above the bar when you switch slots.")
            .define("switchToast", true);

    private static final ForgeConfigSpec.BooleanValue SWITCH_SOUND = BUILDER
            .comment("Play a soft click when you switch slots.")
            .define("switchSound", true);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private BendingUiConfig() {}

    public static void register() {
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, SPEC, "avatarbending-ui-client.toml");
    }

    public static BarPosition barPosition() {
        try {
            return BarPosition.valueOf(BAR_POSITION.get().trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalStateException | IllegalArgumentException e) {
            return BarPosition.ABOVE_HOTBAR;
        }
    }

    public static StanceMode stanceMode() {
        try {
            return StanceMode.valueOf(STANCE_MODE.get().trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalStateException | IllegalArgumentException e) {
            return StanceMode.TOGGLE;
        }
    }

    public static boolean switchToast() {
        try { return SWITCH_TOAST.get(); } catch (IllegalStateException e) { return true; }
    }

    public static boolean switchSound() {
        try { return SWITCH_SOUND.get(); } catch (IllegalStateException e) { return true; }
    }
}
