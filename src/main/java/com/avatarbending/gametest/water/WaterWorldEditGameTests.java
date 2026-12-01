package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.water.WaterWorldEdit;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.IceMeltData;
import com.avatarbending.core.water.IceMeltTicker;
import com.avatarbending.core.water.PhaseChangeRules;
import com.avatarbending.primitive.BlockEditBudget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.function.Consumer;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** Master spec 5.4 water row through WaterWorldEdit, and the D2 melt timer. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class WaterWorldEditGameTests {
    private static final PhaseChangeRules.Freeze ADEPT = PhaseChangeRules.freezeFor(MasteryTier.ADEPT, false);

    private WaterWorldEditGameTests() {}

    private static BlockPos abs(GameTestHelper h, int x, int y, int z) { return h.absolutePos(new BlockPos(x, y, z)); }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void waterExtinguishesHydratesMudsAndWaterlogs(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        ServerLevel level = h.getLevel();
        h.setBlock(2, 1, 2, Blocks.FIRE);
        h.setBlock(4, 1, 2, Blocks.FARMLAND);
        h.setBlock(6, 1, 2, Blocks.DIRT);
        h.setBlock(8, 1, 2, Blocks.OAK_SLAB);
        BlockEditBudget budget = WaterWorldEdit.budget(8);

        for (int x : new int[]{2, 4, 6, 8}) {
            h.assertTrue(WaterWorldEdit.applyWater(level, actor, abs(h, x, 1, 2), Direction.UP, budget, ADEPT),
                    "applyWater must edit the block at x=" + x);
        }

        h.assertTrue(h.getBlockState(new BlockPos(2, 1, 2)).isAir(), "fire must be extinguished");
        h.assertTrue(h.getBlockState(new BlockPos(4, 1, 2)).getValue(FarmBlock.MOISTURE) == FarmBlock.MAX_MOISTURE,
                "farmland must be fully hydrated");
        h.assertTrue(h.getBlockState(new BlockPos(6, 1, 2)).is(Blocks.MUD), "dirt must turn to mud");
        h.assertTrue(h.getBlockState(new BlockPos(8, 1, 2)).getValue(BlockStateProperties.WATERLOGGED),
                "the slab must be waterlogged");
        h.assertTrue(budget.spent() == 4, "each edit takes one unit of budget, spent " + budget.spent());
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void drawFreezeAndMeltMoveRealWater(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        pool(h, 3, 3, 4, 3);
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        ServerLevel level = h.getLevel();
        BlockEditBudget budget = WaterWorldEdit.budget(8);

        h.assertTrue(WaterWorldEdit.drawSource(level, actor, abs(h, 3, 1, 3), Direction.UP, budget), "draw must take the source");
        h.assertTrue(h.getBlockState(new BlockPos(3, 1, 3)).isAir(), "the drawn source must be gone");

        BlockPos water = abs(h, 4, 1, 3);
        h.assertTrue(WaterWorldEdit.freeze(level, actor, water, Direction.UP, budget, ADEPT), "freeze must act");
        h.assertTrue(h.getBlockState(new BlockPos(4, 1, 3)).is(Blocks.ICE), "water must freeze to ice");
        h.assertTrue(IceMeltData.get(level).isScheduled(water), "placed ice must be scheduled to melt (D2)");

        h.assertTrue(WaterWorldEdit.melt(level, actor, water, Direction.UP, budget, ADEPT), "melt must act");
        h.assertTrue(h.getBlockState(new BlockPos(4, 1, 3)).is(Blocks.WATER), "ice must melt back to water");
        h.assertFalse(IceMeltData.get(level).isScheduled(water), "a melted block is no longer scheduled");

        h.assertTrue(WaterWorldEdit.placeWater(level, actor, abs(h, 3, 1, 3), Direction.UP, budget),
                "returning water must place a real source");
        h.assertTrue(h.getBlockState(new BlockPos(3, 1, 3)).getFluidState().isSource(), "a source, not flowing water");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void vetoedPlaceRestoresAndBlockEntitiesAreSkipped(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        ServerLevel level = h.getLevel();
        h.setBlock(3, 1, 3, Blocks.DIRT);
        h.setBlock(5, 1, 3, Blocks.CHEST);
        BlockPos dirt = abs(h, 3, 1, 3);
        Consumer<BlockEvent.EntityPlaceEvent> veto = e -> {
            if (e.getPos().equals(dirt)) e.setCanceled(true);
        };
        MinecraftForge.EVENT_BUS.addListener(veto);
        boolean edited;
        try {
            edited = WaterWorldEdit.applyWater(level, actor, dirt, Direction.UP, WaterWorldEdit.budget(4), ADEPT);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(veto);
        }
        h.assertFalse(edited, "a vetoed edit must report failure");
        h.assertTrue(h.getBlockState(new BlockPos(3, 1, 3)).is(Blocks.DIRT), "the veto must restore the dirt");

        h.assertFalse(WaterWorldEdit.applyWater(level, actor, abs(h, 5, 1, 3), Direction.UP,
                WaterWorldEdit.budget(4), ADEPT), "a chest (block entity) must never be edited");
        h.assertFalse(h.getBlockState(new BlockPos(5, 1, 3)).getValue(BlockStateProperties.WATERLOGGED),
                "the chest must not be waterlogged");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void coldBiomeLaysSnowWarmBiomeDoesNot(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        String original = originalBiome(h);
        setInnerBiome(h, "minecraft:snowy_plains");
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        ServerLevel level = h.getLevel();

        BlockPos spot = spotIn(h, "minecraft:snowy_plains", null);
        WaterWorldEdit.applyWater(level, actor, h.absolutePos(spot), Direction.UP, WaterWorldEdit.budget(4), ADEPT);
        WaterWorldEdit.applyWater(level, actor, abs(h, 0, 1, 0), Direction.UP, WaterWorldEdit.budget(4), ADEPT);

        boolean snowInCold = h.getBlockState(spot).is(Blocks.SNOW);
        boolean airInWarm = h.getBlockState(new BlockPos(0, 1, 0)).isAir();
        setInnerBiome(h, original);
        h.assertTrue(snowInCold, "water in a cold biome must lay a snow layer");
        h.assertTrue(airInWarm, "water in a warm biome must not lay snow");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void witherAndGrowChangeRealPlants(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.GRASS_BLOCK);
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        ServerLevel level = h.getLevel();
        h.setBlock(3, 0, 3, Blocks.FARMLAND);
        h.setBlock(3, 1, 3, ((CropBlock) Blocks.WHEAT).getStateForAge(7));
        h.setBlock(5, 1, 3, Blocks.GRASS);
        h.setBlock(7, 0, 3, Blocks.FARMLAND);
        h.setBlock(7, 1, 3, ((CropBlock) Blocks.WHEAT).getStateForAge(2));
        BlockEditBudget budget = WaterWorldEdit.budget(8);

        h.assertTrue(WaterWorldEdit.wither(level, actor, abs(h, 3, 1, 3), Direction.UP, budget), "wither must act on ripe wheat");
        h.assertTrue(WaterWorldEdit.wither(level, actor, abs(h, 5, 1, 3), Direction.UP, budget), "wither must act on grass");
        h.assertTrue(WaterWorldEdit.grow(level, actor, abs(h, 7, 1, 3), Direction.UP, budget), "grow must act on young wheat");

        h.assertTrue(((CropBlock) Blocks.WHEAT).getAge(h.getBlockState(new BlockPos(3, 1, 3))) == 0, "drained wheat is age 0");
        h.assertTrue(h.getBlockState(new BlockPos(5, 1, 3)).is(Blocks.DEAD_BUSH), "drained grass is a dead bush");
        h.assertTrue(((CropBlock) Blocks.WHEAT).getAge(h.getBlockState(new BlockPos(7, 1, 3))) == 3, "grown wheat is one age older");
        h.succeed();
    }

    // waterBendingTargetIsNotifiedNotEdited is DEFERRED to Plan C (R-T1-2): it needs a registered block
    // implementing WaterBendingTarget, and Plan C is not on this branch.

    /** A5-7-I1: a FREEZE effect lays snow only in a cold biome (onFreeze alone says "any biome"). */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void freezeLaysSnowOnlyInColdBiomes(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        String original = originalBiome(h);
        setInnerBiome(h, "minecraft:snowy_plains");
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        ServerLevel level = h.getLevel();

        BlockPos spot = spotIn(h, "minecraft:snowy_plains", null);
        boolean coldEdited = WaterWorldEdit.freeze(level, actor, h.absolutePos(spot), Direction.UP, WaterWorldEdit.budget(4), ADEPT);
        boolean warmEdited = WaterWorldEdit.freeze(level, actor, abs(h, 0, 1, 0), Direction.UP, WaterWorldEdit.budget(4), ADEPT);

        boolean snowInCold = h.getBlockState(spot).is(Blocks.SNOW);
        boolean airInWarm = h.getBlockState(new BlockPos(0, 1, 0)).isAir();
        setInnerBiome(h, original);
        h.assertTrue(coldEdited && snowInCold, "freezing in a cold biome must lay a snow layer");
        h.assertTrue(!warmEdited && airInWarm, "freezing in a warm biome must NOT lay snow (A5-7-I1)");
        h.succeed();
    }

    /** D2 restart safety: an entry already overdue (a restart passed its tick) melts on the first pass. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void overdueMeltEntryMeltsOnTheFirstPass(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        ServerLevel level = h.getLevel();
        BlockPos water = abs(h, 3, 1, 3);
        BlockPos air = abs(h, 5, 1, 3);
        h.setBlock(3, 1, 3, Blocks.ICE);
        h.setBlock(5, 1, 3, Blocks.ICE);
        h.setBlock(4, 1, 3, Blocks.STONE);
        h.setBlock(2, 1, 3, Blocks.STONE);
        h.setBlock(6, 1, 3, Blocks.STONE);
        IceMeltData data = IceMeltData.get(level);
        data.schedule(water, 0L, true);
        data.schedule(air, 0L, false);

        h.runAfterDelay(2L * IceMeltTicker.PERIOD_TICKS, () -> {
            h.assertTrue(h.getBlockState(new BlockPos(3, 1, 3)).is(Blocks.WATER), "overdue ice that froze a source melts to water");
            h.assertTrue(h.getBlockState(new BlockPos(5, 1, 3)).isAir(), "overdue ice placed in air melts to air");
            h.assertFalse(data.isScheduled(water) || data.isScheduled(air), "melted entries leave the queue");
            h.succeed();
        });
    }

    /** D2: ice placed in a desert melts back to what it replaced once its timer is due. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 2400)
    public static void placedIceMeltsBackInAHotBiome(GameTestHelper h) {
        ordinaryDay(h);
        floor(h, Blocks.STONE);
        String original = originalBiome(h);
        setInnerBiome(h, "minecraft:desert");
        ServerPlayer actor = caster(h, 0, 1, 0, 0f, 0f);
        ServerLevel level = h.getLevel();
        BlockPos waterRel = spotIn(h, "minecraft:desert", null);
        BlockPos airRel = spotIn(h, "minecraft:desert", waterRel);
        pool(h, waterRel.getX(), waterRel.getZ(), waterRel.getX(), waterRel.getZ());
        // Location independence: the plot sits under natural terrain, and the melt's block update
        // let terrain gravel fall into the cell (seen: ice -> water at t1205 -> gravel at t1213).
        // A stone lid over both cells keeps any falling block out; the melt itself is unchanged.
        h.setBlock(waterRel.above(), Blocks.STONE);
        h.setBlock(airRel.above(), Blocks.STONE);
        BlockPos air = h.absolutePos(airRel);
        BlockPos water = h.absolutePos(waterRel);
        float temperature = WaterWorldEdit.temperatureAt(level, air);
        int delay = WaterWorldEdit.meltDelay(temperature, false, ADEPT, WaterWorldEdit.NO_CAP);
        h.assertTrue(temperature >= 1.5f, "setup: the inner box must be a hot biome, got " + temperature);
        h.assertTrue(delay < 2000, "setup: desert melt must be due within the test (got " + delay + " ticks)");

        BlockEditBudget budget = WaterWorldEdit.budget(4);
        h.assertTrue(WaterWorldEdit.placeIce(level, actor, air, Direction.UP, budget, ADEPT, false, WaterWorldEdit.NO_CAP), "ice into air");
        h.assertTrue(WaterWorldEdit.placeIce(level, actor, water, Direction.UP, budget, ADEPT, false, WaterWorldEdit.NO_CAP), "ice into water");

        // Every change of the water spot's state with its tick, reported if the check fails.
        java.util.List<String> history = new java.util.ArrayList<>();
        long start = level.getGameTime();
        h.onEachTick(() -> {
            String now = h.getBlockState(waterRel).toString();
            if (history.isEmpty() || !history.get(history.size() - 1).endsWith(now)) {
                history.add("t" + (level.getGameTime() - start) + " " + now);
            }
        });
        h.runAfterDelay(delay + 2L * IceMeltTicker.PERIOD_TICKS + 5, () -> {
            boolean airBack = h.getBlockState(airRel).isAir();
            boolean waterBack = h.getBlockState(waterRel).is(Blocks.WATER);
            setInnerBiome(h, original);
            h.assertTrue(airBack, "ice placed in air must melt back to air");
            h.assertTrue(waterBack, "ice that froze a source must melt back to a water source (delay "
                    + delay + ", sky " + level.canSeeSky(water) + ", light " + level.getMaxLocalRawBrightness(water)
                    + ", history " + history + ")");
            h.succeed();
        });
    }

    /**
     * A y=1 position inside the inner biome box whose resolved biome (vanilla's zoomed lookup, which
     * can pick a neighbouring 4x4x4 cell near the box edge) really is {@code biomeId}, at least 3
     * blocks from {@code avoid}. Fixed coordinates near the edge were flaky across test placements.
     */
    static BlockPos spotIn(GameTestHelper h, String biomeId, BlockPos avoid) {
        for (int x = 4; x <= 11; x++) {
            for (int z = 4; z <= 7; z++) {
                BlockPos rel = new BlockPos(x, 1, z);
                if (avoid != null && Math.abs(x - avoid.getX()) + Math.abs(z - avoid.getZ()) < 3) continue;
                boolean match = h.getLevel().getBiome(h.absolutePos(rel)).unwrapKey()
                        .map(k -> k.location().toString().equals(biomeId)).orElse(false);
                if (match) return rel;
            }
        }
        throw new SetupFailure("no " + biomeId + " spot in the inner box");
    }

    static final class SetupFailure extends RuntimeException {
        SetupFailure(String m) { super(m); }
    }

    /** The biome id currently at the inner box, so biome tests can restore it (R-D6). */
    static String originalBiome(GameTestHelper h) {
        return h.getLevel().getBiome(h.absolutePos(new BlockPos(6, 1, 5))).unwrapKey()
                .map(k -> k.location().toString()).orElse("minecraft:plains");
    }
}
