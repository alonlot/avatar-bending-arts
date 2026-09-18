package com.avatarbending.primitive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.level.BlockEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Shared block-edit helpers for every fire ability, implementing master spec 5.4: fire changes
 * the world, permanently by default, but every edit is vetoable by a claim mod and bounded by a
 * per-call {@link BlockEditBudget}. Nothing here drops an item, and any position with a block
 * entity - or on the spec's unbendable list - is skipped outright, so a storage room can never
 * be dissolved. Every fire block edit goes through this class (Plan 1D common rule 7).
 *
 * <h2>The {@code face} parameter</h2>
 * Every edit takes the REAL hit face (controller ruling R-FWE, Amendment 3): the face of the
 * neighbouring block the edit was made against, i.e. what the caller's {@code BlockHitResult}
 * reports as {@code getDirection()}. Forge derives the place event's {@code placedAgainst} from
 * it ({@code pos.relative(face.getOpposite())}), so for a fire placed in the air pocket
 * {@code hit.getBlockPos().relative(hit.getDirection())} the event reports the block that was
 * actually hit. For in-place edits ({@link #meltIce}, {@link #heatTransform},
 * {@link #lightIfLightable}) pass the face of the targeted block that was hit; break edits
 * ({@link #removeSnow}, {@link #burnAway}) accept it for a uniform signature, since Forge's
 * {@code BreakEvent} carries no face.
 *
 * <h2>Place routine (Amendment 3's corrected order)</h2>
 * guard (block entity / unbendable) -> {@code budget.take()} -> {@link BlockSnapshot#create}
 * -> {@code setBlockAndUpdate} -> {@link ForgeEventFactory#onBlockPlace} -> on veto
 * {@code snapshot.restore(true, false)} and return false. Setting BEFORE posting is Forge's own
 * sequence ({@code ForgeHooks#onPlaceItemIntoWorld}): {@code BlockSnapshot#getCurrentBlock()}
 * reads the level live, so posting first would show every listener a placement of air.
 *
 * <h2>Break routine</h2>
 * guard -> {@code budget.take()} -> post {@link BlockEvent.BreakEvent} BEFORE removal (Forge's
 * contract: a cancellable pre-event) -> if cancelled return false -> {@code setBlock(pos, air, 3)}
 * with no drops (never {@code destroyBlock(pos, true)}), no experience either.
 *
 * <h2>Budget accounting</h2>
 * The budget is taken only once an edit is actually attempted (after the cheap applicability
 * and guard checks), and a vetoed edit is NOT refunded: the cap bounds the work an ability
 * invocation attempts (each attempt costs a set, an event post and possibly a restore), not the
 * number of edits that stick. A protected area therefore cannot make one cast try unboundedly
 * many positions.
 */
public final class FireWorldEdit {
    private FireWorldEdit() {}

    /**
     * Sets {@code pos} alight: it must be air and fire must be placeable there
     * ({@link BaseFireBlock#canBePlacedAt}, which checks support/flammable neighbours - and uses
     * {@code face} only to pick a nether-portal axis). Soul fire on soul soil, like flint and
     * steel. {@code face} is the face the fire sits against (the hit face).
     */
    public static boolean ignite(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                 BlockEditBudget budget) {
        if (!level.getBlockState(pos).isAir()) return false;
        if (!BaseFireBlock.canBePlacedAt(level, pos, face)) return false;
        return place(level, actor, pos, face, BaseFireBlock.getState(level, pos), budget);
    }

    /**
     * Melts ice (the {@code minecraft:ice} tag: ice, packed, blue, frosted) to water in place.
     * In an ultra-warm dimension (the Nether) the meltwater evaporates to air instead, exactly
     * as vanilla {@code IceBlock#melt} does - fire must not be a way to place water in the
     * Nether.
     */
    public static boolean meltIce(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                  BlockEditBudget budget) {
        if (!level.getBlockState(pos).is(BlockTags.ICE)) return false;
        BlockState result = level.dimensionType().ultraWarm()
                ? Blocks.AIR.defaultBlockState()
                : Blocks.WATER.defaultBlockState();
        return place(level, actor, pos, face, result, budget);
    }

    /** Removes a snow layer or snow block (no snowballs drop). */
    public static boolean removeSnow(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                     BlockEditBudget budget) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.SNOW) && !state.is(Blocks.SNOW_BLOCK)) return false;
        return breakBlock(level, actor, pos, state, budget);
    }

    /** Burns away leaves, grass, tall grass and crops (nothing drops). */
    public static boolean burnAway(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                   BlockEditBudget budget) {
        BlockState state = level.getBlockState(pos);
        boolean burnable = state.is(BlockTags.LEAVES)
                || state.is(Blocks.GRASS) || state.is(Blocks.TALL_GRASS)
                || state.is(BlockTags.CROPS);
        if (!burnable) return false;
        return breakBlock(level, actor, pos, state, budget);
    }

    /**
     * Lights an unlit, non-waterlogged candle or candle cake (the vanilla flint-and-steel
     * rule, {@code CandleBlock#canLight}). Restricted to the {@code candles} /
     * {@code candle_cakes} tags rather than "anything with a LIT property" so it never toggles
     * redstone lamps or redstone ore. Campfires and furnaces carry block entities, so the
     * block-entity guard refuses them (see the Task F2 report's concerns).
     */
    public static boolean lightIfLightable(ServerLevel level, ServerPlayer actor, BlockPos pos,
                                           Direction face, BlockEditBudget budget) {
        BlockState state = level.getBlockState(pos);
        boolean lightable = state.is(BlockTags.CANDLES) || state.is(BlockTags.CANDLE_CAKES);
        if (!lightable) return false;
        if (!state.hasProperty(BlockStateProperties.LIT) || state.getValue(BlockStateProperties.LIT)) {
            return false;
        }
        if (state.hasProperty(BlockStateProperties.WATERLOGGED)
                && state.getValue(BlockStateProperties.WATERLOGGED)) {
            return false;
        }
        return place(level, actor, pos, face, state.setValue(BlockStateProperties.LIT, true), budget);
    }

    /**
     * Heat control: smelts a block in place - sand/red sand to glass, cobblestone to stone,
     * clay to terracotta (master spec 5.4; canon: Baku heating steel between his palms).
     */
    public static boolean heatTransform(ServerLevel level, ServerPlayer actor, BlockPos pos,
                                        Direction face, BlockEditBudget budget) {
        BlockState result = smeltedFormOf(level.getBlockState(pos));
        if (result == null) return false;
        return place(level, actor, pos, face, result, budget);
    }

    @Nullable
    private static BlockState smeltedFormOf(BlockState state) {
        if (state.is(Blocks.SAND) || state.is(Blocks.RED_SAND)) return Blocks.GLASS.defaultBlockState();
        if (state.is(Blocks.COBBLESTONE)) return Blocks.STONE.defaultBlockState();
        if (state.is(Blocks.CLAY)) return Blocks.TERRACOTTA.defaultBlockState();
        return null;
    }

    /**
     * The single guard every edit passes: false for any position holding a block entity
     * (chests, furnaces, hoppers, signs, beds, campfires...) or a block on master spec 5.4's
     * unbendable list - bedrock, obsidian, reinforced deepslate, end portal frame, spawners,
     * command blocks, and netherite (canon's platinum, unbendable by everyone). No current fire
     * edit targets these, but {@link #heatTransform} and the later {@code meltMetal} grow their
     * tables, and this guard must hold regardless. Public so abilities can pre-check a spot
     * (and so the guard is testable on its own - no current edit's applicability check lets a
     * block-entity block through to it).
     */
    public static boolean canEdit(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) != null) return false;
        BlockState state = level.getBlockState(pos);
        if (state.hasBlockEntity()) return false;
        return !isUnbendable(state.getBlock());
    }

    private static boolean isUnbendable(Block block) {
        return block == Blocks.BEDROCK
                || block == Blocks.OBSIDIAN
                || block == Blocks.REINFORCED_DEEPSLATE
                || block == Blocks.END_PORTAL_FRAME
                || block == Blocks.SPAWNER
                || block == Blocks.COMMAND_BLOCK
                || block == Blocks.CHAIN_COMMAND_BLOCK
                || block == Blocks.REPEATING_COMMAND_BLOCK
                || block == Blocks.NETHERITE_BLOCK;
    }

    /** Places or replaces a block, then posts the place event so claim mods can veto it. */
    private static boolean place(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                 BlockState state, BlockEditBudget budget) {
        if (!canEdit(level, pos)) return false;
        if (!budget.take()) return false;
        BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, pos);
        level.setBlockAndUpdate(pos, state);
        if (ForgeEventFactory.onBlockPlace(actor, snapshot, face)) {
            snapshot.restore(true, false); // a protection mod vetoed it
            return false;
        }
        return true;
    }

    /** Removes a block without dropping anything, after BreakEvent lets claim mods veto it. */
    private static boolean breakBlock(ServerLevel level, ServerPlayer actor, BlockPos pos,
                                      BlockState state, BlockEditBudget budget) {
        if (!canEdit(level, pos)) return false;
        if (!budget.take()) return false;
        BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(level, pos, state, actor);
        if (MinecraftForge.EVENT_BUS.post(event)) return false;
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        return true;
    }
}
