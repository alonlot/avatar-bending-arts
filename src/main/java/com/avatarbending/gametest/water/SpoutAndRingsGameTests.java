package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.ability.water.WaterRings;
import com.avatarbending.ability.water.WaterSpout;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.GliderController;
import com.avatarbending.core.water.SpoutMath;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.SuspendedRainConstruct;
import com.avatarbending.entity.water.WaterConstructs;
import com.avatarbending.entity.water.WaterProjectileConstruct;
import com.avatarbending.entity.water.WaterSpoutConstruct;
import com.avatarbending.entity.water.WaterWardConstruct;
import com.avatarbending.gametest.AbilityGameTestSupport;
import com.avatarbending.gametest.earth.EarthTestSupport;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.registry.WaterEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.scores.PlayerTeam;
import java.util.List;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.BlockEvent;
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
            // (just under the cap: the plot's stone lid sits exactly at base + 5)
            caster.setPos(caster.getX(), base[0] + spout[0].maxHeight() - 0.15, caster.getZ());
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
        // Open sky (the plot is under terrain): a stone pad, the caster looking up and ahead, and the
        // whole look line (every cell within a block of it, out to the drill's reach) cleared to air.
        int y = AbilityGameTestSupport.relYAboveSurface(h, 4, 2, 6);
        for (int x = 0; x <= 6; x++) for (int z = 0; z <= 4; z++) h.setBlock(x, y - 1, z, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, y, 2, 0f, -50f);
        Vec3 eye = caster.getEyePosition();
        Vec3 look = caster.getLookAngle();
        for (double t = 0; t <= WaterSpout.DRILL_RANGE + 1; t += 0.5) {
            BlockPos at = BlockPos.containing(eye.add(look.scale(t)));
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                if (!p.equals(h.absolutePos(new BlockPos(2, y - 1, 2)))) h.getLevel().setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        BenderState state = water(caster, MasteryTier.ADEPT, "water_spout");
        float chi = state.chi().get();
        h.assertTrue(com.avatarbending.primitive.Targeting.lookBlock(caster, WaterSpout.DRILL_RANGE).getType()
                == net.minecraft.world.phys.HitResult.Type.MISS, "setup: nothing within the drill's reach");
        h.assertFalse(cast(caster, state, "water_spout_drill", 0f), "no block in reach: nothing to bore");
        h.assertTrue(state.chi().get() == chi, "a refusal spends nothing");
        h.succeed();
    }

    /** Red if the drill ignores BreakEvent vetoes: the vetoed block would go and the bore would carry on past it. */
    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void drillStopsAtAVetoedBlock(GameTestHelper h) {
        arena(h);
        for (int z = 5; z <= 8; z++) h.setBlock(2, 2, z, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BlockPos second = h.absolutePos(new BlockPos(2, 2, 6));
        List<BlockPos> bored = new java.util.ArrayList<>();
        EarthTestSupport.withListener(BlockEvent.BreakEvent.class, e -> { if (e.getPos().equals(second)) e.setCanceled(true); },
                () -> bored.addAll(WaterSpout.bore(h.getLevel(), caster, h.absolutePos(new BlockPos(2, 2, 5)),
                        Direction.SOUTH, new BlockEditBudget(SpoutMath.DRILL_DEPTH))));
        h.assertTrue(bored.size() == 1, "only the block before the veto is bored, bored " + bored.size());
        h.assertTrue(h.getBlockState(new BlockPos(2, 2, 5)).isAir(), "the first block goes");
        h.assertTrue(h.getBlockState(new BlockPos(2, 2, 6)).is(Blocks.STONE), "the vetoed block stays");
        h.assertTrue(h.getBlockState(new BlockPos(2, 2, 7)).is(Blocks.STONE), "and so does everything behind it");
        h.succeed();
    }

    /** Red if the bore ignores its budget: it would take all four blocks, not two. */
    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void drillStopsWhenTheBudgetRunsOut(GameTestHelper h) {
        arena(h);
        for (int z = 5; z <= 8; z++) h.setBlock(2, 2, z, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        List<BlockPos> bored = WaterSpout.bore(h.getLevel(), caster, h.absolutePos(new BlockPos(2, 2, 5)),
                Direction.SOUTH, new BlockEditBudget(2));
        h.assertTrue(bored.size() == 2, "two edits in the budget, two blocks bored, got " + bored.size());
        h.assertTrue(h.getBlockState(new BlockPos(2, 2, 6)).isAir(), "the second block goes");
        h.assertTrue(h.getBlockState(new BlockPos(2, 2, 7)).is(Blocks.STONE), "the third stays: the budget is spent");
        h.succeed();
    }

    /** Red if the hardness limit is lifted: obsidian (50) and a furnace (3.5) are harder than the 3.0 limit. */
    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void drillNeverBreaksWhatIsHarderThanItsLimit(GameTestHelper h) {
        arena(h);
        pool(h, 8, 1, 9, 2);
        h.setBlock(2, 2, 5, Blocks.OBSIDIAN);
        h.setBlock(2, 2, 6, Blocks.STONE);
        h.setBlock(12, 2, 5, Blocks.FURNACE);
        ServerPlayer a = caster(h, 2, 1, 2, 0f, 0f);
        ServerPlayer b = caster(h, 12, 1, 2, 0f, 0f);
        BenderState sa = water(a, MasteryTier.ADEPT, "water_spout");
        BenderState sb = water(b, MasteryTier.ADEPT, "water_spout");
        h.assertTrue(cast(a, sa, "water_spout_drill", 0f), "the cast itself is accepted (a block is in reach)");
        h.assertTrue(cast(b, sb, "water_spout_drill", 0f), "and so is the second");
        h.startSequence().thenExecuteAfter(strike("water_spout_drill") + 2, () -> {
            h.assertTrue(h.getBlockState(new BlockPos(2, 2, 5)).is(Blocks.OBSIDIAN), "obsidian is never bored");
            h.assertTrue(h.getBlockState(new BlockPos(2, 2, 6)).is(Blocks.STONE), "and the bore does not skip past it");
            h.assertTrue(h.getBlockState(new BlockPos(12, 2, 5)).is(Blocks.FURNACE), "a furnace is harder than the limit too");
            WaterConstructs.ownedBy(a, WaterSpoutConstruct.class).forEach(WaterSpoutConstruct::discard);
            WaterConstructs.ownedBy(b, WaterSpoutConstruct.class).forEach(WaterSpoutConstruct::discard);
        }).thenSucceed();
    }

    /** A nine-source pool (three blocks of pillar) and a bender above its edge with a spout of the given life. */
    private static WaterSpoutConstruct raisedSpout(GameTestHelper h, ServerPlayer caster, int life, int maxHeight, int requested) {
        WaterSpoutConstruct spout = com.avatarbending.entity.water.WaterConstruct.spawnFor(h.getLevel(),
                WaterEntities.WATER_SPOUT.get(), caster, new net.minecraft.resources.ResourceLocation(AvatarBending.MODID, "water_spout"),
                caster.position(), life, WaterPhase.LIQUID, 1f);
        spout.setupSpout(maxHeight, h.absolutePos(new BlockPos(0, 1, 0)).getY(), requested);
        return spout;
    }

    /** I1. Red if the pillar's cap is only read at the cast: the height would stay 3 after walking off the pool. */
    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void spoutLowersWhenTheBenderWalksOffTheWater(GameTestHelper h) {
        arena(h);
        pool(h, 1, 3, 3, 5);        // nine sources: three blocks of pillar
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_spout");
        h.assertTrue(cast(caster, state, "water_spout", 1f), "the spout is accepted");
        WaterSpoutConstruct[] spout = new WaterSpoutConstruct[1];
        h.startSequence().thenExecuteAfter(strike("water_spout") + 2, () -> {
            spout[0] = WaterConstructs.ownedBy(caster, WaterSpoutConstruct.class).get(0);
            h.assertTrue(spout[0].maxHeight() == 3, "setup: nine sources lift three blocks, got " + spout[0].maxHeight());
            // Walk to the east bank: only the pool's last column (three sources) is still under the pillar's foot.
            Vec3 to = h.absoluteVec(new Vec3(7.5, 4.0, 1.5));
            caster.setPos(to.x, to.y, to.z);
        }).thenExecuteAfter(WaterSpoutConstruct.RECOUNT_PERIOD_TICKS + 2, () -> {
            h.assertTrue(spout[0].maxHeight() == 1, "three sources lift one block, the cap fell to " + spout[0].maxHeight());
            h.assertTrue(caster.getDeltaMovement().y < 0, "the bender sinks with the pillar, vy=" + caster.getDeltaMovement().y);
            spout[0].discard();
        }).thenSucceed();
    }

    /** I1 + I4. Walking right off the water ends the pillar and the bender is lowered, not dropped. */
    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void spoutEndsGentlyWhenTheWaterIsAllBehind(GameTestHelper h) {
        arena(h);
        pool(h, 1, 3, 3, 5);
        ServerPlayer caster = caster(h, 2, 1, 1, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_spout");
        h.assertTrue(cast(caster, state, "water_spout", 1f), "the spout is accepted");
        WaterSpoutConstruct[] spout = new WaterSpoutConstruct[1];
        h.startSequence().thenExecuteAfter(strike("water_spout") + 2, () -> {
            spout[0] = WaterConstructs.ownedBy(caster, WaterSpoutConstruct.class).get(0);
            Vec3 to = h.absoluteVec(new Vec3(14.5, 4.0, 1.5));
            caster.setPos(to.x, to.y, to.z);
            caster.fallDistance = 12f;
        }).thenExecuteAfter(WaterSpoutConstruct.RECOUNT_PERIOD_TICKS + 2, () -> {
            h.assertTrue(spout[0].isRemoved(), "no water under the foot: the pillar is gone");
            h.assertTrue(caster.hasEffect(MobEffects.SLOW_FALLING), "and the bender floats down instead of dropping");
            h.assertTrue(caster.fallDistance == 0f, "with the fall cleared, fallDistance=" + caster.fallDistance);
        }).thenSucceed();
    }

    /** I4. An expiring pillar lowers a raised bender gently; a grounded one gets nothing. Red if the pillar just vanishes. */
    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void anExpiringPillarLowersTheBenderGently(GameTestHelper h) {
        arena(h);
        ServerPlayer high = caster(h, 3, 4, 3, 0f, 0f);
        ServerPlayer low = caster(h, 10, 1, 3, 0f, 0f);
        high.fallDistance = 9f;
        WaterSpoutConstruct a = raisedSpout(h, high, 3, 4, 4);
        WaterSpoutConstruct b = raisedSpout(h, low, 3, 4, 4);
        h.startSequence().thenExecuteAfter(8, () -> {
            h.assertTrue(a.isRemoved() && b.isRemoved(), "both pillars have expired");
            h.assertTrue(high.hasEffect(MobEffects.SLOW_FALLING), "the raised bender is lowered with Slow Falling");
            h.assertTrue(high.fallDistance == 0f, "the fall distance is cleared");
            h.assertFalse(low.hasEffect(MobEffects.SLOW_FALLING), "a bender already on the ground needs none");
        }).thenSucceed();
    }

    /** I2. Red if the spout does not reset vanilla's floating counter: it would still read 70 and the kick follows at 80. */
    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void aHoveringBenderIsNeverKickedForFloating(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = caster(h, 3, 4, 3, 0f, 0f);
        GliderController.setFloatingTicks(caster, 70);
        h.assertTrue(GliderController.floatingTicks(caster) == 70, "setup: the counter can be read and set, read "
                + GliderController.floatingTicks(caster));
        WaterSpoutConstruct spout = raisedSpout(h, caster, 100, 4, 4);
        h.startSequence().thenExecuteAfter(3, () -> {
            h.assertTrue(GliderController.floatingTicks(caster) == 0,
                    "the spout holds the bender: the floating counter is reset, read " + GliderController.floatingTicks(caster));
            spout.discard();
        }).thenSucceed();
    }

    /** The spout's owner going offline collapses it. */
    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void aSpoutCollapsesWhenItsOwnerGoesOffline(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = caster(h, 3, 2, 3, 0f, 0f);
        WaterSpoutConstruct spout = raisedSpout(h, caster, 100, 4, 4);
        h.startSequence().thenExecuteAfter(2, () -> h.assertFalse(spout.isRemoved(), "setup: the pillar stands"))
                .thenExecute(() -> caster.setRemoved(net.minecraft.world.entity.Entity.RemovalReason.DISCARDED))
                .thenExecuteAfter(3, () -> h.assertTrue(spout.isRemoved(), "no owner, no pillar"))
                .thenSucceed();
    }

    /** NBT out of range clamps; a drill keeps its bore length; a maelstrom keeps its radius. */
    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void spoutNbtClampsAndKeepsTheDrillExtent(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = caster(h, 3, 1, 3, 0f, 0f);
        WaterSpoutConstruct src = raisedSpout(h, caster, 100, 4, 4);
        CompoundTag tag = new CompoundTag();
        src.saveWithoutId(tag);
        src.discard();

        CompoundTag wild = tag.copy();
        wild.putInt("Kind", 99);
        wild.putInt("MaxHeight", 9999);
        wild.putInt("Requested", -40);
        wild.putFloat("Extent", Float.NaN);
        wild.putDouble("BaseY", Double.NaN);
        WaterSpoutConstruct loaded = WaterEntities.WATER_SPOUT.get().create(h.getLevel());
        loaded.load(wild);
        h.assertTrue(loaded.kind() == WaterSpoutConstruct.Kind.TORNADO, "a kind past the end clamps to the last one, got " + loaded.kind());
        h.assertTrue(loaded.maxHeight() == SpoutMath.MAX_HEIGHT, "an absurd height clamps to " + SpoutMath.MAX_HEIGHT + ", got " + loaded.maxHeight());
        h.assertTrue(Float.isFinite(loaded.columnHeight()) && loaded.columnHeight() >= 0.5f && loaded.columnHeight() <= 16f,
                "a NaN extent becomes a sane bore, got " + loaded.columnHeight());
        wild.putInt("Kind", -3);
        WaterSpoutConstruct negative = WaterEntities.WATER_SPOUT.get().create(h.getLevel());
        negative.load(wild);
        h.assertTrue(negative.kind() == WaterSpoutConstruct.Kind.SPOUT, "a negative kind clamps to the first, got " + negative.kind());

        CompoundTag drill = tag.copy();
        drill.putInt("Kind", WaterSpoutConstruct.Kind.DRILL.ordinal());
        drill.putFloat("Extent", 7.5f);
        WaterSpoutConstruct bore = WaterEntities.WATER_SPOUT.get().create(h.getLevel());
        bore.load(drill);
        h.assertTrue(bore.columnHeight() == 7.5f, "the drill keeps its bore length across a reload, got " + bore.columnHeight());
        drill.putFloat("Extent", 400f);
        WaterSpoutConstruct far = WaterEntities.WATER_SPOUT.get().create(h.getLevel());
        far.load(drill);
        h.assertTrue(far.columnHeight() == 16f, "and clamps it, got " + far.columnHeight());

        CompoundTag whirl = tag.copy();
        whirl.putInt("Kind", WaterSpoutConstruct.Kind.MAELSTROM.ordinal());
        whirl.putFloat("Extent", 90f);
        WaterSpoutConstruct pool = WaterEntities.WATER_SPOUT.get().create(h.getLevel());
        pool.load(whirl);
        h.assertTrue(pool.maelstromRadius() == WaterSpoutConstruct.MAELSTROM_RADIUS, "a wild maelstrom radius clamps, got " + pool.maelstromRadius());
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

    /** Red if the open-water check is dropped: a pool roofed with stone would still turn a maelstrom. */
    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void maelstromNeedsAirAboveTheWater(GameTestHelper h) {
        arena(h);
        pool(h, 1, 4, 7, 10);
        // A roof two blocks over the water: above the caster's line of sight (eye height 2.6), so the
        // aimed source is still found, and only the open-water rule can refuse the cast.
        for (int x = 0; x <= 8; x++) for (int z = 3; z <= 11; z++) h.setBlock(x, 3, z, Blocks.STONE);
        ServerPlayer caster = caster(h, 4, 1, 1, 0f, 30f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_spout");
        float chi = state.chi().get();
        h.assertFalse(cast(caster, state, "water_spout_maelstrom", 0f), "a pool with a roof two blocks over it is not open water");
        h.assertTrue(state.chi().get() == chi, "a refusal spends nothing");
        h.succeed();
    }

    /** Allies (a body on the bender's team) are never pulled or battered; strangers are. Red if allies are not excluded. */
    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void maelstromSparesAllies(GameTestHelper h) {
        arena(h);
        pool(h, 1, 4, 7, 10);
        ServerPlayer caster = caster(h, 4, 1, 1, 0f, 30f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_spout");
        Zombie friend = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 1, 9));
        Zombie stranger = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 9));
        var scoreboard = h.getLevel().getScoreboard();
        String teamName = "wsp" + UUID.randomUUID().toString().substring(0, 8);
        PlayerTeam team = scoreboard.addPlayerTeam(teamName);
        scoreboard.addPlayerToTeam(caster.getScoreboardName(), team);
        scoreboard.addPlayerToTeam(friend.getScoreboardName(), team);
        h.assertTrue(cast(caster, state, "water_spout_maelstrom", 0f), "shift on open water must be accepted");
        Vec3 friendAt = friend.position();
        Vec3 strangerAt = stranger.position();
        h.startSequence().thenExecuteAfter(strike("water_spout_maelstrom") + 12, () -> {
            try {
                WaterSpoutConstruct m = WaterConstructs.ownedBy(caster, WaterSpoutConstruct.class).get(0);
                h.assertTrue(friend.position().subtract(friendAt).horizontalDistance() < 0.05, "the ally stays where it stood");
                h.assertTrue(friend.getHealth() == friend.getMaxHealth(), "and is not hurt");
                h.assertTrue(stranger.position().subtract(strangerAt).horizontalDistance() > 0.05,
                        "while the stranger is being drawn in");
                m.discard();
            } finally {
                scoreboard.removePlayerTeam(team);
            }
        }).thenSucceed();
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
        }).thenExecuteAfter(strike("water_bullet") + 1, () -> { // the shot leaves on the clip's strike beat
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

    /** I3. Rings up, no water anywhere: Water Bullet and a tap of Water Rings still fire. Red without the platform rule. */
    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void ringsAreAFiringPlatformWithNoWaterNearby(GameTestHelper h) {
        arena(h);
        pool(h, 8, 1, 9, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_rings", "water_bullet");
        h.assertTrue(cast(caster, state, "water_rings", 1f), "three rings up");
        h.startSequence().thenExecuteAfter(strike("water_rings") + 1, () -> {
            for (int x = 8; x <= 9; x++) for (int z = 1; z <= 2; z++) h.setBlock(x, 1, z, Blocks.STONE); // the only water is gone
            h.assertTrue(WaterRings.isFiringPlatform(caster, "water_bullet", 0f), "setup: rings are up");
            h.assertTrue(cast(caster, state, "water_bullet", 0f), "the bullet fires from a ring with no water near");
        }).thenExecuteAfter(strike("water_bullet") + 1, () -> {
            WaterWardConstruct rings = WaterConstructs.ownedBy(caster, WaterWardConstruct.class).get(0);
            h.assertTrue(rings.rings() == 2, "the bullet spent a ring, " + rings.rings() + " left");
            state.cooldowns().clear();
            h.assertTrue(cast(caster, state, "water_rings", 0f), "a tap of the rings fires one with no water near");
            h.assertFalse(WaterRings.isFiringPlatform(caster, "water_rings", 1f), "a hold is not a firing tap");
            h.assertFalse(WaterRings.isFiringPlatform(caster, "water_whip", 0f), "and other abilities do not borrow a ring");
        }).thenExecuteAfter(strike("water_rings") + 1, () -> {
            WaterConstructs.ownedBy(caster, WaterWardConstruct.class).forEach(WaterWardConstruct::discard);
            state.cooldowns().clear();
            h.assertFalse(cast(caster, state, "water_bullet", 0f), "without rings and without water the bullet is refused");
            inTest(h, WaterProjectileConstruct.class).forEach(WaterProjectileConstruct::discard);
        }).thenSucceed();
    }

    /** I6. A hold with rings already up adds rings to the same ward (up to three). Red if it replaces the ward. */
    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void aHoldWithRingsUpAddsToTheSameWard(GameTestHelper h) {
        arena(h);
        pool(h, 8, 1, 9, 2);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_rings");
        h.assertTrue(cast(caster, state, "water_rings", 0f), "one ring up");
        WaterWardConstruct[] first = new WaterWardConstruct[1];
        h.startSequence().thenExecuteAfter(strike("water_rings") + 1, () -> {
            first[0] = WaterConstructs.ownedBy(caster, WaterWardConstruct.class).get(0);
            h.assertTrue(first[0].rings() == 1, "setup: one ring");
            state.cooldowns().clear();
            h.assertTrue(cast(caster, state, "water_rings", 1f), "a hold with the ring up");
        }).thenExecuteAfter(strike("water_rings") + 1, () -> {
            List<WaterWardConstruct> wards = WaterConstructs.ownedBy(caster, WaterWardConstruct.class);
            h.assertTrue(wards.size() == 1 && wards.get(0) == first[0] && !first[0].isRemoved(), "the same ward, upgraded in place");
            h.assertTrue(first[0].rings() == 3, "rings added up to three, got " + first[0].rings());
            first[0].discard();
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

    /** Sets the plot's sky biome to plains for a rain test; returns the original biome id. */
    private static String plainsSky(GameTestHelper h, BlockPos sky) {
        String original = h.getLevel().getBiome(sky).unwrapKey().map(k -> k.location().toString()).orElse("minecraft:plains");
        fillBiome(h, sky, "minecraft:plains");
        return original;
    }

    /** I5. The bender's own arrows and an ally's fly on through the field; a stranger's hangs. Red if the owner check is dropped. */
    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS_RAIN)
    public static void suspendingRainSparesOwnAndAlliedProjectiles(GameTestHelper h) {
        rainyDay(h);
        int relY = AbilityGameTestSupport.relYAboveSurface(h, 2, 2, 3);
        BlockPos sky = h.absolutePos(new BlockPos(2, relY, 2));
        String original = plainsSky(h, sky);
        ServerPlayer caster = caster(h, 2, relY, 2, 0f, 0f);
        BenderState state = water(caster, MasteryTier.ADEPT, "water_rings");
        var scoreboard = h.getLevel().getScoreboard();
        PlayerTeam team = scoreboard.addPlayerTeam("wsr" + UUID.randomUUID().toString().substring(0, 8));
        Zombie friend = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(5, relY, 5));
        scoreboard.addPlayerToTeam(caster.getScoreboardName(), team);
        scoreboard.addPlayerToTeam(friend.getScoreboardName(), team);
        h.assertTrue(cast(caster, state, "water_rings_suspend_rain", 0f), "in rain, shift must be accepted");
        Arrow[] own = new Arrow[1], ally = new Arrow[1], stranger = new Arrow[1];
        SuspendedRainConstruct[] field = new SuspendedRainConstruct[1];
        h.startSequence().thenExecuteAfter(strike("water_rings_suspend_rain") + 1, () -> {
            field[0] = WaterConstructs.ownedBy(caster, SuspendedRainConstruct.class).get(0);
            own[0] = WhipAndShieldGameTests.arrow(h, 2.5, relY + 0.6, 8.5, new Vec3(0, 0, -0.3));
            ally[0] = WhipAndShieldGameTests.arrow(h, 4.5, relY + 0.6, 8.5, new Vec3(0, 0, -0.3));
            stranger[0] = WhipAndShieldGameTests.arrow(h, 6.5, relY + 0.6, 8.5, new Vec3(0, 0, -0.3));
            stranger[0].setNoGravity(false); // the field itself must hold it up
            own[0].setOwner(caster);
            ally[0].setOwner(friend);
        }).thenExecuteAfter(5, () -> {
            try {
                h.assertTrue(own[0].getDeltaMovement().length() > 0.1, "the bender's own arrow flies on, v=" + own[0].getDeltaMovement());
                h.assertTrue(ally[0].getDeltaMovement().length() > 0.1, "an ally's arrow flies on, v=" + ally[0].getDeltaMovement());
                h.assertTrue(stranger[0].getDeltaMovement().length() < 0.01, "a stranger's arrow hangs");
                h.assertTrue(field[0].heldCount() == 1, "only the stranger's arrow is held, held " + field[0].heldCount());
                field[0].discard();
                h.assertFalse(stranger[0].isNoGravity(), "the stranger's arrow is let go when the field ends");
                own[0].discard();
                ally[0].discard();
                stranger[0].discard();
            } finally {
                scoreboard.removePlayerTeam(team);
                fillBiome(h, sky, original);
            }
        }).thenSucceed();
    }

    /** I5. The held ids are saved (bounded), restored, and let go when the reloaded field ends. Red if they are not persisted. */
    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void suspendedRainPersistsItsHeldProjectilesAndLetsGo(GameTestHelper h) {
        arena(h);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        SuspendedRainConstruct field = com.avatarbending.entity.water.WaterConstruct.spawnFor(h.getLevel(),
                WaterEntities.SUSPENDED_RAIN.get(), caster, new net.minecraft.resources.ResourceLocation(AvatarBending.MODID, "water_rings_suspend_rain"),
                caster.position().add(0, 1, 0), 100, WaterPhase.ICE, 1f);
        Arrow a = WhipAndShieldGameTests.arrow(h, 2.5, 2.0, 6.5, new Vec3(0, 0, -0.5));
        Arrow b = WhipAndShieldGameTests.arrow(h, 3.5, 2.0, 6.5, new Vec3(0, 0, -0.5));
        a.setNoGravity(false);
        b.setNoGravity(false);
        h.startSequence().thenExecuteAfter(3, () -> {
            h.assertTrue(field.heldCount() == 2, "setup: both arrows hang, held " + field.heldCount());
            CompoundTag tag = new CompoundTag();
            field.saveWithoutId(tag);
            h.assertTrue(tag.getList("Held", 10).size() == 2, "both ids are saved");
            SuspendedRainConstruct reloaded = WaterEntities.SUSPENDED_RAIN.get().create(h.getLevel());
            reloaded.load(tag);
            h.assertTrue(reloaded.heldCount() == 2, "and restored, held " + reloaded.heldCount());
            // The field leaves the world (an unload): the arrows are let go, not left frozen for good.
            field.discard();
            h.assertFalse(a.isNoGravity() || b.isNoGravity(), "both arrows fall again as they were");
            // A save with far too many ids (or corrupt ones) is bounded and skipped.
            ListTag many = new ListTag();
            for (int i = 0; i < 300; i++) {
                CompoundTag one = new CompoundTag();
                one.put("Id", NbtUtils.createUUID(UUID.randomUUID()));
                many.add(one);
            }
            CompoundTag junk = new CompoundTag();
            junk.putString("Id", "not a uuid");
            many.add(junk);
            tag.put("Held", many);
            SuspendedRainConstruct wild = WaterEntities.SUSPENDED_RAIN.get().create(h.getLevel());
            wild.load(tag);
            h.assertTrue(wild.heldCount() == SuspendedRainConstruct.MAX_HELD, "a flood of ids is bounded, held " + wild.heldCount());
            a.discard();
            b.discard();
        }).thenSucceed();
    }

    private static void fillBiome(GameTestHelper h, BlockPos pos, String biomeId) {
        MinecraftServer server = h.getLevel().getServer();
        int ok = server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withSuppressedOutput().withPermission(4),
                "fillbiome " + (pos.getX() - 4) + " " + (pos.getY() - 4) + " " + (pos.getZ() - 4) + " "
                        + (pos.getX() + 4) + " " + (pos.getY() + 4) + " " + (pos.getZ() + 4) + " " + biomeId);
        h.assertTrue(ok > 0, "setup: /fillbiome " + biomeId + " must succeed");
    }

    // ------------------------------------------------------------------ the Avatar State (show V01)

    /** 54 sources in reach of a caster at (7,1,6): a normal spout is capped at 12, the Avatar State's reaches 20. */
    private static ServerPlayer tallSpoutCaster(GameTestHelper h, boolean avatar, BenderState[] out) {
        arena(h);
        pool(h, 3, 1, 11, 4);
        pool(h, 3, 8, 11, 10);
        ServerPlayer caster = caster(h, 7, 1, 6, 0f, 0f);
        out[0] = water(caster, MasteryTier.ADEPT, "water_spout");
        if (avatar) out[0].avatar().setStateTicks(400);
        return caster;
    }

    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void theAvatarStateSpoutRisesPastTwelveUpToTwenty(GameTestHelper h) {
        BenderState[] state = new BenderState[1];
        ServerPlayer caster = tallSpoutCaster(h, true, state);
        int water = WaterSpout.availableWater(caster);
        h.assertTrue(water >= 40, "setup: counted " + water + " source blocks");
        h.assertTrue(cast(caster, state[0], "water_spout", 1f), "the Avatar State spout is accepted");
        h.startSequence().thenExecuteAfter(strike("water_spout") + 1, () -> {
            WaterSpoutConstruct spout = WaterConstructs.ownedBy(caster, WaterSpoutConstruct.class).get(0);
            h.assertTrue(spout.maxHeight() > SpoutMath.MAX_HEIGHT && spout.maxHeight() <= SpoutMath.AVATAR_MAX_HEIGHT,
                    "the Avatar State spout must pass 12 and stop at 20, got " + spout.maxHeight());
            h.assertTrue(spout.maxHeight() == SpoutMath.height(water, 1f, true), "= SpoutMath for " + water + " water");
            spout.discard();
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void aNormalSpoutOnTheSameWaterStaysAtTwelve(GameTestHelper h) {
        BenderState[] state = new BenderState[1];
        ServerPlayer caster = tallSpoutCaster(h, false, state);
        h.assertTrue(cast(caster, state[0], "water_spout", 1f), "the spout is accepted");
        h.startSequence().thenExecuteAfter(strike("water_spout") + 1, () -> {
            WaterSpoutConstruct spout = WaterConstructs.ownedBy(caster, WaterSpoutConstruct.class).get(0);
            h.assertTrue(spout.maxHeight() == SpoutMath.MAX_HEIGHT, "a normal spout is capped at 12, got " + spout.maxHeight());
            spout.discard();
        }).thenSucceed();
    }

    /** A pool off to the side so the maelstrom gate is met; the caster looks along +x. */
    private static ServerPlayer tornadoCaster(GameTestHelper h, boolean avatar, BenderState[] out) {
        arena(h);
        pool(h, 3, 8, 7, 10);
        ServerPlayer caster = caster(h, 1, 1, 2, -90f, 0f);
        out[0] = water(caster, MasteryTier.ADEPT, "water_spout");
        if (avatar) out[0].avatar().setStateTicks(400);
        return caster;
    }

    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS, timeoutTicks = 200)
    public static void theAvatarStateMaelstromIsATornadoThatTravelsAndThrows(GameTestHelper h) {
        BenderState[] state = new BenderState[1];
        ServerPlayer caster = tornadoCaster(h, true, state);
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(7, 1, 2));
        double base = zombie.getY();
        WaterSpoutConstruct[] tornado = new WaterSpoutConstruct[1];
        Vec3[] start = new Vec3[1];
        boolean[] thrown = {false};
        h.assertTrue(cast(caster, state[0], "water_spout_maelstrom", 0f), "shift in the Avatar State is accepted");
        h.startSequence().thenExecuteAfter(strike("water_spout_maelstrom") + 1, () -> {
            tornado[0] = WaterConstructs.ownedBy(caster, WaterSpoutConstruct.class).get(0);
            start[0] = tornado[0].position();
            h.assertTrue(tornado[0].kind() == WaterSpoutConstruct.Kind.TORNADO, "an upright tornado, not the flat disc");
            h.assertTrue(tornado[0].columnHeight() == (float) SpoutMath.TORNADO_HEIGHT, "six blocks tall");
        }).thenWaitUntil(() -> {
            if (zombie.getY() - base >= 1.0) thrown[0] = true;
            h.assertTrue(thrown[0] && tornado[0].position().subtract(start[0]).horizontalDistance() >= 8.0,
                    "the tornado must throw what it passes (thrown=" + thrown[0] + ", zombie rose " + (zombie.getY() - base)
                            + ") and travel 8 blocks forward, so far "
                            + tornado[0].position().subtract(start[0]).horizontalDistance());
        }).thenExecute(() -> {
            h.assertTrue(tornado[0].position().x > start[0].x, "forward = the way the caster faces (+x)");
            tornado[0].discard();
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_SPOUT_RINGS)
    public static void theNormalMaelstromStaysAFlatDiscWhereItWasRaised(GameTestHelper h) {
        BenderState[] state = new BenderState[1];
        ServerPlayer caster = tornadoCaster(h, false, state);
        h.assertTrue(cast(caster, state[0], "water_spout_maelstrom", 0f), "shift on open water is accepted");
        WaterSpoutConstruct[] m = new WaterSpoutConstruct[1];
        Vec3[] at = new Vec3[1];
        h.startSequence().thenExecuteAfter(strike("water_spout_maelstrom") + 1, () -> {
            m[0] = WaterConstructs.ownedBy(caster, WaterSpoutConstruct.class).get(0);
            at[0] = m[0].position();
            h.assertTrue(m[0].kind() == WaterSpoutConstruct.Kind.MAELSTROM, "outside the Avatar State: the whirlpool");
        }).thenExecuteAfter(40, () -> {
            h.assertTrue(m[0].position().distanceTo(at[0]) < 1e-6, "it does not travel");
            m[0].discard();
        }).thenSucceed();
    }
}
