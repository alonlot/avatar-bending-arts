package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.AbilityContext;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.ability.CastRules;
import com.avatarbending.ability.water.WaterAbility;
import com.avatarbending.ability.water.WaterCast;
import com.avatarbending.ability.water.WaterPlanHooks;
import com.avatarbending.ability.water.WaterSources;
import com.avatarbending.ability.water.WaterWorldEdit;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.HeldWaterTracker;
import com.avatarbending.core.water.IceMeltData;
import com.avatarbending.core.water.IceMeltTicker;
import com.avatarbending.core.water.LunarCalendar;
import com.avatarbending.core.water.PhaseChangeRules;
import com.avatarbending.core.water.WaterCastRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.core.water.WaterSourceScanner;
import com.avatarbending.entity.water.WaterConstruct;
import com.avatarbending.entity.water.WaterMassConstruct;
import com.avatarbending.gametest.AbilityGameTestSupport;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.registry.WaterEntities;
import com.avatarbending.server.CastGates;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/**
 * The review fix batch for Plan D Tasks 2-7 (phase-2 progress.md, "D Tasks 2-7 review"): sources
 * (I1 water skin charges, I2 draw range and line of sight), world edits (I3 ultrawarm, I4 shatter
 * allow-list, I5 splash faces / veto / budget / cauldron, I6 the face each edit reports), the
 * melt ticker, and the construct lifecycle (I8, I9, bounded save data, owner dimension). Its own
 * batch: "water" is at the batch-size limit (AbilityGameTestSupport, BATCHES).
 */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterHardeningGameTests {
    private static final PhaseChangeRules.Freeze ADEPT = PhaseChangeRules.freezeFor(MasteryTier.ADEPT, false);
    private static final ResourceLocation ABILITY = new ResourceLocation(AvatarBending.MODID, "stream_the_water");

    private WaterHardeningGameTests() {}

    /** An UNREGISTERED probe, as in WaterCastPathGameTests: exercises the gate without a family. */
    private static final class Probe extends WaterAbility {
        Probe(String name, AbilityVariant v) { super(new Spec(name, v, 5f, 10, WaterPhase.LIQUID)); }
        @Override protected void run(AbilityContext ctx, WaterCast.Power power) {}
    }

    private static final Probe STREAM = new Probe("stream_the_water", AbilityVariant.PRIMARY);

    private static BlockPos abs(GameTestHelper h, int x, int y, int z) { return h.absolutePos(new BlockPos(x, y, z)); }

    /** A caster high above the real terrain (the plot is underground, R-INT-5): no world water in reach. */
    private static ServerPlayer dryCaster(GameTestHelper h) {
        return caster(h, 14, AbilityGameTestSupport.relYAboveSurface(h, 14, 10, 12), 10, 0f, 0f);
    }

    /** Test skins: leather stacks, charges in NBT through the default {@link WaterPlanHooks.NbtSkin}. */
    private static WaterPlanHooks.NbtSkin leatherSkins() {
        return new WaterPlanHooks.NbtSkin(s -> s.is(Items.LEATHER), WaterPlanHooks.DEFAULT_MAX_SKIN_CHARGES);
    }

    private static ItemStack leatherSkin(int charges) {
        ItemStack stack = new ItemStack(Items.LEATHER);
        if (charges >= 0) stack.getOrCreateTag().putInt(WaterPlanHooks.CHARGES_TAG, charges);
        return stack;
    }

    // ------------------------------------------------------------------ I1 water skin

    @GameTest(template = TEMPLATE, batch = BATCH_HARDENING)
    public static void anEmptyWaterSkinIsNotASource(GameTestHelper h) {
        ordinaryDay(h);
        ServerPlayer p = dryCaster(h);
        BenderState state = water(p, MasteryTier.NOVICE, "stream_the_water");
        WaterPlanHooks.Skin previous = WaterPlanHooks.setSkin(leatherSkins());
        try {
            p.getInventory().setItem(0, leatherSkin(0));
            CastGates.Verdict empty = CastGates.check(p, state, STREAM, 0f);
            h.assertFalse(empty.allowed(), "an empty water skin must not be a source (free casts)");
            h.assertTrue(WaterCastRules.DENY_NO_SOURCE.equals(empty.denyKey()), "reason must be no_source, got " + empty.denyKey());

            p.getInventory().setItem(0, leatherSkin(-1)); // a skin with no Charges tag at all
            h.assertFalse(CastGates.check(p, state, STREAM, 0f).allowed(), "a skin without a Charges tag holds no water");
        } finally {
            WaterPlanHooks.setSkin(previous);
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_HARDENING)
    public static void aChargedSkinPaysOneChargeAndNeverCastsForFree(GameTestHelper h) {
        ordinaryDay(h);
        ServerPlayer p = dryCaster(h);
        BenderState state = water(p, MasteryTier.NOVICE, "stream_the_water");
        state.chi().setAbsolute(state.chi().getMax());
        WaterPlanHooks.NbtSkin skins = leatherSkins();
        WaterPlanHooks.Skin previous = WaterPlanHooks.setSkin(skins);
        try {
            ItemStack skin = leatherSkin(2);
            p.getInventory().setItem(0, skin);

            // What AbilityCaster does: gate, spend, commit.
            CastGates.Verdict v = CastGates.check(p, state, STREAM, 0f);
            h.assertTrue(v.allowed(), "a charged skin is a source, got " + v.denyKey());
            float cost = CastRules.chiCost(STREAM, 0f) * v.costMultiplier();
            h.assertTrue(state.chi().spend(cost), "setup: the spend succeeds");
            v.onCommit().run();
            h.assertTrue(skins.charges(skin) == 1, "one cast costs exactly one charge, left " + skins.charges(skin));

            // A skin whose consume fails must refuse the cast, not let it through for free.
            WaterPlanHooks.setSkin(new WaterPlanHooks.NbtSkin(s -> s.is(Items.LEATHER), 8) {
                @Override public boolean consume(ItemStack stack, int amount) { return false; }
            });
            CastGates.Verdict stuck = CastGates.check(p, state, STREAM, 0f);
            h.assertFalse(stuck.allowed(), "a charge that cannot be taken must refuse the cast before chi is spent");
            h.assertTrue(WaterCastRules.DENY_NO_SOURCE.equals(stuck.denyKey()), "reason must be no_source, got " + stuck.denyKey());

            // Not enough chi: the caster refuses the cast, and the skin keeps its water.
            WaterPlanHooks.setSkin(skins);
            state.chi().setAbsolute(0f);
            CastGates.Verdict broke = CastGates.check(p, state, STREAM, 0f);
            float price = CastRules.chiCost(STREAM, 0f) * broke.costMultiplier();
            h.assertFalse(state.chi().canSpend(price), "setup: the caster cannot afford the cast");
            h.assertTrue(skins.charges(skin) == 1, "a cast refused for chi takes no charge, left " + skins.charges(skin));
        } finally {
            WaterPlanHooks.setSkin(previous);
        }
        h.succeed();
    }

    /** Minor: the gate scans the world once per cast (it used to scan twice, radius 5 and 8). */
    @GameTest(template = TEMPLATE, batch = BATCH_HARDENING)
    public static void oneGateCheckScansTheWorldOnce(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 2, 5, 3, 6);
        ServerPlayer p = caster(h, 2, 1, 2, 0f, 0f);
        BenderState state = water(p, MasteryTier.NOVICE, "stream_the_water");
        WaterSourceScanner.forget(p.getUUID());
        long before = WaterSourceScanner.scanCount();
        CastGates.Verdict v = CastGates.check(p, state, STREAM, 0f);
        long scans = WaterSourceScanner.scanCount() - before;
        h.assertTrue(v.allowed(), "setup: the pool allows the cast");
        h.assertTrue(scans == 1, "one cast must scan the world once, scanned " + scans + " times");
        h.succeed();
    }

    // ------------------------------------------------------------------ I2 draw range and sight

    @GameTest(template = TEMPLATE, batch = BATCH_HARDENING)
    public static void drawingHonoursTheSphereAndLineOfSight(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        for (int x = 0; x <= 4; x++) for (int y = 1; y <= 5; y++) h.setBlock(x, y, 5, Blocks.STONE);
        h.setBlock(1, 0, 8, Blocks.WATER); // in range (dist^2 50) but behind the wall
        h.setBlock(8, 0, 7, Blocks.WATER); // in plain sight but outside the sphere (dist^2 86 > 64)
        ServerPlayer p = caster(h, 1, 1, 1, 0f, 90f); // looking straight down at stone

        BlockPos found = WaterSources.nearestDrawable(p, WaterSources.DRAW_RADIUS);
        h.assertTrue(found == null, "nothing is drawable: one source is walled off, the other out of range; got "
                + (found == null ? null : h.relativePos(found)));

        h.setBlock(3, 0, 3, Blocks.WATER);
        BlockPos near = WaterSources.nearestDrawable(p, WaterSources.DRAW_RADIUS);
        h.assertTrue(abs(h, 3, 0, 3).equals(near), "a visible source in range is drawn, got "
                + (near == null ? null : h.relativePos(near)));
        h.succeed();
    }

    // ------------------------------------------------------------------ I3 ultrawarm

    private static ServerLevel nether(GameTestHelper h) {
        ServerLevel nether = h.getLevel().getServer().getLevel(Level.NETHER);
        if (nether == null) throw new GameTestAssertException("setup: the GameTest server has no Nether level");
        return nether;
    }

    @GameTest(template = TEMPLATE, batch = BATCH_HARDENING)
    public static void theNetherRefusesBentWater(GameTestHelper h) {
        ordinaryDay(h);
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        ServerLevel nether = nether(h);
        h.assertTrue(nether.dimensionType().ultraWarm(), "setup: the Nether is ultrawarm");
        BlockPos base = abs(h, 2, 0, 2);
        BlockPos air = new BlockPos(base.getX(), 100, base.getZ());
        BlockPos slab = air.east(2);
        nether.getChunk(air);
        nether.getChunk(slab);
        nether.setBlock(air, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        nether.setBlock(slab, Blocks.OAK_SLAB.defaultBlockState(), Block.UPDATE_ALL);
        try {
            boolean placed = WaterWorldEdit.placeWater(nether, actor, air, Direction.UP, WaterWorldEdit.budget(4));
            boolean logged = WaterWorldEdit.applyWater(nether, actor, slab, Direction.UP, WaterWorldEdit.budget(4), ADEPT);
            boolean stillAir = nether.getBlockState(air).isAir();
            boolean dry = !nether.getBlockState(slab).getValue(BlockStateProperties.WATERLOGGED);
            h.assertFalse(placed || !stillAir, "no water source may be placed in the Nether");
            h.assertFalse(logged || !dry, "nothing may be waterlogged in the Nether");
        } finally {
            nether.setBlock(air, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            nether.setBlock(slab, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ I4 shatter allow-list

    @GameTest(template = TEMPLATE, batch = BATCH_HARDENING)
    public static void iceShattersOnlyGlassPanesLeavesAndIce(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        ServerLevel level = h.getLevel();
        Map<BlockPos, Boolean> expectBroken = new HashMap<>();
        Block[] brittle = {Blocks.GLASS, Blocks.GLASS_PANE, Blocks.RED_STAINED_GLASS_PANE, Blocks.LIME_STAINED_GLASS,
                Blocks.OAK_LEAVES, Blocks.ICE};
        Block[] sturdy = {Blocks.DIRT, Blocks.SAND, Blocks.GRAVEL, Blocks.PACKED_ICE, Blocks.BLUE_ICE, Blocks.CLAY};
        int x = 1;
        for (Block b : brittle) { h.setBlock(x, 1, 3, b); expectBroken.put(new BlockPos(x, 1, 3), true); x += 2; }
        x = 1;
        for (Block b : sturdy) { h.setBlock(x, 1, 7, b); expectBroken.put(new BlockPos(x, 1, 7), false); x += 2; }
        BlockEditBudget budget = WaterWorldEdit.budget(64);
        StringBuilder wrong = new StringBuilder();
        for (Map.Entry<BlockPos, Boolean> e : expectBroken.entrySet()) {
            BlockState before = h.getBlockState(e.getKey());
            boolean broke = WaterWorldEdit.shatterBrittle(level, actor, h.absolutePos(e.getKey()), budget);
            boolean gone = h.getBlockState(e.getKey()).isAir();
            if (broke != e.getValue() || gone != e.getValue()) {
                wrong.append(before.getBlock()).append(e.getValue() ? " must shatter; " : " must NOT shatter; ");
            }
        }
        h.assertTrue(wrong.length() == 0, wrong.toString());
        h.succeed();
    }

    // ------------------------------------------------------------------ I5 splash, veto, budget, cauldron

    private static BlockHitResult hit(GameTestHelper h, int x, int y, int z, Direction face) {
        BlockPos struck = abs(h, x, y, z);
        Vec3 at = Vec3.atCenterOf(struck).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
        return new BlockHitResult(at, face, struck, false);
    }

    @GameTest(template = TEMPLATE, batch = BATCH_HARDENING)
    public static void aSplashOnAnEastFaceWetsEastOfTheWallOnly(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        h.setBlock(6, 1, 5, Blocks.STONE);
        h.setBlock(7, 1, 5, Blocks.FIRE);
        h.setBlock(5, 1, 5, Blocks.FIRE);
        int edits = WaterWorldEdit.splash(h.getLevel(), actor, hit(h, 6, 1, 5, Direction.EAST), 1,
                WaterWorldEdit.budget(64), ADEPT);
        h.assertTrue(h.getBlockState(new BlockPos(7, 1, 5)).isAir(), "the fire in front of the struck +X face is put out");
        h.assertTrue(h.getBlockState(new BlockPos(5, 1, 5)).is(Blocks.FIRE),
                "the fire BEHIND the wall is untouched (rule 7: the seed is the air in front of the face)");
        h.assertTrue(edits >= 1, "the splash reports its edits, got " + edits);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_HARDENING)
    public static void aSplashOnATopFaceReachesAboveTheFloor(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        h.setBlock(4, 0, 4, Blocks.DIRT);
        h.setBlock(4, 2, 4, Blocks.OAK_SLAB);
        h.setBlock(4, 0, 8, Blocks.DIRT);
        WaterWorldEdit.splash(h.getLevel(), actor, hit(h, 4, 0, 4, Direction.UP), 1, WaterWorldEdit.budget(64), ADEPT);
        h.assertTrue(h.getBlockState(new BlockPos(4, 0, 4)).is(Blocks.MUD), "the struck floor block is wetted");
        h.assertTrue(h.getBlockState(new BlockPos(4, 2, 4)).getValue(BlockStateProperties.WATERLOGGED),
                "a +Y hit seeds above the floor: the slab two up is in the splash");
        h.assertTrue(h.getBlockState(new BlockPos(4, 0, 8)).is(Blocks.DIRT), "dirt outside the radius stays dry");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_HARDENING)
    public static void aSplashHonoursABreakVeto(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        h.setBlock(3, 1, 3, Blocks.FIRE);
        BlockPos fire = abs(h, 3, 1, 3);
        Consumer<BlockEvent.BreakEvent> veto = e -> {
            if (e.getPos().equals(fire)) e.setCanceled(true);
        };
        MinecraftForge.EVENT_BUS.addListener(veto);
        try {
            WaterWorldEdit.splash(h.getLevel(), actor, hit(h, 3, 0, 3, Direction.UP), 1, WaterWorldEdit.budget(64), ADEPT);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(veto);
        }
        h.assertTrue(h.getBlockState(new BlockPos(3, 1, 3)).is(Blocks.FIRE), "a claim mod's break veto keeps the fire");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_HARDENING)
    public static void aSplashStopsWhenItsBudgetIsSpent(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        h.setBlock(1, 2, 4, Blocks.STONE); // the wall that is struck on its +X face; seed (2,2,4)
        int[][] dirt = {{2, 2, 4}, {3, 2, 4}, {2, 3, 4}, {3, 3, 4}, {2, 2, 5}};
        for (int[] d : dirt) h.setBlock(d[0], d[1], d[2], Blocks.DIRT);
        BlockEditBudget budget = WaterWorldEdit.budget(2);
        int edits = WaterWorldEdit.splash(h.getLevel(), actor, hit(h, 1, 2, 4, Direction.EAST), 2, budget, ADEPT);
        int mud = 0;
        for (int[] d : dirt) if (h.getBlockState(new BlockPos(d[0], d[1], d[2])).is(Blocks.MUD)) mud++;
        h.assertTrue(budget.exhausted(), "setup: the budget must run out");
        h.assertTrue(edits == 2 && mud == 2, "a budget of 2 makes exactly 2 edits, edits " + edits + ", mud " + mud);
        h.succeed();
    }

    /** I5 + I6: drawing from a cauldron lowers it one level at a time and reports the face it was given. */
    @GameTest(template = TEMPLATE, batch = BATCH_HARDENING)
    public static void drawingFromACauldronLowersItAndReportsTheFace(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        ServerLevel level = h.getLevel();
        h.setBlock(3, 1, 3, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        h.setBlock(3, 1, 4, Blocks.GOLD_BLOCK); // pos.relative(NORTH.getOpposite()): what a NORTH face is "against"
        BlockPos pos = abs(h, 3, 1, 3);
        Map<BlockPos, BlockState> against = new HashMap<>();
        Consumer<BlockEvent.EntityPlaceEvent> record = e -> against.put(e.getPos().immutable(), e.getPlacedAgainst());
        BlockEditBudget budget = WaterWorldEdit.budget(8);
        MinecraftForge.EVENT_BUS.addListener(record);
        try {
            h.assertTrue(WaterWorldEdit.drawSource(level, actor, pos, Direction.NORTH, budget), "first draw");
            h.assertTrue(h.getBlockState(new BlockPos(3, 1, 3)).getValue(LayeredCauldronBlock.LEVEL) == 2, "3 -> 2");
            h.assertTrue(against.get(pos) != null && against.get(pos).is(Blocks.GOLD_BLOCK),
                    "the place event must carry the NORTH face it was given, placed against " + against.get(pos));
            h.assertTrue(WaterWorldEdit.drawSource(level, actor, pos, Direction.NORTH, budget), "second draw");
            h.assertTrue(WaterWorldEdit.drawSource(level, actor, pos, Direction.NORTH, budget), "third draw");
            h.assertTrue(h.getBlockState(new BlockPos(3, 1, 3)).is(Blocks.CAULDRON), "the last level leaves an empty cauldron");
            h.assertFalse(WaterWorldEdit.drawSource(level, actor, pos, Direction.NORTH, budget), "an empty cauldron gives nothing");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(record);
        }
        h.succeed();
    }

    /** I6: wither and grow report the face they were given, not a hard-coded UP. */
    @GameTest(template = TEMPLATE, batch = BATCH_HARDENING)
    public static void witherAndGrowReportTheFaceTheyWereGiven(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        ServerLevel level = h.getLevel();
        // The "against" blocks go in BEFORE the crops: the plot is dark (under terrain, R-INT-5), and
        // a neighbour update would make a crop re-check its light and pop off.
        h.setBlock(3, 1, 2, Blocks.GOLD_BLOCK); // against for SOUTH
        h.setBlock(6, 1, 3, Blocks.DIAMOND_BLOCK); // against for EAST
        h.setBlock(3, 0, 3, Blocks.FARMLAND);
        h.setBlock(3, 1, 3, ((CropBlock) Blocks.WHEAT).getStateForAge(7));
        h.setBlock(7, 0, 3, Blocks.FARMLAND);
        h.setBlock(7, 1, 3, ((CropBlock) Blocks.WHEAT).getStateForAge(2));
        BlockPos ripe = abs(h, 3, 1, 3);
        BlockPos young = abs(h, 7, 1, 3);
        Map<BlockPos, BlockState> against = new HashMap<>();
        Consumer<BlockEvent.EntityPlaceEvent> record = e -> against.put(e.getPos().immutable(), e.getPlacedAgainst());
        MinecraftForge.EVENT_BUS.addListener(record);
        try {
            h.assertTrue(WaterWorldEdit.wither(level, actor, ripe, Direction.SOUTH, WaterWorldEdit.budget(4)), "wither acts");
            h.assertTrue(WaterWorldEdit.grow(level, actor, young, Direction.EAST, WaterWorldEdit.budget(4)), "grow acts");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(record);
        }
        h.assertTrue(against.get(ripe) != null && against.get(ripe).is(Blocks.GOLD_BLOCK),
                "wither must report the SOUTH face, placed against " + against.get(ripe));
        h.assertTrue(against.get(young) != null && against.get(young).is(Blocks.DIAMOND_BLOCK),
                "grow must report the EAST face, placed against " + against.get(young));
        h.succeed();
    }

    // ------------------------------------------------------------------ melt ticker

    @GameTest(template = TEMPLATE, batch = BATCH_HARDENING, timeoutTicks = 200)
    public static void theMeltTickerOnlyMeltsTheIceItPlaced(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        ServerLevel level = h.getLevel();
        BlockPos pos = abs(h, 3, 1, 3);
        h.assertTrue(WaterWorldEdit.placeIce(level, actor, pos, Direction.UP, WaterWorldEdit.budget(4), ADEPT, false, 1),
                "setup: ice placed with a 1-tick lifetime");
        h.setBlock(3, 1, 3, Blocks.PACKED_ICE); // replaced without any event (a piston, another mod)
        h.runAfterDelay(2L * IceMeltTicker.PERIOD_TICKS + 2, () -> {
            h.assertTrue(h.getBlockState(new BlockPos(3, 1, 3)).is(Blocks.PACKED_ICE),
                    "ice the ticker did not place must not melt, got " + h.getBlockState(new BlockPos(3, 1, 3)));
            h.assertFalse(IceMeltData.get(level).isScheduled(pos), "the stale entry is dropped");
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH_HARDENING)
    public static void miningOrPlacingAtAScheduledSpotForgetsTheMelt(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        ServerLevel level = h.getLevel();
        IceMeltData data = IceMeltData.get(level);
        BlockPos mined = abs(h, 3, 1, 3);
        BlockPos replaced = abs(h, 6, 1, 3);
        h.assertTrue(WaterWorldEdit.placeIce(level, actor, mined, Direction.UP, WaterWorldEdit.budget(4), ADEPT, false,
                WaterWorldEdit.NO_CAP), "setup: ice placed");
        h.assertTrue(WaterWorldEdit.placeIce(level, actor, replaced, Direction.UP, WaterWorldEdit.budget(4), ADEPT, false,
                WaterWorldEdit.NO_CAP), "setup: ice placed");
        h.assertTrue(data.isScheduled(mined) && data.isScheduled(replaced), "setup: both melts scheduled");

        MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, mined, level.getBlockState(mined), actor));
        h.assertFalse(data.isScheduled(mined), "a player mining the placed ice ends its melt");

        level.setBlock(replaced, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(replaced, Blocks.ICE.defaultBlockState(), Block.UPDATE_ALL);
        ForgeEventFactory.onBlockPlace(actor, BlockSnapshot.create(level.dimension(), level, replaced), Direction.UP);
        h.assertFalse(data.isScheduled(replaced), "a block a player places there is theirs: no melt");
        h.succeed();
    }

    // ------------------------------------------------------------------ constructs

    private static WaterMassConstruct spawnMass(GameTestHelper h, ServerPlayer owner, int life) {
        return WaterConstruct.spawnFor(h.getLevel(), WaterEntities.WATER_MASS.get(), owner, ABILITY,
                owner.getEyePosition().add(0, 0, 1.6), life, WaterPhase.LIQUID, 1f);
    }

    /** I8: only a construct that is destroyed gives up its held water; leaving the level does not. */
    @GameTest(template = TEMPLATE, batch = BATCH_HARDENING)
    public static void aMassThatLeavesWithoutBeingDestroyedKeepsTheHeldWater(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        water(caster, MasteryTier.NOVICE);
        UUID id = caster.getUUID();
        WaterMassConstruct travelling = spawnMass(h, caster, 400);
        h.assertTrue(HeldWaterTracker.holdsLiquid(id), "setup: a held liquid mass is tracked");
        travelling.remove(Entity.RemovalReason.CHANGED_DIMENSION);
        h.assertTrue(HeldWaterTracker.holdsLiquid(id), "a mass changing dimension is still held (it is not destroyed)");

        WaterMassConstruct kept = spawnMass(h, caster, 400);
        WaterMassConstruct dropped = spawnMass(h, caster, 400);
        dropped.remove(Entity.RemovalReason.DISCARDED);
        h.assertTrue(HeldWaterTracker.holdsLiquid(id), "another mass at the owner's hand is still held");
        kept.remove(Entity.RemovalReason.KILLED);
        h.assertFalse(HeldWaterTracker.holdsLiquid(id), "with every held mass destroyed, nothing is held");
        h.succeed();
    }

    /** I9: a liquid mass that times out while its owner is koi-stripped wets nothing. */
    @GameTest(template = TEMPLATE, batch = BATCH_HARDENING)
    public static void aStrippedOwnersExpiringMassWetsNothing(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.FARMLAND);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        water(caster, MasteryTier.NOVICE);
        WaterProfile profile = WaterProfiles.get(caster);
        profile.setEclipseStrippedUntilDay(LunarCalendar.dayIndex(h.getLevel().getDayTime()) + 10);
        WaterProfiles.save(caster, profile);
        h.assertTrue(WaterCast.bendingNegated(caster), "setup: the owner is stripped");
        WaterMassConstruct mass = hangingMass(h, caster);
        h.runAfterDelay(4, () -> {
            h.assertFalse(mass.isAlive(), "setup: the mass is gone");
            h.assertTrue(wetFarmland(h) == 0, "a negated bender's water falls as nothing, wet blocks " + wetFarmland(h));
            h.succeed();
        });
    }

    /** I9: the same in a lunar eclipse (the eclipse batch sets the clock). */
    @GameTest(template = TEMPLATE, batch = BATCH_ECLIPSE)
    public static void aMassExpiringInAnEclipseWetsNothing(GameTestHelper h) {
        eclipseNight(h);
        floor(h, Blocks.FARMLAND);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        water(caster, MasteryTier.MASTER);
        WaterMassConstruct mass = hangingMass(h, caster);
        h.runAfterDelay(4, () -> {
            h.assertFalse(mass.isAlive(), "setup: the mass is gone");
            h.assertTrue(wetFarmland(h) == 0, "no water lands during an eclipse, wet blocks " + wetFarmland(h));
            h.succeed();
        });
    }

    /**
     * A liquid mass hanging just above the farmland at (5, 0, 5) whose life ends on its first tick:
     * the expiry and the negation are seen on the same tick (I9's window), before any per-tick
     * collapse could run.
     */
    private static WaterMassConstruct hangingMass(GameTestHelper h, ServerPlayer owner) {
        return WaterConstruct.spawnFor(h.getLevel(), WaterEntities.WATER_MASS.get(), owner, ABILITY,
                h.absoluteVec(new Vec3(5.5, 1.2, 5.5)), 0, WaterPhase.LIQUID, 1f);
    }

    private static int wetFarmland(GameTestHelper h) {
        int n = 0;
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                BlockState state = h.getBlockState(new BlockPos(x, 0, z));
                if (state.is(Blocks.FARMLAND) && state.getValue(FarmBlock.MOISTURE) == FarmBlock.MAX_MOISTURE) n++;
            }
        }
        return n;
    }

    /** Minor: a corrupt save cannot give NaN brittleness or a set that never finishes. */
    @GameTest(template = TEMPLATE, batch = BATCH_HARDENING)
    public static void corruptConstructSaveDataIsBounded(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer caster = caster(h, 2, 1, 2, 0f, 0f);
        water(caster, MasteryTier.NOVICE);
        WaterMassConstruct mass = spawnMass(h, caster, 400);
        CompoundTag tag = mass.saveWithoutId(new CompoundTag());
        mass.discard();
        tag.putFloat("Brittleness", Float.NaN);
        tag.putInt("PendingPhase", WaterPhase.ICE.ordinal());
        tag.putInt("PendingTicks", Integer.MAX_VALUE);
        WaterMassConstruct copy = WaterEntities.WATER_MASS.get().create(h.getLevel());
        h.assertTrue(copy != null, "setup: entity type must create");
        copy.load(tag);
        float dmg = copy.iceDamage(10f);
        h.assertTrue(Float.isFinite(dmg) && dmg >= 5f && dmg <= 10f, "NaN brittleness must not reach damage, got " + dmg);
        int pending = copy.saveWithoutId(new CompoundTag()).getInt("PendingTicks");
        h.assertTrue(pending >= 1 && pending <= WaterConstruct.MAX_PENDING_TICKS,
                "a loaded set is capped at " + WaterConstruct.MAX_PENDING_TICKS + " ticks, got " + pending);
        h.succeed();
    }

    /** Minor: a held mass whose owner is in another dimension collapses instead of following coordinates. */
    @GameTest(template = TEMPLATE, batch = BATCH_HARDENING)
    public static void aMassWhoseOwnerIsInAnotherDimensionCollapses(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerLevel nether = nether(h);
        ServerPlayer away = new ServerPlayer(h.getLevel().getServer(), nether,
                new GameProfile(UUID.randomUUID(), "avatarbending-test"));
        water(away, MasteryTier.NOVICE);
        WaterMassConstruct mass = WaterConstruct.spawnFor(h.getLevel(), WaterEntities.WATER_MASS.get(), away, ABILITY,
                h.absoluteVec(new Vec3(4.5, 2, 4.5)), 400, WaterPhase.LIQUID, 1f);
        h.runAfterDelay(3, () -> {
            h.assertFalse(mass.isAlive(), "a mass must not orbit an owner in another dimension; it is at "
                    + mass.position());
            h.succeed();
        });
    }
}
