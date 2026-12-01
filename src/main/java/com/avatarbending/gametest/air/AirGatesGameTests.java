package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.CourseKind;
import com.avatarbending.block.air.GatePanelBlock;
import com.avatarbending.block.air.TrialMatBlock;
import com.avatarbending.block.air.entity.GatePanelBlockEntity;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirGatesGameTests {
    private static final BlockPos START = new BlockPos(1, 1, 6);
    private static final BlockPos FINISH = new BlockPos(14, 1, 6);
    private static final BlockPos HUB = new BlockPos(7, 1, 6);

    private AirGatesGameTests() {}

    private static void course(GameTestHelper h) {
        AirTestKit.floor(h);
        h.setBlock(START, AirBlocks.TRIAL_MAT.get().defaultBlockState()
                .setValue(TrialMatBlock.KIND, CourseKind.GATES).setValue(TrialMatBlock.ROLE, TrialMatBlock.Role.START));
        h.setBlock(FINISH, AirBlocks.TRIAL_MAT.get().defaultBlockState()
                .setValue(TrialMatBlock.KIND, CourseKind.GATES).setValue(TrialMatBlock.ROLE, TrialMatBlock.Role.FINISH));
        h.setBlock(HUB, AirBlocks.GATE_PANEL.get());
    }

    private static GatePanelBlockEntity panel(GameTestHelper h) {
        return (GatePanelBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(HUB));
    }

    /** Stand the player on the board's own line, 1 block from the hub: a guaranteed hit. */
    private static void onTheBoard(GameTestHelper h, ServerPlayer p, GatePanelBlockEntity be) {
        Vec3 at = h.absoluteVec(new Vec3(HUB.getX() + 0.5 + Math.cos(be.angle()), 1, HUB.getZ() + 0.5 + Math.sin(be.angle())));
        p.moveTo(at.x, at.y, at.z, 0f, 0f);
    }

    @GameTest(template = "empty", batch = "airgates")
    public static void anyPanelContactEndsTheAttempt(GameTestHelper h) {
        course(h);
        ServerPlayer p = AirTestKit.airbender(h, 1.5, 1, 6.5, MasteryTier.NOVICE);
        AirTestKit.use(h, START, p);
        GatePanelBlockEntity be = panel(h);
        h.assertTrue(be.isSpinning(), "starting a gates attempt sets the course spinning (R-NPC)");

        onTheBoard(h, p, be);
        be.strikeAll(List.of(p));

        h.assertTrue(AirTrialTracker.lastOutcome(p).orElse(null) == Outcome.FAILED_CONTACT,
                "spec 4: any panel contact ends the attempt, got " + AirTrialTracker.lastOutcome(p));
        h.succeed();
    }

    @GameTest(template = "empty", batch = "airgates")
    public static void aCleanPassAwakensANonBender(GameTestHelper h) {
        course(h);
        ServerPlayer p = AirTestKit.player(h, 1.5, 1, 6.5);
        h.assertTrue(AirTestKit.bender(p).getElement() == Element.NONE, "setup: a non-bender");
        AirTestKit.use(h, START, p);
        GatePanelBlockEntity be = panel(h);

        // the diagonal pocket between hubs is never swept (GateSweep), so passing it is clean
        Vec3 pocket = h.absoluteVec(new Vec3(HUB.getX() + 0.5 + 1.5, 1, HUB.getZ() + 0.5 + 1.5));
        p.moveTo(pocket.x, pocket.y, pocket.z, 0f, 0f);
        for (int i = 0; i < 40; i++) { be.advance(); be.strikeAll(List.of(p)); }
        h.assertTrue(AirTrialTracker.active(p).isPresent(), "no contact yet, the attempt is still running");

        AirTestKit.inside(h, FINISH, p);

        h.assertTrue(AirTestKit.bender(p).getElement() == Element.AIR, "master spec 8: the gates awaken an airbender");
        h.assertTrue(AirTestKit.bender(p).getTier() == MasteryTier.NOVICE, "as a Novice");
        h.assertTrue(AirAccess.isTierCleared(p, TierLadder.index(TrialKind.GATES, 0)), "R-AWAKENTIER");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "airgates")
    public static void onlyAPupilWhoPassedMaySpinTheGates(GameTestHelper h) {
        course(h);
        ServerPlayer fresh = AirTestKit.airbender(h, 5.5, 1, 6.5, MasteryTier.NOVICE);
        AirTestKit.use(h, HUB, fresh);
        h.assertFalse(panel(h).isSpinning(), "an airbender who has not passed the gates cannot spin them");

        ServerPlayer pupil = AirTestKit.airbender(h, 5.5, 1, 6.5, MasteryTier.NOVICE);
        AirAccess.clearTier(pupil, TierLadder.index(TrialKind.GATES, 0));
        float chiBefore = AirTestKit.bender(pupil).chi().get();
        AirTestKit.use(h, HUB, pupil);
        h.assertTrue(panel(h).isSpinning(), "a pupil who passed may spin them");
        h.assertTrue(AirTestKit.bender(pupil).chi().get() < chiBefore, "and it costs chi");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "airgates")
    public static void theFourBHookSpinsForAnEligibleBender(GameTestHelper h) {
        course(h);
        ServerPlayer outsider = AirTestKit.player(h, 5.5, 1, 6.5);
        AirTestKit.bender(outsider).forceElement(Element.FIRE);
        h.assertFalse(GatePanelBlock.spinByAirbending(h.getLevel(), h.absolutePos(HUB), outsider, 1f),
                "a firebender cannot spin the gates");
        ServerPlayer adept = AirTestKit.airbender(h, 5.5, 1, 6.5, MasteryTier.ADEPT);
        h.assertTrue(GatePanelBlock.spinByAirbending(h.getLevel(), h.absolutePos(HUB), adept, 1f),
                "an Adept airbender's technique spins them");
        h.assertTrue(panel(h).isSpinning(), "the panel spins");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "airgates")
    public static void idleBoardsPushButFailNothing(GameTestHelper h) {
        course(h);
        ServerPlayer p = AirTestKit.airbender(h, 5.5, 1, 6.5, MasteryTier.NOVICE);
        GatePanelBlockEntity be = panel(h);
        onTheBoard(h, p, be);
        be.strikeAll(List.of(p));
        h.assertTrue(p.getDeltaMovement().horizontalDistanceSqr() > 0, "the board pushes whoever walks into it");
        h.assertTrue(AirTrialTracker.lastOutcome(p).isEmpty(), "with no attempt running nothing fails");
        h.succeed();
    }
}
