package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.WaterSources;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.BigWaterRules;
import com.avatarbending.core.water.IceMeltData;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import com.avatarbending.entity.water.WaterWardConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/**
 * Round-2 show items 02 and 13: next to a LARGE water source (20+ source blocks) the charged water bullet is a
 * foam-crested ground wave that climbs steps and sweeps targets off their feet, and the water shield raises a toppling
 * 6 x 5 curtain that crashes forward onto a 5 x 6 area. Every cast goes through {@code AbilityCaster.tryCast}. Each test owns
 * its cell: terrain above is cleared and roofed (no stray water, no sunburn, nothing falls), and the stage's own lake is the
 * only large source in reach.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class BigWaterGameTests {
    public static final String BATCH_BIG_WATER = "water_big_source";

    private BigWaterGameTests() {}

    @AfterBatch(batch = BATCH_BIG_WATER)
    public static void afterBatch(ServerLevel level) {
        level.setDayTime(ordinaryDayTime());
        level.setWeatherParameters(6000, 0, false, false);
        level.setRainLevel(0f);
        level.setThunderLevel(0f);
        IceMeltData.get(level).clear();
    }

    /** The cell as a closed box: stone floor and roof, air between, so terrain cannot add water or hurt anything. */
    private static void closeCell(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        for (int x = 0; x < WIDTH; x++) for (int z = 0; z < DEPTH; z++) {
            for (int y = 1; y <= 5; y++) h.setBlock(x, y, z, Blocks.AIR);
            h.setBlock(x, 6, z, Blocks.STONE);
        }
    }

    /** A 6 x 5 lake (30 sources) beside the lane, ringed by stone; all of it within the 8 block reach of a bender at x = 2. */
    private static void lake(GameTestHelper h) {
        pool(h, 5, 1, 10, 5);
    }

    /** Zombie that keeps physics (a shove moves it) but cannot wander or fight back. */
    private static Zombie dummy(GameTestHelper h, int x, int y, int z) {
        Zombie z0 = h.spawn(EntityType.ZOMBIE, new BlockPos(x, y, z));
        z0.setPersistenceRequired();
        z0.goalSelector.removeAllGoals(goal -> true);
        z0.targetSelector.removeAllGoals(goal -> true);
        return z0;
    }

    private static int strike(String name) { return WhipAndShieldGameTests.strike(name); }

    // ---------------------------------------------------------------- the large-source gate

    // Red if the large-source count stops seeing a lake, or starts seeing the recorder's 12 block pool as one.
    @GameTest(template = TEMPLATE, batch = BATCH_BIG_WATER)
    public static void aLakeIsALargeSourceAndTheStagedPoolIsNot(GameTestHelper h) {
        closeCell(h);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        pool(h, 6, 1, 8, 4); // 3 x 4 = 12 sources: the recorder's standard pool
        h.assertFalse(WaterSources.isLargeSource(h.getLevel(), caster.blockPosition()), "12 sources are an ordinary source");
        pool(h, 6, 1, 13, 4); // 8 x 4 = 32
        h.assertTrue(WaterSources.isLargeSource(h.getLevel(), caster.blockPosition()), "32 sources are a lake");
        h.succeed();
    }

    // Red if an ordinary pool turns the charged blast into the ground wave (the torrent must stay everywhere else).
    @GameTest(template = TEMPLATE, batch = BATCH_BIG_WATER)
    public static void ordinaryPoolKeepsTheTorrentBlast(GameTestHelper h) {
        closeCell(h);
        pool(h, 9, 1, 11, 4);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_bullet");
        h.assertTrue(cast(caster, state, "water_bullet", 1f), "a full hold must be accepted");
        h.startSequence().thenExecuteAfter(strike("water_bullet"), () -> {
            List<WaterProjectileConstruct> shots = inTest(h, WaterProjectileConstruct.class);
            h.assertTrue(shots.size() == 1 && shots.get(0).kind() == WaterProjectileConstruct.Kind.BLAST,
                    "next to a 12 block pool the charged shot is still the torrent blast");
        }).thenSucceed();
    }

    // ---------------------------------------------------------------- the ground wave (item 02)

    // Red if the big-source blast is not a ground wave, does not climb the stairs, or does not sweep the target off its feet.
    @GameTest(template = TEMPLATE, batch = BATCH_BIG_WATER, timeoutTicks = 160)
    public static void bigSourceBlastIsAGroundWaveThatClimbsStairsAndSweepsTheTarget(GameTestHelper h) {
        closeCell(h);
        lake(h);
        // Stairs up the lane: one block at z=5, two from z=6 on (the wave rises a step per block of run).
        for (int x = 0; x <= 3; x++) {
            h.setBlock(x, 1, 5, Blocks.STONE);
            for (int z = 6; z < DEPTH; z++) {
                h.setBlock(x, 1, z, Blocks.STONE);
                h.setBlock(x, 2, z, Blocks.STONE);
            }
        }
        com.avatarbending.gametest.AbilityGameTestSupport.whenPlotHeld(h, () -> {
            ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
            BenderState state = water(caster, MasteryTier.NOVICE, "water_bullet");
            Zombie target = dummy(h, 2, 3, 9);
            float hp = target.getHealth();
            double z0 = target.getZ();
            double[] furthest = {z0};
            double[] top = {0};
            double[] width = {0};
            h.onEachTick(() -> {
                furthest[0] = Math.max(furthest[0], target.getZ());
                for (WaterProjectileConstruct p : inTest(h, WaterProjectileConstruct.class)) {
                    top[0] = Math.max(top[0], h.relativeVec(p.position()).y);
                }
            });
            h.assertTrue(cast(caster, state, "water_bullet", 1f), "a full hold must be accepted");
            h.startSequence().thenExecuteAfter(strike("water_bullet"), () -> {
                List<WaterProjectileConstruct> shots = inTest(h, WaterProjectileConstruct.class);
                h.assertTrue(shots.size() == 1, "one projectile");
                WaterProjectileConstruct wave = shots.get(0);
                h.assertTrue(wave.kind() == WaterProjectileConstruct.Kind.GROUND_WAVE,
                        "next to a lake the charged shot is the ground wave, was " + wave.kind());
                width[0] = BigWaterRules.waveWidth(wave.size());
                h.assertTrue(width[0] >= 2.3 && width[0] <= 2.7, "about 2.5 blocks wide, was " + width[0]);
                Vec3 v = wave.velocity();
                h.assertTrue(Math.abs(v.length() * 20 - 6.0) < 0.5, "about 6 blocks a second, was " + v.length() * 20);
            }).thenWaitUntil(() -> {
                h.assertTrue(top[0] >= 2.8, "the wave climbs the steps to the upper level (max y " + top[0] + ")");
                h.assertTrue(target.getHealth() < hp, "the wave hits the target on the stairs");
                h.assertTrue(furthest[0] - z0 > 0.5, "and shoves it ahead, " + (furthest[0] - z0));
            }).thenSucceed();
        });
    }

    // Red if the wave runs through a wall higher than a step instead of breaking on it.
    @GameTest(template = TEMPLATE, batch = BATCH_BIG_WATER, timeoutTicks = 160)
    public static void groundWaveBreaksOnAWall(GameTestHelper h) {
        closeCell(h);
        lake(h);
        for (int x = 0; x < WIDTH; x++) for (int y = 1; y <= 3; y++) h.setBlock(x, y, 7, Blocks.STONE);
        com.avatarbending.gametest.AbilityGameTestSupport.whenPlotHeld(h, () -> {
            ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
            BenderState state = water(caster, MasteryTier.NOVICE, "water_bullet");
            Zombie behind = dummy(h, 2, 1, 9);
            float hp = behind.getHealth();
            double[] reach = {0};
            h.onEachTick(() -> {
                for (WaterProjectileConstruct p : inTest(h, WaterProjectileConstruct.class)) {
                    reach[0] = Math.max(reach[0], h.relativeVec(p.position()).z);
                }
            });
            h.assertTrue(cast(caster, state, "water_bullet", 1f), "a full hold must be accepted");
            h.startSequence().thenExecuteAfter(strike("water_bullet") + 3, () -> { }).thenWaitUntil(() -> {
                h.assertTrue(inTest(h, WaterProjectileConstruct.class).isEmpty(), "the wave has broken on the wall");
                h.assertTrue(reach[0] < 7.2, "it never passed the wall, reached z " + reach[0]);
                h.assertTrue(behind.getHealth() == hp, "the target behind the wall is untouched");
            }).thenSucceed();
        });
    }

    // ---------------------------------------------------------------- the curtain (item 13)

    // Red if the shield next to a lake still makes the small disc, or the wall is the wrong size / place.
    @GameTest(template = TEMPLATE, batch = BATCH_BIG_WATER)
    public static void shieldNextToALakeRaisesASixBlockCurtainAhead(GameTestHelper h) {
        closeCell(h);
        lake(h);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_shield");
        h.assertTrue(cast(caster, state, "water_shield", 1f), "the shield must be accepted");
        h.startSequence().thenExecuteAfter(strike("water_shield"), () -> {
            List<WaterWardConstruct> wards = inTest(h, WaterWardConstruct.class);
            h.assertTrue(wards.size() == 1, "one ward");
            WaterWardConstruct wall = wards.get(0);
            h.assertTrue(wall.kind() == WaterWardConstruct.Kind.CURTAIN, "next to a lake the shield is the curtain, was " + wall.kind());
            h.assertTrue(wall.isStanding(), "it stands first");
            Vec3 rel = h.relativeVec(wall.position());
            h.assertTrue(Math.abs(rel.z - (h.relativeVec(caster.position()).z + BigWaterRules.CURTAIN_DISTANCE)) < 0.6,
                    "it stands 4 blocks ahead, at z " + rel.z);
            h.assertTrue(wall.facing().z > 0.9, "facing the way the bender faces");
            h.assertTrue(BigWaterRules.CURTAIN_HEIGHT == 6f && BigWaterRules.CURTAIN_WIDTH == 5f, "6 tall, 5 wide");
        }).thenSucceed();
    }

    // Red if a second cast does not topple the wall, or the crash misses the 5 x 6 area, or hits outside it.
    @GameTest(template = TEMPLATE, batch = BATCH_BIG_WATER, timeoutTicks = 200)
    public static void secondCastTopplesTheCurtainOntoTargetsInFront(GameTestHelper h) {
        closeCell(h);
        lake(h);
        com.avatarbending.gametest.AbilityGameTestSupport.whenPlotHeld(h, () -> {
            ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
            BenderState state = water(caster, MasteryTier.NOVICE, "water_shield");
            // The wall stands at z = 1.5 + 4 = 5.5, x = 2.5. The crash covers z 5.5..11.5 and x 0..5.
            Zombie centre = dummy(h, 2, 1, 8);
            Zombie edge = dummy(h, 4, 1, 7);
            Zombie outside = dummy(h, 13, 1, 8); // 10 blocks to the side: out of the 5 wide zone
            float centreHp = centre.getHealth(), edgeHp = edge.getHealth(), outsideHp = outside.getHealth();
            double cz = centre.getZ();
            double[] furthest = {cz};
            h.onEachTick(() -> furthest[0] = Math.max(furthest[0], centre.getZ()));
            h.assertTrue(cast(caster, state, "water_shield", 1f), "the shield must be accepted");
            WaterWardConstruct[] wall = new WaterWardConstruct[1];
            h.startSequence().thenExecuteAfter(strike("water_shield") + 2, () -> {
                List<WaterWardConstruct> wards = inTest(h, WaterWardConstruct.class);
                h.assertTrue(wards.size() == 1 && wards.get(0).isStanding(), "a standing curtain");
                wall[0] = wards.get(0);
            }).thenExecuteAfter(24, () -> {
                // a test player's cooldowns never tick: clear it, as if the shield's own cooldown had run out
                state.cooldowns().clear();
                // the second tap topples the wall at once
                h.assertTrue(cast(caster, state, "water_shield", 0f), "the second cast must be accepted");
            }).thenExecuteAfter(strike("water_shield") + 1, () -> {
                h.assertTrue(!wall[0].isStanding(), "the second cast topples the curtain on its strike beat");
            }).thenWaitUntil(() -> {
                h.assertTrue(centre.getHealth() < centreHp, "the crash hits the target in front of the wall");
                h.assertTrue(edge.getHealth() < edgeHp, "and the one at the edge of the 5 wide zone");
                h.assertTrue(furthest[0] - cz > 0.5, "knocking it back, " + (furthest[0] - cz));
                h.assertTrue(outside.getHealth() == outsideHp, "a target outside the 5 x 6 area is untouched");
                h.assertTrue(inTest(h, WaterProjectileConstruct.class).stream()
                                .anyMatch(p -> p.kind() == WaterProjectileConstruct.Kind.GROUND_WAVE) || wall[0].isRemoved()
                                || wall[0].toppleTicks() >= BigWaterRules.TOPPLE_TICKS,
                        "the water runs on as a flood");
            }).thenSucceed();
        });
    }

    // Red if an untouched curtain stands forever instead of falling by itself inside the 3 second window.
    @GameTest(template = TEMPLATE, batch = BATCH_BIG_WATER, timeoutTicks = 200)
    public static void anUntouchedCurtainTopplesByItself(GameTestHelper h) {
        closeCell(h);
        lake(h);
        com.avatarbending.gametest.AbilityGameTestSupport.whenPlotHeld(h, () -> {
            ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
            BenderState state = water(caster, MasteryTier.NOVICE, "water_shield");
            Zombie target = dummy(h, 2, 1, 8);
            float hp = target.getHealth();
            h.assertTrue(cast(caster, state, "water_shield", 1f), "the shield must be accepted");
            h.startSequence().thenExecuteAfter(strike("water_shield") + BigWaterRules.RISE_TICKS, () -> {
                h.assertTrue(target.getHealth() == hp, "while it stands it hurts nobody");
            }).thenWaitUntil(() -> {
                h.assertTrue(target.getHealth() < hp, "after about 2.5 s it falls on its own and crashes");
            }).thenSucceed();
        });
    }

    // Red if the standing wall lets other people's projectiles through (it is the water shield, after all).
    @GameTest(template = TEMPLATE, batch = BATCH_BIG_WATER)
    public static void aStandingCurtainSwallowsAnArrow(GameTestHelper h) {
        closeCell(h);
        lake(h);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_shield");
        h.assertTrue(cast(caster, state, "water_shield", 1f), "the shield must be accepted");
        Arrow[] arrow = new Arrow[1];
        h.startSequence().thenExecuteAfter(strike("water_shield") + BigWaterRules.RISE_TICKS + 2, () -> {
            // from beyond the wall (z 5.5) toward the bender, through the wall's face
            arrow[0] = WhipAndShieldGameTests.arrow(h, 2.5, 2.5, 9.5, new Vec3(0, 0, -0.9));
        }).thenWaitUntil(() -> h.assertTrue(arrow[0].isRemoved(), "the curtain swallows the arrow"))
                .thenSucceed();
    }
}
