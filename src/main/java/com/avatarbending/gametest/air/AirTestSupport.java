package com.avatarbending.gametest.air;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.AirData;
import com.avatarbending.gametest.AbilityGameTestSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;

/**
 * Shared GameTest helpers for Phase 4 air tests. Everything generic (floor, the channel-less
 * networked player, fake network context, projectile containment) DELEGATES to
 * {@link AbilityGameTestSupport}, so there is one copy of that recipe; its javadoc explains why
 * players are built with {@code new ServerPlayer} and are never added to the level. Because they
 * are never added to the level, world scans that look <i>for players</i> cannot find them, so air
 * handlers expose public static seams that take the player directly. Only the air-specific
 * helpers (placement, bender setup, AirData access) live here.
 */
public final class AirTestSupport {
    public static final int WIDTH = AbilityGameTestSupport.WIDTH;
    public static final int DEPTH = AbilityGameTestSupport.DEPTH;

    private AirTestSupport() {}

    public static void buildFloor(GameTestHelper helper, Block material) {
        AbilityGameTestSupport.buildFloor(helper, material);
    }

    /** Channel-less networked player; fireballs it launches are contained to this test's footprint. */
    public static ServerPlayer networkedPlayer(GameTestHelper helper) {
        return AbilityGameTestSupport.newNetworkedServerPlayer(helper);
    }

    /** Networked player standing at a relative block position (feet at relY), facing yaw/pitch. */
    public static ServerPlayer placedPlayer(GameTestHelper helper, int relX, int relY, int relZ,
                                           float yaw, float pitch) {
        ServerPlayer player = networkedPlayer(helper);
        BlockPos abs = helper.absolutePos(new BlockPos(relX, relY, relZ));
        player.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, yaw, pitch);
        player.setYHeadRot(yaw);
        return player;
    }

    /** As {@link #placedPlayer} but with its own scoreboard name (for team tests). */
    public static ServerPlayer namedPlayer(GameTestHelper helper, String name, int relX, int relY, int relZ,
                                           float yaw, float pitch) {
        ServerPlayer player = AbilityGameTestSupport.newNetworkedServerPlayer(helper, name);
        BlockPos abs = helper.absolutePos(new BlockPos(relX, relY, relZ));
        player.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, yaw, pitch);
        player.setYHeadRot(yaw);
        return player;
    }

    public static BenderState makeAirBender(ServerPlayer player) {
        BenderState s = BenderData.of(player).resolve().orElseThrow().state();
        s.forceElement(Element.AIR);
        s.setTier(MasteryTier.MASTER);
        return s;
    }

    public static BenderState makeNonBender(ServerPlayer player) {
        BenderState s = BenderData.of(player).resolve().orElseThrow().state();
        s.forceElement(Element.NONE);
        return s;
    }

    public static AirData airData(ServerPlayer player) {
        return AirData.of(player).resolve()
                .orElseThrow(() -> new IllegalStateException("AirData capability not attached"));
    }
}
