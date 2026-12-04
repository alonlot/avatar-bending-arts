package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.WaterCrescentRules;
import com.avatarbending.core.water.WaterSnareRules;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import com.avatarbending.entity.water.WaterSnareConstruct;
import com.avatarbending.entity.water.WaterWardConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/**
 * The two Water Rings variants added from the show comparison, every cast through {@code AbilityCaster.tryCast}:
 * <ul>
 *   <li>round-1 item 03, the crescent water blade: a tap with rings up throws one as a thin crescent that travels
 *       (not on the cast tick), hurts what it passes, cuts soft blocks within its budget and stops at stone;</li>
 *   <li>round-2 item 01, Pakku's snare: a hold aimed at a creature within 12 blocks raises the ring round the TARGET,
 *       holds it inside the ring and, on the next tap, tightens and knocks it down; a hold with nothing aimed keeps
 *       the old rings.</li>
 * </ul>
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class CrescentAndSnareGameTests {
    public static final String BATCH = "water_crescent_snare";

    private CrescentAndSnareGameTests() {}

    @AfterBatch(batch = BATCH)
    public static void afterBatch(ServerLevel level) {
        level.setDayTime(ordinaryDayTime());
        level.setRainLevel(0f);
        level.setThunderLevel(0f);
    }

    private static int strike() { return WhipAndShieldGameTests.strike("water_rings"); }

    /** Stone floor and lid (natural terrain sits above) and a stone back wall at z = 11 that stops a blade for good. */
    private static void arena(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        for (int x = 0; x < WIDTH; x++) for (int z = 0; z < DEPTH; z++) h.setBlock(x, 6, z, Blocks.STONE);
        for (int x = 0; x < WIDTH; x++) for (int y = 1; y <= 5; y++) h.setBlock(x, y, DEPTH - 1, Blocks.STONE);
    }

    // ---------------------------------------------------------------- the crescent

    /** The blade is a projectile with a speed in the fight-feel band: it is not on its target on the cast tick. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void theCrescentTravelsAndHurtsATargetItReaches(GameTestHelper h) {
        arena(h);
        pool(h, 8, 1, 9, 2); // the rings need water nearby to be raised
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_rings");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 9));
        float before = zombie.getHealth();
        WaterProjectileConstruct[] blade = new WaterProjectileConstruct[1];
        double[] z0 = new double[1];
        h.assertTrue(cast(caster, state, "water_rings", 0f), "a tap raises a ring");
        h.startSequence().thenExecuteAfter(strike() + 1, () -> {
            h.assertTrue(WaterConstructs.ownedBy(caster, WaterWardConstruct.class).size() == 1, "setup: the ring is up");
            state.cooldowns().clear();
            h.assertTrue(cast(caster, state, "water_rings", 0f), "a tap throws it");
        }).thenWaitUntil(() -> {
            List<WaterProjectileConstruct> shots = inTest(h, WaterProjectileConstruct.class);
            h.assertTrue(!shots.isEmpty(), "the blade has left");
            blade[0] = shots.get(0);
        }).thenExecute(() -> {
            h.assertTrue(blade[0].kind() == WaterProjectileConstruct.Kind.CRESCENT, "a crescent, got " + blade[0].kind());
            h.assertTrue(blade[0].isOwnedBy(caster), "owned by the bender");
            double speed = blade[0].velocity().length();
            h.assertTrue(speed >= 1.5 && speed <= 3.0, "1.5 to 3 blocks a tick, got " + speed);
            h.assertTrue(zombie.getHealth() == before, "not hit-scan: the target is untouched on the throw tick");
            z0[0] = blade[0].getZ();
        }).thenExecuteAfter(1, () -> {
            double moved = blade[0].getZ() - z0[0];
            h.assertTrue(moved >= 1.4 && moved <= 3.1, "it travelled about 2 blocks in a tick, moved " + moved);
        }).thenWaitUntil(() -> h.assertTrue(zombie.getHealth() < before, "the blade must cut the creature it reaches"))
                .thenExecute(() -> {
                    blade[0].discard();
                }).thenSucceed();
    }

    /** A creature behind stone is never reached; leaves in the way are cut, the stone behind them stands. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void theCrescentCutsLeavesAndStopsAtStone(GameTestHelper h) {
        arena(h);
        // a thin leaf curtain across the line at z = 5 and a stone wall at z = 8 with a creature behind it
        for (int x = 0; x <= 4; x++) for (int y = 1; y <= 3; y++) h.setBlock(x, y, 5, leaf());
        for (int x = 0; x < WIDTH; x++) for (int y = 1; y <= 5; y++) h.setBlock(x, y, 8, Blocks.STONE);
        Zombie behind = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 10));
        float before = behind.getHealth();
        pool(h, 8, 1, 9, 2);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_rings");
        int leavesBefore = countBlocks(h, Blocks.OAK_LEAVES, new BlockPos(0, 1, 5), new BlockPos(4, 3, 5));
        h.assertTrue(leavesBefore == 15, "setup: 15 leaves, got " + leavesBefore);
        WaterProjectileConstruct[] blade = new WaterProjectileConstruct[1];
        h.assertTrue(cast(caster, state, "water_rings", 0f), "a tap raises a ring");
        h.startSequence().thenExecuteAfter(strike() + 1, () -> {
            h.assertTrue(WaterConstructs.ownedBy(caster, WaterWardConstruct.class).size() == 1, "setup: the ring is up");
            state.cooldowns().clear();
            h.assertTrue(cast(caster, state, "water_rings", 0f), "a tap throws it");
        }).thenWaitUntil(() -> {
            List<WaterProjectileConstruct> shots = inTest(h, WaterProjectileConstruct.class);
            h.assertTrue(!shots.isEmpty(), "the blade has left");
            blade[0] = shots.get(0);
        }).thenWaitUntil(() -> h.assertTrue(blade[0].isRemoved(), "the blade ends against the wall"))
                .thenExecute(() -> {
                    int left = countBlocks(h, Blocks.OAK_LEAVES, new BlockPos(0, 1, 5), new BlockPos(4, 3, 5));
                    int cut = leavesBefore - left;
                    h.assertTrue(cut >= 3, "the leaves in the blade's path are cut, only " + cut);
                    h.assertTrue(cut <= WaterCrescentRules.EDIT_BUDGET, "within the edit budget, cut " + cut);
                    h.assertTrue(blade[0].blocksCut() == cut, "the blade counted what it cut: " + blade[0].blocksCut() + " vs " + cut);
                    h.assertTrue(h.getBlockState(new BlockPos(2, 1, 8)).is(Blocks.STONE)
                            && h.getBlockState(new BlockPos(2, 2, 8)).is(Blocks.STONE), "stone is not cut");
                    h.assertTrue(behind.getHealth() == before, "the creature behind the stone is untouched");
                }).thenSucceed();
    }

    /** More soft blocks than the budget allows: it cuts at most the budget, then stops against what is left. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void theCrescentCutsNoMoreThanItsBudgetAndStopsAgainstTheRest(GameTestHelper h) {
        arena(h);
        pool(h, 8, 1, 9, 2);
        // a dense leaf mass 5 wide, 4 high and 5 deep (100 leaves), then a stone wall
        for (int x = 0; x <= 4; x++) for (int y = 1; y <= 4; y++) for (int z = 4; z <= 8; z++) h.setBlock(x, y, z, leaf());
        for (int x = 0; x < WIDTH; x++) for (int y = 1; y <= 5; y++) h.setBlock(x, y, 9, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_rings");
        int before = countBlocks(h, Blocks.OAK_LEAVES, new BlockPos(0, 1, 4), new BlockPos(4, 4, 8));
        h.assertTrue(before == 100, "setup: 100 leaves, got " + before);
        WaterProjectileConstruct[] blade = new WaterProjectileConstruct[1];
        h.assertTrue(cast(caster, state, "water_rings", 0f), "a tap raises a ring");
        h.startSequence().thenExecuteAfter(strike() + 1, () -> {
            h.assertTrue(WaterConstructs.ownedBy(caster, WaterWardConstruct.class).size() == 1, "setup: the ring is up");
            state.cooldowns().clear();
            h.assertTrue(cast(caster, state, "water_rings", 0f), "a tap throws it");
        }).thenWaitUntil(() -> {
            List<WaterProjectileConstruct> shots = inTest(h, WaterProjectileConstruct.class);
            h.assertTrue(!shots.isEmpty(), "the blade has left");
            blade[0] = shots.get(0);
        }).thenWaitUntil(() -> h.assertTrue(blade[0].isRemoved(), "the blade stops"))
                .thenExecute(() -> {
                    int cut = before - countBlocks(h, Blocks.OAK_LEAVES, new BlockPos(0, 1, 4), new BlockPos(4, 4, 8));
                    h.assertTrue(cut >= 1 && cut <= WaterCrescentRules.EDIT_BUDGET, "cut within the budget of "
                            + WaterCrescentRules.EDIT_BUDGET + ", cut " + cut);
                    double endZ = blade[0].getZ() - h.absoluteVec(Vec3.ZERO).z;
                    h.assertTrue(endZ < 8.9, "it did not tunnel through the mass, ended at z=" + endZ);
                }).thenSucceed();
    }

    private static net.minecraft.world.level.block.state.BlockState leaf() {
        return Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    // ---------------------------------------------------------------- the snare

    /** A hold aimed at a creature within 12 blocks rings the TARGET (not the bender), holds it, then knocks it down. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void aHoldRingsTheAimedTargetHoldsItAndKnocksItDown(GameTestHelper h) {
        arena(h);
        pool(h, 8, 1, 9, 2); // the rings need water nearby to be raised
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_rings");
        Zombie target = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 8));
        float before = target.getHealth();
        WaterSnareConstruct[] ring = new WaterSnareConstruct[1];
        h.assertTrue(cast(caster, state, "water_rings", 1f), "the hold is accepted");
        h.startSequence().thenExecuteAfter(strike() + WaterSnareRules.GROW_TICKS, () -> {
            List<WaterSnareConstruct> rings = WaterConstructs.ownedBy(caster, WaterSnareConstruct.class);
            h.assertTrue(rings.size() == 1, "one snare ring, got " + rings.size());
            ring[0] = rings.get(0);
            h.assertTrue(WaterConstructs.ownedBy(caster, WaterWardConstruct.class).isEmpty(), "no ring round the bender");
            h.assertTrue(ring[0].target() == target, "it is round the aimed creature");
            Vec3 c = ring[0].position();
            h.assertTrue(Math.hypot(c.x - target.getX(), c.z - target.getZ()) < 0.5, "centred on the target, not the caster");
            h.assertTrue(c.distanceTo(caster.position()) > 4, "far from the caster");
            double r = ring[0].radiusNow(0f);
            h.assertTrue(r >= 2.5 && r <= 3.0, "radius 2.5 to 3, got " + r);
            h.assertFalse(ring[0].isClosing(), "holding");
            // it holds: slowed, and cannot leave the ring
            h.assertTrue(target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)
                    && target.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier() >= WaterSnareRules.HOLD_SLOWNESS,
                    "Slowness IV while held");
            target.setPos(target.getX() + 6, target.getY(), target.getZ()); // shoved well outside the ring
        }).thenExecuteAfter(2, () -> {
            double d = Math.hypot(target.getX() - ring[0].getX(), target.getZ() - ring[0].getZ());
            h.assertTrue(d <= WaterSnareRules.RADIUS - WaterSnareRules.CONFINE_MARGIN + 0.05,
                    "the ring holds it in, it stands " + d + " from the centre");
            h.assertTrue(target.getHealth() == before, "no damage while it holds");
            state.cooldowns().clear();
            h.assertTrue(cast(caster, state, "water_rings", 0f), "a tap lets it close");
        }).thenExecuteAfter(strike() + 1, () -> {
            h.assertTrue(ring[0].isClosing() || ring[0].isRemoved(), "the ring tightens on the tap");
        }).thenWaitUntil(() -> h.assertTrue(ring[0].isRemoved(), "the ring finishes closing"))
                .thenExecute(() -> {
                    h.assertTrue(ring[0].hasKnockedDown(), "it knocked the target down");
                    h.assertTrue(target.getHealth() < before, "and hurt it");
                    h.assertTrue(target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "slowed after the knockdown");
                    h.assertTrue(target.getDeltaMovement().z > 0.1 || target.getZ() > h.absoluteVec(new Vec3(0, 0, 8.6)).z,
                            "shoved away from the bender, dz=" + target.getDeltaMovement().z);
                }).thenSucceed();
    }

    /** With nothing aimed at, a hold raises the three rings round the bender exactly as before. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void aHoldWithNoTargetKeepsTheOldRings(GameTestHelper h) {
        arena(h);
        pool(h, 8, 1, 9, 2); // the rings need water nearby to be raised
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_rings");
        h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(12, 1, 8)); // off to the side, not aimed at
        h.assertTrue(cast(caster, state, "water_rings", 1f), "the hold is accepted");
        h.startSequence().thenExecuteAfter(strike() + 1, () -> {
            h.assertTrue(WaterConstructs.ownedBy(caster, WaterSnareConstruct.class).isEmpty(), "no snare without a target");
            List<WaterWardConstruct> rings = WaterConstructs.ownedBy(caster, WaterWardConstruct.class);
            h.assertTrue(rings.size() == 1 && rings.get(0).rings() == 3 && rings.get(0).kind() == WaterWardConstruct.Kind.RINGS,
                    "the three rings orbit the bender");
            rings.get(0).discard();
        }).thenSucceed();
    }

    /** A creature farther than 12 blocks on the aim line is not snared: the rings stay round the bender. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void aTargetBeyondTwelveBlocksIsNotSnared(GameTestHelper h) {
        arena(h);
        // aim diagonally across the plot: 13.4 blocks to the creature
        pool(h, 2, 6, 3, 7);
        ServerPlayer caster = caster(h, 0, 1, 0, -45f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_rings");
        h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(10, 1, 10));
        h.assertTrue(cast(caster, state, "water_rings", 1f), "the hold is accepted");
        h.startSequence().thenExecuteAfter(strike() + 1, () -> {
            h.assertTrue(WaterConstructs.ownedBy(caster, WaterSnareConstruct.class).isEmpty(), "out of range: no snare");
            List<WaterWardConstruct> rings = WaterConstructs.ownedBy(caster, WaterWardConstruct.class);
            h.assertTrue(rings.size() == 1 && rings.get(0).rings() == 3, "the rings round the bender instead");
            rings.get(0).discard();
        }).thenSucceed();
    }

    /** With nobody tapping, the ring closes by itself when the hold runs out. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 260)
    public static void theSnareClosesByItselfAfterAboutFiveSeconds(GameTestHelper h) {
        arena(h);
        pool(h, 8, 1, 9, 2); // the rings need water nearby to be raised
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_rings");
        Zombie target = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 7));
        float before = target.getHealth();
        WaterSnareConstruct[] ring = new WaterSnareConstruct[1];
        h.assertTrue(cast(caster, state, "water_rings", 1f), "the hold is accepted");
        h.startSequence().thenExecuteAfter(strike() + 2, () -> {
            ring[0] = WaterConstructs.ownedBy(caster, WaterSnareConstruct.class).get(0);
            h.assertFalse(ring[0].isClosing(), "holding");
        }).thenExecuteAfter(WaterSnareRules.HOLD_TICKS / 2, () -> h.assertFalse(ring[0].isClosing(), "still holding half way"))
                .thenWaitUntil(() -> h.assertTrue(ring[0].isClosing() || ring[0].isRemoved(), "it closes on its own"))
                .thenWaitUntil(() -> h.assertTrue(ring[0].isRemoved(), "and is gone"))
                .thenExecute(() -> h.assertTrue(target.getHealth() < before && ring[0].hasKnockedDown(), "knocking the target down"))
                .thenSucceed();
    }
}
