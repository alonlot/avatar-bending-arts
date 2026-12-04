package com.avatarbending.gametest.water;

import com.avatarbending.ability.Abilities;
import com.avatarbending.config.WaterConfig;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.LunarCalendar;
import com.avatarbending.core.water.LunarEclipseSchedule;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.gametest.AbilityGameTestSupport;
import com.avatarbending.server.AbilityCaster;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/**
 * Shared harness for every water GameTest (ruling R-D11). Casters are real {@link ServerPlayer}s
 * built outside {@code PlayerList#placeNewPlayer} (see {@code FireFistsGameTests}' javadoc) but
 * with a channel-less {@code Connection} wired on, exactly as {@code ScrollAndEquipGameTests}
 * does, so VFX, sounds, chat denials and effect packets queue instead of NPEing; they come from
 * {@link AbilityGameTestSupport#newNetworkedServerPlayer} so 1D's projectile containment is
 * registered for them (ruling R-T1-5). They are NOT added to the level (a player added to the
 * level outlives the test: the GameTest cleaner never kills players). Every cast goes through
 * {@link AbilityCaster#tryCast} — the exact server path {@code CUseAbilityPacket} uses (1D ruling
 * R-CAST) — so gates, cost and cooldown are real.
 *
 * <p><b>Batches (ruling R-D6).</b> Day time, weather and the bloodbending config are
 * level-global. Vanilla runs GameTest batches one after another, so each water test declares the
 * batch whose conditions it needs and sets them at its start; all tests of a batch set the same
 * values. No water test runs in the default batch, so fire tests never see these changes
 * mid-batch. Chosen days are never 1D's solar-eclipse day (day 60 of each 100, ruling R-T1-8).
 */
public final class WaterGameTestSupport {
    public static final String TEMPLATE = "empty";
    public static final String BATCH = "water";
    public static final String BATCH_ECLIPSE = "water_eclipse";
    public static final String BATCH_FULL_MOON = "water_full_moon";
    public static final String BATCH_BLOOD_OFF = "water_bloodbending_off";
    public static final String BATCH_RAIN = "water_rain";
    /** Plan 2B gear, items and culture (lane-water-gear): ordinary day, clear weather, set by each test. */
    public static final String BATCH_GEAR = "water_gear";
    /** Overflow of {@link #BATCH_GEAR} (it holds more than 40 tests): same conditions, own batch. */
    public static final String BATCH_GEAR_2 = "water_gear_2";
    /** The review fix batch's tests (its own batch: "water" is at the ~40-test batch limit). */
    public static final String BATCH_HARDENING = "water_hardening";

    public static final int WIDTH = AbilityGameTestSupport.WIDTH;
    public static final int DEPTH = AbilityGameTestSupport.DEPTH;

    private WaterGameTestSupport() {}

    // ---------------------------------------------------------------- time and weather

    public static void ordinaryDay(GameTestHelper h) { weather(h, false); h.getLevel().setDayTime(ordinaryDayTime()); }
    public static void rainyDay(GameTestHelper h) { weather(h, true); h.getLevel().setDayTime(ordinaryDayTime()); }
    public static void eclipseNight(GameTestHelper h) { weather(h, false); h.getLevel().setDayTime(eclipseTime()); }
    public static void fullMoonNight(GameTestHelper h) { weather(h, false); h.getLevel().setDayTime(fullMoonTime()); }

    /** 1D's fire eclipse day (day 60 of each 100, 1D Tasks 3-5 ruling, R-T1-8); that class is not merged yet. */
    private static boolean solarEclipseDay(long day) { return Math.floorMod(day, 100L) == 60; }

    /** Mid-morning of a day that is not a full moon, not a lunar eclipse and not a fire eclipse day. */
    public static long ordinaryDayTime() {
        int period = WaterConfig.eclipsePeriod();
        for (long day = 1; day < 10_000; day++) {
            long t = day * 24000L + 1000L;
            if (!solarEclipseDay(day) && LunarCalendar.moonPhase(t) != 0
                    && !LunarEclipseSchedule.isEclipse(t, period)) return t;
        }
        throw new IllegalStateException("no ordinary day found");
    }

