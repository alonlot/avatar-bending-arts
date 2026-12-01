package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.water.TrainingTargetBlock;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.PostureRhythm;
import com.avatarbending.core.water.WaterScrollForm;
import com.avatarbending.registry.WaterWorldBlocks;
import com.avatarbending.worldgen.water.AwakeningDrill;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Plan C Task 3: Pakku's awakening drill, driven through the real blocks -- the lectern's use and
 * scheduled beat, and each target's use -- on a courtyard built in the arena. Task 10 repeats
 * the passing run on the real pakku_school template.
 *
 * <p>Every test that starts a drill runs in its own batch: the lectern searches 20 blocks for its
 * eight targets, and GameTest instances in one batch stand close enough to see each other's. The
 * refusal tests start none and share {@link #BATCH} (AM-2: never the default batch). No batch here
 * moves the clock or the weather.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AwakeningTrialGameTests {

    public static final String BATCH = "water_world_drill";
    public static final String BATCH_PASS = "water_world_drill_pass";
    public static final String BATCH_WRONG = "water_world_drill_wrong";
    public static final String BATCH_MISS = "water_world_drill_miss";

    /** Enough for 22 beats of 30 ticks plus margin. */
    static final int DRILL_TIMEOUT = WaterScrollForm.FIGURE_COUNT * PostureRhythm.BEAT_TICKS + 200;
    private static final BlockPos LECTERN = new BlockPos(11, 1, 2);

    private AwakeningTrialGameTests() {}

    /** Floor, the lectern facing south, and eight targets (postures 0..7) in a row at z = 8. */
    static void buildCourtyard(GameTestHelper helper) {
        WaterWorldTestSupport.sealedArena(helper);
        WaterWorldTestSupport.floor(helper, 24, 24, Blocks.PACKED_ICE);
        helper.setBlock(LECTERN, WaterWorldBlocks.MASTERS_LECTERN.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        for (int posture = 0; posture < 8; posture++) {
            helper.setBlock(new BlockPos(4 + 2 * posture, 1, 8), WaterWorldBlocks.TRAINING_TARGET.get().defaultBlockState()
                    .setValue(TrainingTargetBlock.POSTURE, posture));
        }
    }

    static List<BlockPos> targets(GameTestHelper helper) {
        return WaterWorldTestSupport.findAll(helper, s -> s.getBlock() instanceof TrainingTargetBlock);
    }

    /** Strikes whichever target is lit, once per lighting, until the student is a waterbender. */
    static void strikeEveryLitTarget(GameTestHelper helper, ServerPlayer student, List<BlockPos> targets) {
        helper.onEachTick(() -> {
            for (BlockPos t : targets) {
                BlockState s = helper.getBlockState(t);
                if (s.getBlock() instanceof TrainingTargetBlock && s.getValue(TrainingTargetBlock.LIT)) {
                    helper.useBlock(t, student);
                    return;
                }
            }
        });
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, timeoutTicks = DRILL_TIMEOUT, batch = BATCH_PASS)
    public static void awakeningDrillAwakensANonBender(GameTestHelper helper) {
        buildCourtyard(helper);
        ServerPlayer student = WaterWorldTestSupport.player(helper);
        List<BlockPos> targets = targets(helper);
        helper.assertTrue(targets.size() == 8, "the courtyard needs all eight posture targets");
        helper.useBlock(LECTERN, student);
        helper.assertTrue(AwakeningDrill.isActive(helper.getLevel(), helper.absolutePos(LECTERN)),
                "using the lectern as a non-bender must begin the drill");
        strikeEveryLitTarget(helper, student, targets);
        helper.succeedWhen(() -> {
            BenderState state = WaterWorldTestSupport.state(student);
            helper.assertTrue(state.getElement() == Element.WATER, "the student must be awakened to water");
            helper.assertTrue(state.getTier() == MasteryTier.NOVICE, "an awakened student starts at Novice");
            helper.assertFalse(AwakeningDrill.isActive(helper.getLevel(), helper.absolutePos(LECTERN)),
                    "the drill must end when it is passed");
        });
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH_WRONG)
    public static void awakeningDrillFailsOnTheWrongTarget(GameTestHelper helper) {
        buildCourtyard(helper);
        ServerPlayer student = WaterWorldTestSupport.player(helper);
        helper.useBlock(LECTERN, student);
        // figure 1 is Beginning Posture (posture 0); strike the Ward-off target (posture 1) instead
        BlockPos wrong = WaterWorldTestSupport.findOne(helper, s -> s.getBlock() instanceof TrainingTargetBlock
                && s.getValue(TrainingTargetBlock.POSTURE) == 1, "posture-1 target");
        helper.useBlock(wrong, student);
        helper.assertFalse(AwakeningDrill.isActive(helper.getLevel(), helper.absolutePos(LECTERN)),
                "a strike on the wrong posture must end the drill");
        helper.assertTrue(WaterWorldTestSupport.state(student).getElement() == Element.NONE,
                "a failed drill must not awaken anyone");
        for (BlockPos t : targets(helper)) {
            helper.assertFalse(helper.getBlockState(t).getValue(TrainingTargetBlock.LIT), "a failed drill puts every target out");
        }
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, timeoutTicks = 200, batch = BATCH_MISS)
    public static void awakeningDrillFailsOnAMissedBeat(GameTestHelper helper) {
        buildCourtyard(helper);
        ServerPlayer student = WaterWorldTestSupport.player(helper);
        helper.useBlock(LECTERN, student);
        helper.runAfterDelay(PostureRhythm.BEAT_TICKS + 10, () -> {
            helper.assertFalse(AwakeningDrill.isActive(helper.getLevel(), helper.absolutePos(LECTERN)),
                    "a beat that passes unstruck must end the drill (the lectern's scheduled tick)");
            helper.assertTrue(WaterWorldTestSupport.state(student).getElement() == Element.NONE,
                    "a failed drill must not awaken anyone");
            helper.succeed();
        });
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void mastersLecternRefusesABloodbender(GameTestHelper helper) {
        buildCourtyard(helper);
        ServerPlayer student = WaterWorldTestSupport.player(helper);
        WaterWorldTestSupport.markBloodbender(student);
        helper.useBlock(LECTERN, student);
        helper.assertFalse(AwakeningDrill.isActive(helper.getLevel(), helper.absolutePos(LECTERN)),
                "the master must refuse a bloodbender (water spec 2.3, ruling P-3)");
        helper.succeed();
    }

    @GameTest(template = WaterWorldTestSupport.ARENA, batch = BATCH)
    public static void mastersLecternDoesNotReawakenABender(GameTestHelper helper) {
        buildCourtyard(helper);
        ServerPlayer firebender = WaterWorldTestSupport.player(helper);
        WaterWorldTestSupport.state(firebender).forceElement(Element.FIRE);
        helper.useBlock(LECTERN, firebender);
        helper.assertFalse(AwakeningDrill.isActive(helper.getLevel(), helper.absolutePos(LECTERN)),
                "awakening is permanent; a bender of another element gets no drill");
        helper.assertTrue(WaterWorldTestSupport.state(firebender).getElement() == Element.FIRE, "still a firebender");
        helper.succeed();
    }
}
