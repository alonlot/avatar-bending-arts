package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.AirballGoalBlock;
import com.avatarbending.block.air.entity.AirballGoalBlockEntity;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.temple.TierLadder;
import com.avatarbending.core.air.temple.TrialAttempt.Outcome;
import com.avatarbending.core.air.temple.TrialKind;
import com.avatarbending.entity.air.AirballEntity;
import com.avatarbending.registry.AirBlocks;
import com.avatarbending.registry.AirEntities;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.AirTrialTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirballGameTests {
    private AirballGameTests() {}

    @GameTest(template = "empty", batch = "airball")
    public static void airbendingPushesTheBall(GameTestHelper h) {
        AirTestKit.floor(h);
        ServerPlayer p = AirTestKit.airbender(h, 2.5, 1, 6.5, MasteryTier.NOVICE);
        AirballEntity ball = h.spawn(AirEntities.AIRBALL.get(), new BlockPos(3, 1, 6));
        double x0 = ball.getX();
        h.assertTrue(ball.pushByAir(new Vec3(1.0, 0.2, 0), p), "a finite push is accepted");
        h.assertFalse(ball.pushByAir(new Vec3(Double.NaN, 0, 0), p), "a NaN push is rejected");
        h.assertTrue(ball.lastPusher(h.getLevel()).map(sp -> sp == p).orElse(false), "the bender is credited");
        h.runAtTickTime(6, () -> {
            h.assertTrue(ball.getX() - x0 > 2.0, "the ball travels with the gust (moved " + (ball.getX() - x0) + ")");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "airball")
    public static void theBallBouncesOffAWall(GameTestHelper h) {
        AirTestKit.floor(h);
        for (int y = 1; y <= 3; y++) for (int z = 0; z < 12; z++) h.setBlock(10, y, z, Blocks.STONE);
        AirballEntity ball = h.spawn(AirEntities.AIRBALL.get(), new BlockPos(5, 1, 6));
        ball.setDeltaMovement(0.8, 0, 0);
        h.succeedWhen(() -> h.assertTrue(ball.getDeltaMovement().x < 0,
                "spec 7 'maximum elasticity': the ball must come back off the wall"));
    }

    @GameTest(template = "empty", batch = "airball")
    public static void enteringTheGoalScoresForTheLastBender(GameTestHelper h) {
        AirTestKit.floor(h);
        BlockPos goal = new BlockPos(1, 1, 6);
        h.setBlock(goal, AirBlocks.AIRBALL_GOAL.get().defaultBlockState().setValue(AirballGoalBlock.FACING, Direction.EAST));
        ServerPlayer p = AirTestKit.airbender(h, 5.5, 1, 6.5, MasteryTier.NOVICE);
        AirTestKit.use(h, goal, p);
        h.assertTrue(AirTrialTracker.active(p).map(a -> a.kind() == TrialKind.AIRBALL).orElse(false),
                "right-clicking the goal starts an airball tier");
        AirballGoalBlockEntity be = (AirballGoalBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(goal));
        h.assertTrue(be.ball() != null, "a ball is put in play");
        AirballEntity ball = (AirballEntity) h.getLevel().getEntity(be.ball());

        ball.pushByAir(Vec3.ZERO, p);               // p bent it last
        Vec3 in = h.absoluteVec(new Vec3(1.5, 1.0, 6.5));
        ball.resetTo(in);                            // resting inside the goal's cell
        ball.pushByAir(Vec3.ZERO, p);

        h.succeedWhen(() -> {
            h.assertTrue(AirTrialTracker.lastOutcome(p).orElse(null) == Outcome.PASSED,
                    "one goal passes airball level 1");
            h.assertTrue(AirAccess.isTierCleared(p, TierLadder.index(TrialKind.AIRBALL, 0)), "tier recorded");
            h.assertTrue(be.isSpinning(), "the goal spins when struck (spec 8)");
            h.assertTrue(ball.getX() > in.x + 5, "the ball went home down the court");
        });
    }
}
