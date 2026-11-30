package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.WaterChiSampler;
import com.avatarbending.item.water.WaterArmorSets;
import com.avatarbending.registry.WaterItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** Water spec section 4: the canon behaviour of the five Water Tribe armor sets (Plan 2B Task 2). */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterArmorGameTests {
    private WaterArmorGameTests() {}

    private static ItemStack piece(String id) {
        return new ItemStack(WaterItems.armor(id).get());
    }

    private static void wearNorthernSet(ServerPlayer p) {
        p.setItemSlot(EquipmentSlot.HEAD, piece("northern_water_warrior_helmet"));
        p.setItemSlot(EquipmentSlot.CHEST, piece("northern_water_warrior_chestplate"));
        p.setItemSlot(EquipmentSlot.LEGS, piece("northern_water_warrior_leggings"));
        p.setItemSlot(EquipmentSlot.FEET, piece("northern_water_warrior_boots"));
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void parkaMakesTheWearerFreezeImmune(GameTestHelper h) {
        floor(h, Blocks.STONE);
        ServerPlayer p = caster(h, 2, 1, 2, 0f, 0f);
        h.assertTrue(p.canFreeze(), "setup: an unarmored player must be able to freeze");
        p.setItemSlot(EquipmentSlot.CHEST, piece("water_tribe_parka_chestplate"));
        h.assertFalse(p.canFreeze(), "the Water Tribe parka must make its wearer freeze-immune");
        p.setItemSlot(EquipmentSlot.CHEST, piece("wolf_armor_chestplate"));
        h.assertTrue(p.canFreeze(), "wolf armor is not fur-lined: its wearer still freezes");
        p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        p.setItemSlot(EquipmentSlot.HEAD, piece("northern_water_warrior_helmet"));
        h.assertFalse(p.canFreeze(), "the Northern warrior's fur hood is freeze-immune too");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void mukluksWalkOnPowderSnow(GameTestHelper h) {
        floor(h, Blocks.STONE);
        ServerPlayer p = caster(h, 2, 1, 2, 0f, 0f);
        h.assertFalse(PowderSnowBlock.canEntityWalkOnPowderSnow(p), "setup: a barefoot player must sink in powder snow");
        p.setItemSlot(EquipmentSlot.FEET, piece("water_tribe_parka_boots"));
        h.assertTrue(PowderSnowBlock.canEntityWalkOnPowderSnow(p), "mukluks must walk on powder snow");
        p.setItemSlot(EquipmentSlot.FEET, piece("wolf_armor_boots"));
        h.assertFalse(PowderSnowBlock.canEntityWalkOnPowderSnow(p), "only the mukluks walk on powder snow, not every water boot");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void swampArmorGrantsSpeedAndSwimAndParkaDoesNot(GameTestHelper h) {
        var swamp = piece("foggy_swamp_chestplate").getAttributeModifiers(EquipmentSlot.CHEST);
        double speed = swamp.get(Attributes.MOVEMENT_SPEED).stream().mapToDouble(AttributeModifier::getAmount).sum();
        double swim = swamp.get(ForgeMod.SWIM_SPEED.get()).stream().mapToDouble(AttributeModifier::getAmount).sum();
        h.assertTrue(speed > 0.0, "Foggy Swamp armor must add movement speed, got " + speed);
        h.assertTrue(swim > 0.0, "Foggy Swamp armor must add swim speed, got " + swim);
        var southern = piece("southern_warrior_leggings").getAttributeModifiers(EquipmentSlot.LEGS);
        h.assertTrue(southern.containsKey(Attributes.MOVEMENT_SPEED), "the Southern kit is movement-friendly");
        var parka = piece("water_tribe_parka_chestplate").getAttributeModifiers(EquipmentSlot.CHEST);
        h.assertFalse(parka.containsKey(Attributes.MOVEMENT_SPEED), "the heavy parka grants no speed");
        h.assertTrue(parka.containsKey(Attributes.ARMOR), "the parka keeps its vanilla armor points");
        var wrongSlot = piece("foggy_swamp_chestplate").getAttributeModifiers(EquipmentSlot.HEAD);
        h.assertFalse(wrongSlot.containsKey(Attributes.MOVEMENT_SPEED), "bonuses apply only in the piece's own slot");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void northernWarriorFullSetIsDetected(GameTestHelper h) {
        floor(h, Blocks.STONE);
        ServerPlayer p = caster(h, 2, 1, 2, 0f, 0f);
        wearNorthernSet(p);
        h.assertTrue(WaterArmorSets.isNorthernWarriorFullSet(p), "all four pieces are a full set");
        p.setItemSlot(EquipmentSlot.HEAD, piece("water_tribe_parka_helmet"));
        h.assertFalse(WaterArmorSets.isNorthernWarriorFullSet(p), "a mixed set is not the full set");
        h.succeed();
    }

    /** Drift D-5: the detector is wired into Plan A's WaterChiSampler seam, so the night bonus is real. */
    @GameTest(template = TEMPLATE, batch = BATCH_GEAR)
    public static void northernWarriorFullSetFeedsTheNightChiBonus(GameTestHelper h) {
        floor(h, Blocks.STONE);
        ServerPlayer p = caster(h, 2, 1, 2, 0f, 0f);
        wearNorthernSet(p);
        boolean[] bonus = new boolean[2];
        WaterTestPlayers.pinned(h, ordinaryDayTime() + 17000L, false,   // 18000 = midnight, not a full moon
                () -> bonus[0] = WaterChiSampler.inputsFor(p).northernWarriorArmorAtNight());
        WaterTestPlayers.pinned(h, ordinaryDayTime() + 5000L, false,    // 6000 = noon
                () -> bonus[1] = WaterChiSampler.inputsFor(p).northernWarriorArmorAtNight());
        h.assertTrue(bonus[0], "the full Northern warrior set must feed WaterChiConditions' night bonus");
        h.assertFalse(bonus[1], "the Northern warrior bonus is a night bonus only");
        h.succeed();
    }
}
