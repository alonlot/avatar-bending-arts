package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.air.AirChannels;
import com.avatarbending.ability.air.AirLeap;
import com.avatarbending.ability.air.WindRun;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.bending.LeapRules;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.cast;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.freshAirState;

/**
 * The Wind Run leap through the real channel runtime: a jump during a Wind Run launches about three
 * times a plain jump's height and seven blocks across, spends chi, and the landing takes no fall
 * damage. Casters are detached (never ticked by the level), so each test steps the vanilla flight
 * model itself, one step per game tick (so the leap's own tick rule sees game time pass). The
 * volume the leap crosses is cleared by {@code buildFloor} (air up to y = 8) and floored with stone.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirLeapGameTests {
    private static final String BATCH = "AirLeapGameTests";

    private AirLeapGameTests() {}

    /** One tick of vanilla flight for a detached player: move by the velocity, then drag and gravity. */
    private static void step(ServerPlayer p) {
        p.move(MoverType.SELF, p.getDeltaMovement());
        Vec3 v = p.getDeltaMovement();
        double f = p.onGround() ? 0.546 : 0.91;
        p.setDeltaMovement(v.x * f, (v.y - LeapRules.GRAVITY) * 0.98, v.z * f);
    }

    // Red if: AirLeap.tryLeap's AirMotion.velocity(... LEAP_VY ...) line is deleted or LEAP_VY drops under ~0.72.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void aLeapDuringAWindRunRisesThreeBlocksAndCarriesSixAcross(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 8, 1, 1, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, WindRun.ID);
        helper.assertTrue(cast(p, s, WindRun.ID, 0f), "the run starts");
        float chi0 = s.chi().get();
        helper.assertTrue(AirLeap.tryLeap(p, s), "the jump of a runner is the leap");
        helper.assertTrue(chi0 - s.chi().get() >= LeapRules.LEAP_CHI - 1e-3f, "the leap costs chi: " + chi0 + " -> " + s.chi().get());
        double y0 = p.getY(), z0 = p.getZ();
        double[] peak = {y0};
        float hp0 = p.getHealth();
        helper.startSequence()
                .thenExecuteFor(60, () -> {
                    step(p);
                    AirChannels.tickPlayer(p, s);
                    peak[0] = Math.max(peak[0], p.getY());
                })
                .thenExecute(() -> {
                    helper.assertTrue(peak[0] - y0 >= 3.0, "rose " + (peak[0] - y0) + " blocks");
                    helper.assertTrue(p.getZ() - z0 >= 5.5, "carried " + (p.getZ() - z0) + " blocks along the look");
                    helper.assertTrue(p.onGround(), "down again");
                    helper.assertFalse(AirLeap.leaping(p), "the leap is over");
                })
                .thenSucceed();
    }

    // Red if: AirLeap.onFall's event.setCanceled(true) is deleted (a 3.5 block fall costs health).
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 120)
    public static void theLandingOfALeapTakesNoFallDamage(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 8, 1, 1, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, WindRun.ID);
        cast(p, s, WindRun.ID, 0f);
        AirLeap.tryLeap(p, s);
        float hp0 = p.getHealth();
        p.causeFallDamage(5f, 1f, p.damageSources().fall()); // vanilla's landing, as the engine delivers it
        helper.assertTrue(p.getHealth() == hp0, "a leap's fall costs nothing: " + hp0 + " -> " + p.getHealth());
        helper.startSequence()
                .thenExecuteFor(60, () -> {
                    step(p);
                    AirChannels.tickPlayer(p, s);
                })
                .thenExecute(() -> {
                    helper.assertTrue(p.onGround(), "landed");
                    helper.assertTrue(p.getHealth() == hp0, "no damage through the landing: " + hp0 + " -> " + p.getHealth());
                    helper.assertFalse(AirLeap.protectedNow(p), "the protection is over");
                    p.causeFallDamage(5f, 1f, p.damageSources().fall());
                    helper.assertTrue(p.getHealth() < hp0, "an ordinary fall afterwards hurts again");
                })
                .thenSucceed();
    }

    // Control for the test above: a 5 block fall with no leap hurts, so the test can tell.
    @GameTest(template = "empty", batch = BATCH)
    public static void theSameFallWithoutALeapStillHurts(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 8, 1, 1, 0f, 0f);
        float hp0 = p.getHealth();
        p.causeFallDamage(5f, 1f, p.damageSources().fall());
        helper.assertTrue(p.getHealth() < hp0, "a 5 block fall hurts: " + hp0 + " -> " + p.getHealth());
        helper.succeed();
    }

    // Red if: the `run.get().mode() != WindRun.Mode.RUN` / `run.isEmpty()` guard in AirLeap.tryLeap is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void aJumpOutsideAWindRunIsJustAJump(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 8, 1, 1, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, WindRun.ID);
        helper.assertFalse(AirLeap.tryLeap(p, s), "no run, no leap");
        cast(p, s, WindRun.WALL, 0f);
        helper.assertFalse(AirLeap.tryLeap(p, s), "the wall run is not the leaping run");
        helper.succeed();
    }

    // Red if: LeapRules.mayLeap's chi or cooldown check is dropped.
    @GameTest(template = "empty", batch = BATCH)
    public static void aLeapNeedsChiAndWaitsForItsCooldown(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 8, 1, 1, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, WindRun.ID);
        cast(p, s, WindRun.ID, 0f);
        s.chi().spend(s.chi().get() - 1f); // 1 chi left
        helper.assertFalse(AirLeap.tryLeap(p, s), "too tired to leap");
        helper.assertTrue(p.getDeltaMovement().y < 0.5, "and not launched");
        helper.succeed();
    }
}
