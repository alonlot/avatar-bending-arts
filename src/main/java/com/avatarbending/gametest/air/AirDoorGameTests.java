package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.AirDoorBlock;
import com.avatarbending.block.air.AirDoorLockBlock;
import com.avatarbending.block.air.entity.AirDoorLockBlockEntity;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.registry.AirBlocks;
import com.avatarbending.world.air.AirAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirDoorGameTests {
    private static final BlockPos LOCK = new BlockPos(6, 4, 6);
    private static final BlockPos[] DOOR = {
            new BlockPos(5, 1, 6), new BlockPos(6, 1, 6), new BlockPos(7, 1, 6),
            new BlockPos(5, 2, 6), new BlockPos(6, 2, 6), new BlockPos(7, 2, 6),
            new BlockPos(5, 3, 6), new BlockPos(6, 3, 6), new BlockPos(7, 3, 6)};
    private static final BlockPos[] BELLOWS = {
            new BlockPos(3, 1, 5), new BlockPos(3, 2, 5), new BlockPos(9, 1, 5), new BlockPos(9, 2, 5)};

    private AirDoorGameTests() {}

    private static void door(GameTestHelper h, boolean masterOnly) {
        AirTestKit.floor(h);
        for (BlockPos p : DOOR) h.setBlock(p, AirBlocks.AIR_DOOR.get());
        h.setBlock(LOCK, AirBlocks.AIR_DOOR_LOCK.get().defaultBlockState().setValue(AirDoorLockBlock.MASTER_ONLY, masterOnly));
        for (BlockPos b : BELLOWS) h.setBlock(b, AirBlocks.AIR_DOOR_BELLOWS.get());
    }

    private static boolean open(GameTestHelper h) {
        for (BlockPos p : DOOR) if (!h.getBlockState(p).getValue(AirDoorBlock.OPEN)) return false;
        return true;
    }

    private static boolean blast(GameTestHelper h, ServerPlayer p, int times) {
        boolean any = false;
        for (int i = 0; i < times; i++) any |= AirDoorLockBlockEntity.receiveAirbending(h.getLevel(), h.absolutePos(LOCK), p, 1f);
        return any;
    }

    @GameTest(batch = "airdoor", template = "empty")
    public static void anAnyAirbenderDoorOpensForANoviceAfterASustainedBlast(GameTestHelper h) {
        door(h, false);
        ServerPlayer p = AirTestKit.airbender(h, 6.5, 1, 3.5, MasteryTier.NOVICE);
        blast(h, p, 2);
        h.assertFalse(open(h), "two pushes are not a sustained blast");
        blast(h, p, 1);
        h.assertTrue(open(h), "a sustained blast opens every connected door cell");
        h.succeed();
    }

    @GameTest(batch = "airdoor", template = "empty")
    public static void theSanctuaryDoorAnswersOnlyAMaster(GameTestHelper h) {
        door(h, true);
        ServerPlayer adept = AirTestKit.airbender(h, 6.5, 1, 3.5, MasteryTier.ADEPT);
        h.assertFalse(blast(h, adept, 3), "an Adept is refused");
        h.assertFalse(open(h), "and the door stays shut");
        ServerPlayer master = AirTestKit.airbender(h, 6.5, 1, 3.5, MasteryTier.MASTER);
        blast(h, master, 3);
        h.assertTrue(open(h), "a master opens the sanctuary");
        h.succeed();
    }

    @GameTest(batch = "airdoor", template = "empty")
    public static void aBarredMasterFindsTheSanctuaryShutByEitherRoute(GameTestHelper h) {
        door(h, true);
        ServerPlayer master = AirTestKit.airbender(h, 6.5, 1, 3.5, MasteryTier.MASTER);
        AirAccess.setBarred(master, true);
        blast(h, master, 3);
        for (BlockPos b : BELLOWS) AirTestKit.use(h, b, master);
        h.assertFalse(open(h), "spec 8: sanctuary doors stay shut to the barred");
        h.succeed();
    }

    @GameTest(batch = "airdoor", template = "empty")
    public static void aNonBenderCannotBendTheLockButTheBellowsWork(GameTestHelper h) {
        door(h, true);
        ServerPlayer pilgrim = AirTestKit.player(h, 6.5, 1, 3.5);
        h.assertFalse(blast(h, pilgrim, 3), "a non-bender cannot drive the pipes");
        for (int i = 0; i < 3; i++) AirTestKit.use(h, BELLOWS[i], pilgrim);
        h.assertFalse(open(h), "three bellows are not enough");
        AirTestKit.use(h, BELLOWS[3], pilgrim);
        h.assertTrue(open(h), "R-DOORS: four bellows together open even the sanctuary");
        h.succeed();
    }

    @GameTest(batch = "airdoor", template = "empty")
    public static void handBendingThePipesCostsChi(GameTestHelper h) {
        door(h, false);
        ServerPlayer p = AirTestKit.airbender(h, 6.5, 1, 3.5, MasteryTier.NOVICE);
        float before = AirTestKit.bender(p).chi().get();
        for (int i = 0; i < 3; i++) AirTestKit.use(h, LOCK, p);
        h.assertTrue(open(h), "three manual pushes open an any-airbender door (R-MANUALDOOR)");
        h.assertTrue(before - AirTestKit.bender(p).chi().get() >= 3 * AirDoorLockBlock.MANUAL_CHI - 0.01f,
                "the chi cost is real");
        h.succeed();
    }

    @GameTest(batch = "airdoor", template = "empty", timeoutTicks = 300)
    public static void theDoorClosesItselfAgain(GameTestHelper h) {
        door(h, false);
        ServerPlayer p = AirTestKit.airbender(h, 6.5, 1, 3.5, MasteryTier.NOVICE);
        blast(h, p, 3);
        h.assertTrue(open(h), "setup: open");
        h.runAtTickTime(240, () -> {
            h.assertFalse(open(h), "after OPEN_TICKS the door closes");
            h.succeed();
        });
    }
}
