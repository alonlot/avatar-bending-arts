package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.earth.EarthWave;
import com.avatarbending.ability.earth.EarthWaveEarthElevator;
import com.avatarbending.ability.earth.EarthWaveOutwardSurge;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthWavePalisade;
import com.avatarbending.core.earth.JingMeter;
import com.avatarbending.world.earth.EarthPlayerTracker;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.entity.earth.EarthWaveConstruct;
import com.avatarbending.world.earth.EarthScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Plan 3B Task 12: Earth Wave (#8) through the real AbilityCaster - the ridden wave (looking level,
 * tap and hold, rolling up a step, breaking against a wall, Concentration, no earth), the hold's
 * charge feedback, the outward surge, the earth elevator and stair folding.
 *
 * <p>The rider is a channel-less networked player (see {@link EarthTestSupport}); once it rides,
 * the level ticks it as a passenger ({@code ServerPlayer.tick}), which only queues packets.
 *
 * <p>DEFERRED (ruling EA-1): {@code earthWaveDrivesAChutePad} - EarthBlocks.CHUTE_LIFT_PAD is on
 * lane-earth-world and not in this base. The wave already offers every new ground block it rolls
 * onto to {@code EarthPulses.deliver(..., WAVE)}; the controller adds the test after the merge.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthWaveGameTests {

    /** The crest heaves up on the release clip's rise; check a couple of ticks after it. */
    private static final int RISEN = EarthWave.STRIKE_TICKS + 2;

    private EarthWaveGameTests() {}

    private static int total(GameTestHelper h, Block block) {
        int n = 0;
        for (int y = 0; y < EarthTestSupport.SIZE_Y; y++) n += EarthTestSupport.count(h, block, y);
        return n;
    }

    /**
     * Test teardown: the casters are never added to the level, so nothing removes them. Cancel the
     * caster's pending scheduler steps and discard whatever the test spawned, so nothing leaks into
     * the next test's plot (a wave left riding crosses the arena and into its neighbours).
     */
    private static void finish(GameTestHelper h, ServerPlayer caster) {
        EarthScheduler.cancelOwner(caster.getUUID());
        for (EarthWaveConstruct w : waves(h)) w.discard();
        for (var rock : EarthTestSupport.entities(h, EarthBlockConstruct.class)) rock.discard();
    }

    private static List<EarthWaveConstruct> waves(GameTestHelper h) {
        return EarthTestSupport.entities(h, EarthWaveConstruct.class);
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 80)
    public static void earthWaveCarriesTheRiderAlongALevelLook(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 3f); // the recorder's level look
        BenderState s = EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");
        int stone = total(h, Blocks.STONE);

        h.assertTrue(EarthTestSupport.cast(caster, "earth_wave", 0f), "the cast must be accepted");
        h.assertFalse(caster.isPassenger(), "the crest rises on the clip's beat, not before");

        double[] start = new double[2];
        h.runAtTickTime(RISEN, () -> {
            h.assertTrue(caster.getVehicle() instanceof EarthWaveConstruct, "the bender must be riding the wave");
            EarthWaveConstruct wave = (EarthWaveConstruct) caster.getVehicle();
            h.assertTrue(Math.abs(caster.getY() - (wave.getY() + wave.crestTop())) < 0.01,
                    "the rider stands on the crest's top");
            start[0] = wave.getZ();
            start[1] = s.chi().get();
        });
        h.runAtTickTime(RISEN + 20, () -> {
            h.assertTrue(caster.getVehicle() instanceof EarthWaveConstruct, "still riding after a second");
            EarthWaveConstruct wave = (EarthWaveConstruct) caster.getVehicle();
            double moved = wave.getZ() - start[0];
            h.assertTrue(moved > 4.0, "the wave carries the bender along the look (+Z), moved " + moved);
            h.assertTrue(Math.abs(wave.getX() - h.absoluteVec(new net.minecraft.world.phys.Vec3(8.5, 0, 0)).x) < 0.05,
                    "and straight along it");
            h.assertTrue(s.chi().get() < start[1] - 5f, "riding costs chi every tick: " + start[1] + " -> " + s.chi().get());
            h.assertTrue(total(h, Blocks.STONE) == stone && EarthTestSupport.count(h, Blocks.STONE, 5) == 0,
                    "earth skating leaves the ground as it was");
            finish(h, caster);
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 40)
    public static void earthWaveHeldRidesLongerFasterAndHigher(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");

        EarthTestSupport.cast(caster, "earth_wave", 1f);

        h.runAtTickTime(RISEN, () -> {
            h.assertTrue(caster.getVehicle() instanceof EarthWaveConstruct, "riding");
            EarthWaveConstruct wave = (EarthWaveConstruct) caster.getVehicle();
            h.assertTrue(wave.lifeTicks() > 120, "a held wave rides 8 s, has " + wave.lifeTicks());
            h.assertTrue(wave.crestScale() > 1.4f, "and stands taller, scale " + wave.crestScale());
            h.assertTrue(wave.carried().is(Blocks.DIRT), "the crest is the ground's own block");
            finish(h, caster);
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 80)
    public static void earthWaveRollsUpAStep(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 0; x < EarthTestSupport.SIZE_X; x++) {
            for (int z = 7; z < EarthTestSupport.SIZE_Z; z++) h.setBlock(x, 5, z, Blocks.STONE);
        }
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");

        EarthTestSupport.cast(caster, "earth_wave", 0f);

        h.runAtTickTime(RISEN + 30, () -> {
            h.assertTrue(caster.getVehicle() instanceof EarthWaveConstruct, "a one-block step does not stop the wave");
            EarthWaveConstruct wave = (EarthWaveConstruct) caster.getVehicle();
            double y = h.relativeVec(wave.position()).y;
            h.assertTrue(h.relativeVec(wave.position()).z > 8 && Math.abs(y - 6.0) < 0.01,
                    "it rolled up onto the step: z " + h.relativeVec(wave.position()).z + " y " + y);
            finish(h, caster);
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 100)
    public static void earthWaveBreaksAgainstAWallAndDropsTheRider(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 0; x < EarthTestSupport.SIZE_X; x++) {
            h.setBlock(x, 5, 9, Blocks.STONE_BRICKS);
            h.setBlock(x, 6, 9, Blocks.STONE_BRICKS);
        }
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");

        EarthTestSupport.cast(caster, "earth_wave", 1f);

        h.runAtTickTime(RISEN + 2, () -> h.assertTrue(caster.isPassenger(), "setup: riding"));
        h.runAtTickTime(70, () -> {
            h.assertFalse(caster.isPassenger(), "a two-high wall breaks the wave and throws the rider off");
            h.assertTrue(waves(h).isEmpty(), "the crest is gone");
            h.assertTrue(h.relativeVec(caster.position()).z < 9.0, "the rider stays on the near side of the wall");
            h.assertTrue(EarthTestSupport.at(h, 8, 5, 9).is(Blocks.STONE_BRICKS)
                    && EarthTestSupport.at(h, 8, 6, 9).is(Blocks.STONE_BRICKS), "the wall is untouched");
            finish(h, caster);
            h.succeed();
        });
    }

    /** Earth spec passive Concentration: any damage while riding ends it and dismounts the player. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 60)
    public static void earthWaveAnyDamageEndsTheRide(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 5, 2));
        EarthTestSupport.cast(caster, "earth_wave", 1f);

        h.runAtTickTime(RISEN + 3, () -> {
            h.assertTrue(caster.getVehicle() instanceof EarthWaveConstruct, "setup: riding");
            EarthWaveConstruct wave = (EarthWaveConstruct) caster.getVehicle();
            h.assertTrue(caster.hurt(EarthTestSupport.attackBy(h.getLevel(), husk), 1f), "setup: the blow lands");
            h.assertFalse(caster.isPassenger(), "concentration: any damage dismounts the rider");
            h.assertTrue(wave.isRemoved(), "and the wave falls apart");
            finish(h, caster);
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 40)
    public static void earthWaveNeedsEarthUnderfoot(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.OAK_PLANKS, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");

        EarthTestSupport.cast(caster, "earth_wave", 0f);

        h.runAtTickTime(RISEN + 2, () -> {
            h.assertFalse(caster.isPassenger(), "no wave rises out of a wooden floor");
            h.assertTrue(waves(h).isEmpty(), "nothing spawned");
            finish(h, caster);
            h.succeed();
        });
    }

    /** The hold's charge feedback is world feedback only: the ground swells, nothing is edited or ridden. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 40)
    public static void earthWaveChargeSwellsWithoutEditing(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");
        EarthWave wave = (EarthWave) Abilities.REGISTRY.get("avatarbending:earth_wave").orElseThrow();
        int stone = total(h, Blocks.STONE);

        for (int t = 1; t <= 40; t++) wave.chargingTick(caster, t);

        h.assertTrue(total(h, Blocks.STONE) == stone && EarthTestSupport.count(h, Blocks.STONE, 5) == 0,
                "the swell is particles and sound; it does not raise anything");
        h.assertFalse(caster.isPassenger(), "and the ride waits for the release");
        finish(h, caster);
            h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 60)
    public static void earthWaveOutwardSurgeStrikesAndCrashesIntoABerm(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 3f); // level look
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 6));
        float start = husk.getHealth();
        double startZ = husk.getZ();

        h.assertTrue(EarthTestSupport.cast(caster, "earth_wave_outward_surge", 0f), "the cast must be accepted");
        h.assertTrue(waves(h).isEmpty(), "the surge leaves on the double push, not before");

        h.runAtTickTime(EarthWaveOutwardSurge.PUSH_TICKS + 30, () -> {
            h.assertTrue(husk.getHealth() < start, "the surge must strike a creature in its path");
            h.assertTrue(husk.getZ() > startZ + 0.5, "and throw it back along the surge, z " + startZ + " -> " + husk.getZ());
            for (int x = 7; x <= 9; x++) {
                h.assertTrue(EarthTestSupport.at(h, x, 5, 11).is(Blocks.STONE) && EarthTestSupport.at(h, x, 6, 11).is(Blocks.STONE),
                        "the surge ends in a two-high berm, three wide, 8 out (x=" + x + ")");
            }
            h.assertTrue(EarthTestSupport.count(h, Blocks.STONE, 5) == 3 && EarthTestSupport.count(h, Blocks.STONE, 7) == 0,
                    "and nothing else rises, got " + EarthTestSupport.count(h, Blocks.STONE, 5));
            h.assertTrue(waves(h).isEmpty(), "the surge is spent");
            finish(h, caster);
            h.succeed();
        });
    }

    /** A Jing-full release draws the Dai Li palisade: five thin planks, 1.6 to 2.2 tall, across the path. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 60)
    public static void earthWaveOutwardSurgeJingFullIsATallPalisade(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");
        for (int i = 0; i < JingMeter.TICKS_TO_FULL; i++) EarthPlayerTracker.jing(caster).tick(true, false);

        h.assertTrue(EarthTestSupport.cast(caster, "earth_wave_outward_surge", 0f), "the cast must be accepted");
        h.runAtTickTime(EarthWaveOutwardSurge.PUSH_TICKS + 2, () -> {
            h.assertTrue(waves(h).size() == 1, "one surge entity left on the push, got " + waves(h).size());
            EarthWaveConstruct wave = waves(h).get(0);
            h.assertTrue(wave.palisade(), "a Jing-full release draws the palisade");
            float min = 9f;
            for (int i = 0; i < EarthWavePalisade.PLANKS; i++) min = Math.min(min, EarthWavePalisade.height(i));
            h.assertTrue(min >= 1.6f, "every plank stands at least 1.6 tall, got " + min);
            finish(h, caster);
            h.succeed();
        });
    }

    /** The plain tap keeps the low three-crest surge. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 60)
    public static void earthWaveOutwardSurgeTapIsNotAPalisade(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");
        EarthTestSupport.cast(caster, "earth_wave_outward_surge", 0f);
        h.runAtTickTime(EarthWaveOutwardSurge.PUSH_TICKS + 2, () -> {
            h.assertTrue(waves(h).size() == 1 && !waves(h).get(0).palisade(), "the tap is the low surge");
            finish(h, caster);
            h.succeed();
        });
    }

    /** The palisade breaks apart on the first creature: it is flung up and outward as tumbling plank chunks. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 60)
    public static void earthWavePalisadeBreaksApartOnHit(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");
        for (int i = 0; i < JingMeter.TICKS_TO_FULL; i++) EarthPlayerTracker.jing(caster).tick(true, false);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 6));
        float start = husk.getHealth();
        int[] mostChunks = {0};
        double[] highest = {0};

        h.assertTrue(EarthTestSupport.cast(caster, "earth_wave_outward_surge", 0f), "the cast must be accepted");
        h.onEachTick(() -> {
            var chunks = EarthTestSupport.entities(h, EarthBlockConstruct.class);
            mostChunks[0] = Math.max(mostChunks[0], chunks.size());
            for (var c : chunks) highest[0] = Math.max(highest[0], c.getY() - h.absolutePos(BlockPos.ZERO).getY());
        });
        h.runAtTickTime(EarthWaveOutwardSurge.PUSH_TICKS + 30, () -> {
            h.assertTrue(husk.getHealth() < start, "the palisade must strike the creature in its path");
            h.assertTrue(waves(h).isEmpty(), "and be gone: it broke apart on the hit, no berm");
            h.assertTrue(mostChunks[0] >= EarthWavePalisade.PLANKS * 2,
                    "each plank is flung as chunks, most at once " + mostChunks[0]);
            h.assertTrue(highest[0] > 5.8, "the chunks are flung up, highest y " + highest[0]);
            finish(h, caster);
            h.succeed();
        });
    }

    /** Shallow earth (two bendable layers over bedrock): the berm still stands two high, topped up from a trench. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 60)
    public static void earthWaveOutwardSurgeBermOnShallowGround(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.BEDROCK, 2);
        for (int x = 0; x < EarthTestSupport.SIZE_X; x++) {
            for (int z = 0; z < EarthTestSupport.SIZE_Z; z++) {
                h.setBlock(x, 3, z, Blocks.DIRT);
                h.setBlock(x, 4, z, Blocks.DIRT);
            }
        }
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");
        int dirt = total(h, Blocks.DIRT);

        EarthTestSupport.cast(caster, "earth_wave_outward_surge", 0f);

        h.runAtTickTime(EarthWaveOutwardSurge.PUSH_TICKS + 30, () -> {
            for (int x = 7; x <= 9; x++) {
                h.assertTrue(EarthTestSupport.at(h, x, 5, 11).is(Blocks.DIRT) && EarthTestSupport.at(h, x, 6, 11).is(Blocks.DIRT),
                        "a two-high berm even on shallow earth (x=" + x + ")");
            }
            h.assertTrue(total(h, Blocks.DIRT) == dirt, "material is conserved: the extra came out of a trench");
            finish(h, caster);
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 100)
    public static void earthWaveEarthElevatorGrindsUpTheFaceAndSetsALedge(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 6; x <= 10; x++) {
            for (int y = 5; y <= 7; y++) h.setBlock(x, y, 9, Blocks.STONE_BRICKS);
        }
        // The lift is a ridden construct: it must be entity-ticking from the tick it spawns, or the rider
        // has not moved yet when the climb is checked (the old flake: "and it is climbing").
        EarthTestSupport.whenArenaHeld(h, () -> {
            ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 3f); // facing the wall, level look
            EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");

            h.assertTrue(EarthTestSupport.cast(caster, "earth_wave_earth_elevator", 0f), "the cast must be accepted");

            long t0 = h.getTick();
            h.runAtTickTime(t0 + EarthWaveEarthElevator.LIFT_TICKS + 3, () -> {
                h.assertTrue(caster.getVehicle() instanceof EarthWaveConstruct w && w.mode() == EarthWaveConstruct.Mode.ELEVATOR,
                        "the bender rides the chunk up");
                h.assertTrue(EarthTestSupport.at(h, 8, 4, 8).isAir(), "the chunk they stood on broke loose");
                h.assertTrue(h.relativeVec(caster.position()).y > 5.1, "and it is climbing");
            });
            h.runAtTickTime(t0 + 55, () -> {
                h.assertFalse(caster.isPassenger(), "the ride ends at the top");
                h.assertTrue(EarthTestSupport.at(h, 8, 7, 8).is(Blocks.STONE), "the chunk set into the face as a ledge, flush with its top");
                h.assertTrue(Math.abs(h.relativeVec(caster.position()).y - 8.0) < 0.01,
                        "the bender stands at the top of the wall, y=" + h.relativeVec(caster.position()).y);
                h.assertTrue(EarthTestSupport.at(h, 8, 5, 8).isAir() && EarthTestSupport.at(h, 8, 6, 8).isAir(),
                        "only the one chunk moved");
                h.assertTrue(waves(h).isEmpty(), "the elevator is gone");
                finish(h, caster);
                h.succeed();
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 40)
    public static void earthWaveEarthElevatorNeedsAFace(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");

        EarthTestSupport.cast(caster, "earth_wave_earth_elevator", 0f);

        h.runAtTickTime(EarthWaveEarthElevator.LIFT_TICKS + 5, () -> {
            h.assertFalse(caster.isPassenger(), "open ground: nothing to climb");
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 8).is(Blocks.STONE), "and the ground stays");
            finish(h, caster);
            h.succeed();
        });
    }

    /** A solid built staircase (bricks under every step) folds into one slope: nothing stands above the ramp surface. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 80)
    public static void earthWaveStairFoldingGrindsTheMassIntoASlope(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int i = 0; i < 4; i++) {
            for (int y = 5; y < 5 + i; y++) h.setBlock(8, y, 6 + i, Blocks.STONE_BRICKS);
            h.setBlock(8, 5 + i, 6 + i, Blocks.STONE_BRICK_STAIRS);
        }
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 3.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");
        h.assertTrue(EarthTestSupport.cast(caster, "earth_wave_earth_elevator", 0f), "the cast must be accepted");

        h.runAtTickTime(EarthWaveEarthElevator.FOLD_TICKS + 4 * EarthWaveEarthElevator.FOLD_EVERY + 6, () -> {
            int[] topY = {5, 5, 6, 6};
            SlabType[] half = {SlabType.BOTTOM, SlabType.TOP, SlabType.BOTTOM, SlabType.TOP};
            for (int i = 0; i < 4; i++) {
                var top = EarthTestSupport.at(h, 8, topY[i], 6 + i);
                h.assertTrue(top.is(Blocks.STONE_BRICK_SLAB) && top.getValue(SlabBlock.TYPE) == half[i],
                        "column " + i + " ends in the ramp slab " + half[i] + ": " + top);
                for (int y = topY[i] + 1; y <= 8; y++) {
                    h.assertTrue(EarthTestSupport.at(h, 8, y, 6 + i).isAir(),
                            "nothing stands above the ramp in column " + i + " at y=" + y);
                }
            }
            finish(h, caster);
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 60)
    public static void earthWaveStairFoldingFlattensTheStaircase(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        // A diagonal flight: each step touches the next only at an edge (26-neighbour connected).
        h.setBlock(8, 5, 6, Blocks.STONE_BRICK_STAIRS);
        h.setBlock(8, 6, 7, Blocks.STONE_BRICK_STAIRS);
        h.setBlock(8, 7, 8, Blocks.STONE_BRICK_STAIRS);
        h.setBlock(8, 6, 8, Blocks.STONE_BRICKS);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 3.5, 0f, 3f); // level look at the flight

        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");
        h.assertTrue(EarthTestSupport.cast(caster, "earth_wave_earth_elevator", 0f), "the cast must be accepted");
        h.assertTrue(EarthTestSupport.at(h, 8, 7, 8).is(Blocks.STONE_BRICK_STAIRS), "it folds on the press, not before");
        h.assertFalse(caster.isPassenger(), "aimed at stairs: no elevator");

        h.runAtTickTime(EarthWaveEarthElevator.FOLD_TICKS + 10, () -> {
            // The flight folds into a smooth ramp climbing half a block per step: bottom slab, top slab
            // one cell later in the same height, then the next bottom slab one cell up (StairRamp).
            var low = EarthTestSupport.at(h, 8, 5, 6);
            var mid = EarthTestSupport.at(h, 8, 5, 7);
            var high = EarthTestSupport.at(h, 8, 6, 8);
            h.assertTrue(low.is(Blocks.STONE_BRICK_SLAB) && low.getValue(SlabBlock.TYPE) == SlabType.BOTTOM,
                    "the first step is a bottom slab: " + low);
            h.assertTrue(mid.is(Blocks.STONE_BRICK_SLAB) && mid.getValue(SlabBlock.TYPE) == SlabType.TOP,
                    "the second step is the top slab of the same height: " + mid);
            h.assertTrue(high.is(Blocks.STONE_BRICK_SLAB) && high.getValue(SlabBlock.TYPE) == SlabType.BOTTOM,
                    "the third step is a bottom slab one cell up, replacing the support: " + high);
            h.assertTrue(EarthTestSupport.at(h, 8, 6, 7).isAir(), "the stair that stood above the ramp is ground away");
            h.assertTrue(EarthTestSupport.at(h, 8, 7, 8).isAir(), "so is the top step: the ramp is smooth, not stepped");
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 3).is(Blocks.STONE), "and the ground underfoot is untouched");
            finish(h, caster);
            h.succeed();
        });
    }

    /** Concentration also holds on the elevator: a blow mid-climb drops the rider, and the chunk goes back. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 100)
    public static void earthWaveElevatorDamageEndsTheClimbAndTheChunkSettlesBack(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 6; x <= 10; x++) {
            for (int y = 5; y <= 9; y++) h.setBlock(x, y, 9, Blocks.STONE_BRICKS);
        }
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 5, 2));
        EarthTestSupport.cast(caster, "earth_wave_earth_elevator", 0f);

        h.runAtTickTime(EarthWaveEarthElevator.LIFT_TICKS + 6, () -> {
            h.assertTrue(caster.getVehicle() instanceof EarthWaveConstruct, "setup: climbing");
            EarthWaveConstruct lift = (EarthWaveConstruct) caster.getVehicle();
            h.assertTrue(caster.hurt(EarthTestSupport.attackBy(h.getLevel(), husk), 1f), "setup: the blow lands");
            h.assertFalse(caster.isPassenger(), "concentration: the blow dismounts the climber");
            h.assertTrue(lift.isRemoved(), "and the elevator falls apart");
        });
        h.runAtTickTime(80, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 8).is(Blocks.STONE),
                    "the chunk fell back into the hole it came from: " + EarthTestSupport.at(h, 8, 4, 8));
            finish(h, caster);
            h.succeed();
        });
    }

    /** A bender who is gone (logged out, removed) leaves no hole: the elevator's chunk goes back without them. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 60)
    public static void earthWaveElevatorChunkReturnsWhenTheOwnerIsGone(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 6; x <= 10; x++) {
            for (int y = 5; y <= 9; y++) h.setBlock(x, y, 9, Blocks.STONE_BRICKS);
        }
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");
        EarthTestSupport.cast(caster, "earth_wave_earth_elevator", 0f);

        h.runAtTickTime(EarthWaveEarthElevator.LIFT_TICKS + 4, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 8).isAir(), "setup: the chunk was taken");
            h.assertTrue(waves(h).size() == 1, "setup: the elevator is climbing");
            caster.setRemoved(net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            waves(h).get(0).collapse();
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 8).is(Blocks.STONE),
                    "an ownerless collapse puts the chunk back, no permanent hole");
            finish(h, caster);
            h.succeed();
        });
    }

    /** The same when the owner is gone and the elevator still reaches the top: the ledge is set, no hole stays. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 100)
    public static void earthWaveElevatorArrivesWithoutItsOwnerAndSetsTheLedge(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 6; x <= 10; x++) {
            for (int y = 5; y <= 7; y++) h.setBlock(x, y, 9, Blocks.STONE_BRICKS);
        }
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "earth_wave");
        EarthTestSupport.cast(caster, "earth_wave_earth_elevator", 0f);

        h.runAtTickTime(EarthWaveEarthElevator.LIFT_TICKS + 3, () -> {
            h.assertTrue(waves(h).size() == 1, "setup: the elevator is climbing");
            caster.setRemoved(net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        });
        h.runAtTickTime(70, () -> {
            h.assertTrue(waves(h).isEmpty(), "the elevator is spent");
            h.assertTrue(EarthTestSupport.at(h, 8, 7, 8).is(Blocks.STONE), "the chunk was set as the ledge");
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 8).isAir(), "conserving: it is the same chunk, not a copy");
            finish(h, caster);
            h.succeed();
        });
    }

    /** A bender who is gone before the lift beat gets no wave and no taken ground (the windup does not outlive them). */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wave", timeoutTicks = 60)
    public static void earthWaveWindupDiesWithItsCaster(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 6; x <= 10; x++) {
            for (int y = 5; y <= 7; y++) h.setBlock(x, y, 9, Blocks.STONE_BRICKS);
        }
        ServerPlayer wave = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 3f);
        ServerPlayer lift = EarthTestSupport.caster(h, 4.5, 5, 8.5, 0f, 3f);
        ServerPlayer surge = EarthTestSupport.caster(h, 12.5, 5, 2.5, 0f, 3f);
        for (ServerPlayer p : List.of(wave, lift, surge)) EarthTestSupport.earthbender(p, MasteryTier.ADEPT, "earth_wave");
        EarthTestSupport.cast(wave, "earth_wave", 0f);
        EarthTestSupport.cast(lift, "earth_wave_earth_elevator", 0f);
        EarthTestSupport.cast(surge, "earth_wave_outward_surge", 0f);

        h.runAtTickTime(2, () -> {
            wave.setRemoved(net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);        // removed
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(                             // logged out
                    new net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(lift));
            surge.setHealth(0f);                                                                 // dead
        });
        h.runAtTickTime(RISEN + 8, () -> {
            h.assertTrue(waves(h).isEmpty(), "no wave, elevator or surge for a caster who is gone");
            h.assertTrue(EarthTestSupport.at(h, 4, 4, 8).is(Blocks.STONE), "and no chunk was taken");
            finish(h, wave);
            finish(h, lift);
            finish(h, surge);
            h.succeed();
        });
    }
}
