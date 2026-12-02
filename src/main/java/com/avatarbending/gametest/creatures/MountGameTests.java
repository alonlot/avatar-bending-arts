package com.avatarbending.gametest.creatures;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.creatures.KomodoRhinoEntity;
import com.avatarbending.entity.creatures.OstrichHorseEntity;
import com.avatarbending.entity.creatures.PolarBearDogEntity;
import com.avatarbending.gametest.air.AirTestSupport;
import com.avatarbending.registry.CreatureEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The nation mounts (creatures spec 3.4, 3.5, 3.7): stats, taming, terrain, defence, the ram. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class MountGameTests {
    private static final String BATCH = "creatures_mounts";

    private MountGameTests() {}

    @GameTest(template = "empty", batch = BATCH)
    public static void anOstrichHorseIsFastAndJumpsHigh(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.GRASS_BLOCK);
        OstrichHorseEntity o = helper.spawnWithNoFreeWill(CreatureEntities.OSTRICH_HORSE.get(), new BlockPos(8, 1, 6));
        o.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(o.blockPosition()), MobSpawnType.SPAWN_EGG, null, null);
        double speed = o.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double jump = o.getAttributeValue(Attributes.JUMP_STRENGTH);
        helper.assertTrue(speed >= OstrichHorseEntity.MIN_SPEED && speed <= OstrichHorseEntity.MAX_SPEED, "speed " + speed);
        helper.assertTrue(jump >= OstrichHorseEntity.MIN_JUMP && jump <= OstrichHorseEntity.MAX_JUMP, "jump " + jump);
        helper.assertTrue(speed > 0.3375 * 0.6, "faster than an average vanilla horse's lower bound");
        helper.assertTrue(o.getBreedOffspring(helper.getLevel(), o) instanceof OstrichHorseEntity, "foals are ostrich horses");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aPolarBearDogIsTamedWithFishNotWithAnEmptyHand(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.SNOW_BLOCK);
        ServerPlayer player = AirTestSupport.placedPlayer(helper, 2, 1, 2, 0f, 0f);
        PolarBearDogEntity dog = helper.spawnWithNoFreeWill(CreatureEntities.POLAR_BEAR_DOG.get(), new BlockPos(8, 1, 6));
        int fish = 0;
        while (!dog.isTamed() && fish < 60) {
            dog.feedFish(player, new ItemStack(Items.COD));
            fish++;
        }
        helper.assertTrue(dog.isTamed(), "fish tames it (" + fish + " fish)");
        helper.assertTrue(dog.isOwner(player), "the feeder owns it");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aPolarBearDogRunsFasterOnSnowAndIce(GameTestHelper helper) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 12; z++) {
            helper.setBlock(new BlockPos(x, 0, z), x < 8 ? Blocks.STONE : Blocks.PACKED_ICE);
        }
        PolarBearDogEntity onStone = helper.spawnWithNoFreeWill(CreatureEntities.POLAR_BEAR_DOG.get(), new BlockPos(3, 1, 6));
        PolarBearDogEntity onIce = helper.spawnWithNoFreeWill(CreatureEntities.POLAR_BEAR_DOG.get(), new BlockPos(12, 1, 6));
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(onStone.terrainSpeedFactor() == 1.0, "no bonus on stone");
            helper.assertTrue(onIce.terrainSpeedFactor() == PolarBearDogEntity.SNOW_SPEED_BONUS, "bonus on packed ice");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void aPolarBearDogSwimsWithItsRiderAboveTheWaterline(GameTestHelper helper) {
        for (int x = 0; x < 12; x++) for (int z = 0; z < 12; z++) {
            helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            for (int y = 1; y <= 4; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.WATER);
            for (int y = 5; y <= 8; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        }
        PolarBearDogEntity dog = helper.spawnWithNoFreeWill(CreatureEntities.POLAR_BEAR_DOG.get(), new BlockPos(6, 4, 6));
        net.minecraft.world.entity.player.Player rider = helper.makeMockPlayer();
        dog.tameWithName(rider);
        dog.equipSaddle(null);
        rider.startRiding(dog, true);
        helper.runAfterDelay(100, () -> {
            double surface = helper.absolutePos(new BlockPos(0, 5, 0)).getY();
            helper.assertTrue(dog.isInWater(), "the dog is in the water");
            helper.assertTrue(dog.getY() > surface - 1.6, "the dog floats: feet at " + dog.getY() + ", water surface " + surface);
            helper.assertTrue(rider.getEyeY() > surface, "the rider's head is above the water: " + rider.getEyeY());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aPolarBearDogBitesWhatHurtsItsRider(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.SNOW_BLOCK);
        PolarBearDogEntity dog = helper.spawnWithNoFreeWill(CreatureEntities.POLAR_BEAR_DOG.get(), new BlockPos(6, 1, 6));
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, 1, 6));
        float before = zombie.getHealth();
        helper.assertTrue(dog.defendRider(zombie), "the bite lands");
        helper.assertTrue(zombie.getHealth() < before, "the attacker is hurt");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aChargingKomodoRhinoRamsWhatIsAheadThenCoolsDown(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        KomodoRhinoEntity rhino = helper.spawnWithNoFreeWill(CreatureEntities.KOMODO_RHINO.get(), new BlockPos(8, 1, 3));
        rhino.setYRot(0f); // facing +z
        rhino.setYBodyRot(0f);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, 1, 5));
        helper.assertTrue(rhino.tryRam() == null, "no ram without a built-up charge");
        rhino.setChargeTicks(KomodoRhinoEntity.CHARGE_TICKS);
        float before = zombie.getHealth();
        helper.assertTrue(rhino.tryRam() == zombie, "a full charge rams the zombie ahead");
        helper.assertTrue(before - zombie.getHealth() >= KomodoRhinoEntity.RAM_DAMAGE - 3, "heavy damage (" + (before - zombie.getHealth()) + ")");
        helper.assertTrue(zombie.getDeltaMovement().z > 0.3, "thrown forward (" + zombie.getDeltaMovement() + ")");
        helper.assertTrue(rhino.ramCooldown() == KomodoRhinoEntity.RAM_COOLDOWN && rhino.chargeTicks() == 0, "the charge is spent");
        helper.succeed();
    }

    /**
     * The charge builds from a sprinting rider while the rhino MOVES. On a server a player-steered
     * mount is moved by its rider's packets (its velocity stays zero), so the test moves it the same
     * way: a small step every tick, as a vehicle-move packet would.
     */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 80)
    public static void aSprintingRiderBuildsTheChargeAsTheRhinoMoves(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer rider = AirTestSupport.placedPlayer(helper, 2, 1, 1, 0f, 0f);
        KomodoRhinoEntity rhino = helper.spawnWithNoFreeWill(CreatureEntities.KOMODO_RHINO.get(), new BlockPos(8, 1, 1));
        rhino.tameWithName(rider);
        rhino.equipSaddle(null);
        rider.startRiding(rhino, true);
        rider.setSprinting(true);
        double z0 = rhino.getZ();
        // keep moving through the check: stopping resets the charge, as it should
        for (int i = 1; i <= KomodoRhinoEntity.CHARGE_TICKS + 12; i++) {
            int step = i;
            helper.runAfterDelay(i, () -> rhino.setPos(rhino.getX(), rhino.getY(), z0 + 0.25 * step));
        }
        helper.runAfterDelay(KomodoRhinoEntity.CHARGE_TICKS + 6, () -> {
            helper.assertTrue(rhino.chargeTicks() >= KomodoRhinoEntity.CHARGE_TICKS,
                    "a sprinting, moving rhino is charged (" + rhino.chargeTicks() + " ticks; saddled=" + rhino.isSaddled()
                            + " controller=" + rhino.getControllingPassenger() + " sprinting=" + rider.isSprinting()
                            + " moved=" + (rhino.getZ() - z0) + ")");
            rhino.ejectPassengers();
            helper.succeed();
        });
    }

    /** A tick or two without a vehicle-move packet must not drop the charge; standing still for good does. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void aMissedMovePacketDoesNotDropTheCharge(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer rider = AirTestSupport.placedPlayer(helper, 2, 1, 1, 0f, 0f);
        KomodoRhinoEntity rhino = helper.spawnWithNoFreeWill(CreatureEntities.KOMODO_RHINO.get(), new BlockPos(8, 1, 1));
        rhino.tameWithName(rider);
        rhino.equipSaddle(null);
        rider.startRiding(rhino, true);
        rider.setSprinting(true);
        double z0 = rhino.getZ();
        for (int i = 1; i <= 12; i++) {
            int step = i;
            // no movement on ticks 5 and 6: two missed packets
            helper.runAfterDelay(i, () -> rhino.setPos(rhino.getX(), rhino.getY(), z0 + 0.25 * Math.min(step, 4) + (step > 6 ? 0.25 * (step - 6) : 0)));
        }
        // scheduled up front: scheduling from inside a callback mutates the map GameTestInfo is iterating
        helper.runAfterDelay(14, () ->
            helper.assertTrue(rhino.chargeTicks() >= 8, "two missed packets keep the charge (" + rhino.chargeTicks() + ")"));
        helper.runAfterDelay(26, () -> {
            helper.assertTrue(rhino.chargeTicks() == 0, "standing still for good drops it (" + rhino.chargeTicks() + ")");
            rhino.ejectPassengers();
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aKomodoRhinoIsFireImmuneAndBreedsTrue(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.MAGMA_BLOCK);
        KomodoRhinoEntity rhino = helper.spawnWithNoFreeWill(CreatureEntities.KOMODO_RHINO.get(), new BlockPos(8, 1, 6));
        helper.assertTrue(rhino.fireImmune(), "fire immune");
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(rhino.getHealth() == rhino.getMaxHealth(), "magma does not hurt it");
            helper.assertTrue(rhino.getBreedOffspring(helper.getLevel(), rhino) instanceof KomodoRhinoEntity, "calves are rhinos");
            helper.succeed();
        });
    }
}
