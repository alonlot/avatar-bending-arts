package com.avatarbending.vfx;

import com.avatarbending.primitive.VfxQuality;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.config.ModConfig;

/**
 * Client-side quality setting, persisted to `config/avatarbending-client.toml`. Also owns the
 * Iris/Oculus detection so no other class needs to touch those mod IDs.
 *
 * <p>Plan 1D task F3 amendment I: lives in the common {@code com.avatarbending.vfx} package, not
 * under {@code client}, because the common mod constructor calls {@link #register()} on both
 * sides. It must never import a client type ({@code ClientBoundaryTest} scans this package); a
 * CLIENT config spec is registered on a dedicated server too and simply never loads there.
 *
 * <p>Detection is by mod id only ({@code ModList.get().isLoaded(...)}), never by referencing Iris
 * or Oculus classes directly - neither is a compile or runtime dependency of this mod.
 */
public final class VfxConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    private static final ForgeConfigSpec.ConfigValue<String> QUALITY = BUILDER
            .comment("VFX quality: low, medium, high, ultra. Controls particle counts, ribbon",
                      "segment counts and whether the bloom/heat-haze post-chain runs.")
            .define("quality", VfxQuality.MEDIUM.getSerializedName());

    private static final ForgeConfigSpec.BooleanValue SHOW_ABILITY_HINTS = BUILDER
            .comment("Show the key-hint panel (bottom-right) listing what tapping, holding and the",
                      "variant key combos do for the equipped ability.")
            .define("showAbilityHints", true);

    private static final ForgeConfigSpec.BooleanValue SHOW_CHI_BAR = BUILDER
            .comment("Show the chi bar above the hunger/armor row (benders only).")
            .define("showChiBar", true);

    private static final ForgeConfigSpec.BooleanValue CAMERA_SHAKE = BUILDER
            .comment("Shake the camera on heavy casts and impacts near you (never for far casts or",
                      "while spectating).")
            .define("cameraShake", true);

    private static final ForgeConfigSpec.BooleanValue DECALS = BUILDER
            .comment("Leave marks (scorch, frost) on blocks that bending hits. They fade on their own.")
            .define("decals", true);

    private static final ForgeConfigSpec.BooleanValue DYNAMIC_LIGHTS = BUILDER
            .comment("Let fire and lightning effects light up their surroundings (client-side light blocks",
                      "near the effect while it lasts; off at Low quality).")
            .define("dynamicLights", true);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private VfxConfig() {}

    public static void register() {
        net.minecraftforge.fml.ModLoadingContext.get()
                .registerConfig(ModConfig.Type.CLIENT, SPEC);
    }

    /** The configured tier. Falls back to MEDIUM if the config has not loaded yet (e.g. in tests
     *  that construct client classes directly, or extremely early client bootstrap). */
    public static VfxQuality get() {
        try {
            return VfxQuality.byName(QUALITY.get());
        } catch (IllegalStateException notLoadedYet) {
            return VfxQuality.MEDIUM;
        }
    }

    /** Whether the key-hint panel is drawn. True when the config has not loaded yet. */
    public static boolean showAbilityHints() {
        try {
            return SHOW_ABILITY_HINTS.get();
        } catch (IllegalStateException notLoadedYet) {
            return true;
        }
    }

    /** Whether the chi bar is drawn. True when the config has not loaded yet. */
    public static boolean showChiBar() {
        try {
            return SHOW_CHI_BAR.get();
        } catch (IllegalStateException notLoadedYet) {
            return true;
        }
    }

    /** Whether camera shake is on. True when the config has not loaded yet. */
    public static boolean cameraShake() {
        try {
            return CAMERA_SHAKE.get();
        } catch (IllegalStateException notLoadedYet) {
            return true;
        }
    }

    /** Whether effects place client-side dynamic lights. True when the config has not loaded yet. */
    public static boolean dynamicLights() {
        try {
            return DYNAMIC_LIGHTS.get();
        } catch (IllegalStateException notLoadedYet) {
            return true;
        }
    }

    /** Whether impact decals are drawn. True when the config has not loaded yet. */
    public static boolean decals() {
        try {
            return DECALS.get();
        } catch (IllegalStateException notLoadedYet) {
            return true;
        }
    }

    /** Whether the bloom/glow chain may run: the tier has bloom levels and no shaderpack loader is present. */
    public static boolean glowShouldRun() {
        return get().bloomLevels() > 0 && !isShaderModPresent();
    }

    /** True if a shaderpack loader is present. The post-chain must stand down when this is true,
     *  so shaderpack users are not broken (master spec section 6 and the risk table). */
    public static boolean isShaderModPresent() {
        return ModList.get().isLoaded("oculus") || ModList.get().isLoaded("iris");
    }

    /** The effective decision the post-chain task consults: quality tier allows it AND no
     *  shaderpack loader is present. */
    public static boolean postChainShouldRun() {
        return get().postChainEnabled() && !isShaderModPresent();
    }
}
