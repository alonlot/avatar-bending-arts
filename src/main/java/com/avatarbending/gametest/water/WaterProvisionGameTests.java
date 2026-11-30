package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.water.SwampSkiffEntity;
import com.avatarbending.item.water.WaterFoodEffects;
import com.avatarbending.registry.WaterEntities;
import com.avatarbending.registry.WaterItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** Water spec 5: Water Tribe foods and the swamp skiff (the water skin is WaterSkinGameTests'). */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterProvisionGameTests {
    private WaterProvisionGameTests() {}

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void seaweedNoodlesWarmAndRestoreChi(GameTestHelper h) {
        floor(h, Blocks.STONE);
        ServerPlayer player = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(player, MasteryTier.NOVICE);
        state.chi().spend(50f);
        float chiBefore = state.chi().get();
        player.setTicksFrozen(100);
        ItemStack noodles = new ItemStack(WaterItems.SEAWEED_NOODLES.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, noodles);

        ItemStack left = WaterItems.SEAWEED_NOODLES.get().finishUsingItem(noodles, h.getLevel(), player);

        h.assertTrue(state.chi().get() > chiBefore, "Water Tribe food must restore a waterbender's chi");
        h.assertTrue(player.getTicksFrozen() == 0, "eating must warm the player at once");
        player.setTicksFrozen(80);
        h.assertTrue(WaterFoodEffects.keepWarm(player), "the warmth must last beyond the meal");
        h.assertTrue(player.getTicksFrozen() == 0, "keepWarm must thaw the player");
        h.assertTrue(left.is(Items.BOWL), "noodles leave the bowl, got " + left);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void aNonBenderIsWarmedButGetsNoChiAndTheWarmthRunsOut(GameTestHelper h) {
        floor(h, Blocks.STONE);
        ServerPlayer player = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = BenderData.of(player).resolve().orElseThrow().state();
        state.chi().spend(50f);
        float chiBefore = state.chi().get();
        ItemStack prunes = new ItemStack(WaterItems.SEA_PRUNES.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, prunes);

        WaterItems.SEA_PRUNES.get().finishUsingItem(prunes, h.getLevel(), player);

        h.assertTrue(state.chi().get() == chiBefore, "only a waterbender's chi is restored, got " + state.chi().get());
        long left = WaterFoodEffects.warmthLeft(player);
        h.assertTrue(left > 0 && left <= 600, "sea prunes warm for at most 600 ticks, got " + left);
        // Pretend the meal was long ago: the deadline is in the past, so freezing builds again.
        player.getPersistentData().putLong(WaterFoodEffects.WARMTH_KEY, h.getLevel().getGameTime() - 1);
        player.setTicksFrozen(80);
        h.assertFalse(WaterFoodEffects.keepWarm(player), "a meal's warmth must run out");
        h.assertTrue(player.getTicksFrozen() == 80, "an expired meal must not thaw the player");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void swampSkiffLaunchesOntoWater(GameTestHelper h) {
        floor(h, Blocks.STONE);
        for (int x = 3; x <= 7; x++) {
            for (int z = 5; z <= 9; z++) h.setBlock(x, 0, z, Blocks.WATER);
        }
        // Standing on the pool edge, pitched 35 degrees down: the ray meets the water near the pool centre
        // (z ~ 7), so the whole skiff hull clears the stone rim.
        ServerPlayer player = caster(h, 5, 1, 4, 0f, 35f);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WaterItems.SWAMP_SKIFF.get()));

        WaterItems.SWAMP_SKIFF.get().use(h.getLevel(), player, InteractionHand.MAIN_HAND);

        List<SwampSkiffEntity> skiffs = h.getEntities(WaterEntities.SWAMP_SKIFF.get(), new BlockPos(5, 1, 7), 5.0);
        h.assertTrue(skiffs.size() == 1, "one skiff must be launched onto the water, found " + skiffs.size());
        h.assertTrue(skiffs.get(0).getVariant() == Boat.Type.BAMBOO, "the skiff is flat-bottomed (raft hull)");
        h.assertTrue(skiffs.get(0).getDropItem() == WaterItems.SWAMP_SKIFF.get(), "a broken skiff drops a skiff");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void aWaterbenderPushesTheSkiffFasterOnlyOnWater(GameTestHelper h) {
        floor(h, Blocks.STONE);
        for (int x = 3; x <= 9; x++) {
            for (int z = 3; z <= 9; z++) h.setBlock(x, 0, z, Blocks.WATER);
        }
        ServerPlayer bender = caster(h, 6, 1, 6, 0f, 0f);
        water(bender, MasteryTier.NOVICE);
        ServerPlayer plain = caster(h, 6, 1, 6, 0f, 0f);
        SwampSkiffEntity onWater = h.spawn(WaterEntities.SWAMP_SKIFF.get(), new Vec3(6.5, 0.9, 6.5));
        SwampSkiffEntity onLand = h.spawn(WaterEntities.SWAMP_SKIFF.get(), new Vec3(12.5, 1.0, 2.5));

        onWater.setDeltaMovement(0.2, 0, 0);
        h.assertFalse(onWater.applyBendingThrust(plain), "a non-bender gets an ordinary boat");
        h.assertTrue(Math.abs(onWater.getDeltaMovement().x - 0.2) < 1e-9, "no push for a non-bender");
        h.assertTrue(onWater.applyBendingThrust(bender), "a waterbender pushes the skiff on water");
        double pushed = onWater.getDeltaMovement().x;
        h.assertTrue(Math.abs(pushed - 0.2 * 1.02) < 1e-6, "one tick of thrust is x1.02, got " + pushed);

        onLand.setDeltaMovement(0.2, 0, 0);
        h.assertFalse(onLand.applyBendingThrust(bender), "no bending thrust on dry land");
        h.succeed();
    }
}