    public static long eclipseTime() {
        int period = WaterConfig.eclipsePeriod();
        for (long day = 1; day < 10_000; day++) {
            long t = day * 24000L + 18000L;
            if (!solarEclipseDay(day) && LunarEclipseSchedule.isEclipse(t, period)) return t;
        }
        throw new IllegalStateException("no lunar eclipse within 10000 days");
    }

    public static long fullMoonTime() {
        int period = WaterConfig.eclipsePeriod();
        for (long day = 1; day < 10_000; day++) {
            long t = day * 24000L + 18000L;
            if (!solarEclipseDay(day) && LunarCalendar.isFullMoonNight(t)
                    && !LunarEclipseSchedule.isEclipse(t, period)) return t;
        }
        throw new IllegalStateException("no plain full moon within 10000 days");
    }

    /**
     * Sets the weather AND the current rain level: {@code Level.isRaining()} is
     * {@code getRainLevel(1) > 0.2}, and the level only ramps 0.01 per tick toward the new weather,
     * so without {@code setRainLevel} a test would see the old weather for ~20 ticks.
     */
    private static void weather(GameTestHelper h, boolean rain) {
        h.getLevel().setWeatherParameters(rain ? 0 : 24000, rain ? 24000 : 0, rain, false);
        h.getLevel().setRainLevel(rain ? 1f : 0f);
        h.getLevel().setThunderLevel(0f);
    }

