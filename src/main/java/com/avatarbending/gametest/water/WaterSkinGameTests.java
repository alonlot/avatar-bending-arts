package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.WaterPlanHooks;
import com.avatarbending.ability.water.WaterSources;
import com.avatarbending.item.water.WaterSkinItem;
import com.avatarbending.registry.WaterItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/**
 * Water spec 5: the water skin, "the single most important non-weapon item in the element", and
 * the real {@link WaterPlanHooks#skin()} implementation that Plan D's cast gate draws through.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterSkinGameTests {
    private WaterSkinGameTests() {}

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void waterSkinFillsFromAWaterSourceAndTheSourceStays(GameTestHelper h) {
        floor(h, Blocks.STONE);
        h.setBlock(2, 0, 4, Blocks.WATER);
        // Standing at (2,1,2), facing +z and pitched 45 degrees down: the ray meets the pool surface.
        ServerPlayer player = caster(h, 2, 1, 2, 0f, 45f);
        ItemStack skin = new ItemStack(WaterItems.WATER_SKIN.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, skin);
        h.assertTrue(WaterSkinItem.charges(skin) == 0, "setup: a new skin is empty");

        WaterItems.WATER_SKIN.get().use(h.getLevel(), player, InteractionHand.MAIN_HAND);

        h.assertTrue(WaterSkinItem.charges(skin) == WaterSkinItem.MAX_CHARGES,
                "right-clicking a water source must fill the skin, got " + WaterSkinItem.charges(skin));
        h.assertBlockPresent(Blocks.WATER, 2, 0, 4); // ruling B-8: like a bottle, the source stays
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void waterSkinFillsFromACauldronAndTakesOneLevel(GameTestHelper h) {
        floor(h, Blocks.STONE);
        h.setBlock(2, 1, 4, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        ServerPlayer player = caster(h, 2, 1, 2, 0f, 30f);
        ItemStack skin = new ItemStack(WaterItems.WATER_SKIN.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, skin);

        WaterItems.WATER_SKIN.get().use(h.getLevel(), player, InteractionHand.MAIN_HAND);

        h.assertTrue(WaterSkinItem.charges(skin) == WaterSkinItem.MAX_CHARGES,
                "a water cauldron must fill the skin, got " + WaterSkinItem.charges(skin));
        int level = h.getBlockState(new net.minecraft.core.BlockPos(2, 1, 4)).getValue(LayeredCauldronBlock.LEVEL);
        h.assertTrue(level == 2, "the cauldron must give up exactly one level, now " + level);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void aFullSkinIsNotRefilledAndAMissedClickDoesNothing(GameTestHelper h) {
        floor(h, Blocks.STONE);
        ServerPlayer player = caster(h, 2, 1, 2, 0f, -30f); // looking at the sky
        ItemStack skin = new ItemStack(WaterItems.WATER_SKIN.get());
        WaterSkinItem.fill(skin, 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, skin);
        WaterItems.WATER_SKIN.get().use(h.getLevel(), player, InteractionHand.MAIN_HAND);
        h.assertTrue(WaterSkinItem.charges(skin) == 3, "no water in sight: the skin must not change");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void waterSkinConsumesAndRefusesOverdraw(GameTestHelper h) {
        ItemStack skin = WaterSkinItem.full();
        h.assertTrue(WaterSkinItem.consume(skin, 3), "drawing 3 of 8 must succeed");
        h.assertTrue(WaterSkinItem.charges(skin) == 5, "5 left, got " + WaterSkinItem.charges(skin));
        h.assertFalse(WaterSkinItem.consume(skin, 6), "drawing more than is left must fail");
        h.assertTrue(WaterSkinItem.charges(skin) == 5, "a refused draw must not change the skin");
        WaterSkinItem.fill(skin, 100);
        h.assertTrue(WaterSkinItem.charges(skin) == WaterSkinItem.MAX_CHARGES, "filling is capped");
        h.succeed();
    }

    /** The seam Plan D's WaterCastGate and WaterSources call is the real skin, not the inert default. */
    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void thePlanHookIsTheRealSkinAndCastsDrainIt(GameTestHelper h) {
        h.assertTrue(WaterItems.WATER_SKIN.get() instanceof WaterSkinItem, "setup: registry loaded");
        WaterPlanHooks.Skin hook = WaterPlanHooks.skin();
        h.assertTrue(hook == WaterSkinItem.HOOK, "WaterPlanHooks.skin() must be WaterSkinItem.HOOK, got " + hook);
        h.assertTrue(hook.maxCharges() == WaterSkinItem.MAX_CHARGES, "max charges");

        floor(h, Blocks.STONE);
        ServerPlayer player = caster(h, 2, 1, 2, 0f, 0f);
        ItemStack skin = WaterSkinItem.full();
        player.getInventory().setItem(5, skin);
        h.assertTrue(hook.charges(skin) == 8, "hook reads 8 charges, got " + hook.charges(skin));
        for (int i = 0; i < 8; i++) {
            h.assertTrue(WaterSources.consumeSkinCharge(player), "draw " + (i + 1) + " of 8 must succeed");
        }
        h.assertTrue(WaterSkinItem.charges(skin) == 0, "eight draws empty the skin");
        h.assertFalse(WaterSources.consumeSkinCharge(player), "an empty skin gives nothing");
        h.assertTrue(WaterSources.fillSkin(player, 3) == 3, "condensation/plant drain refill 3");
        h.assertTrue(WaterSources.fillSkin(player, 99) == 5, "refill is capped at 8");
        h.assertTrue(hook.charges(new ItemStack(Blocks.STONE)) == 0, "a non-skin stack has no charges");
        h.assertFalse(hook.consume(new ItemStack(Blocks.STONE), 1), "a non-skin stack gives nothing");
        h.succeed();
    }
}
