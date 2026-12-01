package com.avatarbending.config;

import com.avatarbending.AvatarBending;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Water's SERVER config, saved per world as {@value #FILE_NAME} (an explicit name, so it can never
 * collide with another plan's SERVER config — Forge throws "Config conflict detected!" on a
 * duplicate file name).
 *
 * <ul>
 *   <li>{@code bloodbending.enabled} — ruling P-7: when false Hama's scroll never generates, the
 *       scroll refuses and the ability refuses (water spec 2.3 "Config").</li>
 *   <li>{@code lunar.eclipse_period_full_moons} — deviation D8: every Nth full moon is eclipsed.</li>
 *   <li>{@code world.max_water_edits_per_cast} — master spec 5.4 per-ability block cap.</li>
 * </ul>
 */
public final class WaterConfig {
    public static final String FILE_NAME = "avatarbending-water-server.toml";

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue BLOODBENDING_ENABLED;
    public static final ForgeConfigSpec.IntValue ECLIPSE_PERIOD_FULL_MOONS;
    public static final ForgeConfigSpec.IntValue MAX_WATER_EDITS_PER_CAST;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("bloodbending");
        BLOODBENDING_ENABLED = b
                .comment("Whether bloodbending exists on this server at all. When false, Hama's",
                        "scroll never generates, an existing scroll refuses to teach, and the",
                        "ability refuses to cast.")
                .define("enabled", true);
        b.pop();
        b.push("lunar");
        ECLIPSE_PERIOD_FULL_MOONS = b
                .comment("Deviation D8: every Nth full moon, night ticks 16000-20000 are a lunar",
                        "eclipse and waterbending is lost entirely. 1 = every full moon.")
                .defineInRange("eclipse_period_full_moons", 8, 1, 64);
        b.pop();
        b.push("world");
        MAX_WATER_EDITS_PER_CAST = b
                .comment("Master spec 5.4: the most blocks one water cast may change.")
                .defineInRange("max_water_edits_per_cast", 64, 1, 4096);
        b.pop();
        SPEC = b.build();
    }

    private WaterConfig() {}

    /** Called exactly once, from AvatarBending's constructor. */
    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SPEC, FILE_NAME);
        FMLJavaModLoadingContext.get().getModEventBus().addListener(WaterConfig::onLoad);
    }

    private static void onLoad(ModConfigEvent.Loading event) {
        if (!FILE_NAME.equals(event.getConfig().getFileName())) return;
        AvatarBending.LOGGER.info("Water config loaded: bloodbending.enabled={}, "
                        + "lunar.eclipse_period_full_moons={}, world.max_water_edits_per_cast={}",
                BLOODBENDING_ENABLED.get(), ECLIPSE_PERIOD_FULL_MOONS.get(),
                MAX_WATER_EDITS_PER_CAST.get());
    }

    /**
     * In-memory test override of {@code bloodbending.enabled}; null = use the config. GameTests set it
     * instead of {@code BLOODBENDING_ENABLED.set(..)}, which writes the config file and can race the
     * file watcher's reload with other batches. Never written to disk.
     */
    private static volatile Boolean bloodbendingOverride;

    /** Sets (non-null) or clears (null) the in-memory override; returns the previous override.
     * The single override of {@code bloodbending.enabled}: tests use it instead of {@code BLOODBENDING_ENABLED.set}, because Forge's config file watcher can reload the on-disk value mid-test. */
    public static Boolean overrideBloodbendingEnabled(Boolean value) {
        Boolean previous = bloodbendingOverride;
        bloodbendingOverride = value;
        return previous;
    }

    /** The override, else the loaded value, else the default when no server config is loaded. */
    public static boolean bloodbendingEnabled() {
        Boolean override = bloodbendingOverride;
        if (override != null) return override;
        try {
            return BLOODBENDING_ENABLED.get();
        } catch (IllegalStateException notLoaded) {
            return BLOODBENDING_ENABLED.getDefault();
        }
    }

    public static int eclipsePeriod() {
        try {
            return ECLIPSE_PERIOD_FULL_MOONS.get();
        } catch (IllegalStateException notLoaded) {
            return ECLIPSE_PERIOD_FULL_MOONS.getDefault();
        }
    }

    public static int maxWaterEditsPerCast() {
        try {
            return MAX_WATER_EDITS_PER_CAST.get();
        } catch (IllegalStateException notLoaded) {
            return MAX_WATER_EDITS_PER_CAST.getDefault();
        }
    }
}
