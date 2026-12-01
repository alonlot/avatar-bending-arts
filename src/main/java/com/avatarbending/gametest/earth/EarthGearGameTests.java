package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.MetalbendingEligibility;
import com.avatarbending.item.earth.EarthMeleeWeaponItem;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.EarthArmorEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The four Plan 3D items Plan 3B's abilities consume (WAR_HAMMER, SI_WONG_SANDBENDER_HELMET,
 * METAL_CABLE_SPOOL, METEORITE_INGOT), exercised through their real item code on real players.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthGearGameTests {
    private EarthGearGameTests() {}

    /** Equip a stack in the main hand and apply its attribute modifiers, as LivingEntity#tick's
     *  equipment-change pass does for a live player. */
    private static void wield(ServerPlayer player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.getAttributes().addTransientAttributeModifiers(stack.getAttributeModifiers(EquipmentSlot.MAINHAND));
    }

    @GameTest(template = "empty", batch = "earth_gear")
    public static void theWarHammerHitsHardReachesFurtherAndThrowsTargetsBack(GameTestHelper helper) {
        ServerPlayer gow = EarthEquipmentTestSupport.detached(helper, 2, 1, 2, 0f, 0f);
        double baseDamage = gow.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double baseReach = gow.getAttributeValue(ForgeMod.ENTITY_REACH.get());
        double baseKnock = gow.getAttributeValue(Attributes.ATTACK_KNOCKBACK);
        wield(gow, new ItemStack(EarthItems.WAR_HAMMER.get()));

        // 7 + the iron tier's 2 on top of the fist's 1: an axe-class blow
        helper.assertTrue(Math.abs(gow.getAttributeValue(Attributes.ATTACK_DAMAGE) - (baseDamage + 9.0)) < 1e-6,
                "war hammer damage: expected base+9, got " + gow.getAttributeValue(Attributes.ATTACK_DAMAGE));
        helper.assertTrue(Math.abs(gow.getAttributeValue(ForgeMod.ENTITY_REACH.get()) - (baseReach + 0.5)) < 1e-6,
                "war hammer reach: expected +0.5 blocks of forge:entity_reach");
        helper.assertTrue(Math.abs(gow.getAttributeValue(Attributes.ATTACK_KNOCKBACK) - (baseKnock + 1.0)) < 1e-6,
                "war hammer knockback: expected +1");
        helper.assertTrue(gow.getAttributeValue(Attributes.ATTACK_SPEED) < 1.0,
                "a war hammer swings slowly (attack speed below 1/s)");
        helper.assertTrue(EarthItems.WAR_HAMMER.get() instanceof EarthMeleeWeaponItem, "registered as the earth melee weapon");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_gear")
    public static void theWarHammerWearsDownWithEachBlow(GameTestHelper helper) {
        ServerPlayer gow = EarthEquipmentTestSupport.detached(helper, 2, 1, 2, 0f, 0f);
        ItemStack hammer = new ItemStack(EarthItems.WAR_HAMMER.get());
        wield(gow, hammer);
        var pig = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.PIG, 3, 1, 2);
        hammer.getItem().hurtEnemy(hammer, pig, gow);
        helper.assertTrue(hammer.getDamageValue() == 1, "one blow costs one point of durability");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_gear")
    public static void theSandbenderHeadWrapIsImmuneToDustBlindness(GameTestHelper helper) {
        ServerPlayer sandbender = EarthEquipmentTestSupport.detached(helper, 2, 1, 2, 0f, 0f);
        helper.assertFalse(EarthArmorEffects.immuneToDustBlind(sandbender), "bare-headed: dust blinds");

        sandbender.setItemSlot(EquipmentSlot.HEAD, new ItemStack(EarthItems.SI_WONG_SANDBENDER_HELMET.get()));
        helper.assertTrue(EarthArmorEffects.immuneToDustBlind(sandbender), "head wrap and goggles: immune");

        sandbender.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        helper.assertFalse(EarthArmorEffects.immuneToDustBlind(sandbender), "an iron helmet has no goggles");

        sandbender.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        sandbender.setItemSlot(EquipmentSlot.CHEST, new ItemStack(EarthItems.SI_WONG_SANDBENDER_CHESTPLATE.get()));
        sandbender.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.SI_WONG_SANDBENDER_HELMET.get()));
        helper.assertFalse(EarthArmorEffects.immuneToDustBlind(sandbender), "the wrap only works when worn on the head");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_gear")
    public static void theSandbenderSetIsWearableArmor(GameTestHelper helper) {
        ArmorItem helmet = (ArmorItem) EarthItems.SI_WONG_SANDBENDER_HELMET.get();
        helper.assertTrue(helmet.getEquipmentSlot() == EquipmentSlot.HEAD, "the head wrap goes on the head");
        helper.assertTrue(((ArmorItem) EarthItems.SI_WONG_SANDBENDER_BOOTS.get()).getEquipmentSlot() == EquipmentSlot.FEET,
                "foot wraps on the feet");
        helper.assertTrue(helmet.getMaterial().getName().equals("avatarbending:si_wong_sandbender"),
                "the material name must carry the namespace or the worn texture is missing");
        int total = 0;
        for (var piece : new net.minecraft.world.item.Item[]{EarthItems.SI_WONG_SANDBENDER_HELMET.get(),
                EarthItems.SI_WONG_SANDBENDER_CHESTPLATE.get(), EarthItems.SI_WONG_SANDBENDER_LEGGINGS.get(),
                EarthItems.SI_WONG_SANDBENDER_BOOTS.get()}) {
            total += ((ArmorItem) piece).getDefense();
        }
        helper.assertTrue(total == 7, "light desert cloth: leather-class protection (7), got " + total);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_gear")
    public static void theCableSpoolIsMetalAMetalbenderCanCarry(GameTestHelper helper) {
        ItemStack spool = new ItemStack(EarthItems.METAL_CABLE_SPOOL.get());
        helper.assertTrue(spool.getMaxStackSize() == 16, "spools stack to 16");
        ServerPlayer toph = EarthEquipmentTestSupport.detached(helper, 2, 1, 2, 0f, 0f);
        toph.setItemInHand(InteractionHand.OFF_HAND, spool);
        helper.assertTrue(toph.isHolding(EarthItems.METAL_CABLE_SPOOL.get()),
                "Plan 3B's grapple reads isHolding(METAL_CABLE_SPOOL) from either hand");
        helper.succeed();
    }

    private static BlockPos ironDoor(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        BlockState lower = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
        helper.setBlock(new BlockPos(4, 1, 4), lower);
        helper.setBlock(new BlockPos(4, 2, 4), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        return helper.absolutePos(new BlockPos(4, 1, 4));
    }

    private static void pick(ServerPlayer player, BlockPos lock) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.METEORITE_INGOT.get()));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(lock), Direction.NORTH, lock, false);
        EarthItems.METEORITE_INGOT.get().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }

    private static ServerPlayer metalbender(GameTestHelper helper) {
        ServerPlayer player = EarthEquipmentTestSupport.networked(helper, 4.5, 1, 2.5, 0f, 0f);
        EarthEquipmentTestSupport.bend(player, Element.EARTH, MasteryTier.MASTER)
                .learn(MetalbendingEligibility.METALBENDING_ID, Element.EARTH, MasteryTier.MASTER);
        return player;
    }

    @GameTest(template = "empty", batch = "earth_gear")
    public static void aMetalbenderPicksAnIronDoorWithMeteorite(GameTestHelper helper) {
        BlockPos door = ironDoor(helper);
        pick(metalbender(helper), door);
        helper.assertTrue(helper.getLevel().getBlockState(door).getValue(DoorBlock.OPEN), "the lock gives");
        helper.assertTrue(helper.getLevel().getBlockState(door.above()).getValue(DoorBlock.OPEN), "both halves open");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_gear")
    public static void aMetalbenderPicksAnIronTrapdoorWithMeteorite(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        helper.setBlock(new BlockPos(4, 1, 4), Blocks.IRON_TRAPDOOR.defaultBlockState());
        BlockPos trap = helper.absolutePos(new BlockPos(4, 1, 4));
        pick(metalbender(helper), trap);
        helper.assertTrue(helper.getLevel().getBlockState(trap).getValue(TrapDoorBlock.OPEN), "the trapdoor swings open");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_gear")
    public static void meteoriteIsJustMetalToANonMetalbender(GameTestHelper helper) {
        BlockPos door = ironDoor(helper);
        ServerPlayer earthMaster = EarthEquipmentTestSupport.networked(helper, 4.5, 1, 2.5, 0f, 0f);
        EarthEquipmentTestSupport.bend(earthMaster, Element.EARTH, MasteryTier.MASTER);
        pick(earthMaster, door);
        helper.assertFalse(helper.getLevel().getBlockState(door).getValue(DoorBlock.OPEN), "the door stays shut");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_gear")
    public static void meteoriteDoesNothingToAWoodenDoor(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        BlockState lower = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
        helper.setBlock(new BlockPos(4, 1, 4), lower);
        helper.setBlock(new BlockPos(4, 2, 4), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        BlockPos door = helper.absolutePos(new BlockPos(4, 1, 4));
        pick(metalbender(helper), door);
        helper.assertFalse(helper.getLevel().getBlockState(door).getValue(DoorBlock.OPEN),
                "the lockpick is for metal locks; a wooden door is opened by hand");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "earth_gear")
    public static void everyEarthItemIsInACreativeTab(GameTestHelper helper) {
        int listed = 0;
        for (var entry : EarthItems.ITEMS.getEntries()) {
            var item = entry.get();
            var tab = com.avatarbending.world.earth.EarthCreativeTabs.tabOf(item);
            boolean ownedElsewhere = item instanceof net.minecraft.world.item.SpawnEggItem
                    || entry.getId().getPath().startsWith("scroll_");
            helper.assertTrue(ownedElsewhere == (tab == com.avatarbending.world.earth.EarthCreativeTabs.Tab.NONE),
                    entry.getId() + " must be in exactly one creative tab (got " + tab + ")");
            if (item instanceof ArmorItem) {
                helper.assertTrue(tab == com.avatarbending.world.earth.EarthCreativeTabs.Tab.COMBAT, entry.getId() + ": armor is Combat");
            }
            if (!ownedElsewhere) listed++;
        }
        helper.assertTrue(com.avatarbending.world.earth.EarthCreativeTabs.tabOf(EarthItems.KAMA.get())
                == com.avatarbending.world.earth.EarthCreativeTabs.Tab.TOOLS, "the kama is a farming tool");
        helper.assertTrue(com.avatarbending.world.earth.EarthCreativeTabs.tabOf(EarthItems.EARTH_KINGDOM_COIN.get())
                == com.avatarbending.world.earth.EarthCreativeTabs.Tab.INGREDIENTS, "coins are an ingredient");
        helper.assertTrue(com.avatarbending.world.earth.EarthCreativeTabs.tabOf(EarthItems.JENNAMITE_CRYSTAL.get())
                == com.avatarbending.world.earth.EarthCreativeTabs.Tab.BUILDING, "jennamite is a building block");
        helper.assertTrue(listed >= 60, "every earth item is listed (" + listed + ")");
        helper.succeed();
    }
}
