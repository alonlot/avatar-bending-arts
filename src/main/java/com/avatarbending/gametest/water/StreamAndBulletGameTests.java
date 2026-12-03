package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.ability.water.WaterStrikes;
import com.avatarbending.core.water.IceMeltData;
import com.avatarbending.core.water.WaterAbilityIds;
import com.avatarbending.core.water.PhaseChangeRules;
import com.avatarbending.core.water.WaterDamage;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import com.avatarbending.gametest.AbilityGameTestSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/**
 * #1 Stream the Water and #2 Water Bullet (Plan D Task 8), every cast through
 * {@code AbilityCaster.tryCast}: L / hold L / R / shift of both families, the phase-change rule (a
 * held mass frozen by R is thrown as ice), the CONTROLLER_RULES 7 struck-face seed on a horizontal
 * +Z shot, the brittle-block shatter, the muzzle wall guard, and the refusals (no source, no snow).
 * Own batch (the {@code water} batch is near the ~40-test limit); it restores the clock, weather
 * and melt queue when it ends (R-INT-6).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class StreamAndBulletGameTests {
    public static final String BATCH_NOVICE = "water_stream_bullet";

    private StreamAndBulletGameTests() {}

    @AfterBatch(batch = BATCH_NOVICE)
    public static void afterBatch(ServerLevel level) {
        level.setDayTime(ordinaryDayTime());
        level.setWeatherParameters(6000, 0, false, false);
        level.setRainLevel(0f);
        level.setThunderLevel(0f);
        IceMeltData.get(level).clear();
    }

    /** Ticks after a cast by which its strike has landed (the clip's strike beat, plus a tick of slack). */
    static int strike(String name) {
        return WaterStrikes.strikeTicks(WaterAbilityIds.id(name)) + 2;
    }

    /**
     * Ticks after a cast at which a FAST shot (1.5-1.8 blocks per tick) has been in flight for one
     * step: the strike beat plus one tick. {@link #strike} (plus two) lets an ice slug or a snowball
     * reach a wall or a target 3-4 blocks away and be gone before the check looks for it in flight.
     */
    static int inFlight(String name) {
        return WaterStrikes.strikeTicks(WaterAbilityIds.id(name)) + 1;
    }

    private static int poolWater(GameTestHelper h) {
        return countBlocks(h, Blocks.WATER, new BlockPos(2, 1, 5), new BlockPos(3, 1, 6));
    }

    private static int sources(GameTestHelper h, BlockPos from, BlockPos to) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(from, to)) {
            var s = h.getBlockState(p);
            if (s.is(Blocks.WATER) && s.getFluidState().isSource()) n++;
        }
        return n;
    }

    // ------------------------------------------------------------------ #1 Stream the Water

    @GameTest(template = TEMPLATE, batch = BATCH_NOVICE)
    public static void streamDrawsARealSourceAndRFreezesTheHeldMass(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 2, 5, 3, 6);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 30f);
        BenderState state = water(caster, MasteryTier.NOVICE, "stream_the_water");
        h.assertTrue(poolWater(h) == 4, "setup: four sources");

        h.assertTrue(cast(caster, state, "stream_the_water", 0f), "the draw must be accepted");
        h.assertTrue(WaterStrikes.strikeTicks(WaterAbilityIds.id("stream_the_water")) > 0, "setup: the draw has a strike beat");
        h.assertTrue(poolWater(h) == 4 && inTest(h, WaterMassConstruct.class).isEmpty(),
                "the draw lands on the clip's strike, not at the press");
        h.runAfterDelay(strike("stream_the_water"), () -> {
            h.assertTrue(poolWater(h) == 3, "a tap must take exactly one real source block, left " + poolWater(h));
            List<WaterMassConstruct> masses = inTest(h, WaterMassConstruct.class);
            h.assertTrue(masses.size() == 1 && masses.get(0).phase() == WaterPhase.LIQUID, "one liquid mass must be held");
            WaterMassConstruct mass = masses.get(0);
            h.assertTrue(mass.origins().size() == 1 && mass.volume() == 1, "the mass remembers where it came from");

            h.assertTrue(cast(caster, state, "stream_the_water_freeze", 0f), "R must be accepted");
            int setTicks = PhaseChangeRules.freezeFor(MasteryTier.NOVICE, false).setTicks();
            h.assertTrue(mass.isSetting() && mass.phase() == WaterPhase.LIQUID, "D1: a Novice freeze sets, it is not instant");
            h.runAfterDelay(setTicks + 2L, () -> {
                h.assertTrue(mass.isAlive() && mass.phase() == WaterPhase.ICE, "R must freeze the held mass solid (D1)");
                h.assertTrue(mass.lifeTicks() <= PhaseChangeRules.NOVICE_FREEZE.lifetimeTicks(),
                        "D1: a Novice bolus lives at most the freeze lifetime, has " + mass.lifeTicks());
                mass.discard();
                h.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_NOVICE)
    public static void holdLDrawsALargerMassAtAHigherChiCost(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 1, 5, 3, 6);
        pool(h, 10, 5, 12, 6);
        // Two benders (a detached test player's cooldowns never tick, so one cannot cast twice).
        ServerPlayer tapper = caster(h, 2, 1, 2, 0f, 30f);
        ServerPlayer holder = caster(h, 11, 1, 2, 0f, 30f);
        BenderState tapState = water(tapper, MasteryTier.NOVICE, "stream_the_water");
        BenderState holdState = water(holder, MasteryTier.NOVICE, "stream_the_water");
        BlockPos[] right = {new BlockPos(10, 1, 5), new BlockPos(12, 1, 6)};
        int before = sources(h, right[0], right[1]);
        float t0 = tapState.chi().get();
        float h0 = holdState.chi().get();
        h.assertTrue(cast(tapper, tapState, "stream_the_water", 0f), "a tap must be accepted");
        h.assertTrue(cast(holder, holdState, "stream_the_water", 1f), "a full hold must be accepted");
        float tapCost = t0 - tapState.chi().get();
        float holdCost = h0 - holdState.chi().get();
        h.runAfterDelay(strike("stream_the_water"), () -> {
            int taken = before - sources(h, right[0], right[1]);
            h.assertTrue(taken == 3, "hold L must take three real blocks, took " + taken);
            List<WaterMassConstruct> held = holder.level().getEntitiesOfClass(WaterMassConstruct.class,
                    holder.getBoundingBox().inflate(4), m -> m.isOwnedBy(holder));
            h.assertTrue(held.size() == 1 && held.get(0).volume() == 3 && held.get(0).origins().size() == 3,
                    "one larger mass of three blocks");
            List<WaterMassConstruct> tapped = tapper.level().getEntitiesOfClass(WaterMassConstruct.class,
                    tapper.getBoundingBox().inflate(4), m -> m.isOwnedBy(tapper));
            h.assertTrue(tapped.size() == 1 && held.get(0).size() > tapped.get(0).size(), "the held mass is the larger one");
            h.assertTrue(holdCost > tapCost * 1.5f, "hold L drains more chi: tap " + tapCost + ", hold " + holdCost);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_NOVICE)
    public static void shiftReturnsTheWaterToItsSource(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 2, 5, 3, 6);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 30f);
        BenderState state = water(caster, MasteryTier.NOVICE, "stream_the_water");
        h.assertTrue(cast(caster, state, "stream_the_water", 1f), "a held draw must be accepted");
        h.runAfterDelay(strike("stream_the_water"), () -> {
            int afterDraw = poolWater(h);
            h.assertTrue(afterDraw < 4, "hold L must draw at least one block");

            h.assertTrue(cast(caster, state, "stream_the_water_return", 0f), "shift must be accepted");
            h.assertTrue(poolWater(h) == afterDraw, "nothing goes back on the press itself");
            h.runAfterDelay(strike("stream_the_water_return"), () -> {
                h.assertTrue(poolWater(h) == 4, "shift must put every drawn block back, pool has " + poolWater(h));
                h.assertTrue(inTest(h, WaterMassConstruct.class).isEmpty(), "and the mass is gone");
                h.succeed();
            });
        });
    }

    /** A line pool: drawing its end leaves a hole that does not refill (one neighbouring source). */
    private static void linePool(GameTestHelper h) { pool(h, 2, 5, 4, 5); }

    @GameTest(template = TEMPLATE, batch = BATCH_NOVICE)
    public static void aFrozenBolusGoesBackAsIce(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        linePool(h);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 30f);
        BenderState state = water(caster, MasteryTier.NOVICE, "stream_the_water");
        h.assertTrue(cast(caster, state, "stream_the_water", 0f), "draw");
        h.runAfterDelay(strike("stream_the_water"), () -> {
            WaterMassConstruct mass = inTest(h, WaterMassConstruct.class).get(0);
            BlockPos origin = mass.origins().get(0); // absolute
            ServerLevel level = h.getLevel();
            h.assertTrue(level.getBlockState(origin).isAir(), "the drawn block is gone from the world");
            h.assertTrue(cast(caster, state, "stream_the_water_freeze", 0f), "R");
            h.runAfterDelay(PhaseChangeRules.NOVICE_FREEZE.setTicks() + 2L, () -> {
                h.assertTrue(mass.phase() == WaterPhase.ICE, "setup: the bolus is frozen");
                String was = level.getBlockState(origin).toString();
                h.assertTrue(cast(caster, state, "stream_the_water_return", 0f), "shift");
                h.runAfterDelay(strike("stream_the_water_return"), () -> {
                    h.assertTrue(level.getBlockState(origin).is(Blocks.ICE), "the bolus goes back into its source block as ice, got "
                            + level.getBlockState(origin) + " (was " + was + ")");
                    h.assertTrue(inTest(h, WaterMassConstruct.class).isEmpty(), "and the bolus is gone");
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_NOVICE)
    public static void rWithNothingHeldFreezesTheWaterLookedAt(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        // Sources sunk into the floor, so the look ray meets the water and not a pool rim.
        h.setBlock(2, 0, 5, Blocks.WATER);
        h.setBlock(3, 0, 5, Blocks.WATER);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 30f);
        BenderState state = water(caster, MasteryTier.NOVICE, "stream_the_water");
        h.assertTrue(cast(caster, state, "stream_the_water_freeze", 0f), "R must be accepted");
        h.assertTrue(h.getBlockState(new BlockPos(2, 0, 5)).is(Blocks.ICE), "the source looked at freezes, got "
                + h.getBlockState(new BlockPos(2, 0, 5)));
        h.assertTrue(h.getBlockState(new BlockPos(3, 0, 5)).is(Blocks.WATER), "only the one looked at");
        h.assertTrue(inTest(h, WaterMassConstruct.class).isEmpty(), "nothing is drawn");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_NOVICE)
    public static void streamIsRefusedWithNoWaterInReach(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        // Above the real terrain surface: the plot itself is underground, near aquifers.
        ServerPlayer far = caster(h, 14, AbilityGameTestSupport.relYAboveSurface(h, 14, 10, 12), 10, 0f, 0f);
        BenderState state = water(far, MasteryTier.NOVICE, "stream_the_water");
        float chi = state.chi().get();
        h.assertFalse(cast(far, state, "stream_the_water", 0f), "no source in reach: the draw is refused");
        h.assertTrue(state.chi().get() == chi, "a refused cast spends nothing");
        h.assertTrue(far.level().getEntitiesOfClass(WaterMassConstruct.class, far.getBoundingBox().inflate(8)).isEmpty(),
                "and conjures no water");
        h.succeed();
    }

    // ------------------------------------------------------------------ #2 Water Bullet

    @GameTest(template = TEMPLATE, batch = BATCH_NOVICE)
    public static void waterBulletDrivesTheHeldMassIntoATarget(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "stream_the_water", "water_bullet");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 8));
        float before = zombie.getHealth();
        h.assertTrue(cast(caster, state, "stream_the_water", 0f), "draw first");
        h.startSequence().thenExecuteAfter(strike("stream_the_water"), () -> {
            h.assertTrue(inTest(h, WaterMassConstruct.class).size() == 1, "setup: the draw landed on its strike");
            h.assertTrue(cast(caster, state, "water_bullet", 0f), "the bullet must be accepted");
            h.assertTrue(inTest(h, WaterProjectileConstruct.class).isEmpty()
                            && inTest(h, WaterMassConstruct.class).size() == 1,
                    "the shot leaves on the clip's strike, not at the press");
        }).thenExecuteAfter(strike("water_bullet"), () -> {
            h.assertTrue(inTest(h, WaterMassConstruct.class).isEmpty(), "the held mass is compressed into the bullet");
            List<WaterProjectileConstruct> shots = inTest(h, WaterProjectileConstruct.class);
            h.assertTrue(shots.size() == 1 && shots.get(0).kind() == WaterProjectileConstruct.Kind.BULLET
                    && shots.get(0).phase() == WaterPhase.LIQUID, "one liquid bullet is in flight");
        }).thenWaitUntil(() -> {
            h.assertTrue(zombie.getHealth() < before, "the bullet must hit the zombie");
            h.assertTrue(zombie.getLastDamageSource() != null
                    && zombie.getLastDamageSource().is(WaterDamage.WATER_BENDING), "with water bending damage");
            h.assertTrue(inTest(h, WaterProjectileConstruct.class).isEmpty(), "and the bullet is spent");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_NOVICE)
    public static void aBulletWithNothingHeldDrawsOneRealBlock(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 6, 1, 7, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_bullet");
        int before = sources(h, new BlockPos(6, 1, 1), new BlockPos(7, 1, 2));
        h.assertTrue(cast(caster, state, "water_bullet", 0f), "the bullet must be accepted");
        h.assertTrue(sources(h, new BlockPos(6, 1, 1), new BlockPos(7, 1, 2)) == before,
                "nothing is drawn before the clip's strike");
        h.runAfterDelay(strike("water_bullet"), () -> {
            int after = sources(h, new BlockPos(6, 1, 1), new BlockPos(7, 1, 2));
            h.assertTrue(before - after == 1, "a bullet with nothing held draws exactly one source block, took " + (before - after));
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_NOVICE)
    public static void holdLIsAWaveLikeBlastThatShovesAndDrenchesNeighbours(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        // Own the whole cell: clear terrain above (no falling blocks, no stray water) and roof it,
        // so no zombie can be sunburnt and health only changes through the wave.
        for (int x = 0; x < WIDTH; x++) for (int z = 0; z < DEPTH; z++) {
            for (int y = 1; y <= 5; y++) h.setBlock(x, y, z, Blocks.AIR);
            h.setBlock(x, 6, z, Blocks.STONE);
        }
        pool(h, 6, 1, 7, 2);
        // Root cause of the flake: a plot can straddle a chunk border, and an entity in a chunk that is not
        // entity-accessible is invisible to getEntitiesOfClass, so the splash sometimes missed the bystander
        // (x=2 and x=4 can sit in different chunks). Hold the plot's chunks before spawning anything.
        com.avatarbending.gametest.AbilityGameTestSupport.whenPlotHeld(h, () -> {
            ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
            BenderState state = water(caster, MasteryTier.NOVICE, "water_bullet");
            // Free-willed, so the shove really moves them (a NoAI mob never travels).
            Zombie struck = h.spawn(EntityType.ZOMBIE, new BlockPos(2, 1, 8));
            struck.setPersistenceRequired();
            // Real root cause of the flake (measured: the splash query is a 1.62 block reach from the struck box,
            // leaving only ~0.2 blocks of slack to the bystander 2 blocks away; in failing runs the zombie's own
            // AI - random stroll / aggro toward the caster - carried it 0.3 to 1.2 blocks sideways in -x before
            // the blast landed, so the bystander fell outside the reach). Strip its goals: it stays a normal
            // physics mob (the blast's knockback still shoves it) but can no longer walk off by itself.
            struck.goalSelector.removeAllGoals(goal -> true);
            struck.targetSelector.removeAllGoals(goal -> true);
            // The bystander is fixed in place: it cannot wander out of the splash before the blast arrives.
            Zombie beside = h.spawn(EntityType.ZOMBIE, new BlockPos(4, 1, 8));
            beside.setNoAi(true);
            beside.setPersistenceRequired();
            double struckZ = struck.getZ();
            // Furthest +Z reached: a hurt zombie turns and walks back toward its attacker afterwards.
            double[] furthest = {struckZ};
            h.onEachTick(() -> furthest[0] = Math.max(furthest[0], struck.getZ()));
            float struckHp = struck.getHealth();
            float besideHp = beside.getHealth();
            h.assertTrue(cast(caster, state, "water_bullet", 1f), "a full hold must be accepted");
            h.startSequence().thenExecuteAfter(strike("water_bullet"), () -> {
                List<WaterProjectileConstruct> shots = inTest(h, WaterProjectileConstruct.class);
                h.assertTrue(shots.size() == 1 && shots.get(0).kind() == WaterProjectileConstruct.Kind.BLAST,
                        "hold L throws the blast");
                h.assertTrue(shots.get(0).size() > 1f, "the blast is scaled up, size " + shots.get(0).size());
            }).thenWaitUntil(() -> {
                h.assertTrue(struck.getHealth() < struckHp, "the blast hits");
                h.assertTrue(beside.getHealth() < besideHp, "the wave drenches the creature beside it too");
                h.assertTrue(furthest[0] - struckZ > 0.5, "and shoves its target away (+Z), furthest " + (furthest[0] - struckZ));
            }).thenSucceed();
        });
    }

    /** CONTROLLER_RULES 7 regression shape: a horizontal +Z shot must leave ice on the NEAR face. */
    @GameTest(template = TEMPLATE, batch = BATCH_NOVICE)
    public static void frozenBulletLeavesIceOnTheNearFaceOfAWall(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 8, 1, 9, 2);
        for (int x = 0; x <= 4; x++) for (int y = 1; y <= 3; y++) h.setBlock(x, y, 7, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 3, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_bullet");
        h.assertTrue(cast(caster, state, "water_bullet_frozen", 0f), "R must be accepted");
        h.startSequence().thenExecuteAfter(inFlight("water_bullet_frozen"), () -> {
            List<WaterProjectileConstruct> shots = inTest(h, WaterProjectileConstruct.class);
            h.assertTrue(shots.size() == 1 && shots.get(0).phase() == WaterPhase.ICE
                    && shots.get(0).kind() == WaterProjectileConstruct.Kind.ICE_SLUG, "R throws an ice slug");
        }).thenWaitUntil(() -> {
            h.assertTrue(h.getBlockState(new BlockPos(2, 2, 6)).is(Blocks.ICE),
                    "the ice slug must leave ice in front of the wall at z=6");
            h.assertTrue(h.getBlockState(new BlockPos(2, 2, 7)).is(Blocks.STONE), "the wall itself is untouched");
            h.assertTrue(inTest(h, WaterProjectileConstruct.class).isEmpty(), "the slug shattered");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_NOVICE)
    public static void anIceSlugShattersGlassAndLeavesIceOnTheStruckFace(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 8, 1, 9, 2);
        for (int x = 0; x <= 4; x++) for (int y = 1; y <= 3; y++) h.setBlock(x, y, 7, Blocks.STONE);
        h.setBlock(2, 2, 6, Blocks.GLASS);
        ServerPlayer caster = caster(h, 2, 1, 3, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "water_bullet");
        h.assertTrue(cast(caster, state, "water_bullet_frozen", 0f), "R must be accepted");
        h.startSequence().thenExecuteAfter(strike("water_bullet_frozen"), () -> { }).thenWaitUntil(() -> {
            h.assertTrue(inTest(h, WaterProjectileConstruct.class).isEmpty(), "the slug struck");
            h.assertTrue(h.getBlockState(new BlockPos(2, 2, 6)).isAir(), "the glass shattered, got "
                    + h.getBlockState(new BlockPos(2, 2, 6)));
            h.assertTrue(h.getBlockState(new BlockPos(2, 2, 5)).is(Blocks.ICE), "ice is left on the glass's struck face");
            h.assertTrue(h.getBlockState(new BlockPos(2, 2, 7)).is(Blocks.STONE), "stone is not brittle");
        }).thenSucceed();
    }

    /** The phase-change rule: a mass frozen by Stream's R leaves the hands as ice under Bullet's L. */
    @GameTest(template = TEMPLATE, batch = BATCH_NOVICE)
    public static void aHeldIceBolusIsThrownAsAnIceSlug(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        linePool(h);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.NOVICE, "stream_the_water", "water_bullet");
        h.assertTrue(cast(caster, state, "stream_the_water", 0f), "draw");
        h.startSequence().thenExecuteAfter(strike("stream_the_water"), () -> {
            h.assertTrue(cast(caster, state, "stream_the_water_freeze", 0f), "R");
        }).thenExecuteAfter(PhaseChangeRules.NOVICE_FREEZE.setTicks() + 2, () -> {
            h.assertTrue(cast(caster, state, "water_bullet", 0f), "L");
        }).thenExecuteAfter(inFlight("water_bullet"), () -> {
            List<WaterProjectileConstruct> shots = inTest(h, WaterProjectileConstruct.class);
            h.assertTrue(shots.size() == 1 && shots.get(0).phase() == WaterPhase.ICE
                    && shots.get(0).kind() == WaterProjectileConstruct.Kind.ICE_SLUG,
                    "a frozen bolus is thrown as an ice slug, shots in flight: " + shots.size());
            h.assertTrue(inTest(h, WaterMassConstruct.class).isEmpty(), "the bolus left the hands");
            shots.forEach(WaterProjectileConstruct::discard);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_NOVICE)
    public static void aShotFromAgainstAWallNeverStartsBehindIt(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 8, 1, 9, 2);
        for (int x = 0; x <= 4; x++) for (int y = 1; y <= 4; y++) h.setBlock(x, y, 6, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 5, 0f, 0f); // eye 0.5 from the wall: the muzzle would be inside it
        BenderState state = water(caster, MasteryTier.NOVICE, "water_bullet");
        double wallFace = h.absoluteVec(new net.minecraft.world.phys.Vec3(0, 0, 6)).z;
        h.assertTrue(cast(caster, state, "water_bullet_frozen", 0f), "R must be accepted");
        h.startSequence().thenExecuteAfter(strike("water_bullet_frozen"), () -> {
            List<WaterProjectileConstruct> shots = inTest(h, WaterProjectileConstruct.class);
            h.assertTrue(shots.isEmpty() || shots.get(0).getZ() < wallFace,
                    "the slug must start on the caster's side of the wall, at z " + (shots.isEmpty() ? -1 : shots.get(0).getZ()));
        }).thenWaitUntil(() -> {
            h.assertTrue(inTest(h, WaterProjectileConstruct.class).isEmpty(), "the slug struck the wall");
            for (int y = 1; y <= 4; y++) {
                h.assertFalse(h.getBlockState(new BlockPos(2, y, 7)).is(Blocks.ICE), "no ice behind the wall at y " + y);
            }
            h.assertTrue(h.getBlockState(new BlockPos(2, 2, 6)).is(Blocks.STONE), "the wall stands");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_NOVICE)
    public static void snowballNeedsSnowAndChillsItsTarget(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 1, 1, 2, 2);
        String original = WaterWorldEditGameTests.originalBiome(h);
        ServerPlayer warm = caster(h, 2, 1, 8, 0f, 0f);   // 6 blocks from the pool: a source is in range
        BenderState warmState = water(warm, MasteryTier.NOVICE, "water_bullet");
        h.assertFalse(cast(warm, warmState, "water_bullet_snowball", 0f), "no snow, no cold: the snowball is refused");

        setInnerBiome(h, "minecraft:snowy_plains");
        // The gate reads the biome at the caster's feet through vanilla's zoomed lookup, which can pick a
        // neighbouring 4x4x4 cell at the box edge (z=4): stand on a spot that really resolves to the biome.
        BlockPos spot = WaterWorldEditGameTests.spotIn(h, "minecraft:snowy_plains", null);
        ServerPlayer cold = caster(h, spot.getX(), 1, spot.getZ(), 0f, 0f);
        BenderState coldState = water(cold, MasteryTier.NOVICE, "water_bullet");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(spot.getX(), 1, spot.getZ() + 3)); // a husk: the sun never burns it
        float before = zombie.getHealth();
        boolean allowed = cast(cold, coldState, "water_bullet_snowball", 0f);
        setInnerBiome(h, original); // the biome only matters to the gate
        h.assertTrue(allowed, "in a snowy biome the snowball is allowed");
        h.startSequence().thenExecuteAfter(inFlight("water_bullet_snowball"), () -> {
            List<WaterProjectileConstruct> shots = inTest(h, WaterProjectileConstruct.class);
            h.assertTrue(shots.size() == 1 && shots.get(0).kind() == WaterProjectileConstruct.Kind.SNOWBALL,
                    "a snowball is in flight");
        }).thenWaitUntil(() -> {
            h.assertTrue(zombie.getHealth() < before, "the snowball does a little damage");
            h.assertTrue(before - zombie.getHealth() <= 2f, "only a little: " + (before - zombie.getHealth()));
            h.assertTrue(zombie.getTicksFrozen() > 0, "and chills the target");
        }).thenSucceed();
    }

    // ------------------------------------------------------------------ dropped strikes (I2 / I3)

    /** A cast whose bender is removed before the strike beat: nothing lands, and the cast is refunded. */
    private static void droppedStrikeRefunds(GameTestHelper h, String name, String family) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 2, 5, 3, 6);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 30f);
        BenderState state = water(caster, MasteryTier.NOVICE, family);
        String id = WaterAbilityIds.id(name);
        float chi0 = state.chi().get();
        h.assertTrue(cast(caster, state, name, 0f), "the cast must be accepted");
        h.assertTrue(state.chi().get() < chi0 && state.cooldowns().remaining(id) > 0, "setup: the cast cost chi and cooldown");
        caster.discard(); // gone before the beat
        h.runAfterDelay(strike(name), () -> {
            h.assertTrue(poolWater(h) == 4, "the pool must be unchanged, has " + poolWater(h));
            h.assertTrue(inTest(h, WaterConstruct.class).isEmpty(), "no mass, projectile or ward may exist");
            h.assertTrue(state.chi().get() == chi0, "the chi must be refunded: " + state.chi().get() + " of " + chi0);
            h.assertTrue(state.cooldowns().remaining(id) == 0, "the cooldown must be cleared");
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_NOVICE)
    public static void aDroppedStreamDrawIsRefundedAndTakesNothing(GameTestHelper h) {
        droppedStrikeRefunds(h, "stream_the_water", "stream_the_water");
    }

    @GameTest(template = TEMPLATE, batch = BATCH_NOVICE)
    public static void aDroppedBulletShotIsRefundedAndLeavesNothing(GameTestHelper h) {
        droppedStrikeRefunds(h, "water_bullet", "water_bullet");
    }

    /**
     * Intended behaviour of a second press before the first strike lands: the cooldown refuses it
     * (one draw, one cost); if the cooldown has elapsed in the meantime (a strike beat longer than the
     * cooldown) both presses are paid for and BOTH land, once each, into the one held mass.
     */
    @GameTest(template = TEMPLATE, batch = BATCH_NOVICE)
    public static void aSecondPressBeforeTheStrikeIsRefusedOnCooldownElseLandsOnce(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 2, 5, 3, 6);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 30f);
        BenderState state = water(caster, MasteryTier.NOVICE, "stream_the_water");
        String id = WaterAbilityIds.id("stream_the_water");
        h.assertTrue(cast(caster, state, "stream_the_water", 0f), "the first press is accepted");
        float afterFirst = state.chi().get();
        h.assertFalse(cast(caster, state, "stream_the_water", 0f), "a second press on the cooldown is refused");
        h.assertTrue(state.chi().get() == afterFirst, "a refused press costs nothing");
        state.cooldowns().set(id, 0); // the cooldown elapsed before the beat
        h.assertTrue(cast(caster, state, "stream_the_water", 0f), "a press after the cooldown is accepted");
        h.runAfterDelay(strike("stream_the_water"), () -> {
            List<WaterMassConstruct> masses = inTest(h, WaterMassConstruct.class);
            h.assertTrue(masses.size() == 1 && masses.get(0).volume() == 2,
                    "both paid presses land exactly once into one held mass of two");
            h.assertTrue(poolWater(h) == 2, "exactly two sources were drawn, left " + poolWater(h));
            h.succeed();
        });
    }

    /** The draw looks for its source on the strike beat: a block removed in the meantime is not drawn. */
    @GameTest(template = TEMPLATE, batch = BATCH_NOVICE)
    public static void theDrawRechecksTheSourceAtTheStrike(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 2, 5, 2, 5);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 30f);
        BenderState state = water(caster, MasteryTier.NOVICE, "stream_the_water");
        h.assertTrue(cast(caster, state, "stream_the_water", 0f), "the cast is accepted with a source in reach");
        h.setBlock(new BlockPos(2, 1, 5), Blocks.STONE); // the source is gone before the beat
        h.runAfterDelay(strike("stream_the_water"), () -> {
            for (WaterMassConstruct m : inTest(h, WaterMassConstruct.class)) {
                h.assertTrue(m.origins().isEmpty(), "no origin may be recorded for a block that no longer exists");
            }
            h.assertTrue(h.getBlockState(new BlockPos(2, 1, 5)).is(Blocks.STONE), "the replaced block is untouched");
            h.succeed();
        });
    }
}
