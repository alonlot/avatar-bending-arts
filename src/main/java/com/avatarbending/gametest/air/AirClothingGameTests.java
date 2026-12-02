package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.AirClothing;
import com.avatarbending.core.air.AirClothingHandler;
import com.avatarbending.item.air.AirClothingItem;
import com.avatarbending.registry.AirItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Task 6 (Air spec section 6, R-ARMOR): clothing set bonuses reach airbenders only. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirClothingGameTests {

    private AirClothingGameTests() {}

    private static void wearYoungGarb(ServerPlayer p) {
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(AirItems.YOUNG_AIRBENDER_SHAWL.get()));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(AirItems.YOUNG_AIRBENDER_TROUSERS.get()));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(AirItems.YOUNG_AIRBENDER_BOOTS.get()));
    }

    @GameTest(template = "empty")
    public static void youngGarbSpeedsUpAnAirbenderButNotANonBender(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        ServerPlayer plain = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        AirTestSupport.makeNonBender(plain);
        wearYoungGarb(bender);
        wearYoungGarb(plain);

        AirClothingHandler.refresh(bender);
        AirClothingHandler.refresh(plain);

        var mod = bender.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(AirClothingHandler.SPEED_MODIFIER_ID);
        helper.assertTrue(mod != null && Math.abs(mod.getAmount() - 0.10) < 1e-6,
                "a full garb gives an airbender +10% speed");
        helper.assertTrue(plain.getAttribute(Attributes.MOVEMENT_SPEED)
                .getModifier(AirClothingHandler.SPEED_MODIFIER_ID) == null, "robes do nothing for a non-bender");

        bender.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        bender.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        bender.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        AirClothingHandler.refresh(bender);
        helper.assertTrue(bender.getAttribute(Attributes.MOVEMENT_SPEED)
                .getModifier(AirClothingHandler.SPEED_MODIFIER_ID) == null, "taking the clothes off removes it");
        helper.succeed();
    }

    /**
     * Batch-2 review n1: putting the garb on takes effect at once through the equipment-change
     * event, and the once-a-second refresh leaves an unchanged modifier alone.
     */
    @GameTest(template = "empty")
    public static void dressingAppliesSpeedAtOnceAndAnUnchangedBonusIsNotRewritten(GameTestHelper helper) {
        ServerPlayer bender = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(bender);
        wearYoungGarb(bender);
        ItemStack boots = bender.getItemBySlot(EquipmentSlot.FEET);

        MinecraftForge.EVENT_BUS.post(new LivingEquipmentChangeEvent(bender, EquipmentSlot.FEET, ItemStack.EMPTY, boots));

        var speed = bender.getAttribute(Attributes.MOVEMENT_SPEED);
        var applied = speed.getModifier(AirClothingHandler.SPEED_MODIFIER_ID);
        helper.assertTrue(applied != null && Math.abs(applied.getAmount() - 0.10) < 1e-6,
                "the equipment-change event applies the garb's speed without waiting for the tick");

        helper.assertFalse(AirClothingHandler.refresh(bender), "nothing changed, so nothing is written");
        helper.assertTrue(speed.getModifier(AirClothingHandler.SPEED_MODIFIER_ID) == applied,
                "the very same modifier stays in place");

        bender.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        MinecraftForge.EVENT_BUS.post(new LivingEquipmentChangeEvent(bender, EquipmentSlot.FEET, boots, ItemStack.EMPTY));
        var partial = speed.getModifier(AirClothingHandler.SPEED_MODIFIER_ID);
        helper.assertTrue(partial != null && partial.getAmount() < applied.getAmount(),
                "taking the boots off lowers the bonus at once");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void youngGarbAddsItsJumpOnTopOfWhateverElseAnAirbenderHas(GameTestHelper helper) {
        ServerPlayer robed = AirTestSupport.networkedPlayer(helper);
        ServerPlayer bare = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(robed);
        AirTestSupport.makeAirBender(bare);
        wearYoungGarb(robed);

        MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingJumpEvent(robed));
        MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingJumpEvent(bare));

        double extra = robed.getDeltaMovement().y - bare.getDeltaMovement().y;
        helper.assertTrue(Math.abs(extra - AirClothing.fullSet(AirClothing.Garment.YOUNG_GARB).jumpBoost()) < 1e-6,
                "the garb's jump bonus is applied exactly once (got " + extra + ")");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void monkRobesGiveAttachmentResistanceAndNunRobesMatch(GameTestHelper helper) {
        ServerPlayer monk = AirTestSupport.networkedPlayer(helper);
        ServerPlayer nun = AirTestSupport.networkedPlayer(helper);
        AirTestSupport.makeAirBender(monk);
        AirTestSupport.makeAirBender(nun);
        monk.setItemSlot(EquipmentSlot.CHEST, new ItemStack(AirItems.MONK_ROBE.get()));
        monk.setItemSlot(EquipmentSlot.LEGS, new ItemStack(AirItems.MONK_TROUSERS.get()));
        nun.setItemSlot(EquipmentSlot.CHEST, new ItemStack(AirItems.NUN_ROBE.get()));
        nun.setItemSlot(EquipmentSlot.LEGS, new ItemStack(AirItems.NUN_TROUSERS.get()));

        float monkRes = AirClothingHandler.bonusFor(monk).attachmentResistance();
        helper.assertTrue(monkRes > 0f, "monk's robes resist attachment");
        helper.assertTrue(monkRes == AirClothingHandler.bonusFor(nun).attachmentResistance(), "nun's robes match");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nunAndMonkRobesUseDifferentTexturesAndNearZeroArmour(GameTestHelper helper) {
        ServerPlayer p = AirTestSupport.networkedPlayer(helper);
        AirClothingItem monk = (AirClothingItem) AirItems.MONK_ROBE.get();
        AirClothingItem nun = (AirClothingItem) AirItems.NUN_ROBE.get();
        String monkTex = monk.getArmorTexture(new ItemStack(monk), p, EquipmentSlot.CHEST, null);
        String nunTex = nun.getArmorTexture(new ItemStack(nun), p, EquipmentSlot.CHEST, null);
        helper.assertTrue("avatarbending:textures/models/armor/garments/monk_robe.png".equals(monkTex), "monk texture: " + monkTex);
        helper.assertTrue("avatarbending:textures/models/armor/garments/nun_robe.png".equals(nunTex), "nun texture: " + nunTex);
        helper.assertTrue(monk.getDefense() <= 1 && nun.getDefense() == monk.getDefense(),
                "there is no Air Nomad armour (R-ARMOR)");
        String legs = ((AirClothingItem) AirItems.MONK_TROUSERS.get())
                .getArmorTexture(new ItemStack(AirItems.MONK_TROUSERS.get()), p, EquipmentSlot.LEGS, null);
        helper.assertTrue("avatarbending:textures/models/armor/garments/monk_skirt.png".equals(legs),
                "leggings use the sculpted robe skirt: " + legs);
        helper.succeed();
    }
}
