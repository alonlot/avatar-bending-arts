package com.avatarbending.world.earth;

import com.avatarbending.core.earth.BlockCapTable;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

import java.util.List;

/**
 * Earth's server config, file {@value #FILE_NAME} (phase ruling P-11). Holds master spec 5.4's
 * {@code world_edits} toggle for earth, the Borrowed-tier duration, the per-player journal cap
 * (P-12), per-ability block caps and the spring window (P-10). Getters fall back to defaults
 * before the server config is loaded.
 */
public final class EarthConfig {
    public enum WorldEditMode { PERMANENT, REVERTING, CONSTRUCTS_ONLY }

    public static final String FILE_NAME = "avatarbending-earth-server.toml";
    public static final int DEFAULT_BORROWED_DURATION_TICKS = 1200;
    public static final int DEFAULT_JOURNAL_CAP_PER_PLAYER = 4096;
    /** Upper bound: each entry holds two BlockStates and maybe NBT, in memory and in the saved file. */
    public static final int MAX_JOURNAL_CAP_PER_PLAYER = 65_536;
    public static final int DEFAULT_SPRING_DAYS = 8;
    public static final int DEFAULT_YEAR_DAYS = 32;

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.EnumValue<WorldEditMode> WORLD_EDITS = BUILDER
            .comment("PERMANENT (default): earthbending reshapes terrain for good. REVERTING: the Borrowed tier,"
                    + " edits are restored after borrowedDurationTicks, on chunk unload, dimension unload or"
                    + " server stop. CONSTRUCTS_ONLY: earth abilities never write blocks.")
            .defineEnum("world_edits", WorldEditMode.PERMANENT);

    public static final ForgeConfigSpec.IntValue BORROWED_DURATION_TICKS = BUILDER
            .comment("REVERTING mode only: ticks before a borrowed block is put back.")
            .defineInRange("borrowedDurationTicks", DEFAULT_BORROWED_DURATION_TICKS, 20, 72000);

    public static final ForgeConfigSpec.IntValue JOURNAL_CAP_PER_PLAYER = BUILDER
            .comment("Journal entries kept per player. PERMANENT: oldest entries beyond this are forgotten"
                    + " (limits /bending earth undo depth). REVERTING: at this many live entries abilities"
                    + " degrade to construct-only (0: always construct-only).")
            // Minimum 0, not 16: Forge's config watcher reloads this file on another thread after every
            // set() and "corrects" an out-of-range value to the default, so a smaller legal value is the
            // only way a small cap set at runtime (the journal-cap GameTests) is not silently undone.
            .defineInRange("journalCapPerPlayer", DEFAULT_JOURNAL_CAP_PER_PLAYER, 0, MAX_JOURNAL_CAP_PER_PLAYER);

    public static final ForgeConfigSpec.IntValue SPRING_DAYS = BUILDER
            .comment("Spring = the first springDays of every yearDays in-game days (earthbenders gain power).")
            .defineInRange("springDays", DEFAULT_SPRING_DAYS, 0, 1000);

    public static final ForgeConfigSpec.IntValue YEAR_DAYS = BUILDER
            .comment("Length of the in-game year in days, for the spring window.")
            .defineInRange("yearDays", DEFAULT_YEAR_DAYS, 1, 1000);

    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> ABILITY_BLOCK_CAPS = BUILDER
            .comment("Per-ability displaced-block caps, entries \"<ability>=<cap>\", e.g. \"earth_wall=64\"."
                    + " 0 means that ability is always construct-only. Unlisted abilities use their own default.")
            .defineList("abilityBlockCaps", List.of(), BlockCapTable::isValidEntry);

    public static final ForgeConfigSpec.BooleanValue LAVABENDING_WRITES_REAL_LAVA = BUILDER
            .comment("Lavabending (ruling L-1): when true the lava moat's cells hold real lava source blocks"
                    + " while it lasts (journalled; the moat always ends as stone). Default false: the moat"
                    + " is a molten construct over dug-out cells.")
            .define("lavabending.writesRealLava", false);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private EarthConfig() {}

    /** Called once from the AvatarBending constructor. */
    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SPEC, FILE_NAME);
    }

    /*
     * GameTest overrides. Writing a ForgeConfigSpec value saves the file, and Forge's file watcher then
     * reloads it on another thread, so a test that set() a value could see it replaced mid-test (the
     * flake behind lane ruling L-E4). Tests set these instead; they never touch the file. Server thread
     * only; null = use the config.
     */
    private static WorldEditMode worldEditsOverride;
    private static Integer journalCapOverride;
    private static Boolean writesRealLavaOverride;
    private static Integer moatLifeOverride;

    /** Test seam: overrides {@link #worldEdits()} until reset with null. */
    public static void overrideWorldEdits(WorldEditMode mode) { worldEditsOverride = mode; }

    /** Test seam: overrides {@link #journalCapPerPlayer()} until reset with null. */
    public static void overrideJournalCap(Integer cap) { journalCapOverride = cap; }

    /** Test seam: overrides {@link #writesRealLava()} until reset with null. */
    public static void overrideWritesRealLava(Boolean value) { writesRealLavaOverride = value; }

    /** Test seam: overrides the lava moat's lifetime in ticks until reset with null. */
    public static void overrideMoatLife(Integer ticks) { moatLifeOverride = ticks; }

    /** Lavabending ruling L-1: the moat holds real lava source blocks. */
    public static boolean writesRealLava() {
        Boolean o = writesRealLavaOverride;
        return o != null ? o : read(LAVABENDING_WRITES_REAL_LAVA, false);
    }

    /** The lava moat's lifetime: {@code defaultTicks} unless a test shortened it. */
    public static int moatLifeTicks(int defaultTicks) {
        Integer o = moatLifeOverride;
        return o != null ? o : defaultTicks;
    }

    public static WorldEditMode worldEdits() {
        WorldEditMode o = worldEditsOverride;
        return o != null ? o : read(WORLD_EDITS, WorldEditMode.PERMANENT);
    }
    public static int borrowedDurationTicks() { return read(BORROWED_DURATION_TICKS, DEFAULT_BORROWED_DURATION_TICKS); }
    public static int journalCapPerPlayer() {
        Integer o = journalCapOverride;
        return o != null ? o : read(JOURNAL_CAP_PER_PLAYER, DEFAULT_JOURNAL_CAP_PER_PLAYER);
    }
    public static int springDays() { return read(SPRING_DAYS, DEFAULT_SPRING_DAYS); }
    public static int yearDays() { return read(YEAR_DAYS, DEFAULT_YEAR_DAYS); }

    public static int capFor(String abilityPath, int dflt) {
        List<? extends String> entries = read(ABILITY_BLOCK_CAPS, List.of());
        return BlockCapTable.parse(entries).capFor(abilityPath, dflt);
    }

    private static <T> T read(ForgeConfigSpec.ConfigValue<T> value, T fallback) {
        try {
            T v = value.get();
            return v == null ? fallback : v;
        } catch (IllegalStateException | NullPointerException notLoadedYet) {
            return fallback;
        }
    }
}
