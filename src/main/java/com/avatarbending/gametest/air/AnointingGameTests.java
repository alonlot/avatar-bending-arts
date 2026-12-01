package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.WindChimesBlock;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.registry.AirBlocks;
import com.avatarbending.registry.AirItems;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.AirTempleData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AnointingGameTests {
    private static final BlockPos DAIS = new BlockPos(7, 1, 9);
    private static final BlockPos INCENSE = new BlockPos(4, 1, 7);
    private static final BlockPos BANNER = new BlockPos(11, 1, 9);
    private static final BlockPos CHIMES = new BlockPos(7, 4, 5);

    private AnointingGameTests() {}

    private static void hall(GameTestHelper h, boolean incense) {
        AirTestKit.floor(h);
        h.setBlock(DAIS, AirBlocks.PRESIDING_MASTER.get());
        if (incense) h.setBlock(INCENSE, AirBlocks.INCENSE_BURNER.get());
        h.setBlock(BANNER, AirBlocks.AIR_NOMAD_BANNER.get());
        h.setBlock(CHIMES, AirBlocks.WIND_CHIMES.get());
    }

    private static ServerPlayer candidate(GameTestHelper h, int tiers) {
        ServerPlayer p = AirTestKit.airbender(h, 7.5, 1, 7.5, MasteryTier.ADEPT);
        AirTestKit.clearTiers(p, tiers);
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(AirItems.ANOINTING_ROBE.get()));
        return p;
    }

    @GameTest(batch = "airanointing", template = "empty")
    public static void chimesRungByBentSmokeEndTheCeremony(GameTestHelper h) {
        hall(h, true);
        ServerPlayer p = candidate(h, 36);
        AirTestKit.use(h, DAIS, p);
        h.assertTrue(p.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "the presiding master removes the robe");
        h.assertFalse(AirAccess.isTattooed(p), "not yet -- the chimes end the ceremony");

        ServerPlayer friend = AirTestKit.airbender(h, 5.5, 1, 7.5, MasteryTier.MASTER);
        WindChimesBlock.ringByAir(h.getLevel(), h.absolutePos(CHIMES), friend); // "the other airbenders present"

        h.assertTrue(AirAccess.isTattooed(p), "R-TATTOO: the arrows");
        h.assertTrue(AirTestKit.bender(p).getTier() == MasteryTier.MASTER, "and Master rank");
        h.succeed();
    }

    @GameTest(batch = "airanointing", template = "empty", timeoutTicks = 200)
    public static void thePresidingMasterBendsTheSmokeIfNoOneElseDoes(GameTestHelper h) {
        hall(h, true);
        ServerPlayer p = candidate(h, 36);
        AirTestKit.use(h, DAIS, p);
        h.runAtTickTime(120, () -> {
            h.assertTrue(AirAccess.isTattooed(p), "R-PRESIDING: rung within AUTO_RING_TICKS");
            h.succeed();
        });
    }

    @GameTest(batch = "airanointing", template = "empty")
    public static void thirtyFiveTiersWithoutAnInventionAreRefused(GameTestHelper h) {
        hall(h, true);
        ServerPlayer p = candidate(h, 35);
        AirTestKit.use(h, DAIS, p);
        h.assertFalse(p.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "a refused candidate keeps the robe");
        WindChimesBlock.ringByAir(h.getLevel(), h.absolutePos(CHIMES), null);
        h.assertFalse(AirAccess.isTattooed(p), "and is not anointed");
        h.succeed();
    }

    @GameTest(batch = "airanointing", template = "empty")
    public static void theInventionPathQualifiesAtThirty(GameTestHelper h) {
        hall(h, true);
        ServerPlayer p = candidate(h, 30);
        AirTempleData.get(h.getLevel().getServer()).addInventor(p.getUUID());
        AirTestKit.use(h, DAIS, p);
        WindChimesBlock.ringByAir(h.getLevel(), h.absolutePos(CHIMES), null);
        h.assertTrue(AirAccess.isTattooed(p), "Aang's path: tiers short of 36 plus an invention");
        h.succeed();
    }

    @GameTest(batch = "airanointing", template = "empty")
    public static void theBarredAreNotAnointed(GameTestHelper h) {
        hall(h, true);
        ServerPlayer barred = candidate(h, 36);
        AirAccess.setBarred(barred, true);
        AirTestKit.use(h, DAIS, barred);
        h.assertFalse(barred.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "spec 8: the barred are not anointed");
        h.succeed();
    }

    @GameTest(batch = "airanointing", template = "empty")
    public static void aHallWithoutIncenseIsRefused(GameTestHelper h) {
        hall(h, false);
        ServerPlayer p = candidate(h, 36);
        AirTestKit.use(h, DAIS, p);
        h.assertFalse(p.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "spec 4: the hall is filled with burning incense");
        h.succeed();
    }
}
