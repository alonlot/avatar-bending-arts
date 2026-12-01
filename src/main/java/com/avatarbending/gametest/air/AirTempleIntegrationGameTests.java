package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.air.AirBlast;
import com.avatarbending.ability.air.AirScooter;
import com.avatarbending.ability.air.BreathOfWind;
import com.avatarbending.block.air.entity.AirDoorLockBlockEntity;
import com.avatarbending.block.air.entity.SandPaintingBlockEntity;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.air.AirballEntity;
import com.avatarbending.registry.AirBlocks;
import com.avatarbending.registry.AirEntities;
import com.avatarbending.registry.AirItems;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.AirTempleData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.AbilityGameTestSupport.buildFloor;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.capabilityAirState;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.cast;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.networkedAirCaster;
import static com.avatarbending.gametest.air.AirAbilityTestSupport.tickChannels;

/**
 * Plan 4B Task 27: every temple hook the air abilities reach through AirLinks does its real work when an ability is
 * cast through the real AbilityCaster (not by calling the hook directly: AirTempleHooksGameTests covers that).
 * The casters are networked players whose own capability state is the air state, because the hooks read it through
 * AirAccess. Each test builds its own volume.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirTempleIntegrationGameTests {
    private static final String BATCH = "AirTempleIntegrationGameTests";

    private AirTempleIntegrationGameTests() {}

    private static float lockCharge(GameTestHelper h, BlockPos rel) {
        return h.getLevel().getBlockEntity(h.absolutePos(rel)) instanceof AirDoorLockBlockEntity be ? be.charge() : -1f;
    }

    // Red if: AirBlast.PushChannel.tick passes AirLinks.Hit.GUST (or AirLinks.templeBlock is a no-op).
    @GameTest(template = "empty", batch = BATCH)
    public static void theSustainedPushDrivesThePipeLock(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(new BlockPos(3, 2, 5), AirBlocks.AIR_DOOR_LOCK.get());
        ServerPlayer p = networkedAirCaster(helper, 3, 1, 1, 0f, 0f);
        BenderState s = capabilityAirState(p, MasteryTier.NOVICE, AirBlast.ID);
        helper.assertTrue(cast(p, s, AirBlast.PUSH, 1f), "the sustained push starts");
        tickChannels(p, s, 40);
        // three pushes of 0.34 open the lock, which resets its charge: driven means charged or already open
        boolean open = helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(3, 2, 5)))
                instanceof AirDoorLockBlockEntity be && be.isOpen();
        helper.assertTrue(open || lockCharge(helper, new BlockPos(3, 2, 5)) > 0f, "spec 5: a sustained Air Blast drives the pipes");
        helper.succeed();
    }

    // Red if: AirLinks.templeBlock maps every kind to SUSTAINED.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void aPassingGustDoesNotDriveThePipeLock(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(new BlockPos(3, 2, 5), AirBlocks.AIR_DOOR_LOCK.get());
        ServerPlayer p = networkedAirCaster(helper, 3, 1, 1, 0f, 0f);
        helper.assertTrue(cast(p, capabilityAirState(p, MasteryTier.NOVICE, AirBlast.ID), AirBlast.ID, 1f), "the gust is cast (full charge: a power of zero would prove nothing)");
        // the lock's charge decays every tick, so watch every tick for the one hit instead of looking once at the end
        float[] peak = {0f};
        helper.onEachTick(() -> peak[0] = Math.max(peak[0], lockCharge(helper, new BlockPos(3, 2, 5))));
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(AirAbilityTestSupport.constructsOf(helper, p, com.avatarbending.entity.air.AirProjectileConstruct.class).isEmpty(), "the gust arrived and ended on the lock (not still flying)");
            helper.assertTrue(peak[0] == 0f, "only SUSTAINED air opens it (R4B-SPIRAL)");
            helper.succeed();
        });
    }

    // Red if: AirProjectileConstruct.hitBlock's AirLinks.templeBlock call is deleted (or AirLinks.templeBlock returns false at once).
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void anAirBlastScattersASandPainting(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        BlockPos stone = new BlockPos(3, 2, 5);
        helper.setBlock(stone, AirBlocks.SAND_PAINTING.get());
        SandPaintingBlockEntity be = (SandPaintingBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(stone));
        be.grid().paint(4, 4, 3, helper.getLevel().getGameTime());
        helper.assertTrue(be.grid().paintedCells() > 0, "setup: a painting");
        ServerPlayer p = networkedAirCaster(helper, 3, 1, 1, 0f, 0f);
        helper.assertTrue(cast(p, capabilityAirState(p, MasteryTier.NOVICE, AirBlast.ID), AirBlast.ID, 0f), "blast cast");
        helper.succeedWhen(() -> helper.assertTrue(be.grid().paintedCells() == 0, "any air scatters the impermanent painting"));
    }

    // Red if: AirForce.push's AirLinks.templeEntity line is deleted.
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void anAirBlastPushesTheAirball(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        ServerPlayer p = networkedAirCaster(helper, 3, 1, 1, 0f, 0f);
        AirballEntity ball = helper.spawn(AirEntities.AIRBALL.get(), new BlockPos(3, 1, 5)); // resting on the floor
        // aim the caster's eye at the ball's centre (the ball would fall away from a line at eye level)
        double dy = ball.getY() + ball.getBbHeight() / 2.0 - p.getEyeY(), dz = ball.getZ() - p.getZ();
        p.setXRot((float) -Math.toDegrees(Math.atan2(dy, dz)));
        double z0 = ball.getZ();
        helper.assertTrue(cast(p, capabilityAirState(p, MasteryTier.NOVICE, AirBlast.ID), AirBlast.ID, 0f), "blast cast");
        helper.succeedWhen(() -> helper.assertTrue(ball.getZ() > z0 + 0.3, "the airball took the hit (only pushByAir moves it)"));
    }

    // Red if: AirScooter.ScooterChannel.tick's AirLinks.scooterActive line is deleted.
    @GameTest(template = "empty", batch = BATCH)
    public static void ridingTheScooterBeforeTheMasterSeatIsTheInventionPath(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(new BlockPos(6, 1, 6), AirBlocks.MASTER_SEAT.get());
        ServerPlayer p = networkedAirCaster(helper, 3, 1, 3, 0f, 0f);
        BenderState s = capabilityAirState(p, MasteryTier.ADEPT, AirScooter.ID);
        AirAccess.air(p).orElseThrow().setClearedTierCount(30);
        helper.assertTrue(cast(p, s, AirScooter.ID, 0f), "mounted");
        tickChannels(p, s, 10);
        helper.assertTrue(AirTempleData.get(helper.getLevel().getServer()).isInventor(p.getUUID()),
                "spec 4 stage 2: performing the air scooter for the master is the invention path");
        helper.succeed();
    }

    // Red if: AirLinks.ringChimesNear's WindChimesBlock.ringByAir call is deleted (or the scan box excludes the chimes).
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void amplifiedBreathRingsTheChimesAndEndsTheCeremony(GameTestHelper helper) {
        buildFloor(helper, Blocks.STONE);
        helper.setBlock(new BlockPos(7, 1, 9), AirBlocks.PRESIDING_MASTER.get());
        helper.setBlock(new BlockPos(4, 1, 7), AirBlocks.INCENSE_BURNER.get());
        helper.setBlock(new BlockPos(11, 1, 9), AirBlocks.AIR_NOMAD_BANNER.get());
        helper.setBlock(new BlockPos(7, 4, 5), AirBlocks.WIND_CHIMES.get());
        ServerPlayer candidate = AirTestKit.airbender(helper, 7.5, 1, 7.5, MasteryTier.ADEPT);
        AirTestKit.clearTiers(candidate, 36);
        candidate.setItemSlot(EquipmentSlot.CHEST, new ItemStack(AirItems.ANOINTING_ROBE.get()));
        AirTestKit.use(helper, new BlockPos(7, 1, 9), candidate);
        helper.assertFalse(AirAccess.isTattooed(candidate), "not yet: the chimes end the ceremony");

        ServerPlayer friend = networkedAirCaster(helper, 5, 1, 7, 0f, 0f);
        BenderState s = capabilityAirState(friend, MasteryTier.ADEPT, BreathOfWind.ID);
        helper.assertTrue(cast(friend, s, BreathOfWind.AMPLIFY, 0f), "amplify cast");
        Abilities.bootstrap();
        helper.runAfterDelay(Abilities.ANIMATIONS.strikeTicks(BreathOfWind.AMPLIFY) + 2, () -> {
            helper.assertTrue(AirAccess.isTattooed(candidate), "the chimes rang: R-TATTOO, the arrows");
            helper.succeed();
        });
    }
}
