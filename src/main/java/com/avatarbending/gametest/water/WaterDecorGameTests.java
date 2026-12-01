package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.WaterWorldBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

/**
 * Plan C Task 2: the decorative block family is placeable and mines back into itself -- which
 * proves each block's loot table JSON exists and parses (a missing or broken table drops nothing).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterDecorGameTests {

    /** AM-2: Plan C tests never run in the default batch. This batch does not move the clock. */
    public static final String BATCH = "water_world_decor";

    private WaterDecorGameTests() {}

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void waterDecorBlocksDropThemselves(GameTestHelper helper) {
        WaterWorldTestSupport.sealedArena(helper);
        List<RegistryObject<Block>> decor = List.of(WaterWorldBlocks.CARVED_ICE_WAVE, WaterWorldBlocks.CARVED_ICE_MOON,
                WaterWorldBlocks.CARVED_ICE_ANCESTOR, WaterWorldBlocks.TOTEM_POLE, WaterWorldBlocks.MOON_GATE_ARC);
        int x = 1;
        for (RegistryObject<Block> block : decor) {
            BlockPos rel = new BlockPos(x, 2, 2);
            helper.setBlock(rel, block.get());
            BlockState placed = helper.getBlockState(rel);
            helper.assertTrue(placed.is(block.get()), block.getId() + " must be placeable");
            List<ItemStack> drops = Block.getDrops(placed, helper.getLevel(), helper.absolutePos(rel), null);
            helper.assertTrue(drops.size() == 1 && drops.get(0).is(block.get().asItem()),
                    block.getId() + " must drop exactly itself, got " + drops);
            x += 2;
        }
        helper.succeed();
    }
}
