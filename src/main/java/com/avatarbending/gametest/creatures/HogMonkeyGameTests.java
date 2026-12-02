package com.avatarbending.gametest.creatures;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.creatures.HogMonkeyEntity;
import com.avatarbending.gametest.AbilityGameTestSupport;
import com.avatarbending.registry.CreatureEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The hog monkey (creatures spec 3.12): it spawns, wanders, leaps while it walks, climbs and panics when hurt. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class HogMonkeyGameTests {
    private static final String BATCH = "creatures_hog_monkey";

    private HogMonkeyGameTests() {}

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void aHogMonkeySpawnsAndWandersOffItsSpot(GameTestHelper helper) {
        AbilityGameTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        HogMonkeyEntity monkey = helper.spawn(CreatureEntities.HOG_MONKEY.get(), new BlockPos(8, 1, 8));
        Vec3 start = monkey.position();
        helper.assertTrue(monkey.isAlive(), "it spawns");
        // The vanilla stroll goal only fires with chance 1/120 a tick and may pick a target a block away, so waiting
        // for luck is not a test. Assert the monkey really has its stroll goal, then re-trigger it whenever it is
        // idle until it has walked off its spot: the goal, the targets it picks and the navigation are all real.
        WaterAvoidingRandomStrollGoal stroll = monkey.goalSelector.getAvailableGoals().stream()
                .map(w -> w.getGoal())
                .filter(WaterAvoidingRandomStrollGoal.class::isInstance)
                .map(WaterAvoidingRandomStrollGoal.class::cast)
                .findFirst().orElse(null);
        helper.assertTrue(stroll != null, "it has a stroll goal");
        helper.onEachTick(() -> {
            if (monkey.getNavigation().isDone() && monkey.position().distanceTo(start) <= 2.5) stroll.trigger();
        });
        helper.succeedWhen(() -> helper.assertTrue(monkey.position().distanceTo(start) > 2.5,
                "it wanders away from where it spawned"));
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void aWalkingHogMonkeyLeapsForward(GameTestHelper helper) {
        AbilityGameTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        HogMonkeyEntity monkey = helper.spawn(CreatureEntities.HOG_MONKEY.get(), new BlockPos(2, 1, 8));
        Vec3 east = helper.absoluteVec(new Vec3(14.5, 1, 8.5));
        Vec3 west = helper.absoluteVec(new Vec3(2.5, 1, 8.5));
        helper.onEachTick(() -> {
            if (monkey.getNavigation().isDone()) {
                Vec3 to = monkey.getX() < east.x - 6 ? east : west;
                monkey.getNavigation().moveTo(to.x, to.y, to.z, 1.0);
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(monkey.leapCount() >= 1, "it bounds forward while it walks"));
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void aLeapCarriesItForwardAndUp(GameTestHelper helper) {
        AbilityGameTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        HogMonkeyEntity monkey = helper.spawnWithNoFreeWill(CreatureEntities.HOG_MONKEY.get(), new BlockPos(8, 1, 4));
        monkey.setYRot(0f);
        helper.runAfterDelay(5, () -> {
            double z0 = monkey.getZ();
            monkey.leap();
            helper.runAfterDelay(14, () -> {
                helper.assertTrue(monkey.getZ() - z0 > 1.0, "the leap carries it forward, moved " + (monkey.getZ() - z0));
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void aHurtHogMonkeyPanicsAndBolts(GameTestHelper helper) {
        AbilityGameTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        HogMonkeyEntity monkey = helper.spawn(CreatureEntities.HOG_MONKEY.get(), new BlockPos(8, 1, 8));
        helper.runAfterDelay(2, () -> {
            Vec3 start = monkey.position();
            net.minecraft.world.entity.animal.Pig attacker = helper.spawn(net.minecraft.world.entity.EntityType.PIG, new BlockPos(1, 1, 1));
            monkey.hurt(helper.getLevel().damageSources().mobAttack(attacker), 1.0f);
            helper.succeedWhen(() -> {
                helper.assertTrue(monkey.isPanicking(), "it panics once hurt");
                helper.assertTrue(monkey.position().distanceTo(start) > 3.0, "and bolts away");
            });
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void aHogMonkeyClimbsAWall(GameTestHelper helper) {
        AbilityGameTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        for (int y = 1; y <= 6; y++) for (int x = 3; x <= 12; x++) helper.setBlock(new BlockPos(x, y, 9), Blocks.OAK_LOG);
        HogMonkeyEntity monkey = helper.spawn(CreatureEntities.HOG_MONKEY.get(), new BlockPos(7, 1, 6));
        monkey.goalSelector.removeAllGoals(g -> true);
        double y0 = monkey.getY();
        Vec3 top = helper.absoluteVec(new Vec3(7.5, 8, 9.5));
        helper.onEachTick(() -> {
            if (monkey.getNavigation().isDone()) monkey.getNavigation().moveTo(top.x, top.y, top.z, 1.0);
        });
        helper.succeedWhen(() -> helper.assertTrue(monkey.getY() > y0 + 2.0, "it scales the wall, at " + (monkey.getY() - y0)));
    }
}
