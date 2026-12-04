package com.avatarbending.ability.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.water.IceSpearAnchorBlock;
import com.avatarbending.block.water.WaterBendingTarget;
import com.avatarbending.registry.WaterWorldBlocks;
import com.avatarbending.config.WaterConfig;
import com.avatarbending.core.water.IceMeltData;
import com.avatarbending.core.water.MeltTimer;
import com.avatarbending.core.water.PhaseChangeRules;
import com.avatarbending.core.water.WaterEditRules;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import com.avatarbending.primitive.Targeting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Master spec 5.4, water row, for every water ability. Plan A's pure {@link WaterEditRules}
 * decides WHAT happens to each class of block; this class performs it through Plan 1D's corrected
 * routine {@link FireWorldEdit#place} / {@link FireWorldEdit#breakBlock} (Amendment 3, ruling
 * R-FWE: snapshot, set, place event with the bender as actor, restore on veto; BreakEvent before
 * removal; block entities and the unbendable list skipped; no drops), inside a per-cast
 * {@link BlockEditBudget} capped by {@code WaterConfig.maxWaterEditsPerCast()}. Blocks that
 * implement Plan C's {@link WaterBendingTarget} (the canal lock stone) are notified instead of
 * edited. Ice placed here is scheduled to melt back (D2, {@link IceMeltData}).
 *
 * <p>Plan A finding A5-7-I1: {@code WaterEditRules.onFreeze(SNOW_LAYER_SPOT)} lays snow in any
 * biome, but master 5.4 says snow is laid "in cold biomes" only, so {@link #perform} gates every
 * LAY_SNOW on {@link #coldAt}, whichever rule produced it.
 */
public final class WaterWorldEdit {
    /** Reach within which a cast "at" a WaterBendingTarget notifies it (ruling R-D12). */
    public static final int TARGET_REACH = 16;
    /** No ability-specific lifetime cap for placed ice. */
    public static final int NO_CAP = Integer.MAX_VALUE;
    /** Hardest block the water drill bores (deepslate is 3.0; obsidian is unbendable anyway). */
    public static final float DRILL_MAX_HARDNESS = 3.0f;
    /**
     * Blocks an ice construct shatters on impact (data tag {@code avatarbending:water_shatterable}).
     * In a holder class so the pure helpers here stay loadable without Minecraft's registries.
     */
    public static final class Tags {
        public static final TagKey<Block> SHATTERABLE =
                TagKey.create(Registries.BLOCK, new ResourceLocation(AvatarBending.MODID, "water_shatterable"));
        /** Soft blocks the crescent water blade slices as it passes (vines, leaves, wool, chains...). */
        public static final TagKey<Block> CUTTABLE =
                TagKey.create(Registries.BLOCK, new ResourceLocation(AvatarBending.MODID, "water_cuttable"));

        private Tags() {}
    }

    /** Largest splash box half-size: 9x9x9 positions at most per impact. */
    public static final int MAX_SPLASH_RADIUS = 4;

    private WaterWorldEdit() {}

    public static BlockEditBudget budget(int abilityCap) {
        return new BlockEditBudget(Math.min(abilityCap, WaterConfig.maxWaterEditsPerCast()));
    }

    public static boolean coldAt(ServerLevel level, BlockPos pos) {
        return level.getBiome(pos).value().coldEnoughToSnow(pos);
    }

    /** Ultrawarm dimensions (the Nether) boil liquid water away (fix batch I3). */
    public static boolean ultraWarm(ServerLevel level) {
        return level.dimensionType().ultraWarm();
    }

    public static float temperatureAt(ServerLevel level, BlockPos pos) {
        return level.getBiome(pos).value().getBaseTemperature();
    }

    public static WaterEditRules.Target classify(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.is(BlockTags.FIRE)) return WaterEditRules.Target.FIRE;
        if (s.is(Blocks.FARMLAND)) return WaterEditRules.Target.FARMLAND;
        if (s.is(Blocks.DIRT) || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.ROOTED_DIRT)) return WaterEditRules.Target.DIRT;
        if (s.is(Blocks.WATER) && s.getFluidState().isSource()) return WaterEditRules.Target.WATER_SOURCE;
        if (s.is(BlockTags.ICE)) return WaterEditRules.Target.ICE;
        if (s.hasProperty(BlockStateProperties.WATERLOGGED) && !s.getValue(BlockStateProperties.WATERLOGGED)) {
            return WaterEditRules.Target.WATERLOGGABLE;
        }
        if (s.isAir() && Blocks.SNOW.defaultBlockState().canSurvive(level, pos)) return WaterEditRules.Target.SNOW_LAYER_SPOT;
        return WaterEditRules.Target.OTHER;
    }

    /** Plan C's seam: a {@link WaterBendingTarget} is told it was bent, and is not edited. */
    public static boolean notifyTarget(ServerLevel level, BlockPos pos, ServerPlayer bender, WaterPhase phase) {
        if (level.getBlockState(pos).getBlock() instanceof WaterBendingTarget target) {
            target.onWaterBending(level, pos, bender, phase);
            return true;
        }
        return false;
    }

    /** Every water cast aimed at a WaterBendingTarget within reach notifies it (R-D12). */
    public static void notifyTargetInSight(ServerPlayer bender, WaterPhase phase) {
        BlockHitResult hit = Targeting.lookBlock(bender, TARGET_REACH);
        if (hit.getType() == HitResult.Type.BLOCK) notifyTarget(bender.serverLevel(), hit.getBlockPos(), bender, phase);
    }

    /** Liquid water arrives at {@code pos}: extinguish, hydrate, mud, waterlog, or (cold) snow/freeze. */
    public static boolean applyWater(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                     BlockEditBudget budget, PhaseChangeRules.Freeze freeze) {
        if (notifyTarget(level, pos, actor, WaterPhase.LIQUID)) return true;
        WaterEditRules.Action action = WaterEditRules.forDimension(
                WaterEditRules.onWater(classify(level, pos), coldAt(level, pos)), ultraWarm(level));
        return perform(level, actor, pos, face, budget, action, freeze);
    }

    /** Freezing reaches {@code pos} (R press, ice breath, creeping ice). */
    public static boolean freeze(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                 BlockEditBudget budget, PhaseChangeRules.Freeze freeze) {
        if (notifyTarget(level, pos, actor, WaterPhase.ICE)) return true;
        return perform(level, actor, pos, face, budget, WaterEditRules.onFreeze(classify(level, pos)), freeze);
    }

    /** Warmth / phase change reaches {@code pos}: ice back to water. */
    public static boolean melt(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                               BlockEditBudget budget, PhaseChangeRules.Freeze freeze) {
        if (notifyTarget(level, pos, actor, WaterPhase.LIQUID)) return true;
        return perform(level, actor, pos, face, budget, WaterEditRules.onMelt(classify(level, pos)), freeze);
    }

    /**
     * Ice boiled clean away to open air (Ice Tunneling: a passage must be open, not a water-filled
     * bore). The same checks as {@link #melt}: a bending target is only notified, and the edit goes
     * through the break routine (protection, border, the break event and the per-cast budget), so a
     * refused edit leaves the ice. A pending melt entry for the cell is dropped.
     */
    public static boolean vaporiseIce(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockEditBudget budget) {
        if (notifyTarget(level, pos, actor, WaterPhase.VAPOR)) return true;
        BlockState s = level.getBlockState(pos);
        if (!s.is(BlockTags.ICE)) return false;
        boolean ok = FireWorldEdit.breakBlock(level, actor, pos, s, budget);
        if (ok) IceMeltData.get(level).cancel(pos);
        return ok;
    }

    private static boolean perform(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                   BlockEditBudget budget, WaterEditRules.Action action,
                                   PhaseChangeRules.Freeze freeze) {
        BlockState s = level.getBlockState(pos);
        switch (action) {
            case EXTINGUISH: return FireWorldEdit.breakBlock(level, actor, pos, s, budget);
            case HYDRATE: return FireWorldEdit.place(level, actor, pos, face,
                    s.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE), budget);
            case MUD: return FireWorldEdit.place(level, actor, pos, face, Blocks.MUD.defaultBlockState(), budget);
            case FREEZE: return placeIce(level, actor, pos, face, budget, freeze, false, NO_CAP);
            case MELT: {
                // 1D's meltIce: ice back to a water source, or evaporated in an ultrawarm dimension.
                boolean ok = FireWorldEdit.meltIce(level, actor, pos, face, budget);
                if (ok) IceMeltData.get(level).cancel(pos);
                return ok;
            }
            case LAY_SNOW: {
                // A5-7-I1: snow is laid in cold biomes only, even when a freeze effect asked for it.
                if (!coldAt(level, pos)) return false;
                return FireWorldEdit.place(level, actor, pos, face, Blocks.SNOW.defaultBlockState(), budget);
            }
            case WATERLOG:
                if (WaterEditRules.forDimension(action, ultraWarm(level)) != action) return false;
                return FireWorldEdit.place(level, actor, pos, face,
                    s.setValue(BlockStateProperties.WATERLOGGED, true), budget);
            default: return false;
        }
    }

    /**
     * Takes water from a real source block (spec: "picks up real water source blocks"): a water
     * source, ice, snow or powder snow is removed; a water cauldron loses one level.
     */
    public static boolean drawSource(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                     BlockEditBudget budget) {
        BlockState s = level.getBlockState(pos);
        if (s.is(Blocks.WATER_CAULDRON)) {
            int lvl = s.getValue(LayeredCauldronBlock.LEVEL);
            BlockState next = lvl <= 1 ? Blocks.CAULDRON.defaultBlockState() : s.setValue(LayeredCauldronBlock.LEVEL, lvl - 1);
            return FireWorldEdit.place(level, actor, pos, face, next, budget);
        }
        boolean drawable = (s.is(Blocks.WATER) && s.getFluidState().isSource()) || s.is(BlockTags.ICE)
                || s.is(Blocks.SNOW) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW);
        if (!drawable) return false;
        boolean ok = FireWorldEdit.breakBlock(level, actor, pos, s, budget);
        if (ok) IceMeltData.get(level).cancel(pos);
        return ok;
    }

    /** Puts a real water source block into air (spec: "places real water source blocks"). */
    public static boolean placeWater(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face, BlockEditBudget budget) {
        if (!WaterEditRules.mayPlaceWaterSource(ultraWarm(level))) return false; // I3: the Nether boils it away
        if (!level.getBlockState(pos).isAir()) return false;
        return FireWorldEdit.place(level, actor, pos, face, Blocks.WATER.defaultBlockState(), budget);
    }

    /**
     * Places bent ice into air, a water source or flowing water and schedules its melt (D2):
     * {@link #meltDelay}. {@code maxLifetimeTicks} lets an ability shorten it (mist-stepping).
     */
    public static boolean placeIce(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                   BlockEditBudget budget, PhaseChangeRules.Freeze freeze, boolean packed,
                                   int maxLifetimeTicks) {
        BlockState s = level.getBlockState(pos);
        boolean wasWater = s.is(Blocks.WATER) && s.getFluidState().isSource();
        // Flowing water freezes too (Task 8: a bolus returned to a source hole the pool has run into).
        boolean flowing = s.is(Blocks.WATER) && !wasWater;
        if (!s.isAir() && !wasWater && !flowing) return false;
        BlockState ice = (packed ? Blocks.PACKED_ICE : Blocks.ICE).defaultBlockState();
        if (!FireWorldEdit.place(level, actor, pos, face, ice, budget)) return false;
        int delay = meltDelay(temperatureAt(level, pos), packed, freeze, maxLifetimeTicks);
        IceMeltData data = IceMeltData.get(level);
        if (delay == Integer.MAX_VALUE) data.cancel(pos);
        else data.schedule(pos, level.getGameTime() + delay, wasWater, packed);
        return true;
    }

    /**
     * The Ice Spear anchor: a planted spear (a thin pointed shaft, not a cube) in the cell in front of
     * {@code face}, pointing out of the wall; melts like packed ice. False when the cell is taken.
     */
    public static boolean placeAnchor(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                      BlockEditBudget budget, PhaseChangeRules.Freeze freeze) {
        BlockState s = level.getBlockState(pos);
        boolean wasWater = s.is(Blocks.WATER) && s.getFluidState().isSource();
        boolean flowing = s.is(Blocks.WATER) && !wasWater;
        if (!s.isAir() && !wasWater && !flowing) return false;
        BlockState spear = WaterWorldBlocks.ICE_SPEAR_ANCHOR.get().defaultBlockState()
                .setValue(IceSpearAnchorBlock.FACING, face);
        if (!FireWorldEdit.place(level, actor, pos, face, spear, budget)) return false;
        int delay = meltDelay(temperatureAt(level, pos), true, freeze, NO_CAP);
        IceMeltData data = IceMeltData.get(level);
        if (delay == Integer.MAX_VALUE) data.cancel(pos);
        else data.schedule(pos, level.getGameTime() + delay, wasWater, true);
        return true;
    }

    /** D1 + D2: the shortest of the biome melt time, the caster's freeze lifetime and the ability cap. */
    public static int meltDelay(float biomeTemperature, boolean packed, PhaseChangeRules.Freeze freeze, int cap) {
        return Math.min(Math.min(MeltTimer.meltTicks(biomeTemperature, packed), freeze.lifetimeTicks()), cap);
    }

    /** Steam screen: boils a water source away. */
    public static boolean evaporate(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockEditBudget budget) {
        BlockState s = level.getBlockState(pos);
        if (!(s.is(Blocks.WATER) && s.getFluidState().isSource())) return false;
        return FireWorldEdit.breakBlock(level, actor, pos, s, budget);
    }

    /** Water drill: bores out a solid, non-fluid block no harder than deepslate. */
    public static boolean drillBreak(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockEditBudget budget) {
        BlockState s = level.getBlockState(pos);
        if (s.isAir() || !s.getFluidState().isEmpty()) return false;
        float hardness = s.getDestroySpeed(level, pos);
        if (hardness < 0f || hardness > DRILL_MAX_HARDNESS) return false;
        return FireWorldEdit.breakBlock(level, actor, pos, s, budget);
    }

    /**
     * "Frozen constructs become hard, heavy, block-damaging": glass and leaves shatter. Fix batch
     * I4: an allow-list ({@link Tags#SHATTERABLE}: glass, panes, leaves, ice, frosted ice), not a
     * hardness threshold - dirt, sand and gravel are as soft as glass but do not shatter.
     */
    public static boolean shatterBrittle(ServerLevel level, ServerPlayer actor, BlockPos pos, BlockEditBudget budget) {
        BlockState s = level.getBlockState(pos);
        if (!s.is(Tags.SHATTERABLE)) return false;
        return FireWorldEdit.breakBlock(level, actor, pos, s, budget);
    }

    /** The crop's current age ({@code CropBlock#getAge} is protected in 1.20.1), or -1. */
    private static int ageOf(BlockState s) {
        for (Property<?> p : s.getProperties()) {
            if (p instanceof IntegerProperty ip && ip.getName().equals("age")) return s.getValue(ip);
        }
        return -1;
    }

    /** Plantbending drain (5.4: "drains real plants, leaving them withered"). */
    public static boolean wither(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                 BlockEditBudget budget) {
        BlockState s = level.getBlockState(pos);
        if (s.getBlock() instanceof CropBlock crop) {
            if (ageOf(s) <= 0) return false;
            return FireWorldEdit.place(level, actor, pos, face, crop.getStateForAge(0), budget);
        }
        if (s.is(Blocks.GRASS) || s.is(Blocks.FERN) || s.is(BlockTags.SMALL_FLOWERS) || s.is(BlockTags.SAPLINGS)) {
            BlockState dead = Blocks.DEAD_BUSH.defaultBlockState();
            if (dead.canSurvive(level, pos)) return FireWorldEdit.place(level, actor, pos, face, dead, budget);
            return FireWorldEdit.breakBlock(level, actor, pos, s, budget);
        }
        if (s.is(BlockTags.LEAVES) || s.is(Blocks.VINE)) return FireWorldEdit.breakBlock(level, actor, pos, s, budget);
        if (s.is(Blocks.GRASS_BLOCK)) return FireWorldEdit.place(level, actor, pos, face, Blocks.DIRT.defaultBlockState(), budget);
        return false;
    }

    /** Plantbending seize (5.4: "grows ... real plants"): a crop advances one age. */
    public static boolean grow(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                               BlockEditBudget budget) {
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof CropBlock crop) || crop.isMaxAge(s)) return false;
        int age = ageOf(s);
        if (age < 0) return false;
        return FireWorldEdit.place(level, actor, pos, face, crop.getStateForAge(age + 1), budget);
    }

    /** The splash radius actually used (at least 1). */
    public static int splashRadius(int radius) {
        return Math.max(1, Math.min(MAX_SPLASH_RADIUS, radius));
    }

    /**
     * A liquid impact on a block face: wets the struck block and every position within
     * {@code radius} (at least 1) of the air in front of the struck face - the CONTROLLER_RULES 7
     * seed {@code hit.getBlockPos().relative(hit.getDirection())}, where fire sits on a wall.
     */
    public static int splash(ServerLevel level, ServerPlayer actor, BlockHitResult hit, int radius,
                             BlockEditBudget budget, PhaseChangeRules.Freeze freeze) {
        BlockPos struck = hit.getBlockPos();
        if (notifyTarget(level, struck, actor, WaterPhase.LIQUID)) return 1;
        Direction face = hit.getDirection();
        BlockPos seed = struck.relative(face);
        int r = splashRadius(radius);
        int edits = 0;
        for (BlockPos p : BlockPos.betweenClosed(seed.offset(-r, -r, -r), seed.offset(r, r, r))) {
            if (budget.exhausted()) break;
            if (applyWater(level, actor, p.immutable(), face, budget, freeze)) edits++;
        }
        return edits;
    }
}
