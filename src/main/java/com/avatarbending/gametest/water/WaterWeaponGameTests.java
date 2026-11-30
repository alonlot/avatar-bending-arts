package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.item.water.JawBladeItem;
import com.avatarbending.registry.WaterItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/**
 * Water spec 5: the battle club's notch disarms; the jaw blade senses vibrations. The club tests
 * drive the real melee path (Player#attack -> ItemStack#hurtEnemy). The jaw blade tests count only
 * inside this test's own plot ({@link JawBladeItem#senseWithin}, drift D-9), so zombies spawned by
 * neighbouring tests of the batch never leak in.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterWeaponGameTests {
    private WaterWeaponGameTests() {}

    private static Zombie armedZombie(GameTestHelper h, int x, int z) {
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(x, 1, z));
        zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        return zombie;
    }

    private static ServerPlayer holding(GameTestHelper h, ItemStack stack, InteractionHand hand) {
        floor(h, Blocks.STONE);
        ServerPlayer player = caster(h, 2, 1, 2, 0f, 0f);
        player.setItemInHand(hand, stack);
        return player;
    }

    private static ItemStack club() { return new ItemStack(WaterItems.BATTLE_CLUB.get()); }
    private static ItemStack jawBlade() { return new ItemStack(WaterItems.JAW_BLADE.get()); }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void battleClubNotchDisarms(GameTestHelper h) {
        ServerPlayer player = holding(h, club(), InteractionHand.MAIN_HAND);
        Zombie zombie = armedZombie(h, 2, 3);

        player.attack(zombie);

        h.assertTrue(zombie.getMainHandItem().isEmpty(), "the club's notch must hook the sword away");
        List<ItemEntity> swords = h.getEntities(EntityType.ITEM, new BlockPos(2, 1, 3), 3.0).stream()
                .filter(e -> e.getItem().is(Items.IRON_SWORD)).toList();
        h.assertTrue(swords.size() == 1, "the disarmed sword must drop as one item, not vanish (found " + swords.size() + ")");
        h.assertTrue(swords.get(0).hasPickUpDelay(), "the dropped sword cannot be snatched back at once");
        h.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "the club still hits");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void battleClubDisarmHasACooldown(GameTestHelper h) {
        ServerPlayer player = holding(h, club(), InteractionHand.MAIN_HAND);
        Zombie first = armedZombie(h, 1, 3);
        Zombie second = armedZombie(h, 3, 3);

        player.attack(first);
        player.attack(second);

        h.assertTrue(first.getMainHandItem().isEmpty(), "the first hit disarms");
        h.assertFalse(second.getMainHandItem().isEmpty(), "a second hit inside the cooldown must not disarm");
        h.assertTrue(player.getCooldowns().isOnCooldown(WaterItems.BATTLE_CLUB.get()), "the club is on cooldown");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void battleClubHittingAnEmptyHandKeepsTheNotchReady(GameTestHelper h) {
        ServerPlayer player = holding(h, club(), InteractionHand.MAIN_HAND);
        Zombie unarmed = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 3));
        Zombie armed = armedZombie(h, 3, 3);

        player.attack(unarmed);
        h.assertFalse(player.getCooldowns().isOnCooldown(WaterItems.BATTLE_CLUB.get()),
                "nothing was hooked, so the notch must not go on cooldown");
        player.attack(armed);
        h.assertTrue(armed.getMainHandItem().isEmpty(), "the next armed enemy is still disarmed");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void jawBladeSensesAMovingIntruder(GameTestHelper h) {
        ServerPlayer player = holding(h, jawBlade(), InteractionHand.MAIN_HAND);
        h.assertTrue(JawBladeItem.senseWithin(player, testBox(h)) == 0, "setup: nothing nearby yet");
        h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(10, 1, 9));
        int felt = JawBladeItem.senseWithin(player, testBox(h));
        h.assertTrue(felt == 1, "the jaw blade must feel the zombie's vibrations (felt " + felt + ")");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void jawBladeCannotFeelASneakingIntruder(GameTestHelper h) {
        ServerPlayer player = holding(h, jawBlade(), InteractionHand.OFF_HAND);
        Zombie sneaker = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 1, 6));
        sneaker.setShiftKeyDown(true);
        h.assertTrue(JawBladeItem.senseWithin(player, testBox(h)) == 0, "sneaking muffles vibrations");
        sneaker.setShiftKeyDown(false);
        h.assertTrue(JawBladeItem.senseWithin(player, testBox(h)) == 1, "control: the same zombie walking is felt");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void jawBladeReachEndsAtSixteenBlocks(GameTestHelper h) {
        floor(h, Blocks.STONE);
        ServerPlayer player = caster(h, 0, 1, 0, 0f, 0f);
        player.setItemInHand(InteractionHand.MAIN_HAND, jawBlade());
        h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(15, 1, 11)); // ~18.6 blocks away, inside the plot
        int felt = JawBladeItem.senseWithin(player, testBox(h));
        h.assertTrue(felt == 0, "beyond " + JawBladeItem.SENSE_RADIUS + " blocks nothing is felt (felt " + felt + ")");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void jawBladeHumsOnlyInTheHand(GameTestHelper h) {
        ServerPlayer player = holding(h, jawBlade(), InteractionHand.MAIN_HAND);
        ItemStack inMain = player.getMainHandItem();
        h.assertTrue(JawBladeItem.isHeld(player, inMain), "held in the main hand");
        ItemStack inOff = jawBlade();
        player.setItemInHand(InteractionHand.OFF_HAND, inOff);
        h.assertTrue(JawBladeItem.isHeld(player, inOff), "held in the off hand");
        ItemStack stowed = jawBlade();
        player.getInventory().setItem(20, stowed);
        h.assertFalse(JawBladeItem.isHeld(player, stowed), "a jaw blade in the pack does not hum");
        h.succeed();
    }
}
