package com.avatarbending.gametest.earth;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.block.Block;

import java.util.UUID;

/**
 * Shared setup for Plan 3C's GameTests. Players are built the ScrollAndEquipGameTests way: a real
 * {@link ServerPlayer} with a channel-less {@link Connection}, never added to the level and never
 * routed through PlayerList#placeNewPlayer, so BenderCapability.sync and displayClientMessage
 * queue their packets instead of NPE-ing. See that class's javadoc for the full reasoning.
 */
public final class EarthWorldTestSupport {
    /** The shared "empty" template is 16 x 6 x 12 (build_scripts/generate_empty_gametest_structure.py). */
    public static final int WIDTH = 16;
    public static final int DEPTH = 12;

    private EarthWorldTestSupport() {}

    public static void floor(GameTestHelper helper, Block block) {
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                helper.setBlock(x, 0, z, block);
            }
        }
    }

    public static ServerPlayer player(GameTestHelper helper, Element element) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "earth-test"));
        new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player);
        data(player).state().forceElement(element);
        return player;
    }

    /** A test player standing on the centre of relative block column (x, z), feet at relative y. */
    public static ServerPlayer playerAt(GameTestHelper helper, Element element, int x, int y, int z) {
        ServerPlayer player = player(helper, element);
        BlockPos abs = helper.absolutePos(new BlockPos(x, y, z));
        player.moveTo(abs.getX() + 0.5D, abs.getY(), abs.getZ() + 0.5D, 0.0F, 0.0F);
        return player;
    }

    public static BenderData data(ServerPlayer player) {
        return BenderData.of(player).resolve()
                .orElseThrow(() -> new IllegalStateException("BenderData was not attached to the test player"));
    }
}
