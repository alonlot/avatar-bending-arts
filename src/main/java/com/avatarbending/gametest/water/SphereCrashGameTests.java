package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.CrashWaveRules;
import com.avatarbending.core.water.ShieldMath;
import com.avatarbending.entity.water.WaterWardConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/**
 * Round-2 show item 09: a second tap on the water sphere shield lets it go and a ring wave runs out along the ground to
 * 8 blocks, shoving everyone it passes outward once (the caster and allies are spared, a wall stops it); the sphere that
 * simply times out still ends the old way. Every cast goes through {@code AbilityCaster.tryCast}.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class SphereCrashGameTests {
    public static final String BATCH_CRASH = "water_crash";

    private SphereCrashGameTests() {}

    private static int strike() { return WhipAndShieldGameTests.strike("water_shield_sphere"); }

    /** Ticks from the first cast until the wave has run out: sphere strike, a dozen standing, the release strike, the run. */
    private static int allDone() { return strike() + 12 + strike() + CrashWaveRules.DURATION_TICKS + 6; }

    /** Stone floor, a small lake in the corner for the sphere's water, nothing else. */
    private static void arena(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        for (int x = 0; x < WIDTH; x++) for (int z = 0; z < DEPTH; z++) {
            for (int y = 1; y <= 5; y++) h.setBlock(x, y, z, Blocks.AIR);
        }
        pool(h, 4, 1, 5, 1);
    }

    private static Zombie dummy(GameTestHelper h, int x, int z) {
        Zombie z0 = h.spawn(EntityType.ZOMBIE, new BlockPos(x, 1, z));
        z0.setPersistenceRequired();
        z0.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 100000, 0)); // no sunburn in the open arena
        z0.goalSelector.removeAllGoals(goal -> true);
        z0.targetSelector.removeAllGoals(goal -> true);
        return z0;
    }

    private static List<WaterWardConstruct> kind(GameTestHelper h, WaterWardConstruct.Kind kind) {
        return inTest(h, WaterWardConstruct.class).stream().filter(w -> w.kind() == kind).toList();
    }

    /** Casts the sphere, lets it stand a dozen ticks, then taps again (no cooldown clearing: the release ignores it). */
    private static void sphereThenSecondTap(GameTestHelper h, ServerPlayer caster, BenderState state) {
        h.assertTrue(cast(caster, state, "water_shield_sphere", 0f), "the sphere must be accepted");
        h.startSequence().thenExecuteAfter(strike() + 12, () -> {
            h.assertTrue(kind(h, WaterWardConstruct.Kind.SPHERE).size() == 1, "the sphere stands");
            h.assertTrue(cast(caster, state, "water_shield_sphere", 0f), "the second tap must be accepted during the cooldown");
        });
    }

    // Red if the second tap makes another sphere, spends chi, or does not let the sphere go into a ring wave.
    @GameTest(template = TEMPLATE, batch = BATCH_CRASH, timeoutTicks = 200)
    public static void aSecondTapReleasesTheCrashWave(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = caster(h, 6, 1, 4, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_shield");
        h.assertTrue(cast(caster, state, "water_shield_sphere", 0f), "the sphere must be accepted");
        float chiAfterFirst = state.chi().get();
        h.startSequence().thenExecuteAfter(strike() + 12, () -> {
            h.assertTrue(kind(h, WaterWardConstruct.Kind.SPHERE).size() == 1, "the sphere stands");
            h.assertTrue(cast(caster, state, "water_shield_sphere", 0f), "the second tap is accepted while the sphere is cooling down");
            h.assertTrue(state.chi().get() >= chiAfterFirst - 1e-3f, "and costs nothing");
        }).thenExecuteAfter(strike() + 1, () -> {
            h.assertTrue(kind(h, WaterWardConstruct.Kind.SPHERE).isEmpty(), "the sphere is gone");
            List<WaterWardConstruct> waves = kind(h, WaterWardConstruct.Kind.CRASH);
            h.assertTrue(waves.size() == 1, "one ring wave runs, found " + waves.size());
        }).thenWaitUntil(() -> h.assertTrue(kind(h, WaterWardConstruct.Kind.CRASH).isEmpty(), "the wave runs out and is gone"))
                .thenSucceed();
    }

    // Red if a target 5 blocks out is not shoved outward and off its feet, or the wave does not reach it.
    @GameTest(template = TEMPLATE, batch = BATCH_CRASH, timeoutTicks = 260)
    public static void aZombieFiveBlocksOutIsPushedOutwardAndLifted(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = caster(h, 6, 1, 6, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_shield");
        Zombie zombie = dummy(h, 11, 6); // 5 blocks east of the caster
        float hp = zombie.getHealth();
        double x0 = zombie.getX(), y0 = zombie.getY();
        double[] best = {0, 0};
        h.onEachTick(() -> {
            best[0] = Math.max(best[0], zombie.getX() - x0);
            best[1] = Math.max(best[1], zombie.getY() - y0);
        });
        sphereThenSecondTap(h, caster, state);
        h.runAfterDelay(allDone(), () -> {
            h.assertTrue(zombie.getHealth() < hp, "the wave hurts a little");
            h.assertTrue(zombie.getHealth() > hp - 8f, "and only a little (modest damage)");
            h.assertTrue(best[0] > 1.5, "pushed outward (east), moved " + best[0]);
            h.assertTrue(best[1] > 0.3, "and lifted off its feet, rose " + best[1]);
            h.succeed();
        });
    }

    // Red if a wall of stone does not stop the ring (the zombie behind it is hit) or the open side is spared.
    @GameTest(template = TEMPLATE, batch = BATCH_CRASH, timeoutTicks = 260)
    public static void aZombieBehindAWallIsNotHit(GameTestHelper h) {
        arena(h);
        // a three block high stone wall across the east side, 3 blocks from the caster, wide enough to cover the zombie's sector
        for (int z = 1; z <= 11; z++) for (int y = 1; y <= 3; y++) h.setBlock(9, y, z, Blocks.STONE);
        ServerPlayer caster = caster(h, 6, 1, 6, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_shield");
        Zombie behind = dummy(h, 13, 6); // 7 blocks east, behind the wall
        Zombie open = dummy(h, 1, 6);    // 5 blocks west, in the open
        float behindHp = behind.getHealth(), openHp = open.getHealth();
        double behindX = behind.getX();
        double[] moved = {0};
        h.onEachTick(() -> moved[0] = Math.max(moved[0], Math.abs(behind.getX() - behindX)));
        sphereThenSecondTap(h, caster, state);
        h.runAfterDelay(allDone(), () -> {
            h.assertTrue(open.getHealth() < openHp, "the wave hit the target in the open");
            h.assertTrue(behind.getHealth() == behindHp, "the target behind the wall is untouched");
            h.assertTrue(moved[0] < 0.2, "and not shoved, moved " + moved[0]);
            h.succeed();
        });
    }

    // Red if the ring strikes the same target twice as it runs on past it.
    @GameTest(template = TEMPLATE, batch = BATCH_CRASH, timeoutTicks = 260)
    public static void aTargetIsHitOnlyOnce(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = caster(h, 6, 1, 6, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_shield");
        Zombie zombie = dummy(h, 10, 6);
        float hp = zombie.getHealth();
        boolean[] counted = {false};
        float[] last = {hp};
        int[] drops = {0};
        float[] lost = {0};
        h.onEachTick(() -> {
            for (WaterWardConstruct w : kind(h, WaterWardConstruct.Kind.CRASH)) counted[0] |= w.hasHit(zombie.getUUID());
            // (past the arena's edge it falls to the terrain below: that damage is the fall's, not the wave's)
            if (zombie.getX() < h.absoluteVec(new net.minecraft.world.phys.Vec3(WIDTH - 1.0, 0, 0)).x
                    && zombie.getHealth() < last[0] - 1e-4f) { drops[0]++; lost[0] += last[0] - zombie.getHealth(); }
            last[0] = zombie.getHealth();
        });
        sphereThenSecondTap(h, caster, state);
        h.runAfterDelay(allDone(), () -> {
            h.assertTrue(counted[0], "the wave counted the zombie as struck");
            h.assertTrue(drops[0] == 1, "its health dropped once, not on every tick the ring passed it: " + drops[0]);
            h.assertTrue(lost[0] <= CrashWaveRules.DAMAGE * 1.6f + 1e-3f, "damage taken once, lost " + lost[0]);
            h.assertTrue(zombie.getHealth() < hp, "and it was hit");
            h.succeed();
        });
    }

    // Red if an ally on the caster's team, or the caster, is shoved or hurt by their own wave.
    @GameTest(template = TEMPLATE, batch = BATCH_CRASH, timeoutTicks = 260)
    public static void anAllyAndTheCasterAreSpared(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = caster(h, 6, 1, 6, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_shield");
        Zombie friend = dummy(h, 10, 6);
        Zombie stranger = dummy(h, 2, 6);
        var scoreboard = h.getLevel().getScoreboard();
        String teamName = "wcr" + UUID.randomUUID().toString().substring(0, 8);
        PlayerTeam team = scoreboard.addPlayerTeam(teamName);
        scoreboard.addPlayerToTeam(caster.getScoreboardName(), team);
        scoreboard.addPlayerToTeam(friend.getScoreboardName(), team);
        float casterHp = caster.getHealth(), friendHp = friend.getHealth(), strangerHp = stranger.getHealth();
        double casterX = caster.getX(), friendX = friend.getX();
        double[] moved = {0, 0};
        h.onEachTick(() -> {
            moved[0] = Math.max(moved[0], Math.abs(friend.getX() - friendX));
            moved[1] = Math.max(moved[1], Math.abs(caster.getX() - casterX));
        });
        sphereThenSecondTap(h, caster, state);
        h.runAfterDelay(allDone(), () -> {
            try {
                h.assertTrue(stranger.getHealth() < strangerHp, "the stranger is hit");
                h.assertTrue(friend.getHealth() == friendHp && moved[0] < 0.2, "the ally is not hurt or moved, moved " + moved[0]);
                h.assertTrue(caster.getHealth() == casterHp && moved[1] < 0.2, "the caster is not hurt or moved, moved " + moved[1]);
            } finally {
                scoreboard.removePlayerTeam(team);
            }
            h.succeed();
        });
    }

    // Red if a sphere that just times out grows a crash wave, or hurts anyone standing round it.
    @GameTest(template = TEMPLATE, batch = BATCH_CRASH, timeoutTicks = 300)
    public static void theSphereThatTimesOutEndsTheOldWay(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = caster(h, 6, 1, 6, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_shield");
        Zombie zombie = dummy(h, 10, 6);
        float hp = zombie.getHealth();
        boolean[] sawWave = {false};
        h.onEachTick(() -> {
            if (!kind(h, WaterWardConstruct.Kind.CRASH).isEmpty()) sawWave[0] = true;
        });
        h.assertTrue(cast(caster, state, "water_shield_sphere", 0f), "the sphere must be accepted");
        h.runAfterDelay(strike() + ShieldMath.SPHERE_LIFE + 10, () -> {
            h.assertTrue(kind(h, WaterWardConstruct.Kind.SPHERE).isEmpty(), "the sphere has timed out");
            h.assertTrue(!sawWave[0], "no crash wave ran");
            h.assertTrue(zombie.getHealth() == hp, "nobody was hurt");
            h.succeed();
        });
    }
}
