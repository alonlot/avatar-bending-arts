package com.avatarbending.gametest.water;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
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
 * Shared setup for the Plan A water GameTests. Players are built exactly as FireFistsGameTests
 * (detached: never through PlayerList#placeNewPlayer, whose join sync NPEs headless) and
 * ScrollAndEquipGameTests (networked: a channel-less Connection so messages, sounds and
 * BenderCapability.sync are queued and dropped instead of NPEing). Neither is added to the level,
 * so neither appears in ServerLevel#players().
 */
public final class WaterTestPlayers {
    public static final int WIDTH = 16;
    public static final int DEPTH = 12;

    private WaterTestPlayers() {}

    public static void buildFloor(GameTestHelper helper, Block material) {
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                helper.setBlock(x, 0, z, material);
            }
        }
    }

    /**
     * Runs {@code body} with the overworld's day time and weather pinned (rain level included:
     * {@code isRaining()} reads the smoothed rain level, which {@code setWeatherParameters} alone
     * does not move until later ticks), then restores the day time and clear weather. The body runs
     * synchronously, so tests that start in the same tick cannot observe each other's pinned state.
     */
    public static void pinned(GameTestHelper helper, long dayTime, boolean raining, Runnable body) {
        ServerLevel level = helper.getLevel();
        long oldTime = level.getDayTime();
        level.setDayTime(dayTime);
        setWeather(level, raining);
        try {
            body.run();
        } finally {
            level.setDayTime(oldTime);
            setWeather(level, false);
        }
    }

    private static void setWeather(ServerLevel level, boolean raining) {
        level.setWeatherParameters(raining ? 0 : 6000, raining ? 6000 : 0, raining, false);
        level.setRainLevel(raining ? 1f : 0f);
    }

    public static ServerPlayer detached(GameTestHelper helper) {
        var level = helper.getLevel();
        return new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "avatarbending-water-test"));
    }

    public static ServerPlayer networked(GameTestHelper helper) {
        ServerPlayer player = detached(helper);
        // The constructor wires itself: player.connection = this; connection.setListener(this).
        new ServerGamePacketListenerImpl(helper.getLevel().getServer(),
                new Connection(PacketFlow.SERVERBOUND), player);
        return player;
    }

    /** Stands the player at the centre of the given relative block, looking south. */
    public static ServerPlayer at(ServerPlayer player, GameTestHelper helper, int relX, int relY, int relZ) {
        BlockPos abs = helper.absolutePos(new BlockPos(relX, relY, relZ));
        player.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0f, 0f);
        return player;
    }

    public static BenderState makeBender(ServerPlayer player, Element element, MasteryTier tier) {
        BenderState state = BenderData.of(player).resolve()
                .orElseThrow(() -> new IllegalStateException("BenderData not attached"))
                .state();
        state.forceElement(element);
        state.setTier(tier);
        return state;
    }
}
