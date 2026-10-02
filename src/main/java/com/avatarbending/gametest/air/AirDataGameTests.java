package com.avatarbending.gametest.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.AirState;
import com.avatarbending.core.air.HeadStyle;
import com.avatarbending.network.air.SSyncAirPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AvatarBending.MODID)
@PrefixGameTestTemplate(false)
public class AirDataGameTests {

    private AirDataGameTests() {}

    private static AirState populated(AirState s) {
        s.setAttachment(33f);
        s.setKillScore(12f);
        s.setSecondsSinceLastKill(77);
        s.clearTier(0);
        s.clearTier(20);
        s.setTattooed(true);
        s.setHeadStyle(HeadStyle.FOREHEAD);
        s.setStrictVow(true);
        s.setTempleBarred(true);
        s.setGliding(true);
        return s;
    }

    @GameTest(template = "empty")
    public static void airStateSurvivesRealNbtRoundTrip(GameTestHelper helper) {
        ServerPlayer source = AirTestSupport.networkedPlayer(helper);
        ServerPlayer sink = AirTestSupport.networkedPlayer(helper);
        populated(AirTestSupport.airData(source).state());

        CompoundTag tag = AirTestSupport.airData(source).serializeNBT();
        AirTestSupport.airData(sink).deserializeNBT(tag);
        AirState r = AirTestSupport.airData(sink).state();

        helper.assertTrue(Math.abs(r.getAttachment() - 33f) < 1e-4f, "attachment must survive NBT");
        helper.assertTrue(Math.abs(r.getKillScore() - 12f) < 1e-4f, "kill score must survive NBT");
        helper.assertTrue(r.getSecondsSinceLastKill() == 77, "kill window must survive NBT");
        helper.assertTrue(r.isTierCleared(20) && r.clearedTierCount() == 2, "tiers must survive NBT");
        helper.assertTrue(r.isTattooed(), "tattoos must survive NBT");
        helper.assertTrue(r.getHeadStyle() == HeadStyle.FOREHEAD, "head style must survive NBT");
        helper.assertTrue(r.isStrictVow() && r.isTempleBarred() && r.isGliding(), "flags must survive NBT");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void airStateSurvivesDeathCloneButStopsGliding(GameTestHelper helper) {
        ServerPlayer original = AirTestSupport.networkedPlayer(helper);
        ServerPlayer respawned = AirTestSupport.networkedPlayer(helper);
        populated(AirTestSupport.airData(original).state());

        MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone(respawned, original, true));

        AirState r = AirTestSupport.airData(respawned).state();
        helper.assertTrue(r.isTattooed() && r.clearedTierCount() == 2,
                "tattoos and tiers must survive death (they are the player's, not the body's)");
        helper.assertTrue(Math.abs(r.getAttachment() - 33f) < 1e-4f, "attachment must survive death");
        helper.assertFalse(r.isGliding(), "a dead airbender is not still gliding after respawn");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dimensionCloneKeepsGlidingFlag(GameTestHelper helper) {
        ServerPlayer original = AirTestSupport.networkedPlayer(helper);
        ServerPlayer moved = AirTestSupport.networkedPlayer(helper);
        populated(AirTestSupport.airData(original).state());

        MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone(moved, original, false));

        helper.assertTrue(AirTestSupport.airData(moved).state().isGliding(),
                "a non-death clone (end portal return) copies gliding unchanged");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void selfPacketRoundTripsEveryField(GameTestHelper helper) {
        AirState s = populated(new AirState());
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SSyncAirPacket.encode(SSyncAirPacket.self(42, s), buf);
        SSyncAirPacket r = SSyncAirPacket.decode(buf);

        helper.assertTrue(r.entityId() == 42 && r.self(), "id and audience must round-trip");
        helper.assertTrue(r.tattooed() && r.headStyle() == HeadStyle.FOREHEAD && r.gliding(),
                "appearance must round-trip");
        helper.assertTrue(r.tierMask() == s.tierMask() && r.strictVow() && r.templeBarred(),
                "owner-only fields must round-trip on the self packet");
        helper.assertTrue(buf.readableBytes() == 0, "decode must consume exactly what encode wrote");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void appearancePacketCarriesNoOwnerOnlyFields(GameTestHelper helper) {
        AirState s = populated(new AirState());
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SSyncAirPacket.encode(SSyncAirPacket.appearance(7, s), buf);
        SSyncAirPacket r = SSyncAirPacket.decode(buf);

        helper.assertFalse(r.self(), "tracker packet is not a self packet");
        helper.assertTrue(r.tattooed(), "trackers must see the tattoos (R-TATTOO)");
        helper.assertTrue(r.tierMask() == 0L && !r.strictVow() && !r.templeBarred(),
                "trackers must not learn another player's tiers, vow or temple bar");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hostilePacketBytesAreClamped(GameTestHelper helper) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(9);
        buf.writeBoolean(true);   // self
        buf.writeBoolean(true);   // tattooed
        buf.writeByte(99);        // no such head style
        buf.writeBoolean(false);  // gliding
        buf.writeLong(-1L);       // all 64 bits set
        buf.writeBoolean(false);
        buf.writeBoolean(false);
        SSyncAirPacket r = SSyncAirPacket.decode(buf);

        helper.assertTrue(r.headStyle() == HeadStyle.NONE, "an out-of-range head style decodes to NONE");
        helper.assertTrue(r.tierMask() == AirState.ALL_TIERS_MASK, "tier bits above 35 are dropped");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void syncOnNetworkedPlayerDoesNotThrow(GameTestHelper helper) {
        AirTestSupport.buildFloor(helper, Blocks.STONE);
        ServerPlayer player = AirTestSupport.networkedPlayer(helper);
        populated(AirTestSupport.airData(player).state());
        com.avatarbending.core.air.AirCapability.sync(player); // must queue silently, not NPE
        helper.succeed();
    }
}
