package com.avatarbending.showcase;

import com.avatarbending.item.water.WaterSkinItem;
import com.avatarbending.registry.WaterItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Locale;

/**
 * Recorder staging for the source-draw evidence (env {@code AVATARBENDING_SHOWCASE_SOURCE_DRAW=<mode>}, dev
 * tooling): the water takes get their water 4-6 blocks AHEAD of the caster instead of in the standard pool beside
 * it, so the ribbon from the source to the hands is long enough to see. Modes:
 * <ul>
 *   <li>{@code water}: a 3 x 3 pond sunk into the floor, centre five blocks ahead;</li>
 *   <li>{@code snow}: a 3 x 3 mound of snow blocks five blocks ahead, no water;</li>
 *   <li>{@code plant}: tall grass, ferns and leaf bushes round the caster and ahead (for the drain), no water;</li>
 *   <li>{@code rain}: no water, a downpour over the stage;</li>
 *   <li>{@code skin}: no water, a charged water skin in the caster's pack.</li>
 * </ul>
 * Unset, every take is staged as before.
 */
public final class WaterSourceDrawStaging {
    public enum Mode { NONE, WATER, SNOW, PLANT, RAIN, SKIN }

    private WaterSourceDrawStaging() {}

    public static Mode mode() {
        String v = System.getenv("AVATARBENDING_SHOWCASE_SOURCE_DRAW");
        if (v == null || v.isBlank()) return Mode.NONE;
        try {
            return Mode.valueOf(v.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Mode.NONE;
        }
    }

    public static boolean active() { return mode() != Mode.NONE; }

    /** Builds the mode's source; the standard pool is not built in this mode ({@code WaterMasterStaging#ownsPool}). */
    public static void apply(ServerLevel level, ServerPlayer player, int y0) {
        switch (mode()) {
            case WATER -> {
                for (int x = -1; x <= 1; x++) {
                    for (int z = 4; z <= 6; z++) {
                        set(level, rel(x, y0 - 1, z), Blocks.STONE.defaultBlockState());
                        set(level, rel(x, y0, z), Blocks.WATER.defaultBlockState());
                    }
                }
            }
            case SNOW -> {
                for (int x = -1; x <= 1; x++) {
                    for (int z = 4; z <= 6; z++) set(level, rel(x, y0 + 1, z), Blocks.SNOW_BLOCK.defaultBlockState());
                }
                for (int x = -1; x <= 1; x++) set(level, rel(x, y0 + 2, 5), Blocks.SNOW_BLOCK.defaultBlockState());
            }
            case PLANT -> plants(level, y0);
            case SKIN -> {
                ItemStack skin = new ItemStack(WaterItems.WATER_SKIN.get());
                WaterSkinItem.fill(skin, WaterSkinItem.MAX_CHARGES);
                player.getInventory().add(skin);
            }
            default -> { }
        }
    }

    /** A thicket round the caster and ahead: grass and ferns on the floor, small leaf bushes, a flower or two. */
    private static void plants(ServerLevel level, int y0) {
        int[][] grass = {{-2, 2}, {2, 2}, {-1, 4}, {1, 4}, {0, 5}, {-2, 6}, {2, 5}, {3, 3}, {-3, 4}, {1, 7}, {-1, 1}, {2, 0}};
        for (int i = 0; i < grass.length; i++) {
            BlockState s = (i % 3 == 0 ? Blocks.FERN : Blocks.GRASS).defaultBlockState();
            set(level, rel(grass[i][0], y0 + 1, grass[i][1]), s);
        }
        int[][] bush = {{-2, 5}, {2, 6}, {0, 7}, {-3, 2}};
        for (int[] b : bush) {
            set(level, rel(b[0], y0 + 1, b[1]), Blocks.OAK_LEAVES.defaultBlockState().setValue(
                    net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
        }
        set(level, rel(1, y0 + 1, 3), Blocks.POPPY.defaultBlockState());
        set(level, rel(-1, y0 + 1, 6), Blocks.DANDELION.defaultBlockState());
    }

    private static BlockPos rel(int lateral, int y, int forward) {
        return new BlockPos(ShowcaseStage.CASTER_X + lateral, y, ShowcaseStage.CASTER_Z + forward);
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }
}
