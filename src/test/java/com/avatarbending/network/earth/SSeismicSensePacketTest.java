package com.avatarbending.network.earth;

import com.avatarbending.core.earth.SeismicFidelity;
import com.avatarbending.core.earth.SeismicMarker;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SSeismicSensePacketTest {

    private static FriendlyByteBuf header(int life, int fidelity, int bpm, int count) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeBoolean(true);
        buf.writeVarInt(life);
        buf.writeByte(fidelity);
        buf.writeVarInt(bpm);
        buf.writeVarInt(count);
        return buf;
    }

    @Test
    void roundTripKeepsEveryField() {
        List<SeismicMarker> markers = List.of(
                new SeismicMarker(SeismicMarker.PLAYER, 1.5f, 64f, -3.25f, 0.6f, 1.8f, 12),
                new SeismicMarker(SeismicMarker.CAVITY, -10f, 12f, 7f, 1f, 1f),
                new SeismicMarker(SeismicMarker.HEART, 0f, 70f, 0f, 0.6f, 1.95f, 0));
        SSeismicSensePacket in = new SSeismicSensePacket(true, 15, SeismicFidelity.DEGRADED, 102, markers);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SSeismicSensePacket.encode(in, buf);
        SSeismicSensePacket out = SSeismicSensePacket.decode(buf);
        assertEquals(in, out);
        assertEquals(0, buf.readableBytes());
    }

    @Test
    void encodeCapsTheMarkerCount() {
        List<SeismicMarker> many = new ArrayList<>();
        for (int i = 0; i < 500; i++) many.add(new SeismicMarker(SeismicMarker.HOSTILE, i, 0, 0, 1, 1));
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SSeismicSensePacket.encode(new SSeismicSensePacket(true, 15, many), buf);
        assertEquals(SeismicMarker.MAX_MARKERS, SSeismicSensePacket.decode(buf).markers().size());
    }

    @Test
    void decodeRejectsAnOversizedCount() {
        FriendlyByteBuf buf = header(15, 0, 0, 1_000_000);
        assertThrows(DecoderException.class, () -> SSeismicSensePacket.decode(buf));
    }

    @Test
    void decodeRejectsNaNBadSizesAndBadKinds() {
        FriendlyByteBuf nan = header(15, 0, 0, 1);
        nan.writeByte(SeismicMarker.HOSTILE);
        nan.writeFloat(Float.NaN).writeFloat(0).writeFloat(0).writeFloat(1).writeFloat(1);
        nan.writeVarInt(0);
        assertThrows(DecoderException.class, () -> SSeismicSensePacket.decode(nan));

        FriendlyByteBuf huge = header(15, 0, 0, 1);
        huge.writeByte(SeismicMarker.HOSTILE);
        huge.writeFloat(0).writeFloat(0).writeFloat(0).writeFloat(1e9f).writeFloat(1);
        huge.writeVarInt(0);
        assertThrows(DecoderException.class, () -> SSeismicSensePacket.decode(huge));

        FriendlyByteBuf kind = header(15, 0, 0, 1);
        kind.writeByte(99);
        kind.writeFloat(0).writeFloat(0).writeFloat(0).writeFloat(1).writeFloat(1);
        kind.writeVarInt(0);
        assertThrows(DecoderException.class, () -> SSeismicSensePacket.decode(kind));
    }

    @Test
    void decodeRejectsAnOutOfRangeLifetimeFidelityOrHeartRate() {
        assertThrows(DecoderException.class, () -> SSeismicSensePacket.decode(header(SeismicMarker.MAX_LIFE_TICKS + 1, 0, 0, 0)));
        assertThrows(DecoderException.class, () -> SSeismicSensePacket.decode(header(0, 0, 0, 0)));
        assertThrows(DecoderException.class, () -> SSeismicSensePacket.decode(header(15, 9, 0, 0)));
        assertThrows(DecoderException.class, () -> SSeismicSensePacket.decode(header(15, 0, 100_000, 0)));
    }
}
