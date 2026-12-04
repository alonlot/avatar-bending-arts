package com.avatarbending.config;

import com.avatarbending.core.combat.ReactionTimeline;
import com.avatarbending.core.combat.dodge.DodgeRules;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

/**
 * Server config of the fight-feel reactions (SPEC 1.3), {@code avatarbending-combat-server.toml}.
 *
 * <p>{@code downTicks}: how long a knocked-down body lies before it gets up (24-60, default 40);
 * PvP servers shorten it. {@code playerKnockdowns}: when false, players only skid on a heavy hit
 * (mobs and NPCs still fall).
 *
 * <p>Tests change both through the in-memory overrides, never through {@code .set(..)}, which
 * writes the file and can race the config watcher.
 */
public final class CombatConfig {
    public static final String FILE_NAME = "avatarbending-combat-server.toml";

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue DOWN_TICKS;
    public static final ForgeConfigSpec.BooleanValue PLAYER_KNOCKDOWNS;
    public static final ForgeConfigSpec.BooleanValue DODGES_ENABLED;
    public static final ForgeConfigSpec.IntValue AUTO_DODGE_COOLDOWN;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("reactions");
        DOWN_TICKS = b
                .comment("Ticks a knocked-down body lies on the ground before it gets up (20 ticks = 1 second).")
                .defineInRange("downTicks", ReactionTimeline.DOWN_DEFAULT, ReactionTimeline.DOWN_MIN, ReactionTimeline.DOWN_MAX);
        PLAYER_KNOCKDOWNS = b
                .comment("Whether a heavy hit knocks players down. When false players only skid; mobs still fall.")
                .define("playerKnockdowns", true);
        b.pop();
        b.push("dodges");
        DODGES_ENABLED = b
                .comment("Whether players may dodge on request (double tap). The air passive's automatic sidestep is separate.")
                .define("dodgesEnabled", true);
        AUTO_DODGE_COOLDOWN = b
                .comment("Ticks (20 = 1 second) between two automatic sidesteps of the airbender's agility passive.")
                .defineInRange("autoDodgeCooldownTicks", DodgeRules.AUTO_COOLDOWN, 40, 600);
        b.pop();
        SPEC = b.build();
    }

    private static volatile Integer downTicksOverride;
    private static volatile Boolean playerKnockdownsOverride;

    private CombatConfig() {}

    /** Called exactly once, from AvatarBending's constructor. */
    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SPEC, FILE_NAME);
    }

    /** In-memory test override of {@code downTicks}; null clears it. Returns the previous override. */
    public static Integer overrideDownTicks(Integer value) {
        Integer previous = downTicksOverride;
        downTicksOverride = value;
        return previous;
    }

    /** In-memory test override of {@code playerKnockdowns}; null clears it. Returns the previous override. */
    public static Boolean overridePlayerKnockdowns(Boolean value) {
        Boolean previous = playerKnockdownsOverride;
        playerKnockdownsOverride = value;
        return previous;
    }

    /** The override, else the configured value, else the default when no server config is loaded. */
    public static int downTicks() {
        Integer override = downTicksOverride;
        if (override != null) return ReactionTimeline.clamp(override, ReactionTimeline.DOWN_MIN, ReactionTimeline.DOWN_MAX);
        try {
            return DOWN_TICKS.get();
        } catch (IllegalStateException notLoadedYet) {
            return ReactionTimeline.DOWN_DEFAULT;
        }
    }

    public static boolean playerKnockdowns() {
        Boolean override = playerKnockdownsOverride;
        if (override != null) return override;
        try {
            return PLAYER_KNOCKDOWNS.get();
        } catch (IllegalStateException notLoadedYet) {
            return true;
        }
    }

    public static boolean dodgesEnabled() {
        try {
            return DODGES_ENABLED.get();
        } catch (IllegalStateException notLoadedYet) {
            return true;
        }
    }

    /** 40-600 ticks; {@link DodgeRules#AUTO_COOLDOWN} when no server config is loaded. */
    public static int autoDodgeCooldown() {
        try {
            return AUTO_DODGE_COOLDOWN.get();
        } catch (IllegalStateException notLoadedYet) {
            return DodgeRules.AUTO_COOLDOWN;
        }
    }
}
