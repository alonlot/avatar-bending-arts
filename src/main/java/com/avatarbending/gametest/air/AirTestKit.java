package com.avatarbending.gametest.air;

import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.gametest.AbilityGameTestSupport;
import com.avatarbending.world.air.AirAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Shared GameTest setup for Plan 4C. Players come from AbilityGameTestSupport (real ServerPlayers
 * with a channel-less Connection) so displayClientMessage and every sync are
 * safe; they are never added to the level, so the PlayerTickEvent never fires for them and
 * tests call AirTrialTracker.tick(...) themselves. Block events are driven through the real
 * BlockState/Block entry points (use, entityInside, stepOn), never copied logic.
 */
public final class AirTestKit {
    public static final int WIDTH = AbilityGameTestSupport.WIDTH;
    public static final int DEPTH = AbilityGameTestSupport.DEPTH;

    private AirTestKit() {}

    /** Clears the plot (earlier batches reuse it) and lays a stone floor: one shared recipe. */
    public static void floor(GameTestHelper h) {
        AbilityGameTestSupport.buildFloor(h, Blocks.STONE);
    }

    /** The shared channel-less networked player, standing at a relative position. */
    public static ServerPlayer player(GameTestHelper h, double relX, double relY, double relZ) {
        ServerPlayer p = AbilityGameTestSupport.newNetworkedServerPlayer(h);
        Vec3 abs = h.absoluteVec(new Vec3(relX, relY, relZ));
        p.moveTo(abs.x, abs.y, abs.z, 0f, 0f);
        return p;
    }

    public static BenderState bender(ServerPlayer p) {
        return AirAccess.bender(p).orElseThrow(() -> new IllegalStateException("BenderData missing"));
    }

    public static ServerPlayer airbender(GameTestHelper h, double x, double y, double z, MasteryTier tier) {
        ServerPlayer p = player(h, x, y, z);
        BenderState s = bender(p);
        s.forceElement(Element.AIR);
        s.setTier(tier);
        return p;
    }

    /** Clears tier indices 0..count-1 directly (setup only, not the thing under test). */
    public static void clearTiers(ServerPlayer p, int count) {
        for (int i = 0; i < count; i++) AirAccess.clearTier(p, i);
    }

    public static BlockHitResult hit(GameTestHelper h, BlockPos rel) {
        BlockPos abs = h.absolutePos(rel);
        return new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
    }

    public static InteractionResult use(GameTestHelper h, BlockPos rel, ServerPlayer p) {
        BlockPos abs = h.absolutePos(rel);
        return h.getLevel().getBlockState(abs).use(h.getLevel(), p, InteractionHand.MAIN_HAND, hit(h, rel));
    }

    public static void inside(GameTestHelper h, BlockPos rel, Entity e) {
        BlockPos abs = h.absolutePos(rel);
        h.getLevel().getBlockState(abs).entityInside(h.getLevel(), abs, e);
    }

    public static void stepOn(GameTestHelper h, BlockPos rel, Entity e) {
        BlockPos abs = h.absolutePos(rel);
        BlockState s = h.getLevel().getBlockState(abs);
        s.getBlock().stepOn(h.getLevel(), abs, s, e);
    }
}
