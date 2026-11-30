package com.avatarbending.primitive;

import com.avatarbending.core.air.AirTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Air's world edits (master spec 5.4 Air row; ruling R-WORLD; Plan 4B Task 3). Air "deliberately does
 * the least permanent terrain change": it puts out fire, blows out candles and campfires, scatters
 * snow layers, shears leaves/grass/flowers, cuts the {@link AirTags#AIR_CUTTABLE} whitelist (air
 * blades and the air wheel - "cuts stone or timber") and, in Breath of Wind's gale, cools lava and
 * magma to basalt (ruling R4B-MAGMA).
 *
 * <p><b>Griefing safety.</b> Every method funnels into {@link FireWorldEdit#place} /
 * {@link FireWorldEdit#breakBlock} unchanged: vanilla spawn protection, the world border and
 * Adventure/Spectator refuse; the Forge place/break event lets claim mods veto (a veto restores
 * everything); block entities and the unbendable list are skipped; nothing drops; the per-cast
 * {@link BlockEditBudget} is charged per attempt. On top of that, every edit that takes something
 * away from the world (cut, shear, scatter snow, cool lava) is refused while the {@code mobGriefing}
 * gamerule is off - the server owner's existing "no world damage" switch. Putting out a fire
 * protects the world and is always allowed. {@link #budget} caps any ability's budget at
 * {@link #MAX_EDITS_PER_CAST}.
 *
 * <p>{@code face} is the real hit face when the caller has one; path and area samples (not ray hits)
 * pass {@link Direction#UP}.
 */
public final class AirWorldEdit {
    /** Hard cap on the blocks one air cast may try to change, whatever an ability asks for. */
    public static final int MAX_EDITS_PER_CAST = 64;

    /** The kinds of air edit, for the griefing policy. */
    public enum Edit {
        EXTINGUISH(false), SCATTER_SNOW(true), SHEAR(true), CUT(true), COOL_LAVA(true);

        private final boolean needsGriefing;

        Edit(boolean needsGriefing) { this.needsGriefing = needsGriefing; }

        /** True if this edit is refused while {@code mobGriefing} is off. */
        public boolean needsGriefing() { return needsGriefing; }
    }

    private AirWorldEdit() {}

    /** A per-cast budget of {@code abilityCap} edits, never more than {@link #MAX_EDITS_PER_CAST}. */
    public static BlockEditBudget budget(int abilityCap) {
        return new BlockEditBudget(Math.min(abilityCap, MAX_EDITS_PER_CAST));
    }

    /** Pure griefing policy: may {@code edit} happen when the gamerule reads {@code mobGriefing}? */
    public static boolean permitted(Edit edit, boolean mobGriefing) {
        return mobGriefing || !edit.needsGriefing();
    }

    private static boolean permitted(ServerLevel level, Edit edit) {
        return permitted(edit, level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING));
    }

    /** Fire -> air; a lit candle, candle cake or campfire -> LIT=false (the campfire keeps its block entity). */
    public static boolean extinguish(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                     BlockEditBudget budget) {
        BlockState state = level.getBlockState(pos);
        if (state.is(BlockTags.FIRE)) return FireWorldEdit.breakBlock(level, actor, pos, state, budget);
        boolean lightable = state.is(BlockTags.CANDLES) || state.is(BlockTags.CANDLE_CAKES) || state.is(BlockTags.CAMPFIRES);
        if (!lightable || !state.hasProperty(BlockStateProperties.LIT) || !state.getValue(BlockStateProperties.LIT)) return false;
        return FireWorldEdit.place(level, actor, pos, face, state.setValue(BlockStateProperties.LIT, false), budget);
    }

    /** One snow layer blown away: n layers become n-1, the last layer becomes air. Snow BLOCKS are not layers. */
    public static boolean scatterSnow(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                      BlockEditBudget budget) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.SNOW) || !permitted(level, Edit.SCATTER_SNOW)) return false;
        int layers = state.getValue(SnowLayerBlock.LAYERS);
        if (layers <= 1) return FireWorldEdit.breakBlock(level, actor, pos, state, budget);
        return FireWorldEdit.place(level, actor, pos, face, state.setValue(SnowLayerBlock.LAYERS, layers - 1), budget);
    }

    /** True if {@link #shear} applies to {@code state}: leaves, grass and flowers (master spec 5.4) - never crops. */
    public static boolean isShearable(BlockState state) {
        return state.is(BlockTags.LEAVES) || state.is(BlockTags.SMALL_FLOWERS) || state.is(BlockTags.TALL_FLOWERS)
                || state.is(Blocks.GRASS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN)
                || state.is(Blocks.LARGE_FERN) || state.is(Blocks.DEAD_BUSH);
    }

    /** "Gale slice shears leaves, grass and flowers" (master spec 5.4) - never crops. Both halves of a tall plant go. */
    public static boolean shear(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                BlockEditBudget budget) {
        BlockState state = level.getBlockState(pos);
        if (!isShearable(state) || !permitted(level, Edit.SHEAR)) return false;
        return FireWorldEdit.breakBlock(level, actor, pos, state, budget);
    }

    /** Air blades / air wheel: removes an {@link AirTags#AIR_CUTTABLE} block, nothing dropped. */
    public static boolean cut(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                              BlockEditBudget budget) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(AirTags.AIR_CUTTABLE) || !permitted(level, Edit.CUT)) return false;
        return FireWorldEdit.breakBlock(level, actor, pos, state, budget);
    }

    /** Breath of Wind's gale: lava (source or flowing) and magma blocks become basalt (R4B-MAGMA). */
    public static boolean coolLava(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                   BlockEditBudget budget) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.LAVA) && !state.is(Blocks.MAGMA_BLOCK)) return false;
        if (!permitted(level, Edit.COOL_LAVA)) return false;
        return FireWorldEdit.place(level, actor, pos, face, Blocks.BASALT.defaultBlockState(), budget);
    }
}
