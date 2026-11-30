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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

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
