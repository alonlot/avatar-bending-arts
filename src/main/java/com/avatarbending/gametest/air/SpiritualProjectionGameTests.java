package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.air.AirChannel;
import com.avatarbending.ability.air.AirChannels;
import com.avatarbending.ability.air.SpiritualProjection;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.air.SpiritProjectionConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.cast;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.caster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.constructsOf;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.freshAirState;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.tickChannels;

/**
 * Plan 4B Task 24: Spiritual Projection - the spirit passes through a wall while the body stays put;
 * a blow to the body, or a new press, snaps it back; seeking drifts toward the bender's own tamed
 * animal. Casters are detached (yaw 0 faces +Z, feet y = 1); the spirit itself is ticked by the level.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class SpiritualProjectionGameTests {
    private static final String BATCH = "SpiritualProjectionGameTests";

    private SpiritualProjectionGameTests() {}

    // Red if: SpiritProjectionConstruct's `this.noPhysics = true;` goes AND setPos(held...) becomes moveByDelta (collides).
    @GameTest(template = "empty", batch = BATCH)
    public static void theSpiritPassesThroughAWallWhileTheBodyStays(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        for (int x = 1; x <= 5; x++) for (int y = 1; y <= 4; y++) helper.setBlock(new BlockPos(x, y, 5), Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 2, 0f, 0f);
        Vec3 body = p.position();
        BenderState s = freshAirState(MasteryTier.ADEPT, SpiritualProjection.ID);
        helper.assertTrue(cast(p, s, SpiritualProjection.ID, 0f), "the spirit leaves");
        SpiritProjectionConstruct spirit = constructsOf(helper, p, SpiritProjectionConstruct.class).get(0);
        helper.assertTrue(spirit.isProjectionOf(p.getUUID()), "the owner is synced for the camera");
        double wallFar = helper.absolutePos(new BlockPos(3, 1, 6)).getZ();
        helper.succeedWhen(() -> {
            helper.assertTrue(spirit.getZ() > wallFar, "the spirit is beyond the wall, z " + spirit.getZ());
            helper.assertTrue(p.position().equals(body), "the body never moved");
            spirit.discard();
        });
    }

    // Red if: SpiritualProjection.onHurt's onBodyHurt(p) call is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void aBlowToTheBodySnapsTheSpiritBack(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 2, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, SpiritualProjection.ID);
        cast(p, s, SpiritualProjection.ID, 0f);
        SpiritProjectionConstruct spirit = constructsOf(helper, p, SpiritProjectionConstruct.class).get(0);
        var event = new net.minecraftforge.event.entity.living.LivingHurtEvent(p, helper.getLevel().damageSources().generic(), 1f);
        SpiritualProjection.onHurt(event);
        tickChannels(p, s, 1);
        helper.assertFalse(spirit.isAlive(), "the vulnerable body pulled the spirit home");
        helper.assertFalse(AirChannels.isRunning(p, AirChannel.Slot.SPIRIT), "the projection is over");
        helper.succeed();
    }

    // Red if: nearestBond's TamableAnimal clause is dropped.
    @GameTest(template = "empty", batch = BATCH)
    public static void seekingDriftsTowardTheBendersOwnTamedAnimal(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 2, 1, 2, 0f, 0f);
        Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(12, 1, 9));
        wolf.tame(p);
        BenderState s = freshAirState(MasteryTier.ADEPT, SpiritualProjection.ID);
        cast(p, s, SpiritualProjection.SEEK, 0f);
        SpiritProjectionConstruct spirit = constructsOf(helper, p, SpiritProjectionConstruct.class).get(0);
        double d0 = spirit.distanceTo(wolf);
        helper.succeedWhen(() -> {
            helper.assertTrue(spirit.distanceTo(wolf) < d0 - 3, "seeking the bond (R4B-BOND)");
            spirit.discard();
        });
    }

    // Red if: ProjectionChannel.end's spirit.discard() is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void aNewPressEndsTheProjection(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = caster(helper, 3, 1, 2, 0f, 0f);
        BenderState s = freshAirState(MasteryTier.ADEPT, SpiritualProjection.ID);
        cast(p, s, SpiritualProjection.ID, 0f);
        SpiritProjectionConstruct spirit = constructsOf(helper, p, SpiritProjectionConstruct.class).get(0);
        s.stampChargeStart(SpiritualProjection.ID, p.server.getTickCount() + 1);
        tickChannels(p, s, 1);
        helper.assertFalse(spirit.isAlive(), "release: snap back");
        helper.succeed();
    }
}
