package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.air.AirBomb;
import com.avatarbending.ability.air.AirChannel;
import com.avatarbending.ability.air.AirChannels;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.cast;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.freshAirState;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.tickChannels;

/**
 * Plan 4B Task 15: Air Bomb through the real AbilityCaster. Casters are detached (never ticked by
 * the level), so a fall is staged by setting {@code onGround} and {@code fallDistance} and the armed
 * channel is driven with {@code tickChannels}. Yaw 0 faces +Z; the husk east of the caster (+X)
 * must be blown east. Every test names the production line that turns it red.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirBombGameTests {
    private static final String BATCH = "AirBombGameTests";

    private AirBombGameTests() {}

    private static int strike(String id) {
        Abilities.bootstrap();
        return Abilities.ANIMATIONS.strikeTicks(id);
    }

    /** Stages a fall of {@code blocks} and the landing after it. */
    private static void fallAndLand(ServerPlayer p, BenderState s, float blocks) {
        p.setOnGround(false);
        p.fallDistance = blocks;
        tickChannels(p, s, 3);
        p.setOnGround(true);
        p.fallDistance = 0f; // vanilla resets it on landing, before the channel sees the ground
        tickChannels(p, s, 1);
    }

    // Red if: in AirBomb.ArmedChannel.tick, `fall >= MIN_FALL` becomes `fall >= 50f` (no landing ever detonates).
    @GameTest(template = "empty", batch = BATCH)
    public static void landingFromHeightBlowsEverythingOutward(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 6, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(9, 1, 6));
        LivingEntity west = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(5, 1, 6));
        helper.setBlock(new BlockPos(7, 1, 7), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1));
        helper.setBlock(new BlockPos(6, 1, 5), Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        BenderState s = freshAirState(MasteryTier.ADEPT, AirBomb.ID);
        helper.assertTrue(cast(p, s, AirBomb.ID, 0f), "arming is accepted");
        p.setOnGround(false);
        p.fallDistance = 5f;
        tickChannels(p, s, 3);
        helper.assertTrue(husk.getDeltaMovement().horizontalDistance() < 0.01, "nothing happens in the air");
        p.setOnGround(true);
        p.fallDistance = 0f;
        tickChannels(p, s, 1);
        helper.assertTrue(husk.getDeltaMovement().x > 0.2, "the husk to the east is blown east, vx " + husk.getDeltaMovement().x);
        helper.assertTrue(west.getDeltaMovement().x < -0.2, "and the one to the west, west: ALL directions");
        helper.assertTrue(helper.getBlockState(new BlockPos(7, 1, 7)).isAir(), "the snow layer is scattered");
        helper.assertFalse(helper.getBlockState(new BlockPos(6, 1, 5)).getValue(BlockStateProperties.LIT), "the candle is blown out");
        helper.assertFalse(AirChannels.isRunning(p, AirChannel.Slot.ARMED), "the bomb is spent");
        helper.succeed();
    }

    // Red if: in AirBomb.ArmedChannel.tick, `if (fall >= MIN_FALL)` becomes `if (true)` (standing detonates).
    @GameTest(template = "empty", batch = BATCH)
    public static void noFallNoBomb(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 6, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(9, 1, 6));
        BenderState s = freshAirState(MasteryTier.ADEPT, AirBomb.ID);
        cast(p, s, AirBomb.ID, 0f);
        p.setOnGround(true);
        tickChannels(p, s, 20);
        helper.assertTrue(husk.getDeltaMovement().horizontalDistance() < 0.01, "it needs a landing from height (spec 7)");
        helper.assertTrue(AirChannels.isRunning(p, AirChannel.Slot.ARMED), "still armed for a real landing");
        helper.succeed();
    }

    // Red if: in AirBomb.ArmedChannel.tick, the hop branch's `fall = 0f;` is deleted (a hop then a step down detonates).
    @GameTest(template = "empty", batch = BATCH)
    public static void aHopDoesNotSpendTheBombButTheNextRealLandingDoes(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 6, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(9, 1, 6));
        BenderState s = freshAirState(MasteryTier.ADEPT, AirBomb.ID);
        cast(p, s, AirBomb.ID, 0f);
        fallAndLand(p, s, 1.0f);
        helper.assertTrue(husk.getDeltaMovement().horizontalDistance() < 0.01, "a hop is not a bomb");
        fallAndLand(p, s, 0.8f);
        helper.assertTrue(husk.getDeltaMovement().horizontalDistance() < 0.01, "nor are two hops added together");
        fallAndLand(p, s, 4f);
        helper.assertTrue(husk.getDeltaMovement().x > 0.2, "the real landing still detonates");
        helper.succeed();
    }

    // Red if: AirBomb.radiusFor ignores the fall (`0.5f * f` deleted): a 2-block fall then reaches 4 blocks out.
    @GameTest(template = "empty", batch = BATCH)
    public static void aHigherFallReachesFurther(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer low = caster(helper, 3, 1, 3, 0f, 0f);
        LivingEntity nearLow = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 1, 8)); // 5 blocks
        BenderState a = freshAirState(MasteryTier.ADEPT, AirBomb.ID);
        cast(low, a, AirBomb.ID, 0f);
        fallAndLand(low, a, 1.6f); // radius 3.8
        helper.assertTrue(nearLow.getDeltaMovement().horizontalDistance() < 0.01, "a short drop does not reach 5 blocks");

        ServerPlayer high = caster(helper, 12, 1, 3, 0f, 0f);
        LivingEntity nearHigh = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(12, 1, 8)); // 5 blocks
        BenderState b = freshAirState(MasteryTier.ADEPT, AirBomb.ID);
        cast(high, b, AirBomb.ID, 0f);
        fallAndLand(high, b, 6f); // radius 6
        helper.assertTrue(nearHigh.getDeltaMovement().z > 0.1, "a long drop reaches 5 blocks");
        helper.succeed();
    }

    // Red if: AirBomb.ArmedChannel.tick's leap (`AirMotion.velocity(p, new Vec3(v.x, LEAP_SPEED, v.z))`) is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theShockwaveLeapsOnItsStrikeAndHurtlesBackDown(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 6, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(13, 1, 6)); // 6 blocks out
        BenderState s = freshAirState(MasteryTier.ADEPT, AirBomb.ID);
        int strike = strike(AirBomb.SHOCKWAVE);
        helper.assertTrue(strike >= 4, "the leap has a crouch before it, strike " + strike);
        helper.assertTrue(cast(p, s, AirBomb.SHOCKWAVE, 0f), "the shockwave is the modifier variant");
        p.setOnGround(true);
        tickChannels(p, s, strike - 1);
        helper.assertTrue(p.getDeltaMovement().y < 0.5, "still crouching before the strike keyframe");
        tickChannels(p, s, 1);
        helper.assertTrue(p.getDeltaMovement().y > 1.0, "leaps up on the strike, vy " + p.getDeltaMovement().y);
        p.setOnGround(false);
        p.setDeltaMovement(0, 0.0, 0); // the top of the leap
        p.fallDistance = 0.5f;
        tickChannels(p, s, 1);
        helper.assertTrue(p.getDeltaMovement().y < -1.0, "and drives back down, vy " + p.getDeltaMovement().y);
        p.fallDistance = 3f;
        tickChannels(p, s, 1);
        p.setOnGround(true);
        p.fallDistance = 0f;
        tickChannels(p, s, 1);
        helper.assertTrue(husk.getDeltaMovement().x > 0.1, "the shockwave's wider blast reaches 6 blocks, vx " + husk.getDeltaMovement().x);
        helper.succeed();
    }

    // Red if: AirBomb.ArmedChannel.tick's `if (!p.onGround()) { leapSkipped = true; ...` guard is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theShockwaveDoesNotLeapOffThinAir(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 6, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(10, 1, 6));
        BenderState s = freshAirState(MasteryTier.ADEPT, AirBomb.ID);
        helper.assertTrue(cast(p, s, AirBomb.SHOCKWAVE, 0f), "accepted");
        p.setOnGround(false); // already falling when the leap is due
        tickChannels(p, s, strike(AirBomb.SHOCKWAVE) + 1);
        helper.assertTrue(p.getDeltaMovement().y < 0.5, "no mid-air leap, vy " + p.getDeltaMovement().y);
        p.fallDistance = 3f;
        tickChannels(p, s, 1);
        p.setOnGround(true);
        p.fallDistance = 0f;
        tickChannels(p, s, 1);
        helper.assertTrue(husk.getDeltaMovement().x > 0.1, "still armed: the landing blast went off, vx " + husk.getDeltaMovement().x);
        helper.succeed();
    }

    // Red if: AirChannels stops honouring the max ticks given to startChannel (the bomb would stay armed forever).
    @GameTest(template = "empty", batch = BATCH)
    public static void anUnspentBombIsGoneAfterItsWindow(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 7, 1, 6, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(9, 1, 6));
        BenderState s = freshAirState(MasteryTier.ADEPT, AirBomb.ID);
        cast(p, s, AirBomb.ID, 0f);
        p.setOnGround(true);
        tickChannels(p, s, AirBomb.ARM_TICKS + 2);
        helper.assertFalse(AirChannels.isRunning(p, AirChannel.Slot.ARMED), "five seconds and it is gone");
        fallAndLand(p, s, 5f);
        helper.assertTrue(husk.getDeltaMovement().horizontalDistance() < 0.01, "a late landing is just a landing");
        helper.succeed();
    }

    // Red if: AirBomb.explosion's `detonate(...)` call inside atStrike is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void theExplosionNeedsNoLandingAndIsMasterOnly(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer adept = caster(helper, 2, 1, 2, 0f, 0f);
        helper.assertFalse(cast(adept, freshAirState(MasteryTier.ADEPT, AirBomb.ID), AirBomb.EXPLOSION, 0f), "master only");
        ServerPlayer p = caster(helper, 7, 1, 6, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(9, 1, 6));
        helper.assertTrue(cast(p, freshAirState(MasteryTier.MASTER, AirBomb.ID), AirBomb.EXPLOSION, 1f), "a master may");
        helper.assertTrue(husk.getDeltaMovement().horizontalDistance() < 0.01, "first everything is drawn in, held");
        helper.runAfterDelay(strike(AirBomb.EXPLOSION) + 2, () -> {
            helper.assertTrue(husk.getDeltaMovement().x > 0.2, "then let loose at once, vx " + husk.getDeltaMovement().x);
            helper.succeed();
        });
    }

    // Red if: AirBomb.explosion's `still` test is forced true (moving no longer weakens it).
    @GameTest(template = "empty", batch = BATCH)
    public static void movingWhileTheExplosionGathersWeakensIt(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 6, 0f, 0f);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(9, 1, 6)); // 6 blocks
        cast(p, freshAirState(MasteryTier.MASTER, AirBomb.ID), AirBomb.EXPLOSION, 1f); // 7 still, 4.2 moving
        p.setPos(p.getX() + 1, p.getY(), p.getZ()); // walked a block while gathering: 5 blocks away now
        helper.runAfterDelay(strike(AirBomb.EXPLOSION) + 2, () -> {
            helper.assertTrue(husk.getDeltaMovement().horizontalDistance() < 0.01,
                    "a moving gather does not reach 5 blocks, v " + husk.getDeltaMovement());
            helper.succeed();
        });
    }
}
