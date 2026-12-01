package com.avatarbending.gametest.water;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.gametest.AbilityGameTestSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Shared helpers for Plan C's GameTests (ruling WW-1: Plan D owns {@code WaterGameTestSupport};
 * this class is Plan C's). The player comes from
 * {@link AbilityGameTestSupport#newNetworkedServerPlayer} -- a real ServerPlayer with a
 * channel-less Connection, never placed through PlayerList -- so chat messages and
 * BenderCapability.sync queue harmlessly instead of NPEing (see that method's Javadoc).
 */
public final class WaterWorldTestSupport {

    /** The water GameTests' empty volume: structures/water/pieces/arena.nbt, 24 x 12 x 24. */
    public static final String ARENA = "water/pieces/arena";

    private WaterWorldTestSupport() {}

    /**
     * Makes the test independent of where its plot lands (LANE_RULES: plots sit under natural
     * terrain and move whenever any lane adds tests). A one-block shell of stone is built just
     * outside the test's bounds -- floor, ceiling and four walls, so no gravel, sand, water, lava
     * or cave can fall or flow in -- and any falling block already in flight is discarded. The
     * shell lies outside the template, so the volume and every relative coordinate are unchanged;
     * the test's own structure block is never overwritten. With {@code clearInterior} (the empty
     * arena only) every non-air cell inside is also cleared, which removes anything that dropped in
     * between the framework's clearing and the test's first tick; never pass it for a real piece,
     * whose own blocks it would delete. Call it first in every test that places, scans or moves
     * through the volume.
     */
    public static void seal(GameTestHelper helper, boolean clearInterior) {
        ServerLevel level = helper.getLevel();
        AABB bounds = bounds(helper);
        int minX = (int) Math.floor(bounds.minX), minY = (int) Math.floor(bounds.minY), minZ = (int) Math.floor(bounds.minZ);
        int maxX = (int) Math.ceil(bounds.maxX) - 1, maxY = (int) Math.ceil(bounds.maxY) - 1, maxZ = (int) Math.ceil(bounds.maxZ) - 1;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = minX - 1; x <= maxX + 1; x++) {
            for (int y = minY - 1; y <= maxY + 1; y++) {
                for (int z = minZ - 1; z <= maxZ + 1; z++) {
                    boolean shell = x < minX || x > maxX || y < minY || y > maxY || z < minZ || z > maxZ;
                    pos.set(x, y, z);
                    BlockState current = level.getBlockState(pos);
                    if (current.is(Blocks.STRUCTURE_BLOCK)) continue;
                    if (shell) {
                        if (!current.is(Blocks.STONE)) level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                    } else if (clearInterior && !current.isAir()) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        for (Entity falling : level.getEntitiesOfClass(FallingBlockEntity.class, bounds.inflate(1))) {
            falling.discard();
        }
    }

    /**
     * The test volume in world coordinates (GameTestHelper's own bounds are private): the box of
     * every cell {@code forEveryBlockInStructure} visits, mapped through {@code absolutePos}, so a
     * rotated structure is handled too.
     */
    public static AABB bounds(GameTestHelper helper) {
        int[] box = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        helper.forEveryBlockInStructure(rel -> {
            BlockPos abs = helper.absolutePos(rel);
            box[0] = Math.min(box[0], abs.getX());
            box[1] = Math.min(box[1], abs.getY());
            box[2] = Math.min(box[2], abs.getZ());
            box[3] = Math.max(box[3], abs.getX());
            box[4] = Math.max(box[4], abs.getY());
            box[5] = Math.max(box[5], abs.getZ());
        });
        return new AABB(box[0], box[1], box[2], box[3] + 1, box[4] + 1, box[5] + 1);
    }

    /** The empty arena, sealed and cleared: the starting point of every arena test. */
    public static void sealedArena(GameTestHelper helper) {
        seal(helper, true);
    }

    /** A player standing in the test's own volume, so anything that scans around it scans the test. */
    public static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = AbilityGameTestSupport.newNetworkedServerPlayer(helper);
        BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
        player.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0f, 0f);
        return player;
    }

    public static BenderState state(ServerPlayer player) {
        return BenderData.of(player).resolve()
                .orElseThrow(() -> new IllegalStateException("BenderData missing on the test player"))
                .state();
    }

    /** A water bender at {@code tier} who already knows each of {@code learned} (namespaced ids). */
    public static ServerPlayer waterBender(GameTestHelper helper, MasteryTier tier, String... learned) {
        ServerPlayer player = player(helper);
        BenderState state = state(player);
        state.forceElement(Element.WATER);
        state.setTier(tier);
        for (String id : learned) state.learn(id, Element.WATER, MasteryTier.NOVICE);
        return player;
    }

    public static void markBloodbender(ServerPlayer player) {
        WaterProfile profile = WaterProfiles.get(player);
        profile.setBloodbender(true);
        WaterProfiles.save(player, profile);
    }

    /**
     * A floor at relative y = 0. The test's own structure block sits in that layer (relative
     * 0,0,0) and is kept: overwriting it loses the test's bounds, and then
     * {@code forEveryBlockInStructure} (so {@link #findAll}) fails with a null AABB.
     */
    public static void floor(GameTestHelper helper, int width, int depth, Block block) {
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                if (helper.getBlockState(new BlockPos(x, 0, z)).is(Blocks.STRUCTURE_BLOCK)) continue;
                helper.setBlock(x, 0, z, block);
            }
        }
    }

    /** Every relative position in the test's structure whose block matches (immutable copies). */
    public static List<BlockPos> findAll(GameTestHelper helper, Predicate<BlockState> match) {
        List<BlockPos> found = new ArrayList<>();
        helper.forEveryBlockInStructure(pos -> {
            if (match.test(helper.getBlockState(pos))) found.add(pos.immutable());
        });
        return found;
    }

    public static BlockPos findOne(GameTestHelper helper, Predicate<BlockState> match, String what) {
        List<BlockPos> found = findAll(helper, match);
        if (found.size() != 1) {
            throw new IllegalStateException("expected exactly one " + what + " in the template, found " + found.size());
        }
        return found.get(0);
    }
}
