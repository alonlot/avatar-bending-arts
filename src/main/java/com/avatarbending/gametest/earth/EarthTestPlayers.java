package com.avatarbending.gametest.earth;

import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthMatter;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;

import java.util.UUID;

/**
 * Detached test players, built exactly like FireFistsGameTests#newDetachedServerPlayer (see that
 * class's javadoc: never placeNewPlayer, never added to the level, so nothing tries to send
 * packets over a channel-less connection). Earth code under test only reads the level around
 * the player, which works for a detached player whose level field is the test level.
 */
public final class EarthTestPlayers {
    public static final int FLOOR_X = 8;
    public static final int FLOOR_Z = 10;

    private EarthTestPlayers() {}

    public static ServerPlayer earthbender(GameTestHelper helper, int relX, int relY, int relZ, boolean metalbender) {
        ServerPlayer p = detached(helper, relX, relY, relZ);
        BenderData.of(p).ifPresent(d -> {
            BenderState s = d.state();
            s.forceElement(Element.EARTH);
            s.setTier(MasteryTier.MASTER);
            if (metalbender) s.learn(EarthMatter.METALBENDING_FAMILY, Element.EARTH, MasteryTier.MASTER);
        });
        return p;
    }

    public static ServerPlayer firebender(GameTestHelper helper, int relX, int relY, int relZ) {
        ServerPlayer p = detached(helper, relX, relY, relZ);
        BenderData.of(p).ifPresent(d -> d.state().forceElement(Element.FIRE));
        return p;
    }

    private static ServerPlayer detached(GameTestHelper helper, int relX, int relY, int relZ) {
        ServerLevel level = helper.getLevel();
        ServerPlayer p = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "earth-test"));
        BlockPos abs = helper.absolutePos(new BlockPos(relX, relY, relZ));
        p.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0f, 0f);
        p.setOnGround(true);
        return p;
    }

    /** A FLOOR_X x FLOOR_Z floor at relative y = 0. */
    public static void floor(GameTestHelper helper, Block block) {
        for (int x = 0; x < FLOOR_X; x++) {
            for (int z = 0; z < FLOOR_Z; z++) {
                helper.setBlock(x, 0, z, block);
            }
        }
    }

    /** The ten-block shell around a player standing with feet at (x, y, z). */
    public static void cage(GameTestHelper helper, int x, int y, int z, Block block) {
        helper.setBlock(x, y - 1, z, block);
        helper.setBlock(x, y + 2, z, block);
        for (int dy = 0; dy <= 1; dy++) {
            helper.setBlock(x + 1, y + dy, z, block);
            helper.setBlock(x - 1, y + dy, z, block);
            helper.setBlock(x, y + dy, z + 1, block);
            helper.setBlock(x, y + dy, z - 1, block);
        }
    }
}
