package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.water.TangleMineEntity;
import com.avatarbending.registry.WaterBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** Water spec 5: the tangle mine floats and bursts on contact; the portable pump suppresses fire (B-14). */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterDeviceGameTests {
    private WaterDeviceGameTests() {}

    private static TangleMineEntity mineAt(GameTestHelper h, double x, double y, double z) {
        BlockPos abs = h.absolutePos(new BlockPos(0, 0, 0));
        return TangleMineEntity.place(h.getLevel(), abs.getX() + x, abs.getY() + y, abs.getZ() + z);
    }

    private static boolean anyFireInTest(GameTestHelper h) {
        for (int x = 0; x < WIDTH; x++) for (int y = 0; y < 6; y++) for (int z = 0; z < DEPTH; z++) {
            if (h.getBlockState(new BlockPos(x, y, z)).getBlock() instanceof BaseFireBlock) return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- tangle mine

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void armedTangleMineBurstsOnContactAndSnares(GameTestHelper h) {
        floor(h, Blocks.STONE);
        // glass and a hay bale right beside it: the burst must break nothing and light nothing
        h.setBlock(new BlockPos(5, 1, 4), Blocks.GLASS);
        h.setBlock(new BlockPos(3, 1, 4), Blocks.HAY_BLOCK);
        TangleMineEntity mine = mineAt(h, 4.5, 1, 4.5);
        mine.armNow();
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 1, 4));
        Zombie bystander = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 1, 6)); // 2 blocks off
        h.succeedWhen(() -> {
            h.assertTrue(mine.isRemoved(), "an armed mine must go off when something touches it");
            for (Zombie z : new Zombie[]{zombie, bystander}) {
                MobEffectInstance snare = z.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
                h.assertTrue(snare != null && snare.getAmplifier() >= TangleMineEntity.SNARE_AMPLIFIER,
                        "the seaweed net must snare everything within " + TangleMineEntity.EFFECT_RADIUS + " blocks");
                h.assertTrue(z.hasEffect(MobEffects.CONFUSION), "the skunk fish must stink");
            }
            h.assertBlockPresent(Blocks.GLASS, 5, 1, 4);
            h.assertBlockPresent(Blocks.HAY_BLOCK, 3, 1, 4);
            h.assertFalse(anyFireInTest(h), "the burst must light no fire");
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void unarmedTangleMineWaits(GameTestHelper h) {
        floor(h, Blocks.STONE);
        TangleMineEntity mine = mineAt(h, 4.5, 1, 4.5);
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 1, 4));
        h.runAtTickTime(20, () -> {
            h.assertFalse(mine.isRemoved(), "a mine must not go off before it arms (the placer steps away)");
            h.assertFalse(mine.isArmed(), "not armed after 1 s");
            h.assertFalse(zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "nothing happened yet");
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR, timeoutTicks = 120)
    public static void tangleMineFloatsOnWater(GameTestHelper h) {
        floor(h, Blocks.STONE);
        // a pool two blocks deep (water y 1..2, surface at y 3), walled in so it stays put
        for (int x = 1; x <= 9; x++) for (int z = 1; z <= 9; z++) for (int y = 1; y <= 2; y++) {
            boolean wall = x == 1 || x == 9 || z == 1 || z == 9;
            h.setBlock(new BlockPos(x, y, z), wall ? Blocks.STONE : Blocks.WATER);
        }
        TangleMineEntity mine = mineAt(h, 5.5, 1.05, 5.5);   // set at the bottom of the pool
        double surface = h.absolutePos(new BlockPos(0, 3, 0)).getY();
        h.runAtTickTime(100, () -> {
            h.assertFalse(mine.isRemoved(), "nothing touched it");
            h.assertTrue(mine.isInWater(), "the mine must ride in the water");
            double depth = surface - mine.getY();
            h.assertTrue(depth > 0.05 && depth < 0.45,
                    "the mine must float at the surface, riding about " + TangleMineEntity.FLOAT_DEPTH
                            + " deep; it is " + String.format("%.2f", depth) + " below it");
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- portable water pump

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void portablePumpPutsOutFireInItsRadiusOnly(GameTestHelper h) {
        floor(h, Blocks.STONE);
        // Neighbouring plots run in parallel; debris from their tests (here: rails flung up at the start,
        // raining into this plot ~40 ticks later) must not land in this volume. Roof it and wall its edge.
        for (int x = 0; x < WIDTH; x++) for (int z = 0; z < DEPTH; z++) {
            h.setBlock(x, 7, z, Blocks.STONE);
            if (x == 0 || z == 0 || x == WIDTH - 1 || z == DEPTH - 1) {
                for (int y = 1; y <= 6; y++) h.setBlock(x, y, z, Blocks.STONE);
            }
        }
        // Netherrack keeps fire burning forever, so only the pump can put these out.
        for (BlockPos p : new BlockPos[]{new BlockPos(3, 0, 3), new BlockPos(5, 0, 5), new BlockPos(13, 0, 10)}) {
            h.setBlock(p, Blocks.NETHERRACK);
            h.setBlock(p.above(), Blocks.FIRE);
        }
        h.setBlock(new BlockPos(2, 1, 5), Blocks.CAMPFIRE); // a block entity in range: never touched
        h.setBlock(new BlockPos(2, 1, 2), WaterBlocks.PORTABLE_WATER_PUMP.get());
        h.runAtTickTime(45, () -> {
            h.assertBlockNotPresent(Blocks.FIRE, 3, 1, 3);
            h.assertBlockNotPresent(Blocks.FIRE, 5, 1, 5);
            h.assertBlockPresent(Blocks.FIRE, 13, 1, 10); // ~13.6 blocks away: outside the radius
            h.assertBlockProperty(new BlockPos(2, 1, 5), CampfireBlock.LIT, true);
            h.assertTrue(inTest(h, ItemEntity.class).isEmpty(),
                    "putting out fire drops nothing");
            h.assertBlockPresent(WaterBlocks.PORTABLE_WATER_PUMP.get(), 2, 1, 2);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void portablePumpPutsOutBurningCreatures(GameTestHelper h) {
        floor(h, Blocks.STONE);
        Pig near = h.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(5, 1, 4));
        Pig far = h.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(14, 1, 10));
        near.setSecondsOnFire(100);
        far.setSecondsOnFire(100);
        h.setBlock(new BlockPos(2, 1, 2), WaterBlocks.PORTABLE_WATER_PUMP.get());
        h.runAtTickTime(25, () -> {
            h.assertFalse(near.isOnFire(), "a burning creature within the pump's radius must be put out");
            h.assertTrue(far.isOnFire(), "a creature outside the radius keeps burning");
            h.succeed();
        });
    }
}
