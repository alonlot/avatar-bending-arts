package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.culture.water.SpiritOasisSpringData;
import com.avatarbending.item.water.SpiritVialEvents;
import com.avatarbending.registry.WaterBlocks;
import com.avatarbending.registry.WaterItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/**
 * Water spec 3 and 5 (Plan 2B Task 9): the vial of Spirit Oasis water, one per world, revives once.
 * Named SpiritVial... because Plan 2C already owns {@code SpiritOasisGameTests} (the rite).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class SpiritVialGameTests {
    private SpiritVialGameTests() {}

    private static void useSpring(GameTestHelper helper, ServerPlayer player, BlockPos rel) {
        BlockPos abs = helper.absolutePos(rel);
        helper.getLevel().getBlockState(abs).use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void springGivesExactlyOneVialPerWorld(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        // The claim is world-wide state: start this test from an unclaimed world.
        SpiritOasisSpringData.get(helper.getLevel().getServer()).reset();
        BlockPos spring = new BlockPos(3, 1, 4);
        helper.setBlock(spring, WaterBlocks.SPIRIT_OASIS_SPRING.get());

        ServerPlayer first = named(helper, "wt-oasis1", 3, 1, 2, 0f, 30f);
        first.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        useSpring(helper, first, spring);
        helper.assertTrue(first.getInventory().countItem(WaterItems.SPIRIT_OASIS_VIAL.get()) == 1,
                "the first bottle held to the spring must become the vial");
        helper.assertTrue(first.getInventory().countItem(Items.GLASS_BOTTLE) == 0, "the bottle is used up");

        ServerPlayer second = named(helper, "wt-oasis2", 5, 1, 2, 0f, 30f);
        second.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        useSpring(helper, second, spring);
        helper.assertTrue(second.getInventory().countItem(WaterItems.SPIRIT_OASIS_VIAL.get()) == 0,
                "the spring gives its water only once per world");
        helper.assertTrue(second.getItemInHand(InteractionHand.MAIN_HAND).is(Items.GLASS_BOTTLE),
                "a refused bottle is kept");
        SpiritOasisSpringData data = SpiritOasisSpringData.get(helper.getLevel().getServer());
        helper.assertTrue(data.isClaimed(), "the claim is recorded");
        helper.assertTrue(first.getUUID().equals(data.claimedBy()) && "wt-oasis1".equals(data.claimedName()),
                "the claim remembers who drew the water");
        data.reset();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void theClaimSurvivesASaveAndReload(GameTestHelper helper) {
        SpiritOasisSpringData data = SpiritOasisSpringData.get(helper.getLevel().getServer());
        data.reset();
        java.util.UUID id = java.util.UUID.randomUUID();
        data.claim(id, "Hakoda");
        CompoundTag saved = data.save(new CompoundTag());
        SpiritOasisSpringData reloaded = SpiritOasisSpringData.load(saved);
        helper.assertTrue(reloaded.isClaimed() && id.equals(reloaded.claimedBy()), "the claim is persisted");
        helper.assertTrue("Hakoda".equals(reloaded.claimedName()), "and so is the name");
        helper.assertFalse(SpiritOasisSpringData.load(new CompoundTag()).isClaimed(), "an empty save is unclaimed");
        data.reset();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void vialRevivesOnceThenIsSpent(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        ServerPlayer player = caster(helper, 2, 1, 2, 0f, 0f);
        // Deep in the inventory (not a hand): the vial works like a totem carried anywhere.
        player.getInventory().setItem(20, new ItemStack(WaterItems.SPIRIT_OASIS_VIAL.get()));
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        player.setHealth(0.0f);
        player.setSecondsOnFire(5);

        boolean firstDeathCancelled = ForgeHooks.onLivingDeath(player, player.damageSources().generic());

        helper.assertTrue(firstDeathCancelled, "the vial must cancel a death");
        helper.assertTrue(player.getHealth() == player.getMaxHealth(), "spirit water restores full health");
        helper.assertFalse(player.isOnFire(), "and puts out the fire");
        helper.assertFalse(player.hasEffect(MobEffects.POISON), "and clears the poison");
        helper.assertTrue(player.hasEffect(MobEffects.REGENERATION), "and gives a short regeneration");
        helper.assertTrue(player.getInventory().countItem(WaterItems.SPIRIT_OASIS_VIAL.get()) == 0, "one use");
        helper.assertFalse(SpiritVialEvents.tryRevive(player, player.damageSources().generic()),
                "with the vial spent there is no second revival");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void vialDoesNotStopTheVoid(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        ServerPlayer player = caster(helper, 2, 1, 2, 0f, 0f);
        player.getInventory().add(new ItemStack(WaterItems.SPIRIT_OASIS_VIAL.get()));
        boolean cancelled = ForgeHooks.onLivingDeath(player, player.damageSources().fellOutOfWorld());
        helper.assertFalse(cancelled, "like a totem, the vial cannot save a player from the void");
        helper.assertTrue(player.getInventory().countItem(WaterItems.SPIRIT_OASIS_VIAL.get()) == 1,
                "and is not spent");
        helper.succeed();
    }
}
