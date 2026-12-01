package com.avatarbending.network.water;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SIceDodgingMarkPacketTest {
    private static SIceDodgingMarkPacket wire(int id, String mark) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(id);
        buf.writeUtf(mark);
        return SIceDodgingMarkPacket.decode(buf);
    }

    @Test
    void aRealMarkRoundTrips() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SIceDodgingMarkPacket.encode(new SIceDodgingMarkPacket(42, "trusted"), buf);
        assertEquals(new SIceDodgingMarkPacket(42, "trusted"), SIceDodgingMarkPacket.decode(buf));
        assertEquals(0, buf.readableBytes());
    }

    @Test
    void anUnknownMarkDecodesToNoMark() {
        assertEquals("", wire(7, "cowardly").mark());
        assertEquals("", wire(7, "<b>wise</b>").mark());
    }

    @Test
    void anOverlongMarkIsRefusedByTheBoundedDecoder() {
        assertThrows(RuntimeException.class, () -> wire(7, "x".repeat(64)));
    }
}
