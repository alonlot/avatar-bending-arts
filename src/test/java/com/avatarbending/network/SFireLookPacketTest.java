package com.avatarbending.network;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SFireLookPacketTest {

    @Test
    void roundTripsTheEntityAndItsColour() {
        for (SFireLookPacket msg : new SFireLookPacket[] {new SFireLookPacket(42, true), new SFireLookPacket(7, false)}) {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            SFireLookPacket.encode(msg, buf);
            assertEquals(msg, SFireLookPacket.decode(buf));
            assertEquals(0, buf.readableBytes());
        }
    }
}
