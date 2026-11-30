package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.StrawBundleBlock;
import com.avatarbending.block.air.StrawBurnerBlock;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.temple.TierLadder;
import com.avatarbending.core.air.temple.TrialAttempt.Outcome;
import com.avatarbending.core.air.temple.TrialKind;
import com.avatarbending.registry.AirBlocks;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.AirTrialTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirPracticeGameTests {
    private static final BlockPos MAT = new BlockPos(3, 1, 3);
    private static final BlockPos CENTRE = new BlockPos(8, 1, 6);
    private static final BlockPos BURNER = new BlockPos(8, 1, 6);

    private AirPracticeGameTests() {}

    @GameTest(batch = "airpractice", template = "empty", timeoutTicks = 1400)
    public static void stillMeditationPassesAfterItsDuration(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(MAT, AirBlocks.MEDITATION_MAT.get());
        ServerPlayer p = AirTestKit.airbender(h, 3.5, 1.0625, 3.5, MasteryTier.NOVICE);
        AirTestKit.use(h, MAT, p);
        h.onEachTick(() -> AirTrialTracker.tick(p));
        h.runAtTickTime(1230, () -> {
            h.assertTrue(AirTrialTracker.lastOutcome(p).orElse(null) == Outcome.PASSED,
                    "sixty still seconds pass meditation level 1, got " + AirTrialTracker.lastOutcome(p));
            h.assertTrue(AirAccess.isTierCleared(p, TierLadder.index(TrialKind.MEDITATION, 0)), "tier recorded");
            h.succeed();
        });
    }

    @GameTest(batch = "airpractice", template = "empty")
    public static void movingBreaksMeditation(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(MAT, AirBlocks.MEDITATION_MAT.get());
        ServerPlayer p = AirTestKit.airbender(h, 3.5, 1.0625, 3.5, MasteryTier.NOVICE);
        AirTestKit.use(h, MAT, p);
        var abs = h.absoluteVec(new Vec3(6.5, 1, 3.5));
        p.moveTo(abs.x, abs.y, abs.z, 0f, 0f);
        AirTrialTracker.tick(p);
        h.assertTrue(AirTrialTracker.lastOutcome(p).orElse(null) == Outcome.FAILED_MOVED, "standing up ends it");
        h.succeed();
    }

    @GameTest(batch = "airpractice", template = "empty")
    public static void barredAirbendersMayStillMeditate(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(MAT, AirBlocks.MEDITATION_MAT.get());
        ServerPlayer p = AirTestKit.airbender(h, 3.5, 1.0625, 3.5, MasteryTier.NOVICE);
        AirAccess.setBarred(p, true);
        AirTestKit.use(h, MAT, p);
        h.assertTrue(AirTrialTracker.active(p).isPresent(),
                "spec 8: restoration is canon-shaped -- meditation stays open to the barred");
        h.succeed();
    }

    @GameTest(batch = "airpractice", template = "empty")
    public static void threeBaguaLapsPassAndStrayingFails(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(CENTRE, AirBlocks.BAGUA_CENTRE.get());
        ServerPlayer walker = AirTestKit.airbender(h, 8.5, 1, 6.5, MasteryTier.NOVICE);
        AirTestKit.use(h, CENTRE, walker);
        h.assertTrue(AirTrialTracker.active(walker).isPresent(),
                "using the centre stone starts a Bagua attempt (last outcome " + AirTrialTracker.lastOutcome(walker).orElse(null) + ")");
        int steps = 0;
        for (int i = 0; i <= 48 && AirTrialTracker.active(walker).isPresent(); i++) {
            double a = i * Math.PI / 8;
            var abs = h.absoluteVec(new Vec3(8.5 + 4 * Math.cos(a), 1, 6.5 + 4 * Math.sin(a)));
            walker.moveTo(abs.x, abs.y, abs.z, 0f, 0f);
            AirTrialTracker.tick(walker);
            steps++;
        }
        var rel = h.relativeVec(walker.position());
        h.assertTrue(AirTrialTracker.lastOutcome(walker).orElse(null) == Outcome.PASSED,
                "three laps pass level 1 (got " + AirTrialTracker.lastOutcome(walker).orElse(null) + " after " + steps
                        + " steps; still active " + AirTrialTracker.active(walker).map(t -> "level " + t.level()
                        + " progress " + t.progress() + " outcome " + t.outcome()).orElse("no") + "; walker at " + rel + ")");

        ServerPlayer stray = AirTestKit.airbender(h, 8.5, 1, 6.5, MasteryTier.NOVICE);
        AirTestKit.use(h, CENTRE, stray);
        var far = h.absoluteVec(new Vec3(8.5 + 7.5, 1, 6.5));
        stray.moveTo(far.x, far.y, far.z, 0f, 0f);
        AirTrialTracker.tick(stray);
        h.assertTrue(AirTrialTracker.lastOutcome(stray).orElse(null) == Outcome.FAILED_STRAYED, "leaving the ring fails");
        h.succeed();
    }

    @GameTest(batch = "airpractice", template = "empty")
    public static void spiralGustPutsOutTheFire(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(BURNER, AirBlocks.STRAW_BURNER.get());
        h.setBlock(BURNER.east(3), AirBlocks.STRAW_BUNDLE.get());
        ServerPlayer p = AirTestKit.airbender(h, 3.5, 1, 6.5, MasteryTier.NOVICE);
        AirTestKit.use(h, BURNER, p);

        boolean consumed = StrawBurnerBlock.onAirGust(h.getLevel(), h.absolutePos(BURNER), p, new Vec3(1, 0, 0), true);

        h.assertTrue(consumed, "a lit burner consumes the gust");
        h.assertFalse(h.getBlockState(BURNER).getValue(StrawBurnerBlock.LIT), "the fire is out");
        h.assertFalse(h.getBlockState(BURNER.east(3)).getValue(StrawBundleBlock.BURNING), "and no straw caught");
        h.assertTrue(AirTrialTracker.lastOutcome(p).orElse(null) == Outcome.PASSED, "one fire passes level 1");
        h.succeed();
    }

    @GameTest(batch = "airpractice", template = "empty")
    public static void straightGustDrivesTheFireIntoTheStraw(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(BURNER, AirBlocks.STRAW_BURNER.get());
        h.setBlock(BURNER.east(3), AirBlocks.STRAW_BUNDLE.get());
        h.setBlock(BURNER.west(3), AirBlocks.STRAW_BUNDLE.get());
        ServerPlayer p = AirTestKit.airbender(h, 3.5, 1, 6.5, MasteryTier.NOVICE);
        AirTestKit.use(h, BURNER, p);

        StrawBurnerBlock.onAirGust(h.getLevel(), h.absolutePos(BURNER), p, new Vec3(1, 0, 0), false);

        h.assertTrue(h.getBlockState(BURNER.east(3)).getValue(StrawBundleBlock.BURNING),
                "a straight gust eastward ignites the eastern bundle");
        h.assertFalse(h.getBlockState(BURNER.west(3)).getValue(StrawBundleBlock.BURNING), "not the one upwind");
        h.assertTrue(AirTrialTracker.lastOutcome(p).orElse(null) == Outcome.FAILED_IGNITED, "the exercise fails");
        h.succeed();
    }
}
