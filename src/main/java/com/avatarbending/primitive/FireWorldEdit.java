package com.avatarbending.primitive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.level.BlockEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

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
 * <h2>Who may edit</h2>
 * Both routines first ask {@link #mayEdit}: vanilla spawn protection, the world border, Adventure
 * mode and Spectator all refuse an edit, exactly as they refuse the player's own hands. Without it
 * a bender could burn the protected spawn area or build outside the border, because Forge's
 * place/break events do not carry those checks.
 *
 * <h2>Place routine - mirrors {@code ForgeHooks#onPlaceItemIntoWorld} (Forge 47.4.23)</h2>
 * guard -> {@code budget.take()} -> {@code level.captureBlockSnapshots = true} ->
 * {@code setBlock(pos, state, UPDATE_ALL)} (the chunk is written, but {@code onPlace} and every
 * neighbour/physics update are deferred while capturing) -> capture off -> post
 * {@link ForgeEventFactory#onBlockPlace} (or {@code onMultiBlockPlace} if more than one snapshot
 * was captured) -> on veto restore every captured snapshot in reverse with
 * {@code level.restoringBlockSnapshots} set, and return false; on success replay
 * {@code onPlace} + {@code markAndNotifyBlock} for each snapshot, exactly as Forge does. So the
 * block is set BEFORE the event (a listener's {@code getPlacedBlock()} sees the real block -
 * Amendment 3), yet a vetoed edit has no side effects at all: fire placed inside an obsidian
 * frame does not build a nether portal before the veto, and a torch on melting ice is not
 * popped by a melt that is then cancelled.
 *
 * <h2>Break routine</h2>
 * guard -> {@code budget.take()} -> post {@link BlockEvent.BreakEvent} BEFORE removal (Forge's
 * contract: a cancellable pre-event) -> if cancelled return false -> set air with no drops
 * (never {@code destroyBlock(pos, true)}), no experience either. A double plant (tall grass)
 * loses both halves together: the other half is cleared first with
 * {@code UPDATE_SUPPRESS_DROPS}, the way vanilla's {@code DoublePlantBlock} clears a bottom half.
 *
 * <h2>No drops from dependents (ruling R-NODROP)</h2>
 * Both routines run inside an {@link EditDropSuppression} scope covering the edited positions
 * +/-1: blocks that depend on the edited one (a torch on removed snow or melted ice, the other
 * half of a double plant) may still break - that is the permanent world change - but vanilla's
 * neighbour-update path would drop their loot, and the scope cancels those item and XP spawns.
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
     * In an ultra-warm dimension (the Nether) the meltwater evaporates instead, exactly as
     * vanilla {@code IceBlock#melt} does - fire must not be a way to place water in the Nether.
     * That evaporation is a removal, so it goes through the break routine ({@code BreakEvent}),
     * not a place event for air.
     */
    public static boolean meltIce(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                  BlockEditBudget budget) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(BlockTags.ICE)) return false;
        if (level.dimensionType().ultraWarm()) return breakBlock(level, actor, pos, state, budget);
        return place(level, actor, pos, face, Blocks.WATER.defaultBlockState(), budget);
    }

    /** Removes a snow layer or snow block (no snowballs drop). */
    public static boolean removeSnow(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                     BlockEditBudget budget) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.SNOW) && !state.is(Blocks.SNOW_BLOCK)) return false;
        return breakBlock(level, actor, pos, state, budget);
    }

    /** Burns away leaves, grass, tall grass (both halves) and crops (nothing drops). */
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
     * Lights an unlit, non-waterlogged candle, candle cake or campfire (the vanilla
     * flint-and-steel rule). Restricted to those tags plus furnaces rather than "anything with
     * a LIT property", so it never toggles redstone lamps or redstone ore.
     *
     * <p>Block entities: campfires carry one (it holds the food cooking on them). Controller
     * ruling R-CAMPFIRE allows exactly one exception to the block-entity guard - a same-block,
     * LIT-only state change on a campfire, which keeps the block entity and its items (see
     * {@link #isCampfireLitChange}); it still goes through the vetoable place routine.
     * Furnaces (spec 5.4 "lights ... furnaces") are accepted here but are still refused by the
     * block-entity guard - the ruling keeps skipping them - which is also the real edit path
     * that proves the guard inside {@code place()} holds.
     */
    public static boolean lightIfLightable(ServerLevel level, ServerPlayer actor, BlockPos pos,
                                           Direction face, BlockEditBudget budget) {
        BlockState state = level.getBlockState(pos);
        boolean lightable = state.is(BlockTags.CANDLES) || state.is(BlockTags.CANDLE_CAKES)
                || state.is(BlockTags.CAMPFIRES) || state.getBlock() instanceof AbstractFurnaceBlock;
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
     * Master spec 5.4 "what fire does to the world" in one call, for an ability's fire sweep: if the
     * block at {@code pos} is ice, snow, leaves, grass, a crop, or an unlit candle/campfire, applies
     * the matching edit ({@link #meltIce}, {@link #removeSnow}, {@link #burnAway},
     * {@link #lightIfLightable}, tried in that order) under the SAME {@code budget} the ability's
     * fire placement uses, and returns whether one succeeded. Air and every other block return
     * false without touching the budget, so a caller can try this on a cell and fall through to
     * {@link #ignite} (which needs air) on the same cell: the two never apply to the same block.
     */
    public static boolean affect(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                 BlockEditBudget budget) {
        if (level.getBlockState(pos).isAir()) return false;
        return meltIce(level, actor, pos, face, budget)
                || removeSnow(level, actor, pos, face, budget)
                || burnAway(level, actor, pos, face, budget)
                || lightIfLightable(level, actor, pos, face, budget);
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

    /**
     * The thin metal fixtures a blowtorch can cut: iron bars, iron doors and trapdoors, chains and
     * lanterns. Deliberately NOT metal blocks, ore, rails, anvils, cauldrons or armour: only thin
     * fixtures a bender could plausibly cut through (canon: Korra cutting Tenzin's chains).
     */
    private static final Set<Block> MELTABLE_METAL = Set.of(
            Blocks.IRON_BARS, Blocks.IRON_DOOR, Blocks.IRON_TRAPDOOR,
            Blocks.CHAIN, Blocks.LANTERN, Blocks.SOUL_LANTERN);

    /** True if {@link #meltMetal} would accept {@code state} (before the guard and the budget). */
    public static boolean isMeltableMetal(BlockState state) {
        return MELTABLE_METAL.contains(state.getBlock());
    }

    /**
     * "Heat metal" (Flame Knives, canon: Korra cutting Tenzin's chains): cuts through a thin metal
     * fixture, see {@link #isMeltableMetal}. It is a removal, so it goes through the break routine
     * ({@code BreakEvent}, no drops): an iron door loses both halves together, with no door item.
     * {@code face} is the face of the fixture the beam hit (uniform signature, see the class docs).
     */
    public static boolean meltMetal(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                    BlockEditBudget budget) {
        BlockState state = level.getBlockState(pos);
        if (!isMeltableMetal(state)) return false;
        return breakBlock(level, actor, pos, state, budget);
    }

    @Nullable
    private static BlockState smeltedFormOf(BlockState state) {
        if (state.is(Blocks.SAND) || state.is(Blocks.RED_SAND)) return Blocks.GLASS.defaultBlockState();
        if (state.is(Blocks.COBBLESTONE)) return Blocks.STONE.defaultBlockState();
        if (state.is(Blocks.CLAY)) return Blocks.TERRACOTTA.defaultBlockState();
        return null;
    }

    /**
     * Vanilla's own right-to-build checks for {@code actor} at {@code pos}, which a bare Forge
     * place/break event does NOT apply (they live in the packet handlers and item use paths, not in
     * {@code setBlock}): vanilla spawn protection and the world border
     * ({@code ServerLevel.mayInteract}), and the player's build rights - Adventure mode (no
     * {@code mayBuild}) and Spectator ({@code blockActionRestricted}). Every edit entry point
     * ({@code place} and {@code breakBlock}, which every public edit funnels through) refuses
     * BEFORE it takes budget or posts an event, so a refused position costs nothing. A bender
     * can no longer burn a wall in the protected spawn area, outside the border or in Adventure
     * mode. A GameTest caster that is not an operator sees no spawn protection (vanilla turns it
     * off while the ops list is empty) and is a Survival player, so it passes.
     */
    public static boolean mayEdit(ServerLevel level, ServerPlayer actor, BlockPos pos) {
        return level.mayInteract(actor, pos)
                && !actor.blockActionRestricted(level, pos, actor.gameMode.getGameModeForPlayer())
                && actor.mayBuild();
    }

    /**
     * The guard every edit passes: false for any position holding a block entity (chests,
     * furnaces, hoppers, signs, beds, campfires...) or a block on master spec 5.4's unbendable
     * list - bedrock, obsidian, reinforced deepslate, end portal frame, spawners, command
     * blocks, and netherite (canon's platinum, unbendable by everyone). Public so abilities can
     * pre-check a spot. The only exception anywhere is ruling R-CAMPFIRE's same-block LIT
     * change, applied inside the place routine, not here.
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

    /**
     * Ruling R-CAMPFIRE, narrowly: the edit keeps the same campfire block and changes nothing
     * but its LIT property. Such a change keeps the block entity (the chunk only removes a block
     * entity when the block itself changes) and the food on it.
     */
    private static boolean isCampfireLitChange(BlockState current, BlockState next) {
        return current.is(BlockTags.CAMPFIRES)
                && next.getBlock() == current.getBlock()
                && current.hasProperty(BlockStateProperties.LIT)
                && current.setValue(BlockStateProperties.LIT, next.getValue(BlockStateProperties.LIT)) == next;
    }

    /**
     * Places or replaces a block, mirroring {@code ForgeHooks#onPlaceItemIntoWorld}: capture,
     * set, post, then restore-all-in-reverse on veto or replay deferred updates on success.
     */
    private static boolean place(ServerLevel level, ServerPlayer actor, BlockPos pos, Direction face,
                                 BlockState state, BlockEditBudget budget) {
        BlockState current = level.getBlockState(pos);
        if (!isCampfireLitChange(current, state) && !canEdit(level, pos)) return false;
        if (!mayEdit(level, actor, pos)) return false; // spawn protection, border, Adventure/Spectator
        if (!budget.take()) return false;

        try (EditDropSuppression.Scope ignored = EditDropSuppression.open(level, pos)) {
            List<BlockSnapshot> snapshots;
            boolean wasCapturing = level.captureBlockSnapshots;
            int alreadyCaptured = level.capturedBlockSnapshots.size();
            level.captureBlockSnapshots = true;
            try {
                level.setBlock(pos, state, Block.UPDATE_ALL);
            } finally {
                level.captureBlockSnapshots = wasCapturing;
                // Take only what this edit captured, leaving any enclosing capture intact.
                List<BlockSnapshot> mine = level.capturedBlockSnapshots
                        .subList(alreadyCaptured, level.capturedBlockSnapshots.size());
                snapshots = new ArrayList<>(mine);
                mine.clear();
            }
            if (snapshots.isEmpty()) return false; // the chunk refused the change

            boolean vetoed = snapshots.size() > 1
                    ? ForgeEventFactory.onMultiBlockPlace(actor, snapshots, face)
                    : ForgeEventFactory.onBlockPlace(actor, snapshots.get(0), face);
            if (vetoed) {
                for (int i = snapshots.size() - 1; i >= 0; i--) {
                    level.restoringBlockSnapshots = true;
                    try {
                        snapshots.get(i).restore(true, false); // a protection mod vetoed it
                    } finally {
                        level.restoringBlockSnapshots = false;
                    }
                }
                return false;
            }

            for (BlockSnapshot snap : snapshots) {
                BlockPos p = snap.getPos();
                BlockState oldBlock = snap.getReplacedBlock();
                BlockState newBlock = level.getBlockState(p);
                newBlock.onPlace(level, p, oldBlock, false);
                level.markAndNotifyBlock(p, level.getChunkAt(p), oldBlock, newBlock, snap.getFlag(), 512);
            }
            return true;
        }
    }

    /** Removes a block without dropping anything, after BreakEvent lets claim mods veto it. */
    private static boolean breakBlock(ServerLevel level, ServerPlayer actor, BlockPos pos,
                                      BlockState state, BlockEditBudget budget) {
        if (!canEdit(level, pos)) return false;
        if (!mayEdit(level, actor, pos)) return false; // spawn protection, border, Adventure/Spectator
        // The other half of a door or tall plant goes with it, so it must be editable too.
        BlockPos partner = doublePlantPartner(level, pos, state);
        if (partner != null && !mayEdit(level, actor, partner)) return false;
        if (!budget.take()) return false;
        BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(level, pos, state, actor);
        if (MinecraftForge.EVENT_BUS.post(event)) return false;

        BlockPos[] scopeBox = partner == null ? new BlockPos[] {pos} : new BlockPos[] {pos, partner};
        try (EditDropSuppression.Scope ignored = EditDropSuppression.open(level, scopeBox)) {
            if (partner != null) {
                level.setBlock(partner, Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        }
        return true;
    }

    /**
     * The other half of a two-block-tall block (a double plant, or a door - same
     * {@code DOUBLE_BLOCK_HALF} property) at {@code pos}, or null.
     */
    @Nullable
    private static BlockPos doublePlantPartner(ServerLevel level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof DoublePlantBlock || state.getBlock() instanceof DoorBlock)
                || !state.hasProperty(DoublePlantBlock.HALF)) {
            return null;
        }
        boolean lower = state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER;
        BlockPos other = lower ? pos.above() : pos.below();
        BlockState otherState = level.getBlockState(other);
        if (!otherState.is(state.getBlock()) || !otherState.hasProperty(DoublePlantBlock.HALF)
                || otherState.getValue(DoublePlantBlock.HALF) == state.getValue(DoublePlantBlock.HALF)) {
            return null;
        }
        return canEdit(level, other) ? other : null;
    }
}
