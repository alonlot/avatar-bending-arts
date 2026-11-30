package com.avatarbending.network.air;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Pure codec tests for {@link SAirCuePacket}: a fixed 9-byte payload, bounded on decode. */
class SAirCuePacketTest {

    private static SAirCuePacket roundTrip(SAirCuePacket in) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SAirCuePacket.encode(in, buf);
        assertEquals(9, buf.readableBytes(), "fixed size");
        return SAirCuePacket.decode(buf);
    }

    @Test
    void sensibleValuesSurviveTheWire() {
        assertEquals(new SAirCuePacket(-135.5f, 0.6f, true), roundTrip(new SAirCuePacket(-135.5f, 0.6f, true)));
        assertEquals(new SAirCuePacket(90f, 0f, false), roundTrip(new SAirCuePacket(90f, 0f, false)));
    }

    @Test
    void nonFiniteFloatsBecomeZero() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeFloat(Float.NaN);
        buf.writeFloat(Float.POSITIVE_INFINITY);
        buf.writeBoolean(true);
        SAirCuePacket r = SAirCuePacket.decode(buf);
        assertEquals(0f, r.relativeYaw());
        assertEquals(0f, r.intensity());
        assertTrue(r.projectile());
    }

    @Test
    void outOfRangeValuesAreClamped() {
        SAirCuePacket r = roundTrip(new SAirCuePacket(9999f, 7f, false));
        assertEquals(180f, r.relativeYaw());
        assertEquals(1f, r.intensity());
        SAirCuePacket n = roundTrip(new SAirCuePacket(-9999f, -7f, false));
        assertEquals(-180f, n.relativeYaw());
        assertEquals(0f, n.intensity());
    }
}
