package com.avatarbending.gametest.earth;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.util.UUID;

/**
 * Shared GameTest scaffolding for Plan 3D. Players are built the two ways the existing suites
 * established: {@link #detached} (FireFistsGameTests — no connection, never added to the level;
 * only for code that sends no packets) and {@link #networked} (ScrollAndEquipGameTests — a
 * channel-less {@link Connection}, so chat messages and BenderCapability.sync are queued and
 * dropped instead of NPE-ing). Neither goes through PlayerList#placeNewPlayer.
 */
public final class EarthEquipmentTestSupport {
    public static final int WIDTH = 16;
    public static final int DEPTH = 12;

    private EarthEquipmentTestSupport() {}

    public static void floor(GameTestHelper helper, Block block) {
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) helper.setBlock(x, 0, z, block);
        }
    }

    /** Absolute world position of a structure-relative point. */
    public static Vec3 at(GameTestHelper helper, double x, double y, double z) {
        return Vec3.atLowerCornerOf(helper.absolutePos(BlockPos.ZERO)).add(x, y, z);
    }

    public static ServerPlayer detached(GameTestHelper helper, double x, double y, double z, float yaw, float pitch) {
        var level = helper.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "earth-test"));
        // A fresh ServerPlayer starts with 60 ticks of spawn invulnerability, counted down only by
        // ServerPlayer#tick, which never runs for a detached player; ServerPlayer#hurt returns false
        // until it reaches 0. Clear it (SRG name of ServerPlayer.spawnInvulnerableTime, from
        // build/createMcpToSrg/output.tsrg) so damage tests exercise the real hurt path.
        ObfuscationReflectionHelper.setPrivateValue(ServerPlayer.class, player, 0, "f_8921_");
        Vec3 pos = at(helper, x, y, z);
        player.moveTo(pos.x, pos.y, pos.z, yaw, pitch);
        return player;
    }

    public static ServerPlayer networked(GameTestHelper helper, double x, double y, double z, float yaw, float pitch) {
        ServerPlayer player = detached(helper, x, y, z, yaw, pitch);
        new ServerGamePacketListenerImpl(helper.getLevel().getServer(),
                new Connection(PacketFlow.SERVERBOUND), player);
        return player;
    }

    public static BenderState bend(ServerPlayer player, Element element, MasteryTier tier) {
        BenderState state = BenderData.of(player).resolve()
                .orElseThrow(() -> new IllegalStateException("BenderData was not attached to the test player"))
                .state();
        state.forceElement(element);
        state.setTier(tier);
        return state;
    }
}
