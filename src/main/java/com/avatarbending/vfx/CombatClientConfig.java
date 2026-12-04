package com.avatarbending.vfx;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ModConfig;

/**
 * Client settings of the fight feel, {@code avatarbending-combat-client.toml}.
 *
 * <p>Lives in the common {@code vfx} package like {@link VfxConfig} (the mod constructor registers
 * it on both sides; a CLIENT spec simply never loads on a dedicated server) and so imports no
 * client type.
 *
 * <ul>
 *   <li>{@code flashStrength} 0.0-1.0 (default 1.0): scales the screen flash alpha; 0 turns off
 *       the screen flash and the white flash of a hit body (accessibility).</li>
 *   <li>{@code hitStopTicks} 0-3 (default 0): after a heavy hit the client holds the caster's and
 *       the target's animation pose that many ticks. Client only: nothing freezes on the server.</li>
 *   <li>{@code dodgeEnabled} (default true): double-tapping a direction key sends a dodge.</li>
 *   <li>{@code dodgeDoubleTapTicks} 2-12 (default 6): the window of that double tap.</li>
 * </ul>
 */
public final class CombatClientConfig {
    public static final String FILE_NAME = "avatarbending-combat-client.toml";
    public static final float FLASH_DEFAULT = 1.0f;
    public static final int HIT_STOP_MAX = 3;
    public static final int DODGE_TAP_MIN = 2;
    public static final int DODGE_TAP_MAX = 12;
    public static final int DODGE_TAP_DEFAULT = 6;

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    private static final ForgeConfigSpec.DoubleValue FLASH_STRENGTH = BUILDER
            .comment("Strength of the impact flashes: the full-screen flash on heavy hits and the white flash",
                    "of a hit body. 1.0 = full, 0.0 = off (for flashing-light sensitivity).")
            .defineInRange("flashStrength", FLASH_DEFAULT, 0.0, 1.0);

    private static final ForgeConfigSpec.IntValue HIT_STOP_TICKS = BUILDER
            .comment("Ticks the animation pose of the caster and the target is held after a heavy hit",
                    "(client only, nothing freezes on the server). 0 = off.")
            .defineInRange("hitStopTicks", 0, 0, HIT_STOP_MAX);

    private static final ForgeConfigSpec.BooleanValue DODGE_ENABLED = BUILDER
            .comment("Double-tap left, right or back (and jump, for airbenders) to dodge.")
            .define("dodgeEnabled", true);

    private static final ForgeConfigSpec.IntValue DODGE_DOUBLE_TAP_TICKS = BUILDER
            .comment("Ticks (20 = 1 second) within which the second tap of a dodge double tap must follow the first.")
            .defineInRange("dodgeDoubleTapTicks", DODGE_TAP_DEFAULT, DODGE_TAP_MIN, DODGE_TAP_MAX);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private CombatClientConfig() {}

    public static void register() {
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, SPEC, FILE_NAME);
    }

    /** 0.0-1.0; 1.0 when the config has not loaded yet. */
    public static float flashStrength() {
        try {
            return clampStrength(FLASH_STRENGTH.get().floatValue());
        } catch (IllegalStateException notLoadedYet) {
            return FLASH_DEFAULT;
        }
    }

    /** 0-3; 0 when the config has not loaded yet. */
    public static int hitStopTicks() {
        Integer forced = showcaseHitStop();
        if (forced != null) return forced;
        try {
            return clampHitStop(HIT_STOP_TICKS.get());
        } catch (IllegalStateException notLoadedYet) {
            return 0;
        }
    }

    /** The recorder's override ({@code -Davatarbending.showcase.hitStop}, set only by runShowcase), else null. */
    private static Integer showcaseHitStop() {
        String v = System.getProperty("avatarbending.showcase.hitStop");
        if (v == null || v.isBlank()) return null;
        try {
            return clampHitStop(Integer.parseInt(v.trim()));
        } catch (NumberFormatException bad) {
            return null;
        }
    }

    /** Whether the dodge double tap is on; true when the config has not loaded yet. */
    public static boolean dodgeEnabled() {
        try {
            return DODGE_ENABLED.get();
        } catch (IllegalStateException notLoadedYet) {
            return true;
        }
    }

    /** 2-12; 6 when the config has not loaded yet. */
    public static int dodgeDoubleTapTicks() {
        try {
            return clampDodgeTap(DODGE_DOUBLE_TAP_TICKS.get());
        } catch (IllegalStateException notLoadedYet) {
            return DODGE_TAP_DEFAULT;
        }
    }

    /** Whether any flash (screen or body) may be drawn. */
    public static boolean flashesOn() { return flashStrength() > 0f; }

    static float clampStrength(float v) { return Math.max(0f, Math.min(1f, v)); }

    static int clampDodgeTap(int v) { return Math.max(DODGE_TAP_MIN, Math.min(DODGE_TAP_MAX, v)); }

    static int clampHitStop(int v) { return Math.max(0, Math.min(HIT_STOP_MAX, v)); }
}
