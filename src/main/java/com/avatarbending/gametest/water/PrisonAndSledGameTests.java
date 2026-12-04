package com.avatarbending.gametest.water;

import com.avatarbending.server.DelayedCasts;
import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.ArmBinding;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.IceMeltData;
import com.avatarbending.core.water.IcePrisonRules;
import com.avatarbending.entity.water.CreepingIceConstruct;
import com.avatarbending.entity.water.IceShellConstruct;
import com.avatarbending.entity.water.IceSledConstruct;
import com.avatarbending.ability.water.WaterStrikes;
import com.avatarbending.core.water.WaterAbilityIds;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/**
 * #8 Ice Prison and #9 Ice Sled (Plan D Task 12), every cast through {@code AbilityCaster.tryCast}:
 * creeping ice races to the target freezing the water on its path and locks the feet in real ice;
 * the dome seals a real ice shell; full encasement puts ice on every side and binds the arms; the ice
 * line raises columns one after another and throws whoever stands in it. Ice Sled: the bender rides a
 * sled that freezes a lane across water; the ramp climbs a wall with hooks above on a sheer face;
 * mist-stepping works arm-bound and freezes ice under the feet; the prison is refused arm-bound. Own
 * batch with its own restore (R-INT-6).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class PrisonAndSledGameTests {
    public static final String BATCH_PRISON_SLED = "water_prison_sled";

    private PrisonAndSledGameTests() {}

    @AfterBatch(batch = BATCH_PRISON_SLED)
    public static void afterBatch(ServerLevel level) {
        level.setDayTime(ordinaryDayTime());
        level.setWeatherParameters(6000, 0, false, false);
        level.setRainLevel(0f);
        level.setThunderLevel(0f);
        IceMeltData.get(level).clear();
    }

    // ------------------------------------------------------------------ #8 Ice Prison

    @GameTest(template = TEMPLATE, batch = BATCH_PRISON_SLED)
    public static void creepingIceFreezesThePathAndLocksTheFeet(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        // A raised stone path at y=1 along x=2, crossed by a two-block water channel at z 4..5.
        for (int z = 0; z <= 10; z++) h.setBlock(2, 1, z, z == 4 || z == 5 ? Blocks.WATER : Blocks.STONE);
        for (int z = 4; z <= 5; z++) {
            h.setBlock(1, 1, z, Blocks.STONE);
            h.setBlock(3, 1, z, Blocks.STONE);
        }
        pool(h, 6, 1, 7, 2);
        ServerPlayer caster = caster(h, 2, 2, 1, 0f, 10f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_prison");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 8));
        h.assertTrue(cast(caster, state, "ice_prison", 0f), "the creeping ice must be accepted");
        List<CreepingIceConstruct> ice = inTest(h, CreepingIceConstruct.class);
        h.assertTrue(ice.size() == 1 && ice.get(0).kind() == CreepingIceConstruct.Kind.CREEP, "creeping ice sets off");
        h.succeedWhen(() -> {
            h.assertTrue(h.getBlockState(new BlockPos(2, 1, 4)).is(Blocks.ICE)
                    && h.getBlockState(new BlockPos(2, 1, 5)).is(Blocks.ICE), "the water on the path must freeze");
            MobEffectInstance slow = zombie.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            h.assertTrue(slow != null && slow.getAmplifier() >= 5, "the target's feet must be locked");
            int shackles = countBlocks(h, Blocks.ICE, new BlockPos(1, 2, 7), new BlockPos(3, 2, 9));
            h.assertTrue(shackles >= 3, "ice shackles round the feet, got " + shackles);
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PRISON_SLED)
    public static void icePrisonEncasesTheTargetAndBindsItsArms(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_prison");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_HELMET)); // no daylight burning
        h.assertTrue(cast(caster, state, "ice_prison_encase", 0f), "R must be accepted");
        h.runAfterDelay(WaterStrikes.strikeTicks(WaterAbilityIds.id("ice_prison_encase")) + 2, () -> {
        // The ice climbs the body over a few ticks; let the rest of the climb land.
        DelayedCasts.runAllPendingNow(caster);
        // The look is a fitted ice shell around the prisoner that stands for the whole binding; no wall of blocks.
        List<IceShellConstruct> shells = inTest(h, IceShellConstruct.class);
        h.assertTrue(shells.size() == 1 && shells.get(0).kind() == IceShellConstruct.Kind.ENCASE,
                "an encasement shell must stand around the target");
        h.assertTrue(shells.get(0).totalTicks() == IcePrisonRules.ENCASE_BIND_TICKS, "it lasts as long as the binding");
        h.assertTrue(shells.get(0).position().distanceTo(zombie.position()) < 0.5, "and it is on the prisoner");
        BlockPos[] sides = {new BlockPos(1, 1, 6), new BlockPos(3, 1, 6), new BlockPos(2, 1, 5), new BlockPos(2, 1, 7),
                new BlockPos(1, 2, 6), new BlockPos(3, 2, 6), new BlockPos(2, 2, 5), new BlockPos(2, 2, 7), new BlockPos(2, 3, 6)};
        for (BlockPos p : sides) h.assertTrue(!h.getBlockState(p).is(Blocks.ICE), "no ice block beside or over the body at " + p);
        h.assertTrue(ArmBinding.isBound(zombie), "full encasement binds the arms (spec 2.1)");
        MobEffectInstance slow = zombie.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        h.assertTrue(slow != null && slow.getAmplifier() >= 5, "the prisoner cannot walk");
        h.assertTrue(zombie.hasEffect(MobEffects.JUMP), "nor jump out");
        h.succeed();
        });
    }

    // Fight-feel 2.2: a trap reads as a colour step. From contact (the hold first showing) to solid ice <= 4 ticks.

    @GameTest(template = TEMPLATE, batch = BATCH_PRISON_SLED)
    public static void creepingIceHoldsAndShacklesWithinFourTicksOfContact(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        for (int z = 0; z <= 10; z++) h.setBlock(2, 1, z, z == 4 || z == 5 ? Blocks.WATER : Blocks.STONE);
        for (int z = 4; z <= 5; z++) {
            h.setBlock(1, 1, z, Blocks.STONE);
            h.setBlock(3, 1, z, Blocks.STONE);
        }
        pool(h, 6, 1, 7, 2);
        ServerPlayer caster = caster(h, 2, 2, 1, 0f, 10f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_prison");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 8));
        h.assertTrue(cast(caster, state, "ice_prison", 0f), "the creeping ice must be accepted");
        int[] contact = {-1};
        h.onEachTick(() -> {
            MobEffectInstance slow = zombie.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            if (contact[0] < 0 && slow != null && slow.getAmplifier() >= 5) contact[0] = 0;
            else if (contact[0] >= 0) contact[0]++;
            if (contact[0] < 0) return;
            int shackles = countBlocks(h, Blocks.ICE, new BlockPos(1, 2, 7), new BlockPos(3, 2, 9));
            if (shackles >= 3) {
                h.assertTrue(contact[0] <= IcePrisonRules.FREEZE_MAX_TICKS, "shackles at tick " + contact[0] + " after the hold");
                h.succeed();
            } else {
                h.assertTrue(contact[0] < IcePrisonRules.FREEZE_MAX_TICKS, "no shackles " + contact[0] + " ticks after the hold");
            }
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PRISON_SLED)
    public static void encasementHoldAndSolidIceWithinFourTicksOfTheStrike(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_prison");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
        h.assertTrue(cast(caster, state, "ice_prison_encase", 0f), "R must be accepted");
        int[] contact = {-1};
        h.onEachTick(() -> {
            MobEffectInstance slow = zombie.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            boolean held = slow != null && slow.getAmplifier() >= 5 && ArmBinding.isBound(zombie);
            if (contact[0] < 0 && held) contact[0] = 0;
            else if (contact[0] >= 0) contact[0]++;
            if (contact[0] < 0) return;
            List<IceShellConstruct> shells = inTest(h, IceShellConstruct.class);
            // The floor block is placed only on air or water (this lab's floor is stone): its delay is pinned in the rules.
            h.assertTrue(IcePrisonRules.ENCASE_BLOCK_START_TICKS <= IcePrisonRules.FREEZE_MAX_TICKS, "floor block delay");
            if (!shells.isEmpty()) {
                h.assertTrue(shells.get(0).riseTicks() <= IcePrisonRules.FREEZE_MAX_TICKS, "the shell climbs in <= 4 ticks");
                h.assertTrue(contact[0] <= IcePrisonRules.FREEZE_MAX_TICKS, "solid shell at tick " + contact[0] + " after the hold");
                h.succeed();
            } else {
                h.assertTrue(contact[0] < IcePrisonRules.FREEZE_MAX_TICKS, "no shell " + contact[0] + " ticks after the hold");
            }
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PRISON_SLED)
    public static void domeHoldsAtOnceAndClosesWithinFourTicks(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 13, 1, 14, 2);
        ServerPlayer caster = caster(h, 7, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_prison");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(7, 1, 7));
        h.assertTrue(cast(caster, state, "ice_prison", 1f), "hold L must be accepted");
        MobEffectInstance slow = zombie.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        h.assertTrue(slow != null && slow.getAmplifier() >= 5, "the hold lands on the cast tick");
        h.assertTrue(IcePrisonRules.domeClosedTicks() <= IcePrisonRules.FREEZE_MAX_TICKS, "the rules close the dome in <= 4 ticks");
        int[] age = {0};
        h.onEachTick(() -> {
            age[0]++;
            int walls = countBlocks(h, Blocks.ICE, new BlockPos(5, 1, 5), new BlockPos(9, 4, 9));
            if (walls == IcePrisonRules.dome().size()) h.succeed();
            else h.assertTrue(age[0] <= IcePrisonRules.FREEZE_MAX_TICKS + 1, "dome not whole after " + age[0] + " ticks: " + walls);
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PRISON_SLED)
    public static void theEncasementShellBreaksWhenThePrisonerBurns(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_prison");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 6));
        zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_HELMET)); // no daylight burning
        h.assertTrue(cast(caster, state, "ice_prison_encase", 0f), "R must be accepted");
        h.runAfterDelay(WaterStrikes.strikeTicks(WaterAbilityIds.id("ice_prison_encase")) + 2, () -> {
            DelayedCasts.runAllPendingNow(caster);
            h.assertTrue(inTest(h, IceShellConstruct.class).size() == 1, "the shell stands");
            zombie.setSecondsOnFire(5);
            h.runAfterDelay(4, () -> {
                h.assertTrue(inTest(h, IceShellConstruct.class).isEmpty(), "fire breaks the shell");
                h.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PRISON_SLED)
    public static void heldIcePrisonSealsADome(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 13, 1, 14, 2);
        ServerPlayer caster = caster(h, 7, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_prison");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(7, 1, 7));
        h.assertTrue(cast(caster, state, "ice_prison", 1f), "hold L must be accepted");
        // Water wraps the target, then the ice climbs the wall layer by layer: nothing is placed on the press itself.
        h.assertTrue(countBlocks(h, Blocks.ICE, new BlockPos(5, 1, 5), new BlockPos(9, 4, 9)) == 0,
                "the dome is not there on the press: water wraps the target first");
        DelayedCasts.runAllPendingNow(caster);
        int walls = countBlocks(h, Blocks.ICE, new BlockPos(5, 1, 5), new BlockPos(9, 4, 9));
        h.assertTrue(walls == IcePrisonRules.dome().size(), "the dome must be whole, real ice: " + walls + " of "
                + IcePrisonRules.dome().size());
        h.assertTrue(h.getBlockState(new BlockPos(7, 4, 7)).is(Blocks.ICE), "and sealed overhead");
        h.assertTrue(h.getBlockState(new BlockPos(7, 1, 7)).isAir(), "never inside the target");
        h.assertTrue(zombie.isAlive(), "a dome holds, it does not kill");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PRISON_SLED)
    public static void iceLineRaisesTwistingColumnsAndThrows(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        ServerPlayer caster = caster(h, 2, 1, 0, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_prison");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 5));
        float before = zombie.getHealth();
        h.assertTrue(cast(caster, state, "ice_prison_line", 0f), "shift must be accepted");
        h.succeedWhen(() -> {
            int columns = 0;
            for (int z = 2; z <= 9; z++) if (h.getBlockState(new BlockPos(2, 1, z)).is(Blocks.ICE)) columns++;
            h.assertTrue(columns >= 6, "a row of ice columns along the line, got " + columns);
            h.assertTrue(h.getBlockState(new BlockPos(2, 2, 3)).is(Blocks.ICE), "columns are at least two high");
            h.assertTrue(zombie.getHealth() < before, "the creature in the line is struck");
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PRISON_SLED)
    public static void armsBoundThePrisonFailsButMistSteppingWorks(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 1, 1, 3, 4); // open water under the footfall (stone-ringed, floor below: nothing flows)
        ServerPlayer caster = caster(h, 2, 3, 2, 0f, 0f); // airborne, two blocks above the water surface
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_sled", "ice_prison");
        ArmBinding.bind(caster, 200);
        h.assertFalse(cast(caster, state, "ice_prison", 0f), "the prison needs arms: refused while bound");
        h.assertTrue(cast(caster, state, "ice_sled_mist_step", 0f), "the lower body can bend: allowed while arm-bound");
        List<IceSledConstruct> mist = inTest(h, IceSledConstruct.class);
        h.assertTrue(mist.size() == 1 && mist.get(0).kind() == IceSledConstruct.Kind.MIST_STEP, "mist-stepping");
        // Mist step freezes the water SOURCE under an airborne caster, in place at the water's own level.
        h.succeedWhen(() -> {
            h.assertTrue(h.getBlockState(new BlockPos(2, 1, 2)).is(Blocks.ICE),
                    "a platform of ice must form on the water under the footfall");
            h.assertTrue(!h.getBlockState(new BlockPos(2, 2, 2)).is(Blocks.ICE), "and it never stacks upward");
        });
    }

    // ------------------------------------------------------------------ #9 Ice Sled

    @GameTest(template = TEMPLATE, batch = BATCH_PRISON_SLED)
    public static void iceRampClimbsTheWallWithHooksAbove(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 5; y++) h.setBlock(x, y, 7, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_sled");
        h.assertTrue(cast(caster, state, "ice_sled_ramp", 0f), "R must be accepted");
        // Gap of 4 air columns (z 3..6): the wall is 5 high, so 4 steps (z 6 top at y 4 .. z 3 top at y 1).
        h.assertTrue(h.getBlockState(new BlockPos(2, 4, 6)).is(Blocks.ICE), "the top step stands against the wall");
        h.assertTrue(h.getBlockState(new BlockPos(2, 1, 3)).is(Blocks.ICE), "the bottom step starts near the bender");
        h.assertTrue(h.getBlockState(new BlockPos(2, 2, 3)).isAir(), "steps descend: the first step is one block high");
        h.assertTrue(h.getBlockState(new BlockPos(2, 2, 4)).is(Blocks.ICE) && h.getBlockState(new BlockPos(2, 3, 4)).isAir(),
                "a stair, not a wall");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PRISON_SLED)
    public static void aSheerWallGetsIceHooks(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 5; y++) h.setBlock(x, y, 4, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_sled");
        h.assertTrue(cast(caster, state, "ice_sled_ramp", 0f), "R must be accepted");
        // One air column (z 3): one step at y 1, then hooks at y 3 and y 5 on the face.
        h.assertTrue(h.getBlockState(new BlockPos(2, 1, 3)).is(Blocks.ICE), "one step");
        h.assertTrue(h.getBlockState(new BlockPos(2, 3, 3)).is(Blocks.ICE) && h.getBlockState(new BlockPos(2, 5, 3)).is(Blocks.ICE),
                "ice hooks every second block up the sheer face");
        h.assertTrue(h.getBlockState(new BlockPos(2, 4, 3)).isAir(), "hooks, not a column");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PRISON_SLED)
    public static void iceSledCarriesTheBenderAndFreezesALaneAcrossWater(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        // Stone at y=1 everywhere along the lane except a water crossing at z 4..7; a wall at z 11.
        for (int z = 0; z <= 11; z++) for (int x = 0; x <= 4; x++) {
            boolean water = z >= 4 && z <= 7 && x >= 1 && x <= 3;
            h.setBlock(x, 1, z, water ? Blocks.WATER : Blocks.STONE);
        }
        for (int x = 0; x <= 4; x++) h.setBlock(x, 2, 11, Blocks.STONE);
        pool(h, 8, 1, 9, 2);
        ServerPlayer caster = caster(h, 2, 2, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_sled");
        h.assertTrue(cast(caster, state, "ice_sled", 0f), "L must be accepted");
        h.assertTrue(caster.getVehicle() instanceof IceSledConstruct, "the bender rides the sled");
        Vec3 start = caster.position();
        h.succeedWhen(() -> {
            h.assertTrue(countBlocks(h, Blocks.ICE, new BlockPos(1, 1, 4), new BlockPos(3, 1, 7)) >= 3,
                    "the sled must lay an ice lane across the water");
            h.assertTrue(caster.position().z - start.z > 4 || inTest(h, IceSledConstruct.class).isEmpty(),
                    "and carry the bender across");
            h.assertTrue(inTest(h, IceSledConstruct.class).isEmpty(), "and shatter at the wall");
        });
    }

    // ------------------------------------------------------------------ #9 variant: water-jet propulsion of a boat

    private static net.minecraft.world.entity.vehicle.Boat boatWith(GameTestHelper h, ServerPlayer rider, int x, int y, int z) {
        net.minecraft.world.entity.vehicle.Boat boat = EntityType.BOAT.create(h.getLevel());
        Vec3 at = h.absoluteVec(new Vec3(x + 0.5, y, z + 0.5));
        boat.moveTo(at.x, at.y, at.z, 0f, 0f);
        h.getLevel().addFreshEntity(boat);
        rider.startRiding(boat, true);
        return boat;
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PRISON_SLED)
    public static void iceSledPushesABoatAtSledSpeedWithTheCasterAboard(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 8, 1, 9, 2); // the bender needs water nearby; the caster stands well clear of it
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_sled");
        net.minecraft.world.entity.vehicle.Boat boat = boatWith(h, caster, 2, 1, 1);
        h.assertTrue(caster.getVehicle() == boat, "setup: the caster sits in the boat");
        h.assertTrue(cast(caster, state, "ice_sled", 0f), "L must be accepted");
        h.assertTrue(caster.getVehicle() == boat, "no board is formed: the caster stays in the boat");
        h.assertTrue(inTest(h, IceSledConstruct.class).stream().noneMatch(c -> c.kind() == IceSledConstruct.Kind.SLED),
                "no sled is formed");
        h.assertTrue(inTest(h, IceSledConstruct.class).stream().anyMatch(c -> c.kind() == IceSledConstruct.Kind.BOAT_JET),
                "the water jet is on");
        double[] z0 = {boat.getZ()};
        h.runAfterDelay(10, () -> {
            double moved = boat.getZ() - z0[0];
            double expect = 10 * com.avatarbending.core.water.IceSledRules.BOAT_SPEED;
            h.assertTrue(Math.abs(moved - expect) < 0.12 * expect, "the boat ran " + moved + " blocks in 10 ticks, expected about " + expect);
            h.assertTrue(Math.abs(boat.getX() - h.absoluteVec(new Vec3(2.5, 1, 1.5)).x) < 0.05, "straight ahead");
            h.assertTrue(caster.getVehicle() == boat, "the caster is still aboard");
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PRISON_SLED)
    public static void theBoatJetEndsWhenTheCasterLeavesTheBoat(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 8, 1, 9, 2); // the bender needs water nearby; the caster stands well clear of it
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_sled");
        net.minecraft.world.entity.vehicle.Boat boat = boatWith(h, caster, 2, 1, 1);
        h.assertTrue(cast(caster, state, "ice_sled", 0f), "L must be accepted");
        h.runAfterDelay(4, () -> {
            caster.stopRiding();
            double[] z = {boat.getZ()};
            h.runAfterDelay(6, () -> {
                h.assertTrue(inTest(h, IceSledConstruct.class).isEmpty(), "the jet ends with the ride");
                h.assertTrue(Math.abs(boat.getZ() - z[0]) < 0.3, "and the empty boat is no longer pushed");
                h.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PRISON_SLED)
    public static void theIceSledOnFootIsStillTheBoard(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 8, 1, 9, 2); // the bender needs water nearby; the caster stands well clear of it
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_sled");
        h.assertTrue(cast(caster, state, "ice_sled", 0f), "L must be accepted");
        h.assertTrue(caster.getVehicle() instanceof IceSledConstruct sled && sled.kind() == IceSledConstruct.Kind.SLED,
                "out of a boat the sled forms as before");
        h.assertTrue(inTest(h, IceSledConstruct.class).stream().noneMatch(c -> c.kind() == IceSledConstruct.Kind.BOAT_JET),
                "and no boat jet");
        h.succeed();
    }

    // ------------------------------------------------------------------ #8 variant: joint flash-freeze

    private static Zombie hardyZombie(GameTestHelper h, int x, int y, int z) {
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(x, y, z));
        zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
        return zombie;
    }

    private static long encaseShells(GameTestHelper h) {
        return inTest(h, IceShellConstruct.class).stream().filter(c -> c.kind() == IceShellConstruct.Kind.ENCASE).count();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PRISON_SLED)
    public static void aJointFreezeBindsBothThenTheCasterBreaksOutAfterOneAndAHalfSecondsAndTheTargetStaysBound(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 1, 1, 3, 3);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_prison");
        Zombie zombie = hardyZombie(h, 2, 1, 3);
        h.assertTrue(cast(caster, state, "ice_prison_encase", 0f), "R must be accepted");
        int strike = WaterStrikes.strikeTicks(WaterAbilityIds.id("ice_prison_encase"));
        h.runAfterDelay(strike + 2, () -> {
            DelayedCasts.runAllPendingNow(caster);
            h.assertTrue(ArmBinding.isBound(zombie), "the target is bound");
            h.assertTrue(ArmBinding.isBound(caster), "so is the caster");
            h.assertTrue(encaseShells(h) == 2, "two shells: " + encaseShells(h));
            h.assertTrue(caster.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the caster cannot walk while frozen");
            h.runAfterDelay(IcePrisonRules.JOINT_CASTER_FREE_TICKS - 6, () -> {
                h.assertTrue(ArmBinding.isBound(caster), "still frozen just before 1.5 s");
                h.runAfterDelay(12, () -> {
                    h.assertTrue(!ArmBinding.isBound(caster), "the caster is free after 1.5 s");
                    h.assertTrue(!caster.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "and can walk");
                    h.assertTrue(ArmBinding.isBound(zombie), "the target is still bound");
                    h.assertTrue(zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "and held");
                    h.assertTrue(encaseShells(h) == 1, "only the target's shell remains: " + encaseShells(h));
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PRISON_SLED)
    public static void anEncaseOutOfWaterKeepsTheNormalSingleFreeze(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 8, 1, 9, 2); // the bender needs water nearby; the caster stands well clear of it
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_prison");
        Zombie zombie = hardyZombie(h, 2, 1, 3);
        h.assertTrue(cast(caster, state, "ice_prison_encase", 0f), "R must be accepted");
        h.runAfterDelay(WaterStrikes.strikeTicks(WaterAbilityIds.id("ice_prison_encase")) + 2, () -> {
            DelayedCasts.runAllPendingNow(caster);
            h.assertTrue(ArmBinding.isBound(zombie), "the target is bound");
            h.assertTrue(!ArmBinding.isBound(caster), "the caster is not");
            h.assertTrue(encaseShells(h) == 1, "one shell only: " + encaseShells(h));
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_PRISON_SLED)
    public static void anEncaseOnATargetBeyondTwoBlocksKeepsTheNormalSingleFreezeEvenInWater(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 2, 2, 2, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "ice_prison");
        Zombie zombie = hardyZombie(h, 2, 1, 6);
        h.assertTrue(cast(caster, state, "ice_prison_encase", 0f), "R must be accepted");
        h.runAfterDelay(WaterStrikes.strikeTicks(WaterAbilityIds.id("ice_prison_encase")) + 2, () -> {
            DelayedCasts.runAllPendingNow(caster);
            h.assertTrue(ArmBinding.isBound(zombie), "the target is bound");
            h.assertTrue(!ArmBinding.isBound(caster), "the caster is not");
            h.assertTrue(encaseShells(h) == 1, "one shell only: " + encaseShells(h));
            h.succeed();
        });
    }
}
