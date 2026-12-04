package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.earth.RockColumn;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.ColumnTravel;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.world.earth.EarthConfig;
import com.avatarbending.world.earth.EarthDamage;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Plan 3B Task 6: Rock Column (#2) through the real AbilityCaster. Every input is also cast with
 * the caster looking almost level (pitch 3, the recorder's camera), the case the first Earth Fists
 * recording failed.
 *
 * <p>Deferred (needs lane-earth-world's {@code EarthBlocks.CHUTE_LIFT_PAD}, not in this base, ruling
 * EA-1): {@code rockColumnAtAChutePadLaunchesTheCart} - the plan's test, verbatim from Plan 3B
 * Task 6 Step 4, is added by whoever merges 3C. The ability already offers the struck block to
 * {@code EarthPulses.deliver(..., RAISE)} before raising anything.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class RockColumnGameTests {
    private static final float LEVEL = 3f;
    /** One tick after the column stands, whatever the distance (the erupt delay is capped). */
    private static final int STOOD = ColumnTravel.MAX_ERUPT_TICKS + 1;

    private RockColumnGameTests() {}

    private static ServerPlayer bender(GameTestHelper h, double x, double z, float pitch) {
        ServerPlayer caster = EarthTestSupport.caster(h, x, 5, z, 0f, pitch);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "rock_column");
        return caster;
    }

    private static long rising(GameTestHelper h) {
        return EarthTestSupport.entities(h, EarthBlockConstruct.class).stream()
                .filter(c -> c.mode() == EarthBlockConstruct.Mode.RISE && !c.resolves()).count();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_column", timeoutTicks = 100)
    public static void rockColumnRaisesUnderTheTargetLookingLevelAndStays(GameTestHelper h) {
        java.util.Set<java.util.UUID> before = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = bender(h, 8.5, 2.5, LEVEL);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        float start = husk.getHealth();
        double y0 = husk.getY();

        h.assertTrue(EarthTestSupport.cast(caster, "rock_column", 0f), "cast accepted");

        h.runAtTickTime(STOOD, () -> {
            for (int y = 5; y <= 8; y++) {
                h.assertTrue(EarthTestSupport.at(h, 8, y, 10).is(Blocks.STONE),
                        "a real 4-block column must stand under the target at y=" + y);
            }
            h.assertTrue(husk.getHealth() < start, "the column must hurt the target");
            h.assertTrue(husk.getLastDamageSource().is(EarthDamage.EARTH_BENDING)
                    && !husk.getLastDamageSource().is(DamageTypeTags.IS_PROJECTILE), "a column is a blunt earth blow");
            h.assertTrue(husk.getY() >= y0 + 3.9, "the target is carried to the top of the column, y " + husk.getY());
            // fight-feel 2.3: the launch is a knockdown reaction (was a raw 0.45+ upward velocity)
            h.assertTrue(com.avatarbending.server.combat.HitReactions.isDown(husk), "and knocked down, got " + husk.getDeltaMovement());
            h.assertTrue(husk.getDeltaMovement().z > 0.4 && Math.abs(husk.getDeltaMovement().x) < 0.2,
                    "and thrown away from the caster along the lean (+z), got " + husk.getDeltaMovement());
        });
        h.runAtTickTime(STOOD + 8, () -> h.assertTrue(rising(h) == 0,
                "the leaning rock crumbles into the column a beat after it stands"));
        h.runAtTickTime(60, () -> {
            for (int y = 5; y <= 8; y++) {
                h.assertTrue(EarthTestSupport.at(h, 8, y, 10).is(Blocks.STONE), "the column stays, y=" + y);
            }
            h.assertTrue(EarthTestSupport.at(h, 8, 9, 10).isAir(), "exactly 4 tall on a target at a plain release");
            h.assertTrue(EarthTestSupport.newItemsNear(h, before, new BlockPos(8, 4, 10), new BlockPos(8, 6, 10), new BlockPos(8, 8, 10)) == 0, "nothing may drop");
            h.succeed();
        });
    }

    /** The rock is seen pushing up out of the ground, carrying the target, before it stands on the beat. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_column", timeoutTicks = 40)
    public static void rockColumnIsSeenRisingBeforeItStandsOnTheBeat(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = bender(h, 8.5, 2.5, LEVEL);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        double y0 = husk.getY();

        EarthTestSupport.cast(caster, "rock_column", 0f);

        h.assertTrue(rising(h) == 4, "four rocks wait in the ground to rise, got " + rising(h));
        int erupt = ColumnTravel.eruptTicks(6.5, RockColumn.RISE_TICKS);
        h.assertTrue(erupt > ColumnTravel.STAMP_TICKS + 1 && erupt <= ColumnTravel.MAX_ERUPT_TICKS, "the beat is after the stamp");
        h.assertTrue(EarthTestSupport.at(h, 8, 5, 9).isAir(), "nothing stands before the uppercut");
        h.runAtTickTime(erupt - 1, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 5, 9).isAir(), "the real column is not raised before the beat");
            h.assertTrue(husk.getY() > y0 + 1.5, "the target rides the rising rock up, y " + husk.getY());
        });
        h.runAtTickTime(erupt + 1, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 8, 9).is(Blocks.DIRT), "the column stands on the beat");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_column", timeoutTicks = 60)
    public static void rockColumnGrowsOutOfAWallFace(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 6; x <= 10; x++) {
            for (int y = 5; y <= 9; y++) {
                for (int z = 11; z <= 15; z++) h.setBlock(x, y, z, Blocks.STONE);
            }
        }
        ServerPlayer caster = bender(h, 8.5, 4.5, 0f);

        EarthTestSupport.cast(caster, "rock_column", 0f);

        h.runAtTickTime(STOOD, () -> {
            for (int z = 8; z <= 10; z++) {
                h.assertTrue(EarthTestSupport.at(h, 8, 6, z).is(Blocks.STONE),
                        "aimed at a wall on +Z the column must grow out of its face toward the bender (z=" + z + ")");
            }
            h.assertTrue(EarthTestSupport.at(h, 8, 6, 7).isAir(), "the column is exactly 3 long");
            h.assertTrue(EarthTestSupport.at(h, 8, 7, 10).isAir(), "horizontal, not up");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_column", timeoutTicks = 60)
    public static void rockColumnGrowsDownOutOfACeiling(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 0; x < EarthTestSupport.SIZE_X; x++) {
            for (int z = 6; z < EarthTestSupport.SIZE_Z; z++) {
                for (int y = 10; y <= 13; y++) h.setBlock(x, y, z, Blocks.STONE);
            }
        }
        ServerPlayer caster = bender(h, 8.5, 2.5, -30f);

        EarthTestSupport.cast(caster, "rock_column", 0f);

        h.runAtTickTime(STOOD, () -> {
            for (int y = 7; y <= 9; y++) {
                h.assertTrue(EarthTestSupport.at(h, 8, y, 8).is(Blocks.STONE),
                        "aimed at a ceiling the column must hang down out of it (y=" + y + ")");
            }
            h.assertTrue(EarthTestSupport.at(h, 8, 6, 8).isAir(), "the column is exactly 3 long");
            h.succeed();
        });
    }

    /** Looking level with no one in the aim: the ray reaches no block, the column rises under the aim. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_column", timeoutTicks = 60)
    public static void rockColumnLookingLevelAtOpenGroundRaisesUnderTheAim(GameTestHelper h) {
        java.util.Set<java.util.UUID> before = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.GRAVEL, 4);
        // Diagonal across the arena (yaw -45: +X and +Z) so the whole 16-block look ray stays inside it.
        ServerPlayer caster = EarthTestSupport.caster(h, 0.5, 5, 0.5, -45f, LEVEL);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "rock_column");

        h.assertTrue(EarthTestSupport.cast(caster, "rock_column", 0f), "cast accepted");

        h.runAtTickTime(STOOD, () -> {
            int c = (int) Math.floor(0.5 + RockColumn.LEVEL_REACH_BLOCKS / Math.sqrt(2.0));
            for (int y = 5; y <= 7; y++) {
                h.assertTrue(EarthTestSupport.at(h, c, y, c).is(Blocks.GRAVEL),
                        "a column must rise from the ground under a level aim (" + c + "," + y + "," + c + ")");
            }
            h.assertTrue(EarthTestSupport.at(h, c, 8, c).isAir(), "3 tall");
            h.assertTrue(EarthTestSupport.newItemsNear(h, before, new BlockPos(c, 6, c)) == 0, "nothing may drop (loose gravel is packed, never spilled)");
            h.succeed();
        });
    }

    /** A column of loose gravel over the raise's hidden void is packed where it would pour down. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_column", timeoutTicks = 80)
    public static void rockColumnOfLooseGravelStands(GameTestHelper h) {
        java.util.Set<java.util.UUID> before = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.GRAVEL, 4);
        h.setBlock(8, 0, 10, Blocks.BEDROCK); // the segment is exactly four deep: the void opens under gravel
        ServerPlayer caster = bender(h, 8.5, 2.5, LEVEL);
        h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));

        EarthTestSupport.cast(caster, "rock_column", 0f);

        h.runAtTickTime(50, () -> {
            for (int y = 4; y <= 7; y++) {
                h.assertTrue(!EarthTestSupport.at(h, 8, y, 10).isAir(), "the gravel column must still stand at y=" + y);
            }
            h.assertTrue(EarthTestSupport.at(h, 8, 7, 10).is(Blocks.GRAVEL), "its top is the gravel that was the floor");
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 10).is(Blocks.STONE), "the block over the void is packed to stone");
            h.assertTrue(EarthTestSupport.newItemsNear(h, before, new BlockPos(8, 6, 10)) == 0, "nothing may drop");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_column", timeoutTicks = 80)
    public static void rockColumnRutStreamRacesForwardLookingLevel(GameTestHelper h) {
        java.util.Set<java.util.UUID> before = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = bender(h, 8.5, 2.5, LEVEL);

        EarthTestSupport.cast(caster, "rock_column", 1f);

        // The head is a spray: raised rocks are visuals (every third cell), nothing is left standing.
        h.runAtTickTime(12, () -> {
            var rocks = EarthTestSupport.entities(h, EarthBlockConstruct.class);
            h.assertTrue(!rocks.isEmpty(), "the head of the stream is seen: chip lumps and raised rocks");
            h.assertTrue(rocks.stream().allMatch(c -> !c.resolves()), "all of it is a visual only");
            h.assertTrue(EarthTestSupport.at(h, 8, 5, 4).isAir() && EarthTestSupport.at(h, 8, 5, 6).isAir(),
                    "no block is raised standing");
            h.assertTrue(EarthTestSupport.at(h, 8, 5, 14).isAir(), "the stream races: far cells are not reached yet");
        });
        h.runAtTickTime(70, () -> {
            for (int z = 4; z <= 15; z++) {
                h.assertTrue(EarthTestSupport.at(h, 8, 4, z).is(Blocks.STONE) && EarthTestSupport.at(h, 8, 5, z).isAir(),
                        "afterwards the floor is flush, only a scar is left (z=" + z + ")");
                h.assertTrue(EarthTestSupport.at(h, 7, 5, z).isAir() && EarthTestSupport.at(h, 9, 5, z).isAir(),
                        "no lump beside it (z=" + z + ")");
            }
            h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).isEmpty(), "every raised rock has sunk back");
            h.assertTrue(EarthTestSupport.newItemsNear(h, before, new BlockPos(8, 5, 4), new BlockPos(8, 5, 6), new BlockPos(8, 5, 8), new BlockPos(8, 5, 10), new BlockPos(8, 5, 12)) == 0, "nothing may drop");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_column", timeoutTicks = 60)
    public static void rockColumnRutStreamReachesAndThrowsTheTarget(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = bender(h, 8.5, 2.5, LEVEL);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 11));
        float start = husk.getHealth();

        EarthTestSupport.cast(caster, "rock_column", 0.5f);

        h.runAtTickTime(30, () -> {
            h.assertTrue(husk.getHealth() < start, "the stream must reach and strike the target");
            h.assertTrue(husk.getLastDamageSource().is(EarthDamage.EARTH_BENDING), "earth damage");
            h.assertTrue(EarthTestSupport.at(h, 8, 5, 11).isAir(), "and no block is left standing under it");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_column", timeoutTicks = 60)
    public static void rockColumnGroundShiftSlidesTheGroundAndShovesSideways(GameTestHelper h) {
        java.util.Set<java.util.UUID> before = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = bender(h, 8.5, 2.5, LEVEL);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 6));
        double x0 = husk.getX();

        h.assertTrue(EarthTestSupport.cast(caster, "rock_column_ground_shift", 0f), "cast accepted");

        // Mid-glide: the strip's top layer is off its cells and moving, level with the ground (nothing raised).
        h.runAtTickTime(12, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 6).isAir(), "the ground under the target has lifted off its cell");
            h.assertTrue(EarthTestSupport.at(h, 7, 5, 6).isAir() && EarthTestSupport.at(h, 7, 4, 6).is(Blocks.STONE),
                    "it glides at ground level: no block is set down raised beside the line");
            h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).stream().anyMatch(c -> h.relativeVec(c.position()).x < 8.4),
                    "a loose block is visibly sliding to the right (-X)");
            h.assertTrue(husk.getX() < x0 - 0.3 && h.relativeVec(husk.position()).y < 5.4,
                    "the target is carried sideways on it, not launched up: " + husk.position());
        });
        h.runAtTickTime(40, () -> {
            h.assertTrue(husk.getX() < x0 - 0.5,
                    "facing +Z the bender's right is -X: the target must be carried that way, moved " + (husk.getX() - x0));
            h.assertTrue(husk.hasEffect(MobEffects.CONFUSION), "ground shift disorients");
            h.assertTrue(husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "and staggers");
            for (int z = 4; z <= 12; z++) {
                h.assertTrue(EarthTestSupport.at(h, 8, 4, z).is(Blocks.STONE) && EarthTestSupport.at(h, 8, 5, z).isAir(),
                        "the strip has settled back flush with the ground (z=" + z + ")");
                h.assertTrue(EarthTestSupport.at(h, 7, 5, z).isAir(), "and no ridge is left beside it (z=" + z + ")");
            }
            h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).isEmpty(), "no loose block is left");
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 3).is(Blocks.STONE), "never the ground the bender stands on");
            h.assertTrue(EarthTestSupport.newItemsNear(h, before, new BlockPos(8, 4, 6), new BlockPos(8, 4, 8), new BlockPos(8, 4, 10), new BlockPos(8, 4, 12)) == 0, "nothing may drop");
            h.succeed();
        });
    }

    /** Jing full (the modifier's "held" path): the cut plate carries a husk standing on it up 3 blocks and 10+ blocks along the aim. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_column", timeoutTicks = 160)
    public static void rockColumnGroundShiftJingFullFliesAnIslandWithItsRider(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 2.5, 5, 2.5, -45f, 0f); // looks toward +X +Z: the long way across the plot
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "rock_column");
        for (int i = 0; i < com.avatarbending.core.earth.JingMeter.TICKS_TO_FULL; i++) {
            com.avatarbending.world.earth.EarthPlayerTracker.jing(caster).tick(true, false);
        }
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(5, 5, 5));
        net.minecraft.world.phys.Vec3 start = husk.position();
        float health = husk.getMaxHealth();

        h.assertTrue(EarthTestSupport.cast(caster, "rock_column_ground_shift", 0f), "cast accepted");

        h.runAtTickTime(30, () -> { // lifted (8 + 10 ticks) and under way
            h.assertTrue(h.relativeVec(husk.position()).y >= 7.5,
                    "the husk rides the plate at least 2.5 blocks up: y=" + h.relativeVec(husk.position()).y);
            h.assertTrue(EarthTestSupport.at(h, 5, 4, 5).isAir(), "a 3x3 hole shows where the heap was cut");
            h.assertTrue(EarthTestSupport.at(h, 4, 4, 4).isAir() && EarthTestSupport.at(h, 6, 4, 6).isAir(), "all nine cells are taken");
            h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).size() == 14, "nine top cubes and a five-cube cone: "
                    + EarthTestSupport.entities(h, EarthBlockConstruct.class).size());
            h.assertTrue(husk.isAlive(), "the rider is alive");
        });
        h.runAtTickTime(66, () -> {
            double moved = Math.hypot(husk.getX() - start.x, husk.getZ() - start.z);
            h.assertTrue(moved >= 10.0, "carried at least 10 blocks along the aim, moved " + moved);
            h.assertTrue(h.relativeVec(husk.position()).y >= 7.5, "still held up at the end of the carry");
            h.assertTrue(husk.getX() > start.x && husk.getZ() > start.z, "along the horizontal aim");
        });
        h.runAtTickTime(120, () -> {
            h.assertTrue(husk.isAlive(), "the rider is alive after the drop");
            h.assertTrue(h.relativeVec(husk.position()).y <= 5.1, "the rider ends on the ground: y=" + h.relativeVec(husk.position()).y);
            h.assertTrue(husk.getHealth() >= health - 4f, "at most a modest landing hit: " + husk.getHealth() + "/" + health);
            h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).isEmpty(), "the island has broken: no loose rock");
            h.assertTrue(EarthTestSupport.at(h, 5, 4, 5).is(Blocks.STONE), "the cut ground is put back");
            h.succeed();
        });
    }

    /** A plain tap keeps today's slide: no island, nothing lifted. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_column", timeoutTicks = 60)
    public static void rockColumnGroundShiftTapIsNotAnIsland(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = bender(h, 8.5, 2.5, LEVEL);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 6));
        EarthTestSupport.cast(caster, "rock_column_ground_shift", 0f);
        h.runAtTickTime(30, () -> {
            h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).stream()
                    .noneMatch(c -> h.relativeVec(c.position()).y > 6.0), "no island plate raised on a tap");
            h.assertTrue(h.relativeVec(husk.position()).y < 5.5, "nothing is lifted: y=" + h.relativeVec(husk.position()).y);
            h.succeed();
        });
    }

    /** The strip slides near to far over ticks (the ground is seen moving), not all at once. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_column", timeoutTicks = 40)
    public static void rockColumnGroundShiftSweepsOutward(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = bender(h, 8.5, 2.5, LEVEL);

        EarthTestSupport.cast(caster, "rock_column_ground_shift", 0f);

        h.runAtTickTime(8, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 4).isAir(), "the near cell has slid");
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 11).is(Blocks.STONE), "the far cell has not yet");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_column", timeoutTicks = 60)
    public static void rockColumnDegradesUnderConstructsOnly(GameTestHelper h) {
        java.util.Set<java.util.UUID> before = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = bender(h, 8.5, 2.5, LEVEL);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        float start = husk.getHealth();

        EarthTestSupport.withWorldEdits(EarthConfig.WorldEditMode.CONSTRUCTS_ONLY,
                () -> EarthTestSupport.cast(caster, "rock_column", 0f));

        h.runAtTickTime(STOOD, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 5, 10).isAir(), "constructs_only: no real column, even after the delay");
            h.assertTrue(husk.getHealth() < start, "the target is still struck");
            h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).stream().anyMatch(c -> !c.resolves()),
                    "the player still sees the rock heave (phantom constructs)");
        });
        h.runAtTickTime(STOOD + 20, () -> {
            h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).isEmpty(), "the heave crumbled away");
            h.assertTrue(EarthTestSupport.at(h, 8, 5, 10).isAir(), "and left nothing behind");
            h.assertTrue(EarthTestSupport.newItemsNear(h, before, new BlockPos(8, 5, 10)) == 0, "nothing may drop");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_column", timeoutTicks = 40)
    public static void rockColumnNeverRaisesUnbendableGround(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.BEDROCK, 4);
        ServerPlayer caster = bender(h, 8.5, 2.5, LEVEL);
        h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));

        EarthTestSupport.cast(caster, "rock_column", 0f);

        h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).isEmpty(), "no rock from bedrock");
        h.runAtTickTime(STOOD, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 5, 10).isAir(), "bedrock is never raised");
            h.succeed();
        });
    }

    /** Holding the key shows feedback every tick and never edits the world or spawns anything. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_column", timeoutTicks = 20)
    public static void rockColumnChargeFeedbackLeavesTheWorldAlone(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = bender(h, 8.5, 2.5, LEVEL);
        h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        RockColumn charging = (RockColumn) Abilities.REGISTRY.get("avatarbending:rock_column").orElseThrow();
        int before = EarthTestSupport.count(h, Blocks.DIRT, 4);

        for (int t = 1; t <= 60; t++) charging.chargingTick(caster, t);

        h.assertTrue(EarthTestSupport.count(h, Blocks.DIRT, 4) == before, "charging edits nothing");
        h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).isEmpty(), "charging spawns no rock");
        h.succeed();
    }
}
