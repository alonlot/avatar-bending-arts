package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.CourseKind;
import com.avatarbending.block.air.TrialCheckpointBlock;
import com.avatarbending.block.air.TrialHazardBlock;
import com.avatarbending.block.air.TrialMatBlock;
import com.avatarbending.core.Element;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirCourseGameTests {
    private static final BlockPos START = new BlockPos(1, 1, 1);
    private static final BlockPos FINISH = new BlockPos(12, 1, 1);

    private AirCourseGameTests() {}

    private static BlockState mat(CourseKind kind, TrialMatBlock.Role role) {
        return AirBlocks.TRIAL_MAT.get().defaultBlockState().setValue(TrialMatBlock.KIND, kind)
                .setValue(TrialMatBlock.ROLE, role);
    }

    private static BlockState marker(TrialCheckpointBlock.Marker m, int index) {
        return AirBlocks.TRIAL_CHECKPOINT.get().defaultBlockState()
                .setValue(TrialCheckpointBlock.MARKER, m).setValue(TrialCheckpointBlock.INDEX, index);
    }

    private static BlockState hazard(TrialHazardBlock.Hazard hz) {
        return AirBlocks.TRIAL_HAZARD.get().defaultBlockState().setValue(TrialHazardBlock.HAZARD, hz);
    }

    @GameTest(template = "empty", batch = "aircourse")
    public static void sandbagContactEndsTheObstacleRun(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(START, mat(CourseKind.OBSTACLE, TrialMatBlock.Role.START));
        h.setBlock(new BlockPos(5, 1, 1), hazard(TrialHazardBlock.Hazard.SANDBAG));
        ServerPlayer p = AirTestKit.airbender(h, 1.5, 1, 1.5, MasteryTier.NOVICE);

        AirTestKit.use(h, START, p);
        h.assertTrue(AirTrialTracker.active(p).isPresent(), "the start mat must begin an obstacle attempt");
        AirTestKit.inside(h, new BlockPos(5, 1, 1), p);

        h.assertTrue(AirTrialTracker.active(p).isEmpty(), "touching a sand bag must end the attempt");
        h.assertTrue(AirTrialTracker.lastOutcome(p).orElse(null) == Outcome.FAILED_CONTACT,
                "the outcome must be FAILED_CONTACT, got " + AirTrialTracker.lastOutcome(p));
        h.assertFalse(AirAccess.isTierCleared(p, TierLadder.index(TrialKind.OBSTACLE_COURSE, 0)),
                "a failed run clears nothing");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "aircourse")
    public static void reachingTheFinishMatClearsTheTier(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(START, mat(CourseKind.OBSTACLE, TrialMatBlock.Role.START));
        h.setBlock(FINISH, mat(CourseKind.OBSTACLE, TrialMatBlock.Role.FINISH));
        ServerPlayer p = AirTestKit.airbender(h, 1.5, 1, 1.5, MasteryTier.NOVICE);

        AirTestKit.use(h, START, p);
        AirTestKit.inside(h, FINISH, p);

        h.assertTrue(AirTrialTracker.lastOutcome(p).orElse(null) == Outcome.PASSED, "finish in time must pass");
        h.assertTrue(AirAccess.isTierCleared(p, TierLadder.index(TrialKind.OBSTACLE_COURSE, 0)),
                "obstacle course level 1 must be recorded in AirData");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "aircourse")
    public static void sixClearedTiersMakeAnAdept(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(START, mat(CourseKind.OBSTACLE, TrialMatBlock.Role.START));
        h.setBlock(FINISH, mat(CourseKind.OBSTACLE, TrialMatBlock.Role.FINISH));
        ServerPlayer p = AirTestKit.airbender(h, 1.5, 1, 1.5, MasteryTier.NOVICE);
        AirTestKit.clearTiers(p, 5); // gates 1-4, pole field 1

        AirTestKit.use(h, START, p);
        AirTestKit.inside(h, FINISH, p);

        h.assertTrue(AirAccess.clearedTierCount(p) == 6, "six tiers cleared");
        h.assertTrue(AirTestKit.bender(p).getTier() == MasteryTier.ADEPT, "R-ADEPT: 6 tiers promote to Adept");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "aircourse")
    public static void barredPlayersCannotBeginAndRunningTrialsPause(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(START, mat(CourseKind.OBSTACLE, TrialMatBlock.Role.START));
        ServerPlayer barred = AirTestKit.airbender(h, 1.5, 1, 1.5, MasteryTier.NOVICE);
        AirAccess.setBarred(barred, true);
        AirTestKit.use(h, START, barred);
        h.assertTrue(AirTrialTracker.active(barred).isEmpty(), "spec 8: the ladder pauses for the barred");

        ServerPlayer later = AirTestKit.airbender(h, 1.5, 1, 1.5, MasteryTier.NOVICE);
        AirTestKit.use(h, START, later);
        h.assertTrue(AirTrialTracker.active(later).isPresent(), "setup: attempt running");
        AirAccess.setBarred(later, true);
        AirTrialTracker.tick(later);
        h.assertTrue(AirTrialTracker.lastOutcome(later).orElse(null) == Outcome.ABANDONED,
                "being barred mid-attempt sets the attempt aside");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "aircourse")
    public static void onlyAirbendersRunCourses(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(START, mat(CourseKind.OBSTACLE, TrialMatBlock.Role.START));
        ServerPlayer fire = AirTestKit.player(h, 1.5, 1, 1.5);
        AirTestKit.bender(fire).forceElement(Element.FIRE);
        ServerPlayer none = AirTestKit.player(h, 1.5, 1, 1.5);
        AirTestKit.use(h, START, fire);
        AirTestKit.use(h, START, none);
        h.assertTrue(AirTrialTracker.active(fire).isEmpty(), "a firebender cannot run the obstacle course");
        h.assertTrue(AirTrialTracker.active(none).isEmpty(), "a non-bender may only attempt the gates");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "aircourse")
    public static void poleFieldCountsDistinctCapsAndTheGroundFails(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(START, mat(CourseKind.POLE_FIELD, TrialMatBlock.Role.START));
        for (int i = 0; i < 6; i++) h.setBlock(new BlockPos(3 + i, 3, 3), marker(TrialCheckpointBlock.Marker.POLE_CAP, i));
        h.setBlock(new BlockPos(3, 1, 6), hazard(TrialHazardBlock.Hazard.POLE_GROUND));

        ServerPlayer p = AirTestKit.airbender(h, 1.5, 1, 1.5, MasteryTier.NOVICE);
        AirTestKit.use(h, START, p);
        AirTestKit.stepOn(h, new BlockPos(3, 3, 3), p);
        AirTestKit.stepOn(h, new BlockPos(3, 3, 3), p); // same cap twice
        h.assertTrue(AirTrialTracker.active(p).map(a -> a.progress()).orElse(-1) == 1, "the same cap counts once");
        for (int i = 1; i < 6; i++) AirTestKit.stepOn(h, new BlockPos(3 + i, 3, 3), p);
        h.assertTrue(AirTrialTracker.lastOutcome(p).orElse(null) == Outcome.PASSED, "six distinct caps pass level 1");

        ServerPlayer faller = AirTestKit.airbender(h, 1.5, 1, 1.5, MasteryTier.NOVICE);
        AirTestKit.use(h, START, faller);
        AirTestKit.stepOn(h, new BlockPos(3, 1, 6), faller);
        h.assertTrue(AirTrialTracker.lastOutcome(faller).orElse(null) == Outcome.FAILED_CONTACT,
                "touching the pole-field floor fails");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "aircourse")
    public static void windHallwayRingsNeedTheGlider(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(START, mat(CourseKind.GLIDE, TrialMatBlock.Role.START));
        for (int i = 0; i < 4; i++) h.setBlock(new BlockPos(3 + 2 * i, 2, 5), marker(TrialCheckpointBlock.Marker.WIND_RING, i));

        ServerPlayer walker = AirTestKit.airbender(h, 1.5, 1, 1.5, MasteryTier.NOVICE);
        AirTestKit.use(h, START, walker);
        AirTestKit.inside(h, new BlockPos(3, 2, 5), walker);
        h.assertTrue(AirTrialTracker.lastOutcome(walker).orElse(null) == Outcome.FAILED_CONTACT,
                "running through the rings is not gliding them");

        ServerPlayer glider = AirTestKit.airbender(h, 1.5, 1, 1.5, MasteryTier.NOVICE);
        AirAccess.setGliding(glider, true);
        AirTestKit.use(h, START, glider);
        for (int i = 0; i < 4; i++) AirTestKit.inside(h, new BlockPos(3 + 2 * i, 2, 5), glider);
        h.assertTrue(AirTrialTracker.lastOutcome(glider).orElse(null) == Outcome.PASSED,
                "four rings in order on the glider pass level 1");
        h.assertTrue(AirAccess.isTierCleared(glider, TierLadder.index(TrialKind.WIND_HALLWAY_GLIDE, 0)), "tier recorded");
        h.succeed();
    }
}
