package com.avatarbending.gametest.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.earth.EarthquakeStomp;
import com.avatarbending.ability.earth.EarthquakeStompEarthBomb;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.avatarbending.network.AnimationSync;
import com.avatarbending.registry.EarthItems;
import com.avatarbending.world.earth.EarthConfig;
import com.avatarbending.world.earth.EarthDamage;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Plan 3B Task 9: Earthquake Stomp (#5) - the stomp, the fissure, the earth bomb and the war hammer -
 * through the real AbilityCaster. Every input is also cast with the caster looking almost level
 * (pitch 3, the recorder's camera), the case the first Earth Fists recording failed.
 *
 * <p>Deferred (needs lane-earth-world's gate block and chute pad, not in this base, ruling EA-1): a stomp
 * at an earthbent gate and at a chute pad. The ability already offers the block under the heel and the
 * aimed block to {@code EarthPulses.deliver(..., STRIKE)}, and the bomb's landing is offered the same
 * pulse by the construct.
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class EarthquakeStompGameTests {
    private static final float LEVEL = 3f;
    /** One tick after the heel lands. */
    private static final int STRUCK = EarthquakeStomp.STRIKE_TICKS + 1;

    private EarthquakeStompGameTests() {}

    private static ServerPlayer bender(GameTestHelper h, double x, double z, float pitch) {
        ServerPlayer caster = EarthTestSupport.caster(h, x, 5, z, 0f, pitch);
        EarthTestSupport.earthbender(caster, MasteryTier.NOVICE, "earthquake_stomp");
        return caster;
    }

    private static List<EarthBlockConstruct> hops(GameTestHelper h) {
        return EarthTestSupport.entities(h, EarthBlockConstruct.class);
    }

    // ------------------------------------------------------------------ L: the stomp

    @GameTest(template = EarthTestSupport.ARENA, batch = "earthquake_stomp", timeoutTicks = 80)
    public static void earthquakeStompThrowsNearbyOffBalanceOnTheBeat(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = bender(h, 8.5, 8.5, LEVEL);
        LivingEntity near = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(11, 5, 8));
        LivingEntity far = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 15));
        LivingEntity flying = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 12, 10));
        float nearStart = near.getHealth(), farStart = far.getHealth(), flyStart = flying.getHealth();
        double y0 = near.getY();

        h.assertTrue(EarthTestSupport.cast(caster, "earthquake_stomp", 0f), "cast accepted");

        h.runAtTickTime(EarthquakeStomp.STRIKE_TICKS - 1, () ->
                h.assertTrue(near.getHealth() == nearStart, "nothing happens before the heel lands"));
        h.runAtTickTime(STRUCK + 2, () -> {
            h.assertTrue(near.getHealth() < nearStart, "a grounded creature 3 blocks away must be hurt");
            h.assertTrue(near.getLastDamageSource().is(EarthDamage.EARTH_BENDING), "a blunt earth blow");
            h.assertTrue(near.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)
                            && near.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier() == 2,
                    "thrown off balance: Slowness III");
            h.assertTrue(near.getY() > y0 + 0.2, "and jolted up off the ground, y " + near.getY() + " from " + y0);
            h.assertTrue(far.getHealth() == farStart && !far.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                    "6.5 blocks away is outside a plain stomp");
            h.assertTrue(flying.getHealth() == flyStart, "a quake moves the ground, not the air");
            h.assertTrue(EarthTestSupport.count(h, Blocks.STONE, 4) == 256, "the floor is untouched");
            h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "nothing may drop");
            h.succeed();
        });
    }

    /** The ground wave is seen: rock hops out of the floor in rings, phantom, then is gone. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earthquake_stomp", timeoutTicks = 80)
    public static void earthquakeStompSendsARippleOfHoppingRockOutward(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = bender(h, 8.5, 8.5, LEVEL);

        EarthTestSupport.cast(caster, "earthquake_stomp", 0f);

        h.runAtTickTime(EarthquakeStomp.STRIKE_TICKS - 1, () ->
                h.assertTrue(hops(h).isEmpty(), "the wave waits for the heel"));
        h.runAtTickTime(STRUCK + 3, () -> {
            List<EarthBlockConstruct> seen = hops(h);
            h.assertTrue(seen.size() >= 12, "rings of rock hop out of the floor, saw " + seen.size());
            h.assertTrue(seen.stream().allMatch(c -> !c.resolves()), "the hopping rock is a visual only");
            h.assertTrue(seen.size() <= 40, "bounded: " + seen.size());
            h.assertTrue(EarthTestSupport.count(h, Blocks.DIRT, 4) == 256, "no block was taken");
        });
        h.runAtTickTime(80 - 4, () -> {
            h.assertTrue(hops(h).isEmpty(), "every hop crumbled away");
            h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "nothing may drop");
            h.succeed();
        });
    }

    /** Looking at a wall (pitch 0, nothing to bend ahead) the quake still comes from the heel. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earthquake_stomp", timeoutTicks = 60)
    public static void earthquakeStompAtAWallStillShakesTheFeet(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        for (int x = 0; x < EarthTestSupport.SIZE_X; x++) {
            for (int y = 5; y <= 9; y++) h.setBlock(x, y, 11, Blocks.STONE);
        }
        ServerPlayer caster = bender(h, 8.5, 9.5, 0f);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(6, 5, 8));
        float start = husk.getHealth();

        EarthTestSupport.cast(caster, "earthquake_stomp", 0f);

        h.runAtTickTime(STRUCK + 1, () -> {
            h.assertTrue(husk.getHealth() < start, "the quake does not need anything in the aim");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earthquake_stomp", timeoutTicks = 60)
    public static void earthquakeStompWarHammerGainsReachAndStrikesInFront(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer bare = bender(h, 2.5, 2.5, LEVEL);
        ServerPlayer gow = bender(h, 13.5, 2.5, LEVEL);
        gow.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(EarthItems.WAR_HAMMER.get()));
        h.assertTrue(EarthquakeStomp.holdsWarHammer(gow) && !EarthquakeStomp.holdsWarHammer(bare), "who holds a hammer");
        LivingEntity a = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 5, 9));
        LivingEntity b = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(13, 5, 9));
        float as = a.getHealth(), bs = b.getHealth();
        int before = AnimationSync.vfxEmissions(gow);

        EarthTestSupport.cast(bare, "earthquake_stomp", 0f);
        EarthTestSupport.cast(gow, "earthquake_stomp", 0f);

        h.assertTrue(AnimationSync.vfxEmissions(gow) > before,
                "the hammer swing is announced as its own clip (the engine's heel fallback stays silent)");
        h.assertTrue(AnimationSync.vfxEmissions(bare) == 0, "a bare heel leaves the engine's own release clip");
        h.runAtTickTime(EarthquakeStomp.HAMMER_STRIKE_TICKS - 1, () ->
                h.assertTrue(b.getHealth() == bs, "the hammer lands on ITS beat, not the heel's"));
        h.runAtTickTime(EarthquakeStomp.HAMMER_STRIKE_TICKS + 2, () -> {
            h.assertTrue(a.getHealth() == as, "6.5 blocks is beyond a bare-footed stomp");
            h.assertTrue(b.getHealth() < bs, "with a war hammer the strike reaches 6.5 blocks (Gow)");
            h.succeed();
        });
    }

    // ------------------------------------------------------------------ hold: the fissure

    @GameTest(template = EarthTestSupport.ARENA, batch = "earthquake_stomp", timeoutTicks = 80)
    public static void earthquakeStompFissureRacesAndStaysOpenLookingLevel(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = bender(h, 8.5, 1.5, LEVEL);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 8));
        float start = husk.getHealth();

        h.assertTrue(EarthTestSupport.cast(caster, "earthquake_stomp", 0.5f), "cast accepted");

        h.runAtTickTime(EarthquakeStomp.STRIKE_TICKS - 1, () ->
                h.assertTrue(EarthTestSupport.at(h, 8, 4, 3).is(Blocks.STONE), "the seam waits for the heel"));
        h.runAtTickTime(EarthquakeStomp.STRIKE_TICKS + 4, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 3).isAir(), "the near cells have opened");
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 12).is(Blocks.STONE), "the far end has not: it races");
        });
        h.runAtTickTime(60, () -> {
            for (int z = 3; z <= 12; z++) {
                h.assertTrue(EarthTestSupport.at(h, 8, 4, z).isAir() && EarthTestSupport.at(h, 8, 3, z).isAir(),
                        "the fissure must be two deep at z=" + z);
                h.assertTrue(EarthTestSupport.at(h, 8, 2, z).is(Blocks.STONE), "and no deeper at z=" + z);
                h.assertTrue(EarthTestSupport.at(h, 7, 4, z).is(Blocks.STONE) && EarthTestSupport.at(h, 9, 4, z).is(Blocks.STONE),
                        "a narrow, precise fissure: one block wide at z=" + z);
            }
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 2).is(Blocks.STONE), "never the ground the bender stands on");
            h.assertTrue(husk.getHealth() < start, "a creature on the line is struck");
            h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "nothing drops");
            h.succeed();
        });
    }

    /** Looking dead level over open ground, no target, and looking down: the line is the horizontal look. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earthquake_stomp", timeoutTicks = 60)
    public static void earthquakeStompFissureRunsAlongTheLookWhateverThePitch(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.GRAVEL, 4);
        ServerPlayer flat = bender(h, 3.5, 1.5, 0f);
        ServerPlayer down = bender(h, 12.5, 1.5, 55f);

        EarthTestSupport.cast(flat, "earthquake_stomp", 1f);
        EarthTestSupport.cast(down, "earthquake_stomp", 1f);

        h.runAtTickTime(50, () -> {
            for (int x : new int[]{3, 12}) {
                for (int z = 3; z <= 12; z++) {
                    h.assertTrue(EarthTestSupport.at(h, x, 4, z).isAir() && EarthTestSupport.at(h, x, 3, z).isAir(),
                            "fissure at x=" + x + " z=" + z);
                }
            }
            h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "nothing drops (gravel is dug, never dropped)");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earthquake_stomp", timeoutTicks = 80)
    public static void earthquakeStompWarHammerFissureRunsFarther(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer bare = bender(h, 3.5, 0.5, LEVEL);
        ServerPlayer gow = bender(h, 12.5, 0.5, LEVEL);
        gow.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(EarthItems.WAR_HAMMER.get()));

        EarthTestSupport.cast(bare, "earthquake_stomp", 0.35f);
        EarthTestSupport.cast(gow, "earthquake_stomp", 0.35f);

        h.runAtTickTime(60, () -> {
            h.assertTrue(EarthTestSupport.at(h, 3, 4, 10).isAir() && EarthTestSupport.at(h, 3, 4, 11).is(Blocks.STONE),
                    "a bare-footed fissure at a short hold ends at z=10");
            h.assertTrue(EarthTestSupport.at(h, 12, 4, 13).isAir(),
                    "a war hammer opens it three cells longer");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earthquake_stomp", timeoutTicks = 60)
    public static void earthquakeStompFissureDegradesUnderConstructsOnly(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = bender(h, 8.5, 1.5, LEVEL);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 8));
        float start = husk.getHealth();

        EarthTestSupport.withWorldEdits(EarthConfig.WorldEditMode.CONSTRUCTS_ONLY,
                () -> EarthTestSupport.cast(caster, "earthquake_stomp", 0.5f));

        h.runAtTickTime(45, () -> {
            h.assertTrue(EarthTestSupport.count(h, Blocks.STONE, 4) == 256, "constructs_only: no real fissure, even after the delay");
            h.assertTrue(husk.getHealth() < start, "the target is still struck");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earthquake_stomp", timeoutTicks = 60)
    public static void earthquakeStompFissureNeverOpensUnbendableGround(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.BEDROCK, 4);
        ServerPlayer caster = bender(h, 8.5, 1.5, LEVEL);

        EarthTestSupport.cast(caster, "earthquake_stomp", 1f);

        h.runAtTickTime(50, () -> {
            h.assertTrue(EarthTestSupport.count(h, Blocks.BEDROCK, 4) == 256, "bedrock is never dug");
            h.succeed();
        });
    }

    /** Holding the key shows feedback every tick and never edits the world or spawns anything. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earthquake_stomp", timeoutTicks = 20)
    public static void earthquakeStompChargeFeedbackLeavesTheWorldAlone(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = bender(h, 8.5, 2.5, LEVEL);
        h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 9));
        EarthquakeStomp charging = (EarthquakeStomp) Abilities.REGISTRY.get("avatarbending:earthquake_stomp").orElseThrow();
        int before = EarthTestSupport.count(h, Blocks.DIRT, 4);

        for (int t = 1; t <= 60; t++) charging.chargingTick(caster, t);

        h.assertTrue(EarthTestSupport.count(h, Blocks.DIRT, 4) == before, "charging edits nothing");
        h.assertTrue(hops(h).isEmpty(), "charging spawns no rock");
        h.succeed();
    }

    // ------------------------------------------------------------------ R: the earth bomb

    @GameTest(template = EarthTestSupport.ARENA, batch = "earthquake_stomp", timeoutTicks = 100)
    public static void earthquakeStompEarthBombLevitatesThrowsAndLeavesACrater(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = bender(h, 8.5, 2.5, LEVEL);
        LivingEntity husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 5, 10));
        LivingEntity beside = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(6, 5, 10));
        float start = husk.getHealth(), besideStart = beside.getHealth();

        h.assertTrue(EarthTestSupport.cast(caster, "earthquake_stomp_earth_bomb", 0f), "cast accepted");

        h.assertTrue(EarthTestSupport.at(h, 8, 4, 3).isAir(), "the bomb rock is torn out of the ground in front");
        List<EarthBlockConstruct> made = hops(h);
        h.assertTrue(made.size() == 1, "one rock, got " + made.size());
        EarthBlockConstruct rock = made.get(0);
        double y0 = rock.getY();
        h.runAtTickTime(EarthquakeStompEarthBomb.RISE_TICKS, () -> {
            h.assertTrue(rock.mode() == EarthBlockConstruct.Mode.RISE && rock.getY() > y0 + 1.8,
                    "the rock is levitated over the bender's head, " + rock.mode() + " at +" + (rock.getY() - y0));
            h.assertTrue(husk.getHealth() == start, "nothing lands yet");
        });
        h.runAtTickTime(EarthquakeStompEarthBomb.LAUNCH_TICKS + 3, () ->
                h.assertTrue(rock.mode() == EarthBlockConstruct.Mode.BOMB, "thrown on the launch beat, " + rock.mode()));
        h.runAtTickTime(EarthquakeStompEarthBomb.LAUNCH_TICKS + 2, () ->
                h.assertTrue(EarthTestSupport.at(h, 8, 4, 10).is(Blocks.DIRT), "no crater before it lands"));
        h.runAtTickTime(70, () -> {
            h.assertTrue(husk.getHealth() < start, "the bomb must hit the husk it came down on");
            h.assertTrue(beside.getHealth() < besideStart, "and knock down the one beside the impact (area)");
            int crater = 0;
            for (int x = 7; x <= 9; x++) {
                for (int z = 9; z <= 11; z++) if (EarthTestSupport.at(h, x, 4, z).isAir()) crater++;
            }
            h.assertTrue(crater == 8, "a 3x3 crater with the bomb rock settled at its centre, air cells " + crater);
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 10).is(Blocks.DIRT), "the bomb rock itself stays as a block");
            h.assertTrue(hops(h).isEmpty(), "the construct is gone");
            h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "nothing drops");
            h.succeed();
        });
    }

    /** Looking level over open ground with nobody in the aim: the bomb comes down 8 blocks out. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earthquake_stomp", timeoutTicks = 100)
    public static void earthquakeStompEarthBombLookingLevelDropsOnTheGroundAhead(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = bender(h, 8.5, 2.5, LEVEL);

        h.assertTrue(EarthTestSupport.cast(caster, "earthquake_stomp_earth_bomb", 0f), "cast accepted");

        h.runAtTickTime(75, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 10).is(Blocks.STONE), "the rock settles 8 blocks out");
            int crater = 0;
            for (int x = 7; x <= 9; x++) {
                for (int z = 9; z <= 11; z++) if (EarthTestSupport.at(h, x, 4, z).isAir()) crater++;
            }
            h.assertTrue(crater == 8, "a 3x3 crater, air cells " + crater);
            h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "nothing drops");
            h.succeed();
        });
    }

    /** Aimed at the face of a wall: the bomb falls on the ground at its foot. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earthquake_stomp", timeoutTicks = 100)
    public static void earthquakeStompEarthBombAtAWallLandsAtItsFoot(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        for (int x = 4; x <= 12; x++) {
            for (int y = 5; y <= 9; y++) h.setBlock(x, y, 12, Blocks.STONE_BRICKS);
        }
        ServerPlayer caster = bender(h, 8.5, 5.5, 0f);

        h.assertTrue(EarthTestSupport.cast(caster, "earthquake_stomp_earth_bomb", 0f), "cast accepted");

        h.runAtTickTime(75, () -> {
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 11).is(Blocks.DIRT) && EarthTestSupport.at(h, 7, 4, 11).isAir(),
                    "a crater at the wall's foot with the rock at its centre: (8,4,11)=" + EarthTestSupport.at(h, 8, 4, 11)
                            + " (7,4,11)=" + EarthTestSupport.at(h, 7, 4, 11) + " (8,4,10)=" + EarthTestSupport.at(h, 8, 4, 10)
                            + " (8,4,6)=" + EarthTestSupport.at(h, 8, 4, 6) + " constructs=" + hops(h).size());
            h.assertTrue(EarthTestSupport.at(h, 8, 5, 12).is(Blocks.STONE_BRICKS), "the wall stands");
            h.succeed();
        });
    }

    /** Looking steeply down at the floor: never closer than the minimum range, and still a bomb. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earthquake_stomp", timeoutTicks = 100)
    public static void earthquakeStompEarthBombLookingDownStillBombs(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.DIRT, 4);
        ServerPlayer caster = bender(h, 8.5, 2.5, 50f);

        h.assertTrue(EarthTestSupport.cast(caster, "earthquake_stomp_earth_bomb", 0f), "cast accepted");

        h.runAtTickTime(75, () -> {
            int air = 0;
            for (int x = 5; x <= 11; x++) {
                for (int z = 2; z <= 8; z++) if (EarthTestSupport.at(h, x, 4, z).isAir()) air++;
            }
            h.assertTrue(air >= 6, "a crater opened near the bender, air cells " + air);
            h.assertTrue(EarthTestSupport.at(h, 8, 4, 2).isAir() == false, "never the ground under the bender's feet");
            h.assertTrue(EarthTestSupport.itemEntities(h) == 0, "nothing drops");
            h.succeed();
        });
    }

    /** Under constructs_only the rock is a phantom: nothing is torn out of the floor at the cast. */
    @GameTest(template = EarthTestSupport.ARENA, batch = "earthquake_stomp", timeoutTicks = 40)
    public static void earthquakeStompEarthBombDegradesUnderConstructsOnly(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.STONE, 4);
        ServerPlayer caster = bender(h, 8.5, 2.5, LEVEL);

        EarthTestSupport.withWorldEdits(EarthConfig.WorldEditMode.CONSTRUCTS_ONLY,
                () -> EarthTestSupport.cast(caster, "earthquake_stomp_earth_bomb", 0f));

        h.assertTrue(EarthTestSupport.count(h, Blocks.STONE, 4) == 256, "constructs_only: the floor is untouched");
        List<EarthBlockConstruct> made = hops(h);
        h.assertTrue(made.size() == 1 && !made.get(0).resolves(), "the player still sees a phantom rock rise");
        h.runAtTickTime(EarthquakeStompEarthBomb.RISE_TICKS, () -> {
            h.assertTrue(!made.get(0).isRemoved() && made.get(0).mode() == EarthBlockConstruct.Mode.RISE,
                    "and it is levitated all the same");
            h.succeed();
        });
    }

    @GameTest(template = EarthTestSupport.ARENA, batch = "earthquake_stomp", timeoutTicks = 40)
    public static void earthquakeStompEarthBombNeedsBendableGround(GameTestHelper h) {
        EarthTestSupport.ground(h, Blocks.BEDROCK, 4);
        ServerPlayer caster = bender(h, 8.5, 2.5, LEVEL);

        EarthTestSupport.cast(caster, "earthquake_stomp_earth_bomb", 0f);

        h.assertTrue(hops(h).isEmpty(), "no rock from bedrock");
        h.runAtTickTime(30, () -> {
            h.assertTrue(EarthTestSupport.count(h, Blocks.BEDROCK, 4) == 256, "bedrock is never touched");
            h.succeed();
        });
    }
}
