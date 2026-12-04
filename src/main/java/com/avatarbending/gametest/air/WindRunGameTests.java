package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.air.AirChannel;
import com.avatarbending.ability.air.AirChannels;
import com.avatarbending.ability.air.AirMotion;
import com.avatarbending.ability.air.WindRun;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.bending.WallKickRules;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.cast;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.freshAirState;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.tickChannels;

/**
 * Plan 4B Task 14: Wind Run through the real AbilityCaster and the channel runtime - the run doubles
 * speed with a smooth stride and gives both back; a recast while running is the cannonball; the wall
 * run climbs a wall it presses into; the water run is master-only and keeps the runner up; a fresh
 * sneak ends the run. Casters are detached (yaw 0 faces +Z, feet y = 1), so the tests drive the
 * channel ticks themselves; every test names the production line that turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WindRunGameTests {
    private static final String BATCH = "WindRunGameTests";

    private WindRunGameTests() {}

    private static double speedBonus(ServerPlayer p) {
        return AirMotion.modifierAmount(p, Attributes.MOVEMENT_SPEED, AirMotion.SPEED_ID);
    }

    private static double stride(ServerPlayer p) {
        return AirMotion.modifierAmount(p, ForgeMod.STEP_HEIGHT_ADDITION.get(), AirMotion.STEP_ID);
    }

    // Red if: RunChannel.end's AirMotion.clearSpeedAndStep(p) is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void windRunDoublesSpeedAndThenGivesItBack(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, WindRun.ID);
        helper.assertTrue(cast(p, s, WindRun.ID, 0f), "the run starts");
        helper.assertTrue(speedBonus(p) == WindRun.RUN_SPEED_BONUS, "running at +100%, got " + speedBonus(p));
        helper.assertTrue(stride(p) == WindRun.STRIDE, "a smooth stride over steps");
        tickChannels(p, s, WindRun.RUN_BASE_TICKS + 1);
        helper.assertTrue(speedBonus(p) == 0.0 && stride(p) == 0.0, "the run ends and both modifiers are removed");
        helper.assertFalse(AirChannels.isRunning(p, AirChannel.Slot.MOVEMENT), "the channel is over");
        helper.succeed();
    }

    // Red if: the `if (AirChannels.find(c.player(), RunChannel.class).isPresent())` block in WindRun.run is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void castingAgainWhileRunningIsTheCannonball(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 4));
        float h0 = husk.getHealth();
        BenderState s = freshAirState(MasteryTier.ADEPT, WindRun.ID);
        cast(p, s, WindRun.ID, 0f);
        for (int i = 0; i < 12; i++) s.cooldowns().tick(); // BenderCapability ticks cooldowns in real play
        helper.assertTrue(cast(p, s, WindRun.ID, 0f), "a recast while running is accepted");
        helper.assertTrue(p.getDeltaMovement().horizontalDistance() >= WindRun.CANNONBALL_SPEED - 1e-6,
                "launched like a cannonball, speed " + p.getDeltaMovement().horizontalDistance());
        helper.assertTrue(speedBonus(p) == 0.0, "the run itself ended");
        tickChannels(p, s, 1);
        helper.assertTrue(husk.getHealth() < h0, "crashing into a target hurts it");
        helper.assertTrue(husk.getDeltaMovement().z > 0.5, "and throws it on along the run, vz " + husk.getDeltaMovement().z);
        helper.assertFalse(AirChannels.isRunning(p, AirChannel.Slot.MOVEMENT), "one impact ends the cannonball");
        helper.succeed();
    }

    // Red if: the WALL branch's AirMotion.wallAhead(...) check is dropped (a server never sees horizontalCollision).
    @GameTest(template = "empty", batch = BATCH)
    public static void theWallRunFeelsTheWallWithoutAClientCollision(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        for (int y = 1; y <= 4; y++) helper.setBlock(new BlockPos(3, y, 4), Blocks.STONE_BRICKS);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f); // facing the wall, pressed against it
        p.moveTo(p.getX(), p.getY(), helper.absolutePos(new BlockPos(3, 1, 4)).getZ() - 0.31, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, WindRun.ID);
        cast(p, s, WindRun.WALL, 0f);
        p.horizontalCollision = false;
        p.setDeltaMovement(0, -0.1, 0);
        tickChannels(p, s, 1);
        helper.assertTrue(p.getDeltaMovement().y == WindRun.WALL_CLIMB, "climbing the wall it faces, vy " + p.getDeltaMovement().y);
        helper.succeed();
    }

    // Red if: the RunChannel WALL branch's AirMotion.velocity(... WALL_CLIMB ...) line is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theWallRunClimbsWhileTouchingAWall(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, WindRun.ID);
        cast(p, s, WindRun.WALL, 0f);
        p.horizontalCollision = true;
        p.setDeltaMovement(0, -0.1, 0.2);
        tickChannels(p, s, 1);
        helper.assertTrue(p.getDeltaMovement().y == WindRun.WALL_CLIMB, "running up the wall, vy " + p.getDeltaMovement().y);
        p.horizontalCollision = false;
        p.setDeltaMovement(0, -0.1, 0.2);
        tickChannels(p, s, 1);
        helper.assertTrue(p.getDeltaMovement().y < 0, "no wall, no climbing");
        helper.succeed();
    }

    // Red if: WindRun.waterVertical returns vy unchanged.
    @GameTest(template = "empty", batch = BATCH)
    public static void theWaterRunIsMasterOnlyAndKeepsTheBenderUp(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(new BlockPos(3, 0, 3), Blocks.WATER);
        ServerPlayer adept = caster(helper, 3, 1, 3, 0f, 0f);
        helper.assertFalse(cast(adept, freshAirState(MasteryTier.ADEPT, WindRun.ID), WindRun.WATER, 0f), "master only");
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.MASTER, WindRun.ID);
        helper.assertTrue(cast(p, s, WindRun.WATER, 0f), "a master runs on water");
        p.setDeltaMovement(0, -0.5, 0.3);
        tickChannels(p, s, 1);
        helper.assertTrue(p.getDeltaMovement().y >= 0, "running on the water's surface, vy " + p.getDeltaMovement().y);
        helper.succeed();
    }

    // Red if: ChannelRules' sneak-edge end for the MOVEMENT slot is removed.
    @GameTest(template = "empty", batch = BATCH)
    public static void aFreshSneakStopsTheRun(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, WindRun.ID);
        cast(p, s, WindRun.ID, 1f);
        tickChannels(p, s, 5);
        p.setShiftKeyDown(true);
        tickChannels(p, s, 1);
        helper.assertTrue(speedBonus(p) == 0.0, "sneaking stops the run at once");
        helper.succeed();
    }

    // Red if: WindRun's water branch sends the server's stale horizontal velocity instead of the runner's own step.
    @GameTest(template = "empty", batch = BATCH)
    public static void theWaterRunKeepsTheRunnersOwnForwardMotion(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(new BlockPos(3, 0, 3), Blocks.WATER);
        ServerPlayer p = caster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.MASTER, WindRun.ID);
        helper.assertTrue(cast(p, s, WindRun.WATER, 0f), "a master runs on water");
        tickChannels(p, s, 1); // the first tick records where the runner stands
        p.setDeltaMovement(0, 0, 0); // what a client-moved player's server-side velocity is
        p.setPos(p.getX(), p.getY(), p.getZ() + 0.25); // the client moved it 0.25 blocks along +z
        tickChannels(p, s, 1);
        helper.assertTrue(Math.abs(p.getDeltaMovement().z - 0.25) < 0.02, "the runner keeps its own 0.25 blocks a tick, vz " + p.getDeltaMovement().z);
        helper.succeed();
    }

    /** Clears a box of the plot to air (no drops, no updates), then builds two facing stone walls {@code gap} blocks apart. */
    private static void buildShaft(GameTestHelper helper, int gap, int height) {
        var level = helper.getLevel();
        int flags = net.minecraft.world.level.block.Block.UPDATE_CLIENTS | net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE
                | net.minecraft.world.level.block.Block.UPDATE_SUPPRESS_DROPS;
        for (int x = 0; x <= 8; x++) for (int y = 1; y <= height + 2; y++) for (int z = 0; z <= 10; z++) {
            level.setBlock(helper.absolutePos(new BlockPos(x, y, z)), Blocks.AIR.defaultBlockState(), flags);
        }
        for (int x = 1; x <= 6; x++) for (int y = 1; y <= height; y++) {
            level.setBlock(helper.absolutePos(new BlockPos(x, y, 2)), Blocks.STONE_BRICKS.defaultBlockState(), flags);
            level.setBlock(helper.absolutePos(new BlockPos(x, y, 3 + gap)), Blocks.STONE_BRICKS.defaultBlockState(), flags);
        }
    }

    /** The runner's body for one tick, as a client would move it: the channel's velocity, then gravity. */
    private static void physics(ServerPlayer p) {
        p.move(net.minecraft.world.entity.MoverType.SELF, p.getDeltaMovement());
        var v = p.getDeltaMovement();
        p.setDeltaMovement(v.x * 0.9, (v.y - 0.08) * 0.98, v.z * 0.9);
    }

    // Red if: RunChannel.wallStep's kick (WallKickRules.shouldKick -> kickDir flight) is deleted: the runner stays on one wall and the shaft climb stalls at the first body height.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void theWallRunKicksFromWallToWallUpANarrowGap(GameTestHelper helper) {
        buildShaft(helper, 3, 24); // walls at z = 2 and z = 6, three blocks of air between them
        ServerPlayer p = caster(helper, 3, 1, 5, 0f, 0f); // faces +Z, the wall at z = 6
        p.moveTo(p.getX(), p.getY(), helper.absolutePos(new BlockPos(3, 1, 6)).getZ() - 0.31, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, WindRun.ID);
        helper.assertTrue(cast(p, s, WindRun.WALL, 0f), "the wall run starts");
        double y0 = p.getY();
        double zMin = Double.MAX_VALUE, zMax = -Double.MAX_VALUE;
        double zFront = helper.absolutePos(new BlockPos(3, 1, 3)).getZ(), zBack = helper.absolutePos(new BlockPos(3, 1, 6)).getZ();
        for (int i = 0; i < 58; i++) {
            p.horizontalCollision = false;
            tickChannels(p, s, 1);
            physics(p);
            zMin = Math.min(zMin, p.getZ());
            zMax = Math.max(zMax, p.getZ());
        }
        helper.assertTrue(zMax > zBack - 0.5 && zMin < zFront + 0.9, "the runner crossed the gap both ways: z " + zMin + " .. " + zMax);
        int kicks = AirChannels.find(p, WindRun.RunChannel.class).map(WindRun.RunChannel::kicks).orElse(0);
        helper.assertTrue(kicks >= 3, "at least three kicks, got " + kicks);
        double gained = p.getY() - y0;
        helper.assertTrue(gained >= 3 * WallKickRules.KICK_HEIGHT * 0.9, "gained height across the kicks: " + gained);
        helper.succeed();
    }

    // Red if: the single-wall climb is changed so that a lone wall also kicks: with no wall behind the runner must keep climbing the one wall.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void withoutASecondWallTheWallRunJustClimbsAsBefore(GameTestHelper helper) {
        buildShaft(helper, 3, 24);
        var level = helper.getLevel();
        for (int x = 1; x <= 6; x++) for (int y = 1; y <= 26; y++) {
            level.setBlock(helper.absolutePos(new BlockPos(x, y, 2)), Blocks.AIR.defaultBlockState(), 2 | 16 | 32);
        }
        ServerPlayer p = caster(helper, 3, 1, 5, 0f, 0f);
        p.moveTo(p.getX(), p.getY(), helper.absolutePos(new BlockPos(3, 1, 6)).getZ() - 0.31, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, WindRun.ID);
        cast(p, s, WindRun.WALL, 0f);
        double zWall = p.getZ();
        double yStart = p.getY();
        for (int i = 0; i < 30; i++) {
            p.horizontalCollision = false;
            tickChannels(p, s, 1);
            physics(p);
        }
        int kicks = AirChannels.find(p, WindRun.RunChannel.class).map(WindRun.RunChannel::kicks).orElse(-1);
        helper.assertTrue(kicks == 0, "no second wall, no kick, got " + kicks);
        helper.assertTrue(p.getY() - yStart > 4.0, "still climbing the one wall, gained " + (p.getY() - yStart));
        helper.assertTrue(Math.abs(p.getZ() - zWall) < 0.4, "stayed on its wall, moved " + (p.getZ() - zWall));
        helper.succeed();
    }
}
