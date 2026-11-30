package com.avatarbending.network.air;

import com.avatarbending.core.air.AirState;
import com.avatarbending.core.air.HeadStyle;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Pure codec tests for {@link SSyncAirPacket}: no game needed, only a byte buffer. */
class SSyncAirPacketTest {

    private static AirState populated() {
        AirState s = new AirState();
        s.setAttachment(33f);
        s.clearTier(0);
        s.clearTier(20);
        s.setTattooed(true);
        s.setHeadStyle(HeadStyle.FOREHEAD);
        s.setStrictVow(true);
        s.setTempleBarred(true);
        s.setGliding(true);
        return s;
    }

    /** Hostile self packet: only the head byte and the mask vary. */
    private static SSyncAirPacket decodeHostile(int headByte, long mask) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(9);
        buf.writeBoolean(true);   // self
        buf.writeBoolean(true);   // tattooed
        buf.writeByte(headByte);
        buf.writeBoolean(false);  // gliding
        buf.writeLong(mask);
        buf.writeBoolean(false);  // vow
        buf.writeBoolean(false);  // temple bar
        return SSyncAirPacket.decode(buf);
    }

    @Test
    void selfPacketRoundTripsEveryField() {
        AirState s = populated();
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SSyncAirPacket.encode(SSyncAirPacket.self(42, s), buf);
        SSyncAirPacket r = SSyncAirPacket.decode(buf);

        assertEquals(42, r.entityId());
        assertTrue(r.self(), "audience must round-trip");
        assertTrue(r.tattooed());
        assertEquals(HeadStyle.FOREHEAD, r.headStyle());
        assertTrue(r.gliding());
        assertEquals(s.tierMask(), r.tierMask(), "owner-only tier mask must round-trip on the self packet");
        assertTrue(r.strictVow());
        assertTrue(r.templeBarred());
        assertEquals(0, buf.readableBytes(), "decode must consume exactly what encode wrote");
    }

    @Test
    void appearancePacketCarriesNoOwnerOnlyFields() {
        AirState s = populated();
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SSyncAirPacket.encode(SSyncAirPacket.appearance(7, s), buf);
        SSyncAirPacket r = SSyncAirPacket.decode(buf);

        assertFalse(r.self(), "tracker packet is not a self packet");
        assertTrue(r.tattooed(), "trackers must see the tattoos (R-TATTOO)");
        assertEquals(HeadStyle.FOREHEAD, r.headStyle());
        assertTrue(r.gliding());
        assertEquals(0L, r.tierMask(), "trackers must not learn another player's tiers");
        assertFalse(r.strictVow(), "trackers must not learn another player's vow");
        assertFalse(r.templeBarred(), "trackers must not learn another player's temple bar");
        assertEquals(0, buf.readableBytes());
    }

    @Test
    void appearancePacketIsSmallerThanTheSelfPacket() {
        AirState s = populated();
        FriendlyByteBuf self = new FriendlyByteBuf(Unpooled.buffer());
        FriendlyByteBuf appearance = new FriendlyByteBuf(Unpooled.buffer());
        SSyncAirPacket.encode(SSyncAirPacket.self(7, s), self);
        SSyncAirPacket.encode(SSyncAirPacket.appearance(7, s), appearance);
        assertTrue(appearance.readableBytes() < self.readableBytes(),
                "the owner-only fields must not be on the wire for trackers");
    }

    @Test
    void outOfRangeHeadOrdinalsDecodeToNoneInBothDirections() {
        assertEquals(HeadStyle.NONE, decodeHostile(99, 0L).headStyle(), "above range");
        assertEquals(HeadStyle.NONE, decodeHostile(HeadStyle.values().length, 0L).headStyle(), "first past the end");
        assertEquals(HeadStyle.NONE, decodeHostile(-1, 0L).headStyle(), "negative ordinal must not throw");
        assertEquals(HeadStyle.NONE, decodeHostile(Byte.MIN_VALUE, 0L).headStyle());
        assertEquals(HeadStyle.SHAVED, decodeHostile(HeadStyle.SHAVED.ordinal(), 0L).headStyle(),
                "in-range ordinals still decode");
    }

    @Test
    void tierMaskBitsAboveThirtyFiveAreDropped() {
        assertEquals(AirState.ALL_TIERS_MASK, decodeHostile(0, -1L).tierMask(), "all 64 bits set keeps only 36");
        assertEquals(0L, decodeHostile(0, 1L << AirState.TIER_COUNT).tierMask(), "bit 36 alone is dropped");
        assertEquals(0L, decodeHostile(0, Long.MIN_VALUE).tierMask(), "bit 63 alone is dropped");
        assertEquals(1L << 35, decodeHostile(0, (1L << 35) | (1L << 40)).tierMask(), "bit 35 survives, 40 does not");
    }
}
