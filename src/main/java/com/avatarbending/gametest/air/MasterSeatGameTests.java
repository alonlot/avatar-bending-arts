package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Ability;
import com.avatarbending.block.air.MasterSeatBlock;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.temple.MasterBrackets;
import com.avatarbending.registry.AirBlocks;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.AirTempleData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * The seat's lookup is injected: Plan 4B's abilities may not exist yet, so the tests supply
 * stand-ins with the ids and tiers ruling R-BRACKET-TIER prescribes. MasterSeatBlock.teach is the
 * real production method; only the registry it reads from is the test's.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class MasterSeatGameTests {
    private static final BlockPos SEAT = new BlockPos(6, 1, 6);

    private record StandIn(String id, MasteryTier requiredTier) implements Ability {
        @Override public Element element() { return Element.AIR; }
        @Override public float chiCost() { return 0f; }
        @Override public int cooldownTicks() { return 0; }
    }

    private static final Function<String, Optional<Ability>> LOOKUP = id -> Optional.of(
            new StandIn(id, id.equals(MasterBrackets.YANGCHEN) ? MasteryTier.MASTER : MasteryTier.ADEPT));

    private MasterSeatGameTests() {}

    @GameTest(template = "empty", batch = "airseat")
    public static void oneTechniquePerSixTiers(GameTestHelper h) {
        AirTestKit.floor(h);
        ServerPlayer p = AirTestKit.airbender(h, 6.5, 1, 4.5, MasteryTier.ADEPT);
        AirTestKit.clearTiers(p, 12);
        List<String> taught = MasterSeatBlock.teach(p, LOOKUP);
        h.assertTrue(taught.equals(List.of("avatarbending:air_scooter", "avatarbending:air_spout")),
                "twelve tiers earn two brackets, got " + taught);
        h.assertFalse(AirTestKit.bender(p).hasLearned("avatarbending:tornado"), "not the third");
        h.assertTrue(MasterSeatBlock.teach(p, LOOKUP).isEmpty(), "a second visit teaches nothing new");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "airseat")
    public static void yangchensTechniqueIsForTheAnointedOnly(GameTestHelper h) {
        AirTestKit.floor(h);
        ServerPlayer adept = AirTestKit.airbender(h, 6.5, 1, 4.5, MasteryTier.ADEPT);
        AirTestKit.clearTiers(adept, 36);
        MasterSeatBlock.teach(adept, LOOKUP);
        h.assertFalse(AirTestKit.bender(adept).hasLearned(MasterBrackets.YANGCHEN), "R-SUFFOCATE: not before anointing");

        ServerPlayer master = AirTestKit.airbender(h, 6.5, 1, 4.5, MasteryTier.MASTER);
        AirAccess.setTattooed(master, true);
        MasterSeatBlock.teach(master, LOOKUP);
        h.assertTrue(AirTestKit.bender(master).hasLearned(MasterBrackets.YANGCHEN), "the anointed learn it");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "airseat")
    public static void theSeatRefusesTheBarred(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(SEAT, AirBlocks.MASTER_SEAT.get());
        ServerPlayer p = AirTestKit.airbender(h, 6.5, 1, 4.5, MasteryTier.ADEPT);
        AirTestKit.clearTiers(p, 36);
        AirAccess.setBarred(p, true);
        AirTestKit.use(h, SEAT, p);
        // the right-click above reads the real registry, where 4B's ids may not exist yet, so it
        // would pass even without the refusal; the same visit with stand-in abilities must refuse too
        h.assertTrue(MasterSeatBlock.visit(p, h.absolutePos(SEAT), LOOKUP).isEmpty(),
                "a barred visit teaches nothing even when every technique is registered");
        for (String id : MasterBrackets.ORDER) {
            h.assertFalse(AirTestKit.bender(p).hasLearned(id), "spec 8: the master refuses to teach the barred");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "airseat")
    public static void theInventionPathNeedsThirtyTiersTheScooterAndTheSeat(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(SEAT, AirBlocks.MASTER_SEAT.get());
        ServerPlayer p = AirTestKit.airbender(h, 6.5, 1, 4.5, MasteryTier.ADEPT);
        AirTestKit.clearTiers(p, 29);
        AirTestKit.bender(p).restoreLearned(Set.of(MasterSeatBlock.AIR_SCOOTER)); // setup: 4B may not exist yet
        h.assertFalse(MasterSeatBlock.witnessAirScooter(h.getLevel(), p), "29 tiers are not enough");

        AirAccess.clearTier(p, 29);
        ServerPlayer noScooter = AirTestKit.airbender(h, 6.5, 1, 4.5, MasteryTier.ADEPT);
        AirTestKit.clearTiers(noScooter, 30);
        h.assertFalse(MasterSeatBlock.witnessAirScooter(h.getLevel(), noScooter), "the scooter must actually be known");

        ServerPlayer far = AirTestKit.airbender(h, 15.5, 1, 11.5, MasteryTier.ADEPT);
        AirTestKit.clearTiers(far, 30);
        AirTestKit.bender(far).restoreLearned(Set.of(MasterSeatBlock.AIR_SCOOTER));
        h.assertFalse(MasterSeatBlock.witnessAirScooter(h.getLevel(), far), "it must be performed for the master");

        h.assertTrue(MasterSeatBlock.witnessAirScooter(h.getLevel(), p), "30 tiers + scooter + seat");
        h.assertTrue(AirTempleData.get(h.getLevel().getServer()).isInventor(p.getUUID()), "and it is remembered");
        h.succeed();
    }
}
