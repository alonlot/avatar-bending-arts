package com.avatarbending.gametest.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.water.WaterProfile;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.culture.water.IceDodgingMarks;
import com.avatarbending.network.water.SIceDodgingMarkPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.avatarbending.gametest.water.WaterGameTestSupport.*;

/** Task 12: the forehead-mark packet is bounded and sanitized, and syncing never crashes. */
@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class IceDodgingMarkSyncGameTests {
    private IceDodgingMarkSyncGameTests() {}

    private static SIceDodgingMarkPacket roundTrip(int id, String mark) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(id);
        buf.writeUtf(mark);
        return SIceDodgingMarkPacket.decode(buf);
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR_2)
    public static void markPacketRoundTripsAndRejectsGarbage(GameTestHelper h) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SIceDodgingMarkPacket.encode(new SIceDodgingMarkPacket(42, "trusted"), buf);
        SIceDodgingMarkPacket back = SIceDodgingMarkPacket.decode(buf);
        h.assertTrue(back.entityId() == 42 && "trusted".equals(back.mark()), "a real mark survives the wire");
        h.assertTrue(roundTrip(7, "cowardly").mark().isEmpty(), "an unknown mark decodes to no mark");
        boolean rejected;
        try {
            roundTrip(7, "x".repeat(64));
            rejected = false;
        } catch (RuntimeException expected) {
            rejected = true; // readUtf(MAX_MARK_LENGTH) refuses an over-long string
        }
        h.assertTrue(rejected, "the decoder must be bounded");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH_GEAR_2)
    public static void grantingAMarkSyncsWithoutCrashing(GameTestHelper h) {
        floor(h, Blocks.STONE);
        ServerPlayer player = named(h, "wt-mark", 2, 1, 2, 0f, 0f);
        ServerPlayer viewer = named(h, "wt-view", 4, 1, 2, 0f, 0f);
        WaterProfile profile = WaterProfiles.get(player);
        profile.setIceDodgingMark("brave");
        WaterProfiles.save(player, profile);
        IceDodgingMarks.onGranted(player);          // sends to the player and every tracker
        IceDodgingMarks.sendTo(player, viewer);      // what StartTracking sends
        SIceDodgingMarkPacket packet = IceDodgingMarks.packetFor(player);
        h.assertTrue("brave".equals(packet.mark()) && packet.entityId() == player.getId(),
                "the packet carries the profile's mark and the player's entity id");
        h.succeed();
    }
}
