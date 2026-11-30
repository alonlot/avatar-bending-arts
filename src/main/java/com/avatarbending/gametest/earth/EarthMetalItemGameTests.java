package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.earth.JennamiteCrystalBlock;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.MetalbendingEligibility;
import com.avatarbending.item.earth.MeteoriteBraceletItem;
import com.avatarbending.registry.EarthBlocks;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.EarthBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthMetalItemGameTests {
    private EarthMetalItemGameTests() {}

    @GameTest(template = "empty", batch = "earth_metal_items")
    public static void braceletTremblesNearALatentMetalbender(GameTestHelper helper) {
        ServerPlayer holder = EarthEquipmentTestSupport.detached(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer latent = EarthEquipmentTestSupport.detached(helper, 5, 1, 2, 0f, 0f);
        EarthEquipmentTestSupport.bend(latent, Element.EARTH, MasteryTier.MASTER);
        ItemStack bracelet = new ItemStack(EarthItems.METEORITE_BRACELET.get());

        helper.assertTrue(MeteoriteBraceletItem.updateTremble(bracelet, holder, List.of(holder, latent)),
                "a latent metalbender three blocks away makes the bracelet tremble");
        helper.assertTrue(MeteoriteBraceletItem.isTrembling(bracelet), "the tremble is written to the stack");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_metal_items")
    public static void braceletStaysStillForTheIneligible(GameTestHelper helper) {
        ServerPlayer holder = EarthEquipmentTestSupport.detached(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer adept = EarthEquipmentTestSupport.detached(helper, 4, 1, 2, 0f, 0f);
        EarthEquipmentTestSupport.bend(adept, Element.EARTH, MasteryTier.ADEPT);
        ServerPlayer metalbender = EarthEquipmentTestSupport.detached(helper, 5, 1, 2, 0f, 0f);
        EarthEquipmentTestSupport.bend(metalbender, Element.EARTH, MasteryTier.MASTER)
                .learn(MetalbendingEligibility.METALBENDING_ID, Element.EARTH, MasteryTier.MASTER);
        ServerPlayer farLatent = EarthEquipmentTestSupport.detached(helper, 2, 1, 2 + 12, 0f, 0f);
        EarthEquipmentTestSupport.bend(farLatent, Element.EARTH, MasteryTier.MASTER);

        helper.assertFalse(MeteoriteBraceletItem.shouldTremble(holder, List.of(holder, adept, metalbender, farLatent)),
                "adepts, existing metalbenders and a latent player 12 blocks away do not move it");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_metal_items")
    public static void braceletTremblesInALatentHoldersInventory(GameTestHelper helper) {
        ServerPlayer holder = EarthEquipmentTestSupport.detached(helper, 2, 1, 2, 0f, 0f);
        EarthEquipmentTestSupport.bend(holder, Element.EARTH, MasteryTier.MASTER);
        ItemStack bracelet = new ItemStack(EarthItems.METEORITE_BRACELET.get());
        // tickCount is 0 for a fresh entity, a multiple of CHECK_INTERVAL: the real inventoryTick runs its check.
        EarthItems.METEORITE_BRACELET.get().inventoryTick(bracelet, helper.getLevel(), holder, 0, true);
        helper.assertTrue(MeteoriteBraceletItem.isTrembling(bracelet), "the real inventory tick sets the tremble");
        helper.succeed();
    }

    private static int countJennamite(GameTestHelper helper) {
        int n = 0;
        for (int x = 0; x < EarthEquipmentTestSupport.WIDTH; x++)
            for (int y = 1; y < 6; y++)
                for (int z = 0; z < EarthEquipmentTestSupport.DEPTH; z++)
                    if (helper.getBlockState(new BlockPos(x, y, z)).is(EarthBlocks.JENNAMITE_CRYSTAL.get())) n++;
        return n;
    }

    @GameTest(template = "empty", batch = "earth_metal_items")
    public static void jennamiteCreepsButOnlyThreeGenerations(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        helper.setBlock(new BlockPos(8, 1, 6), EarthBlocks.JENNAMITE_CRYSTAL.get().defaultBlockState());
        ServerLevel level = helper.getLevel();
        for (int round = 0; round < 300; round++) {
            for (int x = 0; x < EarthEquipmentTestSupport.WIDTH; x++)
                for (int y = 1; y < 6; y++)
                    for (int z = 0; z < EarthEquipmentTestSupport.DEPTH; z++) {
                        BlockPos abs = helper.absolutePos(new BlockPos(x, y, z));
                        BlockState s = level.getBlockState(abs);
                        if (s.is(EarthBlocks.JENNAMITE_CRYSTAL.get())) JennamiteCrystalBlock.creep(s, level, abs, level.getRandom());
                    }
        }
        int count = countJennamite(helper);
        helper.assertTrue(count >= 2, "the crystal must creep (found " + count + ")");
        helper.assertTrue(count <= 1 + JennamiteCrystalBlock.MAX_GROWTH,
                "the creep is capped at three generations (found " + count + ")");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_metal_items")
    public static void dormantJennamiteIsABendableBuildingMaterial(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        BlockState dormant = EarthBlocks.JENNAMITE_CRYSTAL.get().defaultBlockState()
                .setValue(JennamiteCrystalBlock.GROWTH, JennamiteCrystalBlock.MAX_GROWTH);
        helper.setBlock(new BlockPos(8, 1, 6), dormant);
        BlockPos abs = helper.absolutePos(new BlockPos(8, 1, 6));
        for (int i = 0; i < 100; i++) {
            helper.assertFalse(JennamiteCrystalBlock.creep(dormant, helper.getLevel(), abs, helper.getLevel().getRandom()),
                    "dormant jennamite never creeps");
        }
        helper.assertTrue(EarthBlockTags.canBend(helper.getLevel(), abs, dormant, false),
                "jennamite is bendable (earth spec 1, 2.3)");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_metal_items")
    public static void walkingOnJennamiteSlowsYouDown(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        helper.setBlock(new BlockPos(4, 1, 4), EarthBlocks.JENNAMITE_CRYSTAL.get().defaultBlockState());
        var pig = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.PIG, 4, 2, 4);
        BlockPos abs = helper.absolutePos(new BlockPos(4, 1, 4));
        EarthBlocks.JENNAMITE_CRYSTAL.get().stepOn(helper.getLevel(), abs, helper.getLevel().getBlockState(abs), pig);
        helper.assertTrue(pig.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN),
                "the creeping crystal is a trap: walking on it slows you");
        helper.succeed();
    }
}
