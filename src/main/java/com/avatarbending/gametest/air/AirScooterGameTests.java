package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.air.AirChannel;
import com.avatarbending.ability.air.AirChannels;
import com.avatarbending.ability.air.AirScooter;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.bending.ChannelRules;
import com.avatarbending.core.air.bending.ScooterSeat;
import com.avatarbending.entity.air.AirScooterConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.cast;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.freshAirState;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.tickChannels;

/**
 * Plan 4B Task 19: Air Scooter through the real AbilityCaster and the channel runtime - the bender
 * mounts a real ball of air (a vehicle) and a fresh sneak puts them down and dissolves it; held still
 * it is the 5-10 s levitation; the passenger climbs on behind; the air wheel cuts timber ahead with no
 * drops and leaves stone alone. Riders face +Z (yaw 0) at feet y = 1: each test drives
 * the channel ticks itself. Riders are networked test players: vanilla teleports a dismounting player
 * through its connection.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirScooterGameTests {
    private static final String BATCH = "AirScooterGameTests";

    private AirScooterGameTests() {}

    private static void getOff(ServerPlayer p, BenderState s) {
        AirChannels.stopAll(p, s, ChannelRules.EndReason.FINISHED);
    }

    // Red if: ScooterChannel.end's ball.discard() (and ejectPassengers) is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theBenderRidesTheBallAndAFreshSneakPutsThemDown(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = AirTestSupport.placedPlayer(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, AirScooter.ID);
        helper.assertTrue(cast(p, s, AirScooter.ID, 0f), "mounted");
        helper.assertTrue(p.getVehicle() instanceof AirScooterConstruct, "riding the ball of air");
        AirScooterConstruct ball = (AirScooterConstruct) p.getVehicle();
        helper.assertTrue(ball.mode() == AirScooterConstruct.Mode.RIDE, "a tap rides");
        helper.assertTrue(ball.getControllingPassenger() == p, "the rider steers it");
        helper.assertFalse(ball.shouldRiderSit(), "adults ride standing (spec)");
        p.setShiftKeyDown(true);
        tickChannels(p, s, 1);
        helper.assertFalse(p.isPassenger(), "a fresh sneak puts the bender down");
        helper.assertTrue(ball.isRemoved(), "and the ball dissolves");
        helper.assertFalse(AirChannels.isRunning(p, AirChannel.Slot.MOVEMENT), "the channel is over");
        helper.succeed();
    }

    // Red if: AirScooter.mode's HOVER branch is deleted (or ticks() ignores HOVER).
    @GameTest(template = "empty", batch = BATCH)
    public static void heldStillTheScooterLevitatesForFiveToTenSeconds(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = AirTestSupport.placedPlayer(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, AirScooter.ID);
        cast(p, s, AirScooter.ID, 1f);
        AirScooterConstruct ball = (AirScooterConstruct) p.getVehicle();
        helper.assertTrue(ball != null && ball.mode() == AirScooterConstruct.Mode.HOVER, "held still: the levitation");
        tickChannels(p, s, 199);
        helper.assertTrue(p.getVehicle() == ball, "still floating at 9.95 s");
        tickChannels(p, s, 2);
        helper.assertFalse(p.isPassenger(), "10 s, then down (spec)");
        helper.assertTrue(ball.isRemoved(), "the ball is gone");
        helper.succeed();
    }

    // Red if: ScooterChannel's passenger is dropped (AirScooterConstruct.mount's passenger.startRiding line deleted).
    @GameTest(template = "empty", batch = BATCH)
    public static void thePassengerClimbsOnBehindTheRider(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = AirTestSupport.placedPlayer(helper, 3, 1, 2, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 4));
        BenderState s = freshAirState(MasteryTier.ADEPT, AirScooter.ID);
        cast(p, s, AirScooter.PASSENGER, 0f);
        AirScooterConstruct ball = (AirScooterConstruct) p.getVehicle();
        helper.assertTrue(ball != null && husk.getVehicle() == ball, "the husk rides the same ball");
        helper.assertTrue(ball.getFirstPassenger() == p, "the bender is in front and steers");
        ball.positionRider(husk);
        helper.assertTrue(husk.getZ() < p.getZ(), "the passenger sits behind the rider, dz " + (husk.getZ() - p.getZ()));
        helper.assertTrue(p.getZ() - husk.getZ() >= AirScooterConstruct.PASSENGER_BACK - 1e-3, "0.65 behind: both read apart from the side");
        helper.assertTrue(ball.shouldRiderSit() && ball.ridesSeated(husk) && !ball.ridesSeated(p), "the passenger sits, the bender stands");
        helper.assertTrue(husk.getY() < ball.getY() + ball.getPassengersRidingOffset(), "seated below the standing bender's footing on the ball top");
        getOff(p, s);
        helper.assertFalse(husk.isPassenger(), "both are put down at the end");
        helper.succeed();
    }

    // Red if: cutAhead's AirWorldEdit.cut(...) call is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theAirWheelCutsTimberAheadWithoutDrops(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = AirTestSupport.placedPlayer(helper, 3, 1, 3, 0f, 0f);
        helper.setBlock(new BlockPos(3, 1, 4), Blocks.OAK_LOG);
        helper.setBlock(new BlockPos(3, 2, 4), Blocks.OAK_LOG);
        helper.setBlock(new BlockPos(2, 1, 4), Blocks.STONE_BRICKS);
        BenderState s = freshAirState(MasteryTier.ADEPT, AirScooter.ID);
        cast(p, s, AirScooter.WHEEL, 0f);
        AirScooterConstruct ball = (AirScooterConstruct) p.getVehicle();
        helper.assertTrue(ball != null && ball.mode() == AirScooterConstruct.Mode.WHEEL, "the wheel spins round the bender");
        tickChannels(p, s, 1);
        helper.assertTrue(helper.getBlockState(new BlockPos(3, 1, 4)).isAir() && helper.getBlockState(new BlockPos(3, 2, 4)).isAir(),
                "the wheel cuts through the trunk");
        helper.assertTrue(helper.getBlockState(new BlockPos(2, 1, 4)).is(Blocks.STONE_BRICKS), "hard stone is not on the whitelist");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16)).isEmpty(), "no drops");
        getOff(p, s);
        helper.succeed();
    }

    // Red if: ScooterChannel.tick's "got off" check (p.getVehicle() != ball) is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void gettingOffTheBallEndsTheRide(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = AirTestSupport.placedPlayer(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, AirScooter.ID);
        cast(p, s, AirScooter.ID, 0f);
        AirScooterConstruct ball = (AirScooterConstruct) p.getVehicle();
        p.stopRiding();
        tickChannels(p, s, 1);
        helper.assertFalse(AirChannels.isRunning(p, AirChannel.Slot.MOVEMENT), "the ride ends with the rider off");
        helper.assertTrue(ball.isRemoved(), "and the ball dissolves");
        helper.succeed();
    }

    // Red if: AirScooter.onDismount's setCanceled (or AirScooterConstruct's sneakLocked) is removed.
    @GameTest(template = "empty", batch = BATCH)
    public static void theSneakThatCastsTheWheelDoesNotThrowTheRiderOff(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = AirTestSupport.placedPlayer(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, AirScooter.ID);
        p.setShiftKeyDown(true); // the wheel is cast with sneak held
        cast(p, s, AirScooter.WHEEL, 0f);
        AirScooterConstruct ball = (AirScooterConstruct) p.getVehicle();
        helper.assertTrue(ball != null, "mounted");
        p.stopRiding(); // what vanilla does to a sneaking passenger
        helper.assertTrue(p.getVehicle() == ball, "the held sneak does not dismount the wheel");
        p.setShiftKeyDown(false);
        getOff(p, s);
        helper.assertFalse(p.isPassenger(), "the channel's end still puts the rider down");
        helper.assertTrue(ball.isRemoved(), "and the ball goes");
        helper.succeed();
    }

    // Red if: ScooterChannel.seat's ScooterSeat.next(...) is replaced by a constant, or the seated offset is dropped.
    @GameTest(template = "empty", batch = BATCH)
    public static void aRiderStillForASecondSitsOnTheBallAndStandsWhenMoving(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = AirTestSupport.placedPlayer(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, AirScooter.ID);
        cast(p, s, AirScooter.ID, 0f);
        AirScooterConstruct ball = (AirScooterConstruct) p.getVehicle();
        helper.assertTrue(ball != null && ball.mode() == AirScooterConstruct.Mode.RIDE, "a tap rides");
        tickChannels(p, s, ScooterSeat.STILL_TICKS - 1);
        helper.assertFalse(ball.seated(), "not yet a second");
        helper.assertTrue(ball.riderFeetOffset() == AirScooterConstruct.RIDE_OFFSET, "still standing on the ball top");
        tickChannels(p, s, 2);
        helper.assertTrue(ball.seated(), "still for a second: sits");
        double drop = AirScooterConstruct.RIDE_OFFSET - ball.riderFeetOffset();
        helper.assertTrue(Math.abs(drop - ScooterSeat.SIT_DROP) < 1e-9, "lowered onto the ball by " + drop);
        helper.assertTrue(ball.riderFeetOffset() > 0.3, "the legs rest on the top, not inside the ball");
        p.zza = 0.98f; // a key pressed
        tickChannels(p, s, 1);
        helper.assertFalse(ball.seated(), "moving again stands the rider up");
        helper.assertTrue(ball.riderFeetOffset() == AirScooterConstruct.RIDE_OFFSET, "back on top of the ball");
        p.zza = 0f;
        tickChannels(p, s, 10);
        helper.assertFalse(ball.seated(), "the second starts over");
        tickChannels(p, s, 12);
        helper.assertTrue(ball.seated(), "and sits again");
        getOff(p, s);
        helper.succeed();
    }

    // Red if: the `passenger != null || mode == WHEEL` guard in ScooterChannel.seat is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theAirWheelRiderNeverSits(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = AirTestSupport.placedPlayer(helper, 3, 1, 3, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, AirScooter.ID);
        cast(p, s, AirScooter.WHEEL, 0f);
        AirScooterConstruct ball = (AirScooterConstruct) p.getVehicle();
        tickChannels(p, s, 40);
        helper.assertTrue(ball != null && !ball.seated(), "the wheel spins round a standing runner");
        getOff(p, s);
        helper.succeed();
    }
}
