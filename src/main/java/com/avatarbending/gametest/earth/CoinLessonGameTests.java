package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.CoinLessonModel;
import com.avatarbending.core.earth.MetalbendingEligibility;
import com.avatarbending.entity.earth.LessonCoinEntity;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.CoinLesson;
import com.avatarbending.world.earth.EarthBenders;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class CoinLessonGameTests {
    private CoinLessonGameTests() {}

    private static ServerPlayer student(GameTestHelper helper, MasteryTier tier) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        ServerPlayer p = EarthEquipmentTestSupport.networked(helper, 8.5, 1, 1.5, 0f, 0f);
        EarthEquipmentTestSupport.bend(p, Element.EARTH, tier);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.COIN_PURSE.get()));
        return p;
    }

    private static BlockPos ground(GameTestHelper helper) {
        return helper.absolutePos(new BlockPos(8, 0, 7));
    }

    @GameTest(template = "empty", batch = "earth_coin_lesson")
    public static void threeRemoteHoldsTeachMetalbending(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = student(helper, MasteryTier.MASTER);
        ItemStack purse = p.getMainHandItem();
        helper.assertTrue(CoinLesson.begin(level, p, purse, ground(helper)), "a latent metalbender may begin");
        List<LessonCoinEntity> coins = CoinLesson.ownedCoins(level, p);
        helper.assertTrue(coins.size() == CoinLessonModel.COINS, "three coins are laid out");

        for (LessonCoinEntity coin : coins) {
            p.lookAt(EntityAnchorArgument.Anchor.EYES, coin.position().add(0, 0.1, 0));
            for (int i = 0; i < CoinLessonModel.HOLD_TICKS + 5 && !coin.isRemoved(); i++) {
                EarthItems.COIN_PURSE.get().onUseTick(level, p, purse, 72000 - i);   // the real use-tick path
            }
            helper.assertTrue(coin.isRemoved(), "held from a distance for five seconds, the coin answers");
        }
        helper.assertTrue(EarthBenders.knows(p, MetalbendingEligibility.METALBENDING_ID), "the lesson teaches metalbending");
        helper.assertTrue(CoinLesson.mastered(purse) == 0, "the purse is ready to teach again");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_coin_lesson")
    public static void touchingACoinBreaksTheHold(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = student(helper, MasteryTier.MASTER);
        ItemStack purse = p.getMainHandItem();
        CoinLesson.begin(level, p, purse, ground(helper));
        LessonCoinEntity coin = CoinLesson.ownedCoins(level, p).get(0);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, coin.position().add(0, 0.1, 0));
        for (int i = 0; i < 20; i++) CoinLesson.pullTick(level, p, purse);
        helper.assertTrue(coin.isHeld() && coin.heldTicks() > 0, "the coin is being bent");

        p.moveTo(coin.getX(), coin.getY(), coin.getZ(), p.getYRot(), p.getXRot());
        helper.assertTrue(CoinLesson.pullTick(level, p, purse) == CoinLessonModel.Outcome.TOUCHED,
                "walking into the coin is touching it");
        helper.assertFalse(coin.isHeld(), "a touched coin drops");
        helper.assertTrue(coin.heldTicks() == 0, "and its hold resets");
        helper.assertTrue(CoinLesson.mastered(purse) == 0, "no progress from a touched coin");
        helper.assertFalse(EarthBenders.knows(p, MetalbendingEligibility.METALBENDING_ID), "never by direct contact");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_coin_lesson")
    public static void punchingYourCoinIsTouchingIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = student(helper, MasteryTier.MASTER);
        ItemStack purse = p.getMainHandItem();
        CoinLesson.begin(level, p, purse, ground(helper));
        LessonCoinEntity coin = CoinLesson.ownedCoins(level, p).get(0);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, coin.position().add(0, 0.1, 0));
        for (int i = 0; i < 10; i++) CoinLesson.pullTick(level, p, purse);
        coin.hurt(p.damageSources().playerAttack(p), 1.0f);
        helper.assertFalse(coin.isHeld(), "striking the coin drops it");
        helper.assertFalse(coin.isRemoved(), "the coin is not destroyed");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_coin_lesson")
    public static void onlyALatentMetalbenderMayBegin(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer adept = student(helper, MasteryTier.ADEPT);
        helper.assertFalse(CoinLesson.begin(level, adept, adept.getMainHandItem(), ground(helper)), "adepts are not ready");
        helper.assertTrue(CoinLesson.ownedCoins(level, adept).isEmpty(), "no coins for a refused student");

        ServerPlayer metalbender = EarthEquipmentTestSupport.networked(helper, 3.5, 1, 1.5, 0f, 0f);
        EarthEquipmentTestSupport.bend(metalbender, Element.EARTH, MasteryTier.MASTER)
                .learn(MetalbendingEligibility.METALBENDING_ID, Element.EARTH, MasteryTier.MASTER);
        helper.assertFalse(CoinLesson.begin(level, metalbender, new ItemStack(EarthItems.COIN_PURSE.get()), ground(helper)),
                "a metalbender has nothing left to learn here");
        helper.succeed();
    }
}
