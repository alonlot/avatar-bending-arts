package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthGrip;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.world.earth.EarthBindings;
import com.avatarbending.world.earth.EarthGravity;
import com.avatarbending.world.earth.EarthStatuses;
import com.avatarbending.world.earth.RockShoesBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Plan 3B Task 13: Rock Gloves (#9) through the real AbilityCaster, and the timed-status service.
 * Status ticks are driven directly ({@link EarthStatuses#tick}): test players are never ticked, and
 * their ground contact is set by hand.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class RockGlovesGameTests {

    private RockGlovesGameTests() {}

    /** A sheer stone wall along x = 9 (z 7..9), y 5..12. */
    private static void wall(GameTestHelper h) {
        for (int z = 7; z <= 9; z++) {
            for (int y = 5; y <= 12; y++) h.setBlock(9, y, z, Blocks.STONE);
        }
    }

    private static List<EarthBlockConstruct> hands(GameTestHelper h) {
        return EarthTestSupport.entities(h, EarthBlockConstruct.class);
    }

    private static int stoneAboveFloor(GameTestHelper h) {
        int n = 0;
        for (int y = 5; y <= 9; y++) n += EarthTestSupport.count(h, Blocks.STONE, y);
        return n;
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_gloves", timeoutTicks = 60)
    public static void rockGlovesGrabAndRestrainAtRange(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f); // looking level
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "rock_gloves");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 11));
        int floor = EarthTestSupport.count(h, Blocks.STONE, 4);

        h.assertTrue(EarthTestSupport.cast(caster, "rock_gloves", 0f), "the cast must be accepted");

        h.assertTrue(EarthTestSupport.count(h, Blocks.STONE, 4) == floor - 2,
                "two stone hands are torn from the flat floor, got " + (floor - EarthTestSupport.count(h, Blocks.STONE, 4)));
        h.assertTrue(EarthTestSupport.at(h, 9, 4, 2).isAir() && EarthTestSupport.at(h, 7, 4, 2).isAir(),
                "one from each side of the feet");
        h.assertTrue(hands(h).size() == 2, "two hands rise, got " + hands(h).size());
        h.runAtTickTime(30, () -> {
            h.assertTrue(EarthBindings.kind(husk) == EarthBindings.Kind.GLOVE_GRAB, "the stone hands grab and restrain at range");
            List<EarthBlockConstruct> gloves = hands(h);
            h.assertTrue(gloves.size() == 2 && gloves.stream().allMatch(g -> g.mode() == EarthBlockConstruct.Mode.ATTACHED),
                    "both hands hold on to the target");
            h.assertTrue(gloves.stream().allMatch(g -> g.getY() > husk.getY() + 0.3),
                    "the hands clamp on the body, not at the feet");
            h.assertTrue(Math.abs(gloves.get(0).getX() - gloves.get(1).getX()) > 0.5,
                    "one hand on each side of the body");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_gloves", timeoutTicks = 140)
    public static void rockGlovesLetGoAndBecomeStoneAgain(GameTestHelper h) {
        java.util.Set<java.util.UUID> items0 = EarthTestSupport.itemIds(h);
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "rock_gloves");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 11));
        EarthTestSupport.cast(caster, "rock_gloves", 0f);
        h.runAtTickTime(120, () -> {
            h.assertFalse(EarthBindings.isBound(husk), "the grip ends");
            h.assertTrue(hands(h).isEmpty(), "no hand is left in the air");
            h.assertTrue(stoneAboveFloor(h) == 2, "the two hands land as two real stone blocks, got " + stoneAboveFloor(h));
            h.assertTrue(EarthTestSupport.newItemsNear(h, items0, new BlockPos(8, 5, 2), new BlockPos(8, 5, 5), new BlockPos(8, 5, 8), new BlockPos(8, 5, 11), new BlockPos(9, 4, 2), new BlockPos(7, 4, 2)) == 0, "nothing may drop");
            h.succeed();
        });
    }

    /**
     * When the grip ends the hands drop beside the creature they held, never into its cells: the
     * stone must not entomb (suffocate) the target.
     */
    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_gloves", timeoutTicks = 140)
    public static void rockGlovesLandBesideTheTargetNotInsideIt(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "rock_gloves");
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 11));
        EarthTestSupport.cast(caster, "rock_gloves", 0f);
        h.runAtTickTime(120, () -> {
            h.assertTrue(hands(h).isEmpty(), "setup: the grip has ended and the hands have landed");
            h.assertTrue(stoneAboveFloor(h) == 2, "both hands still land as stone, got " + stoneAboveFloor(h));
            for (int x = 0; x < EarthTestSupport.SIZE_X; x++) {
                for (int y = 5; y <= 9; y++) {
                    for (int z = 0; z < EarthTestSupport.SIZE_Z; z++) {
                        if (!EarthTestSupport.at(h, x, y, z).is(Blocks.STONE)) continue;
                        BlockPos abs = h.absolutePos(new BlockPos(x, y, z));
                        h.assertFalse(new net.minecraft.world.phys.AABB(abs).intersects(husk.getBoundingBox()),
                                "a hand landed inside the held creature at " + x + "," + y + "," + z);
                    }
                }
            }
            h.assertFalse(husk.isInWall(), "the held creature is not entombed");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_gloves")
    public static void rockGlovesNeedEarthUnderfoot(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.OAK_PLANKS, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "rock_gloves");
        h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 11));
        EarthTestSupport.cast(caster, "rock_gloves", 0f);
        for (int x = 6; x <= 10; x++) {
            for (int z = 0; z <= 4; z++) {
                h.assertTrue(EarthTestSupport.at(h, x, 4, z).is(Blocks.OAK_PLANKS),
                        "wood is not earth: nothing is torn up beside the feet, but " + x + ",4," + z
                                + " is " + EarthTestSupport.at(h, x, 4, z));
            }
        }
        h.assertTrue(h.getLevel().getEntitiesOfClass(EarthBlockConstruct.class, caster.getBoundingBox().inflate(3)).isEmpty(),
                "and no hands rise beside the bender");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_gloves")
    public static void rockShoesKickOffASlide(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 2.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "rock_gloves");
        EarthTestSupport.cast(caster, "rock_gloves_rock_shoes", 0f);
        h.assertTrue(EarthStatuses.has(caster, EarthStatus.ROCK_SHOES), "the shoes are on");
        EarthStatuses.tick(caster);
        Vec3 v = caster.getDeltaMovement();
        h.assertTrue(Math.abs(v.z - RockShoesBehaviour.SLIDE_SPEED) < 1.0E-6 && Math.abs(v.x) < 1.0E-6,
                "the cast slides the bender fast along the look, v=" + v);
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_gloves")
    public static void rockShoesRunUpAWallMetOnTheSlide(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        wall(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, -90f, 0f); // facing +x, the wall
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "rock_gloves");
        EarthTestSupport.cast(caster, "rock_gloves_rock_shoes", 0f);
        EarthStatuses.tick(caster);
        h.assertTrue(caster.getDeltaMovement().y > 0.5, "the slide runs up the wall, v=" + caster.getDeltaMovement());
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_gloves")
    public static void rockShoesClingToASheerWall(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        wall(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 8, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "rock_gloves");
        EarthTestSupport.cast(caster, "rock_gloves_rock_shoes", 0f);
        caster.setOnGround(false);
        caster.setDeltaMovement(0, -0.5, 0);

        EarthStatuses.tick(caster);
        h.assertTrue(caster.isNoGravity() && caster.getDeltaMovement().y == 0.0, "airborne against a stone wall the bender clings");
        h.assertTrue(EarthGravity.grip(caster) == EarthGrip.WALL, "held on the wall");

        caster.setShiftKeyDown(true);
        EarthStatuses.tick(caster);
        h.assertFalse(caster.isNoGravity(), "sneaking lets go of the wall");
        EarthStatuses.tick(caster);
        h.assertFalse(caster.isNoGravity(), "and the grip does not come back while still falling");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_gloves")
    public static void rockShoesSpringUpAndHangFromACeiling(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 6; x <= 10; x++) {
            for (int z = 6; z <= 10; z++) h.setBlock(x, 9, z, Blocks.STONE);
        }
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "rock_gloves");
        EarthTestSupport.cast(caster, "rock_gloves_rock_shoes", 0f);
        h.assertTrue(caster.getDeltaMovement().y > 0.5, "under a ceiling the shoes spring straight up");

        Vec3 under = h.absoluteVec(new Vec3(8.5, 9 - 1.8, 8.5));
        caster.moveTo(under.x, under.y, under.z);
        caster.setOnGround(false);
        EarthStatuses.tick(caster);
        h.assertTrue(caster.isNoGravity() && EarthGravity.grip(caster) == EarthGrip.CEILING,
                "and hang from the ceiling");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_gloves")
    public static void rockShoesSlideOnlyOnEarth(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = EarthTestSupport.caster(h, 4.5, 5, 4.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "rock_gloves");
        double base = caster.getAttributeValue(Attributes.MOVEMENT_SPEED);
        EarthTestSupport.cast(caster, "rock_gloves_rock_shoes", 0f);

        EarthStatuses.tick(caster);
        h.assertTrue(caster.getAttributeValue(Attributes.MOVEMENT_SPEED) > base * 1.3, "rock shoes slide fast on stone");
        caster.setOnGround(false);
        EarthStatuses.tick(caster);
        h.assertTrue(Math.abs(caster.getAttributeValue(Attributes.MOVEMENT_SPEED) - base) < 1.0E-6,
                "off the ground the slide ends");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_gloves")
    public static void magnetizationWalksUpAWall(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        wall(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 5, 8.5, -90f, -40f); // facing the wall, looking up
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "rock_gloves");
        caster.setShiftKeyDown(true); // shift is held to cast the variant
        EarthTestSupport.cast(caster, "rock_gloves_magnetization", 0f);

        EarthStatuses.tick(caster);
        h.assertTrue(caster.isNoGravity() && Math.abs(caster.getDeltaMovement().y - 0.2) < 1.0E-6,
                "looking up against a stone wall the bender walks up it hands-free, dy=" + caster.getDeltaMovement().y);
        h.assertTrue(EarthGravity.grip(caster) == EarthGrip.WALL, "held on the wall");

        caster.setXRot(70f);
        caster.setOnGround(false);
        EarthStatuses.tick(caster);
        h.assertTrue(Math.abs(caster.getDeltaMovement().y + 0.2) < 1.0E-6, "looking down walks down it");
        h.assertTrue(caster.isNoGravity(), "the sneak held to cast does not let go");

        caster.setShiftKeyDown(false);
        EarthStatuses.tick(caster);
        caster.setShiftKeyDown(true);
        EarthStatuses.tick(caster);
        h.assertFalse(caster.isNoGravity(), "a fresh sneak lets go");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_gloves")
    public static void magnetizationStandsUpsideDownOnACeiling(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 6; x <= 10; x++) {
            for (int z = 6; z <= 10; z++) h.setBlock(x, 9, z, Blocks.STONE);
        }
        Vec3 under = new Vec3(8.5, 9 - 1.8, 8.5);
        ServerPlayer caster = EarthTestSupport.caster(h, under.x, under.y, under.z, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "rock_gloves");
        EarthTestSupport.cast(caster, "rock_gloves_magnetization", 0f);
        caster.setOnGround(false);
        EarthStatuses.tick(caster);
        h.assertTrue(caster.isNoGravity() && EarthGravity.grip(caster) == EarthGrip.CEILING,
                "under a stone ceiling the bender stands on it upside down");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_gloves")
    public static void magnetizationStepsOverTheTopOfAWall(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        wall(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 8, 8.5, -90f, -40f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "rock_gloves");
        EarthTestSupport.cast(caster, "rock_gloves_magnetization", 0f);
        caster.setOnGround(false);
        EarthStatuses.tick(caster);
        h.assertTrue(EarthGravity.grip(caster) == EarthGrip.WALL, "setup: on the wall");
        for (int z = 7; z <= 9; z++) {
            for (int y = 5; y <= 12; y++) h.setBlock(9, y, z, Blocks.AIR);
        }
        EarthStatuses.tick(caster);
        h.assertFalse(caster.isNoGravity(), "past the top the wall no longer holds");
        h.assertTrue(caster.getDeltaMovement().y > 0.3 && caster.getDeltaMovement().x > 0.2,
                "the bender steps up and over the lip toward the wall, v=" + caster.getDeltaMovement());
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_gloves", timeoutTicks = 30)
    public static void earthStatusExpiryGivesGravityBack(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        wall(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 8, 8.5, 0f, 0f);
        caster.setOnGround(false);
        EarthStatuses.apply(caster, EarthStatus.ROCK_SHOES, 3, 1f);
        EarthStatuses.tick(caster);
        h.assertTrue(caster.isNoGravity(), "setup: clinging");
        h.runAtTickTime(8, () -> {
            EarthStatuses.tick(caster);
            h.assertFalse(EarthStatuses.has(caster, EarthStatus.ROCK_SHOES), "the status expires");
            h.assertFalse(caster.isNoGravity(), "and earth gives gravity back");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_gloves")
    public static void earthStatusesClearOnLogout(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        wall(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 8, 8.5, 0f, 0f);
        caster.setOnGround(false);
        EarthStatuses.apply(caster, EarthStatus.ROCK_SHOES, 400, 1f);
        EarthStatuses.tick(caster);
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(caster));
        h.assertFalse(EarthStatuses.has(caster, EarthStatus.ROCK_SHOES), "logout clears earth statuses");
        h.assertFalse(caster.isNoGravity(), "and restores gravity");
        h.succeed();
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "rock_gloves")
    public static void earthStatusesRestartAndSwapCleanly(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        wall(h);
        ServerPlayer caster = EarthTestSupport.caster(h, 8.5, 8, 8.5, 0f, 0f);
        EarthTestSupport.earthbender(caster, MasteryTier.ADEPT, "rock_gloves");
        EarthTestSupport.cast(caster, "rock_gloves_rock_shoes", 0f);
        caster.setOnGround(false);
        EarthStatuses.tick(caster);
        h.assertTrue(caster.isNoGravity(), "setup: clinging on rock shoes");
        EarthTestSupport.cast(caster, "rock_gloves_magnetization", 0f);
        h.assertFalse(EarthStatuses.has(caster, EarthStatus.ROCK_SHOES), "magnetization replaces the shoes");
        h.assertTrue(EarthStatuses.has(caster, EarthStatus.MAGNETIZATION), "and is on");
        h.assertTrue(EarthStatuses.mask(caster) == EarthStatus.MAGNETIZATION.bit(), "the synced mask follows");
        h.succeed();
    }
}
