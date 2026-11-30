package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthEquipmentRules;
import com.avatarbending.item.earth.EarthMeleeWeaponItem;
import com.avatarbending.item.earth.HookSwordItem;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.EarthWeaponEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Plan 3D Task 4: the nine Earth Kingdom melee weapons beyond the war hammer (earth spec 6),
 * exercised through their real item code on real players: reach is the genuine
 * {@code forge:entity_reach} attribute, hook swords only hook together in both hands, and the
 * kama is a farming implement first.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthWeaponGameTests {
    private static final String BATCH = "earth_weapons";

    private EarthWeaponGameTests() {}

    /** Equip a stack in the main hand and apply its attribute modifiers, as LivingEntity#tick's
     *  equipment-change pass does for a live player (same as EarthGearGameTests). */
    private static void wield(ServerPlayer player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.getAttributes().addTransientAttributeModifiers(stack.getAttributeModifiers(EquipmentSlot.MAINHAND));
    }

    private static double reach(ServerPlayer player) {
        return player.getAttributeValue(ForgeMod.ENTITY_REACH.get());
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void longWeaponsCarryRealEntityReach(GameTestHelper helper) {
        Map<RegistryObject<Item>, Double> expected = new LinkedHashMap<>();
        expected.put(EarthItems.HAMMER_AND_CHAIN, 2.0);
        expected.put(EarthItems.METEOR_HAMMER, 2.5);
        expected.put(EarthItems.EARTH_ARMY_SPEAR, 1.0);
        expected.put(EarthItems.EARTH_ARMY_POLEARM, 1.5);
        expected.put(EarthItems.EARTH_KINGDOM_DADAO, 0.0);
        expected.put(EarthItems.HOOK_SWORD, 0.0);
        expected.put(EarthItems.KYOSHI_KATANA, 0.0);
        expected.put(EarthItems.EARTH_ARMY_AXE, 0.0);
        expected.put(EarthItems.KAMA, 0.0);
        for (Map.Entry<RegistryObject<Item>, Double> e : expected.entrySet()) {
            ServerPlayer soldier = EarthEquipmentTestSupport.detached(helper, 2, 1, 2, 0f, 0f);
            double base = reach(soldier);
            wield(soldier, new ItemStack(e.getKey().get()));
            double gained = reach(soldier) - base;
            helper.assertTrue(Math.abs(gained - e.getValue()) < 1e-9,
                    e.getKey().getId() + ": expected +" + e.getValue() + " blocks of forge:entity_reach, got +" + gained);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theChainedHammerOutweighsTheMeteorHammerWhichFliesFurther(GameTestHelper helper) {
        ServerPlayer chain = EarthEquipmentTestSupport.detached(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer meteor = EarthEquipmentTestSupport.detached(helper, 4, 1, 2, 0f, 0f);
        wield(chain, new ItemStack(EarthItems.HAMMER_AND_CHAIN.get()));
        wield(meteor, new ItemStack(EarthItems.METEOR_HAMMER.get()));
        double chainDamage = chain.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double meteorDamage = meteor.getAttributeValue(Attributes.ATTACK_DAMAGE);
        helper.assertTrue(chainDamage > meteorDamage,
                "a sledgehammer on a chain hits harder than two small weights: " + chainDamage + " vs " + meteorDamage);
        helper.assertTrue(chain.getAttributeValue(Attributes.ATTACK_SPEED) < meteor.getAttributeValue(Attributes.ATTACK_SPEED),
                "and swings slower");
        helper.assertTrue(reach(chain) >= 5.0 && reach(meteor) > reach(chain),
                "both are medium-distance weapons; the light meteor hammer flies furthest");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void earthArmyIssueUsesTheRealToolClasses(GameTestHelper helper) {
        helper.assertTrue(EarthItems.KAMA.get() instanceof HoeItem, "the kama is a farming sickle (a hoe)");
        helper.assertTrue(EarthItems.EARTH_ARMY_AXE.get() instanceof AxeItem, "the army axe chops wood as an axe does");
        helper.assertTrue(EarthItems.KYOSHI_KATANA.get() instanceof SwordItem, "the katana is a sword (sweeps, cobwebs)");
        helper.assertTrue(EarthItems.HOOK_SWORD.get() instanceof HookSwordItem, "hook swords are their own class");
        for (RegistryObject<Item> item : List.of(EarthItems.HAMMER_AND_CHAIN, EarthItems.METEOR_HAMMER,
                EarthItems.EARTH_ARMY_SPEAR, EarthItems.EARTH_ARMY_POLEARM, EarthItems.EARTH_KINGDOM_DADAO)) {
            helper.assertTrue(item.get() instanceof EarthMeleeWeaponItem, item.getId() + " is an earth melee weapon");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theDadaoChopsHarderThanTheKatanaButSwingsSlower(GameTestHelper helper) {
        ServerPlayer dadao = EarthEquipmentTestSupport.detached(helper, 2, 1, 2, 0f, 0f);
        ServerPlayer katana = EarthEquipmentTestSupport.detached(helper, 4, 1, 2, 0f, 0f);
        wield(dadao, new ItemStack(EarthItems.EARTH_KINGDOM_DADAO.get()));
        wield(katana, new ItemStack(EarthItems.KYOSHI_KATANA.get()));
        helper.assertTrue(dadao.getAttributeValue(Attributes.ATTACK_DAMAGE) > katana.getAttributeValue(Attributes.ATTACK_DAMAGE),
                "the broad chopping blade hits harder");
        helper.assertTrue(dadao.getAttributeValue(Attributes.ATTACK_SPEED) < katana.getAttributeValue(Attributes.ATTACK_SPEED),
                "and swings slower");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void earthWeaponsWearDownWithEachBlow(GameTestHelper helper) {
        ServerPlayer soldier = EarthEquipmentTestSupport.detached(helper, 2, 1, 2, 0f, 0f);
        var pig = helper.spawnWithNoFreeWill(EntityType.PIG, 3, 1, 2);
        for (RegistryObject<Item> item : List.of(EarthItems.HAMMER_AND_CHAIN, EarthItems.METEOR_HAMMER,
                EarthItems.EARTH_ARMY_SPEAR, EarthItems.EARTH_ARMY_POLEARM, EarthItems.HOOK_SWORD,
                EarthItems.EARTH_KINGDOM_DADAO)) {
            ItemStack stack = new ItemStack(item.get());
            soldier.setItemInHand(InteractionHand.MAIN_HAND, stack);
            stack.getItem().hurtEnemy(stack, pig, soldier);
            helper.assertTrue(stack.getDamageValue() == 1, item.getId() + ": one blow costs one point of durability");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void hookSwordsExtendReachOnlyWhenHookedTogether(GameTestHelper helper) {
        ServerPlayer jet = EarthEquipmentTestSupport.detached(helper, 2, 1, 2, 0f, 0f);
        double base = reach(jet);

        jet.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.HOOK_SWORD.get()));
        EarthWeaponEvents.updateHookSwordReach(jet);
        helper.assertTrue(reach(jet) == base, "one hook sword alone does not extend reach");

        jet.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(EarthItems.HOOK_SWORD.get()));
        EarthWeaponEvents.updateHookSwordReach(jet);
        helper.assertTrue(Math.abs(reach(jet) - (base + EarthEquipmentRules.HOOK_SWORD_REACH_BONUS)) < 1e-9,
                "hooked together, the pair doubles its reach: expected " + (base + 1.5) + ", got " + reach(jet));

        EarthWeaponEvents.updateHookSwordReach(jet);
        helper.assertTrue(Math.abs(reach(jet) - (base + EarthEquipmentRules.HOOK_SWORD_REACH_BONUS)) < 1e-9,
                "the bonus is applied once, not stacked every tick");

        jet.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        EarthWeaponEvents.updateHookSwordReach(jet);
        helper.assertTrue(reach(jet) == base, "putting one sword away unhooks the pair and removes the bonus");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aHookSwordDoesNotHookOntoAnotherWeapon(GameTestHelper helper) {
        ServerPlayer jet = EarthEquipmentTestSupport.detached(helper, 2, 1, 2, 0f, 0f);
        double base = reach(jet);
        jet.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.KYOSHI_KATANA.get()));
        jet.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(EarthItems.HOOK_SWORD.get()));
        EarthWeaponEvents.updateHookSwordReach(jet);
        helper.assertTrue(reach(jet) == base, "a hook sword and a katana do not hook together");
        jet.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.HOOK_SWORD.get()));
        jet.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(EarthItems.EARTH_KINGDOM_DADAO.get()));
        EarthWeaponEvents.updateHookSwordReach(jet);
        helper.assertTrue(reach(jet) == base, "nor does a hook sword with a dadao in the off hand");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theKamaTillsSoil(GameTestHelper helper) {
        EarthEquipmentTestSupport.floor(helper, Blocks.STONE);
        helper.setBlock(4, 1, 4, Blocks.DIRT);
        ServerPlayer farmer = EarthEquipmentTestSupport.detached(helper, 4.5, 2, 2.5, 0f, 45f);
        farmer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.KAMA.get()));

        BlockPos dirt = helper.absolutePos(new BlockPos(4, 1, 4));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(dirt).add(0, 0.5, 0), Direction.UP, dirt, false);
        EarthItems.KAMA.get().useOn(new UseOnContext(farmer, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(helper.getBlockState(new BlockPos(4, 1, 4)).is(Blocks.FARMLAND),
                "the kama is a sickle-type farming implement first: dirt becomes farmland");

        BlockPos stone = helper.absolutePos(new BlockPos(6, 0, 4));
        EarthItems.KAMA.get().useOn(new UseOnContext(farmer, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(stone).add(0, 0.5, 0), Direction.UP, stone, false)));
        helper.assertTrue(helper.getBlockState(new BlockPos(6, 0, 4)).is(Blocks.STONE), "stone cannot be tilled");
        helper.succeed();
    }
}
