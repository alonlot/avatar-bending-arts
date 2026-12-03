package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.earth.EarthWall;
import com.avatarbending.ability.earth.EarthWallEarthShelter;
import com.avatarbending.ability.earth.EarthWallRockShield;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.ShelterShape;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Plan 3B Task 7: Earth Wall (#3) through the real AbilityCaster - the wall (tap, hold, shallow
 * ground, looking level and looking down), the hold's charge feedback, rock shield (lift, track,
 * block, hurl) and earth shelter (dome, conservation, no gravity blocks).
 *
 * <p>DEFERRED (ruling EA-1): {@code earthWallOpensAnEarthbentGate} - EarthBlocks.EARTHBENT_GATE /
 * EarthbentGateBlock.OPEN are on lane-earth-world and not in this base. EarthWall already offers
 * the aimed block to {@code EarthPulses.deliver(..., WALL)} first; the controller adds the plan's
 * test verbatim after merging the gate block.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthWallGameTests {

    /** The wall comes up on the release clip's bridge beat, outer pairs of columns one stagger later each (a 5-wide held wall has two rings). */
    private static final int RISEN = EarthWall.STRIKE_TICKS + 2 * EarthWall.STAGGER_TICKS + 3;
    /** The tapped wall must stand in full within 8 ticks of the bridge beat (the show: under 0.4 s). */
    private static final int STANDING_WITHIN = EarthWall.STRIKE_TICKS + 8;

    private EarthWallGameTests() {}

    private static int solidIn(GameTestHelper h, int x0, int x1, int y0, int y1, int z) {
        int n = 0;
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) if (!EarthTestSupport.at(h, x, y, z).isAir()) n++;
        }
        return n;
    }

    private static int total(GameTestHelper h, Block block) {
        int n = 0;
        for (int y = 0; y < EarthTestSupport.SIZE_Y; y++) n += EarthTestSupport.count(h, block, y);
        return n;
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wall", timeoutTicks = 100)
    public static void earthWallRisesAcrossTheAimLookingLevelAndStays(GameTestHelper h) {
        java.util.Set<java.util.UUID> items0 = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 3f); // the recorder's level look
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_wall");
        int stone = total(h, Blocks.STONE);

        h.assertTrue(EarthTestSupport.cast(caster, "earth_wall", 0f), "the cast must be accepted");

        h.assertTrue(solidIn(h, 7, 9, 5, 7, 5) == 0, "nothing rises before the bridge beat");
        h.runAtTickTime(RISEN, () -> {
            h.assertTrue(solidIn(h, 7, 9, 5, 7, 5) == 9,
                    "a tapped wall is 3 wide x 3 tall across the aim, 3 ahead, got " + solidIn(h, 7, 9, 5, 7, 5));
            h.assertTrue(solidIn(h, 6, 10, 8, 9, 5) == 0 && solidIn(h, 6, 6, 5, 7, 5) == 0
                    && solidIn(h, 10, 10, 5, 7, 5) == 0, "and no taller or wider");
            h.assertTrue(total(h, Blocks.STONE) == stone, "material is conserved: the wall came out of the ground");
        });
        h.runAtTickTime(STANDING_WITHIN, () ->
                h.assertTrue(solidIn(h, 7, 9, 5, 7, 5) == 9, "every column stands at least 3 high within 8 ticks of the bridge beat"));
        h.runAtTickTime(80, () -> {
            h.assertTrue(solidIn(h, 7, 9, 5, 7, 5) == 9, "the wall stays (permanent)");
            h.assertTrue(EarthTestSupport.newItemsNear(h, items0, new BlockPos(8, 4, 5), new BlockPos(8, 5, 5), new BlockPos(8, 6, 5), new BlockPos(8, 5, 2)) == 0, "nothing drops");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wall", timeoutTicks = 60)
    public static void earthWallLookingDownStillRisesInFront(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 55f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_wall");

        EarthTestSupport.cast(caster, "earth_wall", 0f);

        h.runAtTickTime(RISEN, () -> {
            int near = solidIn(h, 7, 9, 5, 7, 4);
            int far = solidIn(h, 7, 9, 5, 7, 5);
            h.assertTrue(near + far == 9, "a wall rises 2-3 ahead even when the bender looks at the floor, got "
                    + near + " + " + far);
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wall", timeoutTicks = 60)
    public static void earthWallHeldIsTallerAndWider(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_wall");

        EarthTestSupport.cast(caster, "earth_wall", 1f);

        h.runAtTickTime(RISEN, () -> {
            h.assertTrue(solidIn(h, 6, 10, 5, 8, 5) == 20,
                    "a held wall is 5 wide x 4 tall, got " + solidIn(h, 6, 10, 5, 8, 5));
            h.assertTrue(solidIn(h, 6, 10, 9, 9, 5) == 0, "and no taller");
            h.succeed();
        });
    }

    /** Shallow bendable ground: the rest of the height is drawn from a trench on the bender's side. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wall", timeoutTicks = 60)
    public static void earthWallOnShallowGroundDrawsATrench(GameTestHelper h) {
        java.util.Set<java.util.UUID> items0 = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.BEDROCK, 1);
        for (int x = 0; x < EarthTestSupport.SIZE_X; x++) {
            for (int z = 0; z < EarthTestSupport.SIZE_Z; z++) {
                for (int y = 2; y <= 4; y++) h.setBlock(x, y, z, Blocks.DIRT);
            }
        }
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_wall");
        int dirt = total(h, Blocks.DIRT);

        EarthTestSupport.cast(caster, "earth_wall", 1f);

        h.runAtTickTime(RISEN, () -> {
            h.assertTrue(solidIn(h, 6, 10, 5, 8, 5) == 20,
                    "the held wall still stands 5 x 4 on three blocks of dirt, got " + solidIn(h, 6, 10, 5, 8, 5));
            h.assertTrue(solidIn(h, 6, 10, 3, 4, 4) == 0, "the extra height came out of a trench on the bender's side");
            h.assertTrue(total(h, Blocks.DIRT) == dirt, "material is conserved");
            h.assertTrue(EarthTestSupport.newItemsNear(h, items0, new BlockPos(6, 6, 5), new BlockPos(8, 6, 5), new BlockPos(10, 6, 5), new BlockPos(8, 8, 5), new BlockPos(8, 4, 4), new BlockPos(8, 5, 2)) == 0, "nothing drops");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wall", timeoutTicks = 60)
    public static void earthWallCarriesWhoeverStandsOnItsLine(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        // On the wall line but off the aim axis (a creature in the aim within 4 blocks pulls the wall closer).
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(7, 5, 5));
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_wall");
        double y0 = husk.getY();

        EarthTestSupport.cast(caster, "earth_wall", 0f);

        h.runAtTickTime(RISEN, () -> {
            h.assertTrue(solidIn(h, 7, 9, 5, 7, 5) == 9, "the wall rose where the husk stood");
            h.assertTrue(husk.getY() >= y0 + 2.0, "the wall lifts the husk onto its top, not into the rock: dy "
                    + (husk.getY() - y0));
            h.succeed();
        });
    }

    /** "Between you and your aim": a creature two and a half blocks away gets the wall in front of it. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wall", timeoutTicks = 60)
    public static void earthWallStandsBetweenTheBenderAndANearAim(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 5));
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_wall");

        EarthTestSupport.cast(caster, "earth_wall", 0f);

        h.runAtTickTime(RISEN, () -> {
            h.assertTrue(solidIn(h, 7, 9, 5, 7, 4) == 9, "the wall rises one block short of the creature, got "
                    + solidIn(h, 7, 9, 5, 7, 4));
            h.succeed();
        });
    }

    /** The hold's charge feedback is world feedback only: it never edits the ground. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wall", timeoutTicks = 40)
    public static void earthWallChargeTremorsWithoutEditing(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_wall");
        EarthWall wall = (EarthWall) Abilities.REGISTRY.get("avatarbending:earth_wall").orElseThrow();
        int stone = total(h, Blocks.STONE);

        for (int t = 1; t <= 40; t++) wall.chargingTick(caster, t);

        h.assertTrue(total(h, Blocks.STONE) == stone && solidIn(h, 5, 11, 5, 9, 5) == 0,
                "the tremor shows the line; it does not raise anything");
        h.assertTrue(EarthWall.line(caster, h.getLevel(), 5, 3).columns().size() == 5,
                "the held line spans five columns of ground ahead");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wall", timeoutTicks = 80)
    public static void earthWallRockShieldTracksTheLookThenHurls(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_wall");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(3, 5, 4));
        float start = husk.getHealth();

        EarthTestSupport.cast(caster, "earth_wall_rock_shield", 0f);

        List<EarthBlockConstruct> shields = EarthTestSupport.entities(h, EarthBlockConstruct.class);
        h.assertTrue(shields.size() == 1, "one rock shield must be lifted from the ground, got " + shields.size());
        EarthBlockConstruct shield = shields.get(0);
        h.assertTrue(EarthTestSupport.at(h, 8, 4, 5).isAir(), "the slab really comes out of the ground in front");
        h.assertTrue(shield.mode() == EarthBlockConstruct.Mode.RISE, "it is lifted first");
        h.runAtTickTime(EarthWallRockShield.LIFT_TICKS + 2, () -> {
            h.assertTrue(shield.mode() == EarthBlockConstruct.Mode.SHIELD, "then caught as a shield, was " + shield.mode());
            h.assertTrue(shield.getZ() > caster.getZ() + 1.0, "the shield hovers in front (+Z)");
            caster.setYRot(90f); // now looking -X, at the husk
            caster.setYHeadRot(90f);
        });
        h.runAtTickTime(EarthWallRockShield.LIFT_TICKS + 4, () -> {
            h.assertTrue(shield.getX() < caster.getX() - 1.0, "the shield must follow the look to -X, at " + shield.position());
            // The harness never ticks the caster, so its 10-tick cooldown is spent by hand (it has elapsed).
            EarthTestSupport.state(caster).cooldowns().clear();
            h.assertTrue(EarthTestSupport.cast(caster, "earth_wall_rock_shield", 0f), "the second cast is accepted");
            h.assertTrue(shield.mode() == EarthBlockConstruct.Mode.FLY, "casting again hurls the shield");
            h.assertTrue(EarthTestSupport.entities(h, EarthBlockConstruct.class).size() == 1, "no second slab is lifted");
        });
        h.runAtTickTime(EarthWallRockShield.LIFT_TICKS + 30, () -> {
            h.assertTrue(husk.getHealth() < start, "the hurled slab strikes the husk");
            h.succeed();
        });
    }

    /** The slab is a thin upright plate beside the shoulder, and its stretch and look survive the NBT round trip. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wall", timeoutTicks = 60)
    public static void earthWallRockShieldIsAThinPlateBesideTheShoulder(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_wall");
        EarthTestSupport.cast(caster, "earth_wall_rock_shield", 0f);
        EarthBlockConstruct shield = EarthTestSupport.entities(h, EarthBlockConstruct.class).get(0);
        h.runAtTickTime(EarthWallRockShield.LIFT_TICKS + 3, () -> {
            h.assertTrue(shield.isPlate(), "the slab is a plate");
            org.joml.Vector3f st = shield.stretch();
            float k = shield.renderScale() * 0.98f;
            h.assertTrue(Math.abs(st.x * k - 1.1f) < 0.05f && Math.abs(st.y * k - 1.9f) < 0.05f
                    && Math.abs(st.z * k - 0.35f) < 0.05f, "about 1.1 x 1.9 x 0.35, got " + st);
            double side = Math.abs(shield.getX() - caster.getX());
            h.assertTrue(side > 0.5 && shield.getZ() > caster.getZ() + 0.8, "held beside the shoulder, ahead, at " + shield.position());
            h.assertTrue(shield.getY() < caster.getY() + 1.0, "its foot stands near the floor, not at waist height");
            net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
            shield.saveWithoutId(tag);
            EarthBlockConstruct copy = com.avatarbending.registry.EarthEntities.EARTH_BLOCK.get().create(h.getLevel());
            copy.load(tag);
            h.assertTrue(copy.isPlate() && Math.abs(copy.stretch().y - st.y) < 1.0E-4f, "stretch survives a save and load");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wall", timeoutTicks = 60)
    public static void earthWallRockShieldStopsProjectiles(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 4.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_wall");

        EarthTestSupport.cast(caster, "earth_wall_rock_shield", 0f);
        EarthBlockConstruct shield = EarthTestSupport.entities(h, EarthBlockConstruct.class).get(0);

        h.runAtTickTime(EarthWallRockShield.LIFT_TICKS + 2, () -> {
            Vec3 c = shield.position().add(0, 0.5, 0);
            Arrow arrow = new Arrow(h.getLevel(), c.x, c.y, c.z + 2.0);
            arrow.setDeltaMovement(0, 0, -1.0);
            h.getLevel().addFreshEntity(arrow);
            h.runAfterDelay(4, () -> {
                h.assertTrue(arrow.isRemoved(), "an arrow flying into the rock shield is stopped");
                h.succeed();
            });
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wall", timeoutTicks = 60)
    public static void earthWallShelterDomesTheBenderFromTheEarthBelow(GameTestHelper h) {
        java.util.Set<java.util.UUID> items0 = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_wall");
        int stone = total(h, Blocks.STONE);

        h.assertTrue(EarthTestSupport.cast(caster, "earth_wall_earth_shelter", 0f), "the cast must be accepted");

        List<int[]> shell = ShelterShape.shell(2);
        int done = EarthWallEarthShelter.FIRST_RING_TICKS + 3 * ShelterShape.layers(2).size();
        h.runAtTickTime(EarthWallEarthShelter.FIRST_RING_TICKS - 1, () ->
                h.assertTrue(EarthTestSupport.at(h, 8, 7, 8).isAir(), "the roof is not there before the gather"));
        h.runAtTickTime(done, () -> {
            int solid = 0;
            for (int[] o : shell) if (!EarthTestSupport.at(h, 8 + o[0], 5 + o[1], 8 + o[2]).isAir()) solid++;
            h.assertTrue(solid == shell.size(), "every shell cell must be real earth, got " + solid + "/" + shell.size());
            int stairs = 0;
            for (int[] o : shell) {
                var st = EarthTestSupport.at(h, 8 + o[0], 5 + o[1], 8 + o[2]);
                int[] f = ShelterShape.stairFacing(o[0], o[1], o[2]);
                if (f == null) {
                    h.assertTrue(!(st.getBlock() instanceof net.minecraft.world.level.block.StairBlock), "ring and cap are full blocks at " + o[0] + "," + o[1] + "," + o[2]);
                } else {
                    h.assertTrue(st.getBlock() instanceof net.minecraft.world.level.block.StairBlock, "dome edge is a stair at " + o[0] + "," + o[1] + "," + o[2]);
                    h.assertTrue(st.getValue(net.minecraft.world.level.block.StairBlock.FACING).getStepX() == f[0]
                            && st.getValue(net.minecraft.world.level.block.StairBlock.FACING).getStepZ() == f[1], "high side toward the bender");
                    h.assertTrue(st.getValue(net.minecraft.world.level.block.StairBlock.HALF) == net.minecraft.world.level.block.state.properties.Half.BOTTOM, "bottom-half stairs keep the shell shut");
                    stairs++;
                }
            }
            h.assertTrue(stairs > 8, "the dome is rounded with stairs, got " + stairs);
            h.assertTrue(EarthTestSupport.at(h, 8, 5, 8).isAir() && EarthTestSupport.at(h, 8, 6, 8).isAir(),
                    "the bender's own cells stay open");
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 8).is(Blocks.STONE) && EarthTestSupport.at(h, 8, 3, 8).is(Blocks.STONE),
                    "the floor and the layer under it stay; the earth comes from deeper");
            int voids = 0;
            for (int x = 5; x <= 11; x++) {
                for (int z = 5; z <= 11; z++) {
                    for (int y = 0; y <= 3; y++) if (EarthTestSupport.at(h, x, y, z).isAir()) voids++;
                }
            }
            h.assertTrue(voids == shell.size(), "one void underground per dome block, got " + voids);
            h.assertTrue(total(h, Blocks.STONE) + total(h, Blocks.COBBLESTONE_STAIRS) == stone,
                    "material is conserved (the stairs are stone drawn as cobble rubble)");
            h.assertTrue(EarthTestSupport.newItemsNear(h, items0, new BlockPos(8, 5, 8), new BlockPos(8, 7, 8), new BlockPos(6, 5, 8), new BlockPos(10, 5, 8), new BlockPos(8, 5, 6), new BlockPos(8, 5, 10), new BlockPos(8, 3, 8), new BlockPos(8, 1, 8)) == 0, "nothing drops");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earth_wall", timeoutTicks = 60)
    public static void earthWallShelterNeverBuildsWithGravel(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.GRAVEL, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 3f);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earth_wall");
        int gravel = total(h, Blocks.GRAVEL);

        EarthTestSupport.cast(caster, "earth_wall_earth_shelter", 0f);

        h.runAtTickTime(EarthWallEarthShelter.FIRST_RING_TICKS + 12, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 7, 8).isAir(), "no gravel roof over a sleeper");
            h.assertTrue(total(h, Blocks.GRAVEL) == gravel, "the gravel ground is untouched");
            h.succeed();
        });
    }
}
