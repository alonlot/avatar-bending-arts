package com.avatarbending.network;

import com.avatarbending.primitive.AnimationPhase;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Ruling P8: the new packets round-trip and their decoders are bounded. */
class AnimationPacketCodecTest {

    private static FriendlyByteBuf buf() {
        return new FriendlyByteBuf(Unpooled.buffer());
    }

    @Test
    void animationPacketRoundTripsEveryPhase() {
        for (AnimationPhase phase : AnimationPhase.values()) {
            FriendlyByteBuf buf = buf();
            var msg = new SPlayAnimationPacket(1234, "avatarbending:fire_fists", phase);
            SPlayAnimationPacket.encode(msg, buf);
            assertEquals(msg, SPlayAnimationPacket.decode(buf));
            assertEquals(0, buf.readableBytes());
        }
    }

    @Test
    void animationPacketRejectsAnOutOfRangePhaseOrdinal() {
        for (int bad : new int[] {-1, AnimationPhase.values().length, 1_000_000}) {
            FriendlyByteBuf buf = buf();
            buf.writeVarInt(7);
            buf.writeUtf("avatarbending:fire_fists", 128);
            buf.writeVarInt(bad);
            assertThrows(RuntimeException.class, () -> SPlayAnimationPacket.decode(buf),
                    "phase ordinal " + bad + " must be rejected");
        }
    }

    @Test
    void animationPacketRejectsAnOverlongAbilityId() {
        FriendlyByteBuf buf = buf();
        buf.writeVarInt(7);
        buf.writeUtf("x".repeat(129), 32767);
        buf.writeVarInt(0);
        assertThrows(RuntimeException.class, () -> SPlayAnimationPacket.decode(buf));
    }

    @Test
    void beginChargeRoundTrips() {
        FriendlyByteBuf buf = buf();
        var msg = new CBeginChargePacket("avatarbending:fire_fists");
        CBeginChargePacket.encode(msg, buf);
        assertEquals(msg, CBeginChargePacket.decode(buf));
        assertEquals(0, buf.readableBytes());
    }

    @Test
    void beginChargeRejectsAnOverlongAbilityId() {
        FriendlyByteBuf buf = buf();
        buf.writeUtf("x".repeat(129), 32767);
        assertThrows(RuntimeException.class, () -> CBeginChargePacket.decode(buf));
    }

    @Test
    void cancelChargeRoundTrips() {
        FriendlyByteBuf buf = buf();
        var msg = new CCancelChargePacket("avatarbending:fire_fists");
        CCancelChargePacket.encode(msg, buf);
        assertEquals(msg, CCancelChargePacket.decode(buf));
        assertEquals(0, buf.readableBytes());
    }

    @Test
    void cancelChargeRejectsAnOverlongAbilityId() {
        FriendlyByteBuf buf = buf();
        buf.writeUtf("x".repeat(129), 32767);
        assertThrows(RuntimeException.class, () -> CCancelChargePacket.decode(buf));
    }
}
