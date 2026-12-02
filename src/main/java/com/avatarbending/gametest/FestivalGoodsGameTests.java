package com.avatarbending.gametest;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.ChiPool;
import com.avatarbending.core.Element;
import com.avatarbending.core.fire.ChiliBuff;
import com.avatarbending.registry.AirItems;
import com.avatarbending.registry.FireItems;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** Festival goods, the poison knife, the chili's chi buff and the Pai Sho set, on real items and a detached player. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class FestivalGoodsGameTests {
    private FestivalGoodsGameTests() {}

    private static ServerPlayer newPlayer(GameTestHelper helper, Element element) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "avatarbending-festival-test"));
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        BenderData data = BenderData.of(player).resolve().orElseThrow(
                () -> new IllegalStateException("BenderData capability missing on the test player"));
        if (element != Element.NONE) data.state().forceElement(element);
        return player;
    }

    @GameTest(template = "empty", batch = "festivalgoods")
    public static void poisonKnifePoisonsAMobOnHit(GameTestHelper helper) {
        ServerPlayer player = newPlayer(helper, Element.NONE);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(2, 1, 2));
        ItemStack knife = new ItemStack(FireItems.POISON_KNIFE.get());
        player.setItemSlot(EquipmentSlot.MAINHAND, knife);
        FireItemsHit.hit(player, pig, knife);
        helper.assertTrue(pig.hasEffect(MobEffects.POISON), "the poison knife must poison its target");
        helper.assertTrue(pig.getEffect(MobEffects.POISON).getAmplifier() == 0, "poison amplifier 0");
        ItemStack plain = new ItemStack(FireItems.PEARL_HANDLED_DAGGER.get());
        Pig other = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(4, 1, 2));
        FireItemsHit.hit(player, other, plain);
        helper.assertFalse(other.hasEffect(MobEffects.POISON), "the pearl dagger does not poison");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "festivalgoods")
    public static void chiliBuffsAFirebenderOnly(GameTestHelper helper) {
        ServerPlayer fire = newPlayer(helper, Element.FIRE);
        ServerPlayer none = newPlayer(helper, Element.NONE);
        ChiPool fireChi = BenderData.of(fire).resolve().orElseThrow().state().chi();
        ChiPool noneChi = BenderData.of(none).resolve().orElseThrow().state().chi();
        fireChi.setAbsolute(20f);
        noneChi.setAbsolute(20f);
        ItemStack chili = new ItemStack(FireItems.CHILI.get());
        chili.finishUsingItem(helper.getLevel(), fire);
        new ItemStack(FireItems.CHILI.get()).finishUsingItem(helper.getLevel(), none);
        helper.assertTrue(Math.abs(fireChi.get() - (20f + ChiliBuff.INSTANT_CHI)) < 1e-3,
                "a firebender gains the instant chi, was " + fireChi.get());
        helper.assertTrue(ChiliBuff.isActive(fire), "the firebender's timed regen buff is running");
        helper.assertTrue(noneChi.get() == 20f, "a non-bender gains no chi");
        helper.assertFalse(ChiliBuff.isActive(none), "a non-bender gets no buff");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "festivalgoods")
    public static void fireFlakesGiveFireResistance(GameTestHelper helper) {
        ServerPlayer player = newPlayer(helper, Element.NONE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FireItems.FIRE_FLAKES.get()));
        player.getFoodData().setFoodLevel(5);
        ItemStack flakes = player.getItemInHand(InteractionHand.MAIN_HAND);
        flakes.finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(player.hasEffect(MobEffects.FIRE_RESISTANCE), "fire flakes grant fire resistance");
        helper.assertTrue(player.getFoodData().getFoodLevel() == 7, "fire flakes restore 2 food");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "festivalgoods")
    public static void kabukiMaskEquipsToTheHeadSlot(GameTestHelper helper) {
        ServerPlayer player = newPlayer(helper, Element.NONE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FireItems.KABUKI_MASK.get()));
        FireItems.KABUKI_MASK.get().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).is(FireItems.KABUKI_MASK.get()),
                "right-click puts the mask on the head");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "festivalgoods")
    public static void paiShoSetIsASingleCollectible(GameTestHelper helper) {
        helper.assertTrue(new ItemStack(AirItems.PAI_SHO_TILE_SET.get()).getMaxStackSize() == 1, "stack size 1");
        helper.succeed();
    }

    /** Applies the real melee hit hook the way a swing would, after the damage. */
    private static final class FireItemsHit {
        static void hit(ServerPlayer player, Pig target, ItemStack stack) {
            target.hurt(player.damageSources().playerAttack(player), 1.0f);
            stack.getItem().hurtEnemy(stack, target, player);
        }
    }
}
