package com.avatarbending.network.earth;

import com.avatarbending.core.earth.EarthGrip;
import com.avatarbending.core.earth.EarthStatus;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Pure codec tests for {@link SEarthStatusPacket}: bounded on decode. */
class SEarthStatusPacketTest {

    @Test
    void statusesAndGripSurviveTheWire() {
        SEarthStatusPacket in = new SEarthStatusPacket(42,
                EarthStatus.ROCK_SHOES.bit() | EarthStatus.MAGNETIZATION.bit(), EarthGrip.CEILING);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SEarthStatusPacket.encode(in, buf);
        assertEquals(in, SEarthStatusPacket.decode(buf));
    }

    @Test
    void undeclaredBitsAndUnknownGripsAreDropped() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(7);
        buf.writeVarInt(EarthStatus.ROCK_SHOES.bit() | (1 << 29));
        buf.writeByte(99);
        SEarthStatusPacket r = SEarthStatusPacket.decode(buf);
        assertEquals(EarthStatus.ROCK_SHOES.bit(), r.mask());
        assertEquals(EarthGrip.NONE, r.grip());
    }
}
