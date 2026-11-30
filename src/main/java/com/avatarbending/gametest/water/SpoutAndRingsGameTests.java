package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.ability.water.WaterSpout;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.SpoutMath;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.SuspendedRainConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import com.avatarbending.entity.water.WaterSpoutConstruct;
import com.avatarbending.entity.water.WaterWardConstruct;
import com.avatarbending.gametest.AbilityGameTestSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/**
 * #11 Water Spout and #12 Water Rings (Plan D Task 13), every cast through
 * {@code AbilityCaster.tryCast}: the spout's water-capped height and its lift (mobile, fall cleared),
 * the drill (budgeted breaks, never a block entity, no drops), the maelstrom (pulls bodies in), the
 * rings (turn an arrow, feed the bullet, a tap fires one), razor rings (cut), suspending rain (D7:
 * halts a projectile in mid-air; refused without rain) and the refusals (too little water, no open
 * water, nothing to bore, no rain). Every effect lands on its clip's strike beat. Own batches with
 * their own restore (R-INT-6).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class SpoutAndRingsGameTests {
    public static final String BATCH_SPOUT_RINGS = "water_spout_rings";
    public static final String BATCH_SPOUT_RINGS_RAIN = "water_spout_rings_rain";

    private SpoutAndRingsGameTests() {}

    @AfterBatch(batch = BATCH_SPOUT_RINGS)
    public static void afterBatch(ServerLevel level) { restore(level); }

    @AfterBatch(batch = BATCH_SPOUT_RINGS_RAIN)
    public static void afterRainBatch(ServerLevel level) { restore(level); }

    private static void restore(ServerLevel level) {
        level.setDayTime(ordinaryDayTime());
        level.setWeatherParameters(6000, 0, false, false);
        level.setRainLevel(0f);
        level.setThunderLevel(0f);
    }

    /** Ticks after a cast by which its strike has landed. */
    private static int strike(String name) { return WhipAndShieldGameTests.strike(name); }

    /** A stone lid over the whole plot: natural terrain sits above it and nothing may fall in. */
    private static void lid(GameTestHelper h) {
        for (int x = 0; x < WIDTH; x++) for (int z = 0; z < DEPTH; z++) h.setBlock(x, 6, z, Blocks.STONE);
    }

    private static void arena(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        lid(h);
    }

    // ------------------------------------------------------------------ #11 Water Spout

    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void spoutHeightIsCappedByNearbyWater(GameTestHelper h) {
        arena(h);
        pool(h, 1, 3, 3, 4);        // 6 sources beside the small lane
        pool(h, 9, 3, 13, 5);       // 15 sources beside the big lane
        ServerPlayer small = caster(h, 2, 1, 1, 0f, 0f);
        ServerPlayer big = caster(h, 11, 1, 1, 0f, 0f);
        BenderState s1 = water(small, MasteryTier.ADEPT, "water_spout");
        BenderState s2 = water(big, MasteryTier.ADEPT, "water_spout");
        int waterSmall = WaterSpout.availableWater(small);
        int waterBig = WaterSpout.availableWater(big);
        h.assertTrue(waterSmall == 6 && waterBig == 15, "setup: counted " + waterSmall + " and " + waterBig + " source blocks");
        h.assertTrue(cast(small, s1, "water_spout", 1f), "small lane spout accepted");
        h.assertTrue(cast(big, s2, "water_spout", 1f), "big lane spout accepted");
        h.startSequence().thenExecuteAfter(strike("water_spout") + 1, () -> {
            WaterSpoutConstruct a = WaterConstructs.ownedBy(small, WaterSpoutConstruct.class).get(0);
            WaterSpoutConstruct b = WaterConstructs.ownedBy(big, WaterSpoutConstruct.class).get(0);
            h.assertTrue(a.maxHeight() == SpoutMath.height(waterSmall, 1f), "small spout height = SpoutMath(" + waterSmall + ")");
            h.assertTrue(b.maxHeight() == SpoutMath.height(waterBig, 1f), "big spout height = SpoutMath(" + waterBig + ")");
            h.assertTrue(a.maxHeight() < b.maxHeight(), "less water, lower spout: " + a.maxHeight() + " vs " + b.maxHeight());
            a.discard();
            b.discard();
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void spoutLiftsHoldsAndFollowsTheBender(GameTestHelper h) {
        arena(h);
        pool(h, 1, 3, 5, 5);        // 15 sources: a five-block spout
        ServerPlayer caster = caster(h, 3, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_spout");
        h.assertTrue(WaterSpout.availableWater(caster) == 15, "setup: the whole pool is in the count");
        h.assertTrue(cast(caster, state, "water_spout", 1f), "the spout must be accepted");
        WaterSpoutConstruct[] spout = new WaterSpoutConstruct[1];
        double[] base = new double[1];
        h.startSequence().thenExecuteAfter(strike("water_spout") + 2, () -> {
            spout[0] = WaterConstructs.ownedBy(caster, WaterSpoutConstruct.class).get(0);
            base[0] = spout[0].getY();
            h.assertTrue(spout[0].kind() == WaterSpoutConstruct.Kind.SPOUT && spout[0].maxHeight() >= 3, "a spout");
            h.assertTrue(caster.getDeltaMovement().y >= SpoutMath.MIN_REQUEST * 0.1,
                    "the pillar lifts the bender, vy=" + caster.getDeltaMovement().y);
            // Raised to the top: the pillar holds them there and clears the fall.
            caster.setPos(caster.getX(), base[0] + spout[0].maxHeight(), caster.getZ());
            caster.fallDistance = 9f;
        }).thenExecuteAfter(2, () -> {
            h.assertTrue(Math.abs(caster.getDeltaMovement().y) < 1e-6, "at the top the bender hangs, vy=" + caster.getDeltaMovement().y);
            h.assertTrue(caster.fallDistance == 0f, "raised on water: no fall damage stored");
            h.assertTrue(spout[0].columnHeight() > spout[0].maxHeight() - 0.5f, "the pillar reaches the bender's feet");
            // Mobile while raised: walk sideways, the pillar follows.
            caster.setPos(caster.getX() + 2, caster.getY(), caster.getZ() + 1);
        }).thenExecuteAfter(2, () -> {
            h.assertTrue(Math.abs(spout[0].getX() - caster.getX()) < 0.01 && Math.abs(spout[0].getZ() - caster.getZ()) < 0.01,
                    "the spout follows the bender across the floor");
            spout[0].discard();
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void tooLittleWaterRefusesTheSpout(GameTestHelper h) {
        arena(h);
        pool(h, 4, 1, 5, 1);        // two sources: not enough to lift a block
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_spout");
        float chi = state.chi().get();
        h.assertTrue(WaterSpout.availableWater(caster) == 2, "setup: two source blocks, counted " + WaterSpout.availableWater(caster));
        h.assertFalse(cast(caster, state, "water_spout", 1f), "two sources cannot lift a spout");
        h.assertTrue(state.chi().get() == chi, "a refusal spends nothing");
        h.assertTrue(WaterConstructs.ownedBy(caster, WaterSpoutConstruct.class).isEmpty(), "no spout stands");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void waterDrillBoresThroughTheWall(GameTestHelper h) {
        arena(h);
        pool(h, 8, 1, 9, 2);
        for (int x = 1; x <= 3; x++) for (int y = 1; y <= 3; y++) for (int z = 5; z <= 6; z++) h.setBlock(x, y, z, Blocks.STONE);
        h.setBlock(2, 2, 7, Blocks.CHEST); // a block entity behind the wall: the drill never touches it
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_spout");
        h.assertTrue(cast(caster, state, "water_spout_drill", 0f), "R must be accepted");
        h.startSequence().thenExecuteAfter(strike("water_spout_drill") + 1, () -> {
            h.assertTrue(h.getBlockState(new BlockPos(2, 2, 5)).isAir(), "the drill bores the struck block");
            h.assertTrue(h.getBlockState(new BlockPos(2, 2, 6)).isAir(), "and the one behind it");
            h.assertTrue(h.getBlockState(new BlockPos(2, 1, 5)).is(Blocks.STONE), "a single-row bore, nothing else");
            h.assertTrue(h.getBlockState(new BlockPos(1, 2, 5)).is(Blocks.STONE), "a single-row bore, not a crater");
            h.assertTrue(h.getBlockState(new BlockPos(2, 2, 7)).is(Blocks.CHEST), "never a block entity");
            h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, testBox(h)).isEmpty(), "no drops");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void drillRefusedWithNothingToBore(GameTestHelper h) {
        ordinaryDay(h);
        // Open sky (the plot is under terrain): a stone pad with one walled water source beside the bender,
        // and nothing at all in the line of sight.
        int y = AbilityGameTestSupport.relYAboveSurface(h, 4, 2, 6);
        for (int x = 0; x <= 6; x++) for (int z = 0; z <= 4; z++) h.setBlock(x, y - 1, z, Blocks.STONE);
        h.setBlock(4, y, 2, Blocks.WATER);
        h.setBlock(3, y, 2, Blocks.STONE);
        h.setBlock(5, y, 2, Blocks.STONE);
        h.setBlock(4, y, 1, Blocks.STONE);
        h.setBlock(4, y, 3, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, y, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_spout");
        float chi = state.chi().get();
        h.assertTrue(com.avatarbending.primitive.Targeting.lookBlock(caster, WaterSpout.DRILL_RANGE).getType()
                == net.minecraft.world.phys.HitResult.Type.MISS, "setup: nothing within the drill's reach");
        h.assertFalse(cast(caster, state, "water_spout_drill", 0f), "no block in reach: nothing to bore");
        h.assertTrue(state.chi().get() == chi, "a refusal spends nothing");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void maelstromDragsBodiesToItsCentre(GameTestHelper h) {
        arena(h);
        pool(h, 1, 4, 7, 10);
        ServerPlayer caster = caster(h, 4, 1, 1, 0f, 30f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_spout");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 1, 9));
        h.assertTrue(cast(caster, state, "water_spout_maelstrom", 0f), "shift on open water must be accepted");
        WaterSpoutConstruct[] maelstrom = new WaterSpoutConstruct[1];
        h.startSequence().thenExecuteAfter(strike("water_spout_maelstrom") + 1, () -> {
            maelstrom[0] = WaterConstructs.ownedBy(caster, WaterSpoutConstruct.class).get(0);
            h.assertTrue(maelstrom[0].kind() == WaterSpoutConstruct.Kind.MAELSTROM, "a maelstrom");
        }).thenWaitUntil(() -> {
            Vec3 toCentre = maelstrom[0].position().subtract(zombie.position());
            h.assertTrue(zombie.getDeltaMovement().dot(toCentre) > 0, "the zombie must be pulled toward the centre");
        }).thenExecute(() -> maelstrom[0].discard()).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void maelstromNeedsOpenWater(GameTestHelper h) {
        arena(h);
        pool(h, 6, 3, 7, 4);        // four sources: a puddle, not a sea
        ServerPlayer caster = caster(h, 4, 1, 1, 0f, 30f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_spout");
        float chi = state.chi().get();
        h.assertFalse(cast(caster, state, "water_spout_maelstrom", 0f), "a puddle has no maelstrom in it");
        h.assertTrue(state.chi().get() == chi, "a refusal spends nothing");
        h.succeed();
    }

    // ------------------------------------------------------------------ #12 Water Rings

    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void ringsTurnAnArrowAndFeedTheBullet(GameTestHelper h) {
        arena(h);
        pool(h, 8, 1, 9, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_rings", "water_bullet");
        h.assertTrue(cast(caster, state, "water_rings", 1f), "held rings accepted");
        WaterWardConstruct[] rings = new WaterWardConstruct[1];
        Arrow[] arrow = new Arrow[1];
        int poolBefore = countBlocks(h, Blocks.WATER, new BlockPos(8, 1, 1), new BlockPos(9, 1, 2));
        h.startSequence().thenExecuteAfter(strike("water_rings") + 1, () -> {
            rings[0] = WaterConstructs.ownedBy(caster, WaterWardConstruct.class).get(0);
            h.assertTrue(rings[0].kind() == WaterWardConstruct.Kind.RINGS && rings[0].rings() == 3, "hold L: three rings");
            h.assertTrue(cast(caster, state, "water_bullet", 0f), "the bullet fires from a ring");
            h.assertTrue(rings[0].rings() == 2, "one ring spent as the bullet");
            h.assertTrue(countBlocks(h, Blocks.WATER, new BlockPos(8, 1, 1), new BlockPos(9, 1, 2)) == poolBefore,
                    "no source block drawn: the ring was the water");
            arrow[0] = WhipAndShieldGameTests.arrow(h, 2.5, 2.0, 9.5, new Vec3(0, 0, -1.2));
        }).thenWaitUntil(() -> {
            h.assertTrue(rings[0].deflectedCount() == 1 && arrow[0].getDeltaMovement().z > 0, "the rings turn the arrow");
            h.assertTrue(WaterCast.pushPullOpen(caster), "and open the push-and-pull window");
        }).thenExecute(() -> rings[0].discard()).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void ringCountFollowsTheHold(GameTestHelper h) {
        arena(h);
        pool(h, 8, 1, 9, 2);
        ServerPlayer tap = caster(h, 2, 1, 2, 0f, 0f);
        ServerPlayer hold = caster(h, 12, 1, 2, 0f, 0f);
        BenderState a = water(tap, MasteryTier.ADEPT, "water_rings");
        BenderState b = water(hold, MasteryTier.ADEPT, "water_rings");
        h.assertTrue(cast(tap, a, "water_rings", 0f), "a tap is accepted");
        h.assertTrue(cast(hold, b, "water_rings", 1f), "a hold is accepted");
        h.startSequence().thenExecuteAfter(strike("water_rings") + 1, () -> {
            WaterWardConstruct one = WaterConstructs.ownedBy(tap, WaterWardConstruct.class).get(0);
            WaterWardConstruct three = WaterConstructs.ownedBy(hold, WaterWardConstruct.class).get(0);
            h.assertTrue(one.rings() == 1, "tap L: one ring, got " + one.rings());
            h.assertTrue(three.rings() == 3, "hold L: three rings, got " + three.rings());
            one.discard();
            three.discard();
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void aTapWithRingsUpFiresOneAsAProjectile(GameTestHelper h) {
        arena(h);
        pool(h, 8, 1, 9, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_rings");
        h.assertTrue(cast(caster, state, "water_rings", 1f), "three rings up");
        WaterWardConstruct[] rings = new WaterWardConstruct[1];
        int poolBefore = countBlocks(h, Blocks.WATER, new BlockPos(8, 1, 1), new BlockPos(9, 1, 2));
        h.startSequence().thenExecuteAfter(strike("water_rings") + 1, () -> {
            rings[0] = WaterConstructs.ownedBy(caster, WaterWardConstruct.class).get(0);
            h.assertTrue(rings[0].rings() == 3, "setup: three rings");
        }).thenExecuteAfter(2, () -> {
                    state.cooldowns().clear(); // a detached test player is never ticked: its cooldowns do not run down
                    h.assertTrue(cast(caster, state, "water_rings", 0f), "L again fires a ring");
                })
                .thenExecuteAfter(strike("water_rings") + 1, () -> {
                    h.assertTrue(rings[0].rings() == 2, "one ring left the orbit, " + rings[0].rings() + " remain");
                    java.util.List<WaterProjectileConstruct> shots = inTest(h, WaterProjectileConstruct.class);
                    h.assertTrue(shots.size() == 1 && shots.get(0).isOwnedBy(caster), "and flies as a water projectile");
                    h.assertTrue(shots.get(0).velocity().z > 0, "along the bender's aim");
                    h.assertTrue(shots.get(0).abilityId().getPath().equals("water_rings"), "credited to Water Rings");
                    h.assertTrue(countBlocks(h, Blocks.WATER, new BlockPos(8, 1, 1), new BlockPos(9, 1, 2)) == poolBefore,
                            "no source block drawn");
                    rings[0].discard();
                    shots.get(0).discard();
                }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void razorRingsCut(GameTestHelper h) {
        arena(h);
        pool(h, 8, 1, 9, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_rings");
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 4));
        float before = zombie.getHealth();
        h.assertTrue(cast(caster, state, "water_rings_razor", 0f), "R must be accepted");
        h.startSequence().thenExecuteAfter(strike("water_rings_razor") + 1, () -> {
            WaterWardConstruct rings = WaterConstructs.ownedBy(caster, WaterWardConstruct.class).get(0);
            h.assertTrue(rings.isRazor(), "razor rings");
            h.assertTrue(rings.isSetting() || rings.phase() == WaterPhase.ICE, "sharpened to ice");
        }).thenWaitUntil(() -> h.assertTrue(zombie.getHealth() < before, "razor rings must cut a body inside their reach"))
                .thenExecute(() -> WaterConstructs.ownedBy(caster, WaterWardConstruct.class).forEach(WaterWardConstruct::discard))
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void razorSharpensTheRingsAlreadyUp(GameTestHelper h) {
        arena(h);
        pool(h, 8, 1, 9, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_rings");
        h.assertTrue(cast(caster, state, "water_rings", 1f), "three rings up");
        WaterWardConstruct[] rings = new WaterWardConstruct[1];
        h.startSequence().thenExecuteAfter(strike("water_rings") + 1, () -> {
            rings[0] = WaterConstructs.ownedBy(caster, WaterWardConstruct.class).get(0);
            h.assertFalse(rings[0].isRazor(), "setup: plain rings");
        }).thenExecuteAfter(2, () -> h.assertTrue(cast(caster, state, "water_rings_razor", 0f), "R sharpens them"))
                .thenExecuteAfter(strike("water_rings_razor") + 1, () -> {
                    h.assertTrue(WaterConstructs.ownedBy(caster, WaterWardConstruct.class).size() == 1, "the same rings, not new ones");
                    h.assertTrue(rings[0].isRazor() && rings[0].rings() == 3, "still three rings, now razor");
                    rings[0].discard();
                }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS_RAIN)
    public static void suspendingRainStopsAnArrowInMidAir(GameTestHelper h) {
        rainyDay(h);
        ServerLevel level = h.getLevel();
        int relY = AbilityGameTestSupport.relYAboveSurface(h, 2, 2, 3);
        BlockPos sky = h.absolutePos(new BlockPos(2, relY, 2));
        String original = level.getBiome(sky).unwrapKey().map(k -> k.location().toString()).orElse("minecraft:plains");
        fillBiome(h, sky, "minecraft:plains");
        ServerPlayer caster = caster(h, 2, relY, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_rings");
        h.assertTrue(cast(caster, state, "water_rings_suspend_rain", 0f), "in rain, shift must be accepted");
        SuspendedRainConstruct[] field = new SuspendedRainConstruct[1];
        Arrow[] arrow = new Arrow[1];
        h.startSequence().thenExecuteAfter(strike("water_rings_suspend_rain") + 1, () -> {
            field[0] = WaterConstructs.ownedBy(caster, SuspendedRainConstruct.class).get(0);
            arrow[0] = WhipAndShieldGameTests.arrow(h, 2.5, relY + 0.6, 8.5, new Vec3(0, 0, -1.2));
            arrow[0].setNoGravity(false); // the field itself must hold it up
        }).thenExecuteAfter(6, () -> {
            try {
                h.assertTrue(field[0].haltedCount() >= 1, "D7: the field must catch the arrow");
                h.assertTrue(arrow[0].getDeltaMovement().length() < 0.01, "the arrow must hang still, v=" + arrow[0].getDeltaMovement());
                h.assertTrue(arrow[0].isNoGravity(), "weightless while it hangs");
                h.assertTrue(arrow[0].getZ() > h.absoluteVec(new Vec3(0, 0, 2.5)).z + 1, "and hang where it was caught, not at the bender");
                // The field ends: the arrow falls again.
                field[0].discard();
                h.assertFalse(arrow[0].isNoGravity(), "when the rain lets go the arrow falls as it did");
                arrow[0].discard();
            } finally {
                fillBiome(h, sky, original);
            }
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void suspendingRainNeedsRain(GameTestHelper h) {
        arena(h);
        pool(h, 8, 1, 9, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_rings");
        float chi = state.chi().get();
        h.assertFalse(cast(caster, state, "water_rings_suspend_rain", 0f), "no rain: nothing to suspend");
        h.assertTrue(state.chi().get() == chi, "a refusal spends nothing");
        h.succeed();
    }

    private static void fillBiome(GameTestHelper h, BlockPos pos, String biomeId) {
        MinecraftServer server = h.getLevel().getServer();
        int ok = server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withSuppressedOutput().withPermission(4),
                "fillbiome " + (pos.getX() - 4) + " " + (pos.getY() - 4) + " " + (pos.getZ() - 4) + " "
                        + (pos.getX() + 4) + " " + (pos.getY() + 4) + " " + (pos.getZ() + 4) + " " + biomeId);
        h.assertTrue(ok > 0, "setup: /fillbiome " + biomeId + " must succeed");
    }
}