    /**
     * Sets the biome of the inner box [4..11] x [0..4] x [4..7] (relative) with vanilla
     * {@code /fillbiome}. Biomes are stored per 4x4x4 cell, so the box is kept 4 blocks inside the
     * 16x6x12 test volume and cannot recolour a neighbouring test.
     */
    public static void setInnerBiome(GameTestHelper h, String biomeId) {
        BlockPos a = h.absolutePos(new BlockPos(4, 0, 4));
        BlockPos b = h.absolutePos(new BlockPos(11, 4, 7));
        MinecraftServer server = h.getLevel().getServer();
        int ok = server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withSuppressedOutput().withPermission(4),
                "fillbiome " + a.getX() + " " + a.getY() + " " + a.getZ() + " "
                        + b.getX() + " " + b.getY() + " " + b.getZ() + " " + biomeId);
        h.assertTrue(ok > 0, "setup: /fillbiome " + biomeId + " must succeed");
    }

    // ---------------------------------------------------------------- terrain

    public static void floor(GameTestHelper h, Block block) {
        // Blocks left in this slot by an earlier test (batches reuse the grid origin) must not pop items
        // when the floor under them is replaced: clear the volume to air, no drops, no updates.
        for (int x = 0; x < WIDTH; x++) for (int y = 0; y < 8; y++) for (int z = 0; z < DEPTH; z++) {
            BlockPos p = h.absolutePos(new BlockPos(x, y, z));
            if (!h.getLevel().getBlockState(p).isAir()) {
                h.getLevel().setBlock(p, Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
            }
        }
        for (int x = 0; x < WIDTH; x++) for (int z = 0; z < DEPTH; z++) h.setBlock(x, 0, z, block);
    }

    /** Water sources at y=1 over [x0..x1] x [z0..z1], ringed by stone at y=1 so nothing flows. */
    public static void pool(GameTestHelper h, int x0, int z0, int x1, int z1) {
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                boolean inside = x >= x0 && x <= x1 && z >= z0 && z <= z1;
                if (x < 0 || z < 0 || x >= WIDTH || z >= DEPTH) continue;
                h.setBlock(x, 1, z, inside ? Blocks.WATER : Blocks.STONE);
            }
        }
    }

    public static int countBlocks(GameTestHelper h, Block block, BlockPos from, BlockPos to) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(from, to)) if (h.getBlockState(p).is(block)) n++;
        return n;
    }

    // ---------------------------------------------------------------- casters

    /** A channel-less networked ServerPlayer standing at block (x, y, z) facing yaw/pitch. */
    public static ServerPlayer caster(GameTestHelper h, int x, int y, int z, float yaw, float pitch) {
        Abilities.bootstrap();
        ServerPlayer player = AbilityGameTestSupport.newNetworkedServerPlayer(h);
        Vec3 abs = h.absoluteVec(new Vec3(x + 0.5, y, z + 0.5));
        player.moveTo(abs.x, abs.y, abs.z, yaw, pitch);
        return player;
    }

    /** Like {@link #caster} but with a chosen profile name, for tests that read a player's name (Plan 2B). */
    public static ServerPlayer named(GameTestHelper h, String name, int x, int y, int z, float yaw, float pitch) {
        Abilities.bootstrap();
        var level = h.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), name));
        AbilityGameTestSupport.containProjectilesOf(h, player);
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        Vec3 abs = h.absoluteVec(new Vec3(x + 0.5, y, z + 0.5));
        player.moveTo(abs.x, abs.y, abs.z, yaw, pitch);
        return player;
    }

    /**
     * Turns the player's OWN capability into a water bender at {@code tier} with the given family
     * roots learned and returns that live state, so everything that reads
     * {@code BenderData.of(player)} sees the same state the cast uses. Follows
     * {@code AbilityGameTestSupport.freshFireState}: the tier is raised to MASTER while learning
     * (learning a family above the final tier would otherwise fail), the first family is
     * equipped, then the real tier is applied (ruling R-T1-5). A learn that does not return
     * LEARNED fails the setup.
     */
    public static BenderState water(ServerPlayer player, MasteryTier tier, String... familyNames) {
        BenderState state = BenderData.of(player).resolve()
                .orElseThrow(() -> new IllegalStateException("BenderData not attached")).state();
        state.forceElement(Element.WATER);
        state.setTier(MasteryTier.MASTER);
        for (String family : familyNames) {
            BenderState.LearnResult r = state.learn(WaterAbilityIds.id(family), Element.WATER, MasteryTier.NOVICE);
            if (r != BenderState.LearnResult.LEARNED) {
                throw new IllegalStateException("setup: could not learn " + family + ": " + r);
            }
        }
        if (familyNames.length > 0) state.equip(WaterAbilityIds.id(familyNames[0]));
        state.setTier(tier);
        return state;
    }

    /**
     * Casts {@code avatarbending:<name>} through the shared server path. The cast's family root is
     * equipped first: 1D's {@code CastRules.check} refuses {@code NOT_EQUIPPED} for any family that
     * is not the equipped one (m7), and {@code equip} returns false for an unlearned family, so a
     * "not learned" test still refuses. A test that wants to observe NOT_EQUIPPED must call
     * {@code AbilityCaster.tryCast} directly.
     */
    public static boolean cast(ServerPlayer player, BenderState state, String name, float charge) {
        Abilities.bootstrap();
        state.equip(WaterAbilityIds.id(WaterAbilityIds.familyOf(name).root()));
        return AbilityCaster.tryCast(player, state, WaterAbilityIds.id(name), charge);
    }

    /** This test's volume (WIDTH x 6 x DEPTH from the structure origin), never a neighbouring plot. */
    public static AABB testBox(GameTestHelper h) {
        BlockPos a = h.absolutePos(new BlockPos(0, 0, 0));
        BlockPos b = h.absolutePos(new BlockPos(WIDTH, 6, DEPTH));
        return new AABB(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()), b.getY(), Math.max(a.getZ(), b.getZ()));
    }

    /** Entities of {@code type} anywhere inside this test's volume. */
    public static <T extends Entity> List<T> inTest(GameTestHelper h, Class<T> type) {
        return h.getLevel().getEntitiesOfClass(type, testBox(h), e -> e.isAlive());
    }
}
