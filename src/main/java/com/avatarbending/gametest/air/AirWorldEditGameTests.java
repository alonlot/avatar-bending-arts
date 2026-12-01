package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.primitive.AirWorldEdit;
import com.avatarbending.primitive.BlockEditBudget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.function.Consumer;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.AbilityGameTestSupport.newDetachedServerPlayer;

/**
 * Plan 4B Task 3: air's world edits through FireWorldEdit's vetoable routine (master spec 5.4,
 * R-WORLD). Every edit runs synchronously inside the test body, so the veto listeners and the
 * mobGriefing flip are registered/restored before any other test of the batch ticks.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirWorldEditGameTests {
    private static final String BATCH = "AirWorldEditGameTests";

    private AirWorldEditGameTests() {}

    // Only this plot's own footprint: an item another test's plot drops 10 blocks away is not this test's drop.
    private static boolean noItemsNear(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(h.absolutePos(new BlockPos(0, 1, 0)), h.absolutePos(new BlockPos(16, 6, 6))).inflate(1.0)).isEmpty();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void airPutsOutFireCandlesAndCampfires(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.FIRE);
        helper.setBlock(new BlockPos(4, 1, 2), Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        helper.setBlock(new BlockPos(6, 1, 2), Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        BlockEditBudget budget = new BlockEditBudget(8);
        boolean fire = AirWorldEdit.extinguish(level, actor, helper.absolutePos(new BlockPos(2, 1, 2)), Direction.UP, budget);
        boolean candle = AirWorldEdit.extinguish(level, actor, helper.absolutePos(new BlockPos(4, 1, 2)), Direction.UP, budget);
        boolean camp = AirWorldEdit.extinguish(level, actor, helper.absolutePos(new BlockPos(6, 1, 2)), Direction.UP, budget);
        helper.assertTrue(fire && candle && camp, "all three must be put out");
        helper.assertTrue(helper.getBlockState(new BlockPos(2, 1, 2)).isAir(), "the fire must be gone");
        helper.assertFalse(helper.getBlockState(new BlockPos(4, 1, 2)).getValue(BlockStateProperties.LIT), "candle blown out");
        helper.assertTrue(helper.getBlockState(new BlockPos(6, 1, 2)).is(Blocks.CAMPFIRE), "the campfire stays a campfire");
        helper.assertFalse(helper.getBlockState(new BlockPos(6, 1, 2)).getValue(BlockStateProperties.LIT), "campfire dowsed");
        helper.assertTrue(helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(6, 1, 2))) != null,
                "a LIT-only change keeps the campfire's block entity (R-CAMPFIRE)");
        helper.assertTrue(noItemsNear(helper), "nothing drops");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void airScattersSnowLayersOneAtATimeButNotSnowBlocks(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 3));
        helper.setBlock(new BlockPos(4, 1, 2), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1));
        helper.setBlock(new BlockPos(6, 1, 2), Blocks.SNOW_BLOCK);
        BlockEditBudget budget = new BlockEditBudget(8);
        AirWorldEdit.scatterSnow(level, actor, helper.absolutePos(new BlockPos(2, 1, 2)), Direction.UP, budget);
        AirWorldEdit.scatterSnow(level, actor, helper.absolutePos(new BlockPos(4, 1, 2)), Direction.UP, budget);
        boolean block = AirWorldEdit.scatterSnow(level, actor, helper.absolutePos(new BlockPos(6, 1, 2)), Direction.UP, budget);
        helper.assertTrue(helper.getBlockState(new BlockPos(2, 1, 2)).getValue(SnowLayerBlock.LAYERS) == 2, "3 layers become 2");
        helper.assertTrue(helper.getBlockState(new BlockPos(4, 1, 2)).isAir(), "the last layer blows away");
        helper.assertFalse(block, "R-WORLD: snow LAYERS only - a snow block is not scattered");
        helper.assertTrue(helper.getBlockState(new BlockPos(6, 1, 2)).is(Blocks.SNOW_BLOCK), "the snow block stands");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(helper.absolutePos(new BlockPos(1, 1, 1)), helper.absolutePos(new BlockPos(8, 3, 4))).inflate(1.0),
                i -> i.getItem().is(net.minecraft.world.item.Items.SNOWBALL)).isEmpty(), "no snowballs drop");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void airShearsPlantsButNotCrops(GameTestHelper helper) {
        buildFloor(helper, Blocks.GRASS_BLOCK);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
        helper.setBlock(new BlockPos(2, 2, 2), Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
        helper.setBlock(new BlockPos(4, 1, 2), Blocks.POPPY);
        helper.setBlock(new BlockPos(6, 1, 2), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        helper.setBlock(new BlockPos(8, 0, 2), Blocks.FARMLAND);
        helper.setBlock(new BlockPos(8, 1, 2), Blocks.WHEAT);
        BlockEditBudget budget = new BlockEditBudget(8);
        AirWorldEdit.shear(level, actor, helper.absolutePos(new BlockPos(2, 1, 2)), Direction.UP, budget);
        AirWorldEdit.shear(level, actor, helper.absolutePos(new BlockPos(4, 1, 2)), Direction.UP, budget);
        AirWorldEdit.shear(level, actor, helper.absolutePos(new BlockPos(6, 1, 2)), Direction.UP, budget);
        boolean crop = AirWorldEdit.shear(level, actor, helper.absolutePos(new BlockPos(8, 1, 2)), Direction.UP, budget);
        helper.assertTrue(helper.getBlockState(new BlockPos(2, 1, 2)).isAir() && helper.getBlockState(new BlockPos(2, 2, 2)).isAir(),
                "both halves of tall grass go together");
        helper.assertTrue(helper.getBlockState(new BlockPos(4, 1, 2)).isAir(), "the flower is shorn");
        helper.assertTrue(helper.getBlockState(new BlockPos(6, 1, 2)).isAir(), "the leaves are shorn");
        helper.assertFalse(crop, "master spec 5.4 lists leaves, grass and flowers - not crops");
        helper.assertTrue(helper.getBlockState(new BlockPos(8, 1, 2)).is(Blocks.WHEAT), "the wheat stands");
        helper.assertTrue(noItemsNear(helper), "nothing drops");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void airCutsOnlyTheWhitelistAndNeverStorage(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.OAK_LOG);
        helper.setBlock(new BlockPos(4, 1, 2), Blocks.IRON_BLOCK);
        helper.setBlock(new BlockPos(6, 1, 2), Blocks.OBSIDIAN);
        helper.setBlock(new BlockPos(8, 1, 2), Blocks.CHEST);
        BlockEditBudget budget = new BlockEditBudget(8);
        boolean log = AirWorldEdit.cut(level, actor, helper.absolutePos(new BlockPos(2, 1, 2)), Direction.NORTH, budget);
        boolean iron = AirWorldEdit.cut(level, actor, helper.absolutePos(new BlockPos(4, 1, 2)), Direction.NORTH, budget);
        boolean obsidian = AirWorldEdit.cut(level, actor, helper.absolutePos(new BlockPos(6, 1, 2)), Direction.NORTH, budget);
        boolean chest = AirWorldEdit.cut(level, actor, helper.absolutePos(new BlockPos(8, 1, 2)), Direction.NORTH, budget);
        helper.assertTrue(log && helper.getBlockState(new BlockPos(2, 1, 2)).isAir(), "timber is cut (spec: cuts stone or timber)");
        helper.assertFalse(iron, "metal is not air_cuttable");
        helper.assertFalse(obsidian, "obsidian is unbendable");
        helper.assertFalse(chest, "a block entity is never touched");
        helper.assertTrue(helper.getBlockState(new BlockPos(8, 1, 2)).is(Blocks.CHEST), "the chest stands");
        helper.assertTrue(noItemsNear(helper), "nothing drops");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theGaleCoolsLavaToBasaltAndTheBudgetCapsEdits(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.LAVA);
        helper.setBlock(new BlockPos(4, 1, 2), Blocks.MAGMA_BLOCK);
        boolean lava = AirWorldEdit.coolLava(level, actor, helper.absolutePos(new BlockPos(2, 1, 2)), Direction.UP, new BlockEditBudget(4));
        boolean magma = AirWorldEdit.coolLava(level, actor, helper.absolutePos(new BlockPos(4, 1, 2)), Direction.UP, new BlockEditBudget(4));
        helper.assertTrue(lava && helper.getBlockState(new BlockPos(2, 1, 2)).is(Blocks.BASALT), "lava cools to basalt (R4B-MAGMA)");
        helper.assertTrue(magma && helper.getBlockState(new BlockPos(4, 1, 2)).is(Blocks.BASALT), "magma cools to basalt");

        for (int x = 2; x <= 6; x += 2) helper.setBlock(new BlockPos(x, 1, 6), Blocks.OAK_LOG);
        BlockEditBudget two = new BlockEditBudget(2);
        int cut = 0;
        for (int x = 2; x <= 6; x += 2) {
            if (AirWorldEdit.cut(level, actor, helper.absolutePos(new BlockPos(x, 1, 6)), Direction.NORTH, two)) cut++;
        }
        helper.assertTrue(cut == 2, "a budget of 2 cuts exactly two logs, cut " + cut);
        helper.assertTrue(helper.getBlockState(new BlockPos(6, 1, 6)).is(Blocks.OAK_LOG), "the third log stands");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aVetoedAirEditChangesNothing(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.OAK_LOG);
        helper.setBlock(new BlockPos(5, 1, 3), Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        BlockPos log = helper.absolutePos(new BlockPos(3, 1, 3));
        BlockPos camp = helper.absolutePos(new BlockPos(5, 1, 3));
        Consumer<BlockEvent.BreakEvent> breaks = e -> { if (e.getPos().equals(log)) e.setCanceled(true); };
        Consumer<BlockEvent.EntityPlaceEvent> places = e -> { if (e.getPos().equals(camp)) e.setCanceled(true); };
        boolean cut;
        boolean dowsed;
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, BlockEvent.BreakEvent.class, breaks);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, BlockEvent.EntityPlaceEvent.class, places);
        try {
            cut = AirWorldEdit.cut(level, actor, log, Direction.NORTH, new BlockEditBudget(2));
            dowsed = AirWorldEdit.extinguish(level, actor, camp, Direction.UP, new BlockEditBudget(2));
        } finally {
            MinecraftForge.EVENT_BUS.unregister(breaks);
            MinecraftForge.EVENT_BUS.unregister(places);
        }
        helper.assertFalse(cut, "a vetoed cut returns false");
        helper.assertFalse(dowsed, "a vetoed dowse returns false");
        helper.assertTrue(level.getBlockState(log).is(Blocks.OAK_LOG), "the log stands");
        helper.assertTrue(level.getBlockState(camp).getValue(BlockStateProperties.LIT), "the campfire still burns");
        helper.succeed();
    }

    /** Griefing safety: with mobGriefing off, air takes nothing from the world, but it still puts out fire. */
    @GameTest(template = "empty", batch = BATCH)
    public static void withMobGriefingOffAirOnlyPutsOutFire(GameTestHelper helper) {
        buildFloor(helper, Blocks.GRASS_BLOCK); // the poppy needs soil
        ServerLevel level = helper.getLevel();
        ServerPlayer actor = newDetachedServerPlayer(helper);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.OAK_LOG);
        helper.setBlock(new BlockPos(4, 1, 2), Blocks.POPPY);
        helper.setBlock(new BlockPos(6, 1, 2), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 2));
        helper.setBlock(new BlockPos(8, 1, 2), Blocks.MAGMA_BLOCK);
        helper.setBlock(new BlockPos(10, 1, 2), Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        GameRules.BooleanValue rule = level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
        boolean before = rule.get();
        boolean cut, shorn, snow, cooled, dowsed;
        rule.set(false, level.getServer());
        try {
            BlockEditBudget budget = new BlockEditBudget(8);
            cut = AirWorldEdit.cut(level, actor, helper.absolutePos(new BlockPos(2, 1, 2)), Direction.NORTH, budget);
            shorn = AirWorldEdit.shear(level, actor, helper.absolutePos(new BlockPos(4, 1, 2)), Direction.UP, budget);
            snow = AirWorldEdit.scatterSnow(level, actor, helper.absolutePos(new BlockPos(6, 1, 2)), Direction.UP, budget);
            cooled = AirWorldEdit.coolLava(level, actor, helper.absolutePos(new BlockPos(8, 1, 2)), Direction.UP, budget);
            dowsed = AirWorldEdit.extinguish(level, actor, helper.absolutePos(new BlockPos(10, 1, 2)), Direction.UP, budget);
        } finally {
            rule.set(before, level.getServer());
        }
        helper.assertFalse(cut || shorn || snow || cooled, "no cut, shear, snow or lava edit while mobGriefing is off");
        helper.assertTrue(helper.getBlockState(new BlockPos(2, 1, 2)).is(Blocks.OAK_LOG), "the log stands");
        helper.assertTrue(helper.getBlockState(new BlockPos(4, 1, 2)).is(Blocks.POPPY), "the flower stands");
        helper.assertTrue(helper.getBlockState(new BlockPos(6, 1, 2)).getValue(SnowLayerBlock.LAYERS) == 2, "the snow stays");
        helper.assertTrue(helper.getBlockState(new BlockPos(8, 1, 2)).is(Blocks.MAGMA_BLOCK), "the magma stays");
        helper.assertTrue(dowsed, "putting out a fire protects the world and is always allowed");
        helper.assertFalse(helper.getBlockState(new BlockPos(10, 1, 2)).getValue(BlockStateProperties.LIT), "campfire dowsed");
        helper.succeed();
    }
}
