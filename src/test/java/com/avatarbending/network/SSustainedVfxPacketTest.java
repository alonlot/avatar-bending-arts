package com.avatarbending.network;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.SustainedEffects;
import com.avatarbending.primitive.VfxRamp;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SSustainedVfxPacketTest {

    private static final ResourceLocation BREATH = new ResourceLocation("avatarbending", "fire_breath");

    private static VfxSpec spec() {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.cone(new Vec3(0, 1.5, 0), new Vec3(0, 0, 1), 20f).count(3).speed(0.4f))
                .ribbon(VfxSpec.Ribbon.anchorTrail(10, 0.35f, 8, VfxRamp.BLUE_FIRE, 1f))
                .heat(new Vec3(0, 1, 2), 0.5f)
                .build();
    }

    private static SSustainedVfxPacket roundTrip(SSustainedVfxPacket msg, FriendlyByteBuf[] keep) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SSustainedVfxPacket.encode(msg, buf);
        keep[0] = buf;
        return SSustainedVfxPacket.decode(buf);
    }

    @Test
    void startAndUpdateRoundTripEveryField() {
        for (SSustainedVfxPacket.Op op : new SSustainedVfxPacket.Op[] {SSustainedVfxPacket.Op.START, SSustainedVfxPacket.Op.UPDATE}) {
            SSustainedVfxPacket msg = new SSustainedVfxPacket(op, 77, 1234, 5678, BREATH, spec());
            FriendlyByteBuf[] buf = new FriendlyByteBuf[1];
            SSustainedVfxPacket back = roundTrip(msg, buf);
            assertEquals(0, buf[0].readableBytes(), "decoder consumed exactly what was written");
            assertEquals(msg, back);
        }
    }

    @Test
    void unanchoredStartRoundTripsTheNoAnchorSentinel() {
        SSustainedVfxPacket msg = new SSustainedVfxPacket(SSustainedVfxPacket.Op.START, 1, 9,
                SustainedEffects.NO_ANCHOR, BREATH, VfxSpec.builder().heat(Vec3.ZERO, 1f).build());
        assertEquals(msg, roundTrip(msg, new FriendlyByteBuf[1]));
    }

    @Test
    void stopIsCheapIdOnly() {
        SSustainedVfxPacket stop = SSustainedVfxPacket.stop(123456);
        FriendlyByteBuf[] buf = new FriendlyByteBuf[1];
        SSustainedVfxPacket back = roundTrip(stop, buf);
        assertEquals(SSustainedVfxPacket.Op.STOP, back.op());
        assertEquals(123456, back.handleId());
        assertNull(back.spec());
        assertTrue(buf[0].writerIndex() <= 4, "op + handle id only, got " + buf[0].writerIndex() + " bytes");
    }

    @Test
    void decodeRejectsAnUnknownOp() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(9);
        buf.writeVarInt(1);
        assertThrows(DecoderException.class, () -> SSustainedVfxPacket.decode(buf));
    }

    @Test
    void decodeRejectsAnInvalidAnchorId() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(SSustainedVfxPacket.Op.START.wireId());
        buf.writeVarInt(1);   // handle
        buf.writeVarInt(5);   // caster
        buf.writeVarInt(-7);  // anchor: only -1 (none) or a real id are meaningful
        // A complete, otherwise valid payload follows, so the anchor check is the ONLY thing
        // that can reject this packet.
        buf.writeResourceLocation(BREATH);
        VfxSpecCodec.write(buf, VfxSpec.builder().heat(Vec3.ZERO, 0.5f).build());
        DecoderException e = assertThrows(DecoderException.class, () -> SSustainedVfxPacket.decode(buf));
        assertTrue(e.getMessage().contains("anchor"), e.getMessage());
    }

    @Test
    void theSpecInsideIsDecodedWithTheBoundedCodec() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(SSustainedVfxPacket.Op.UPDATE.wireId());
        buf.writeVarInt(1);
        buf.writeVarInt(5);
        buf.writeVarInt(SustainedEffects.NO_ANCHOR);
        buf.writeResourceLocation(BREATH);
        buf.writeVarInt(VfxSpec.MAX_EMITTERS + 1);
        assertThrows(DecoderException.class, () -> SSustainedVfxPacket.decode(buf));
    }

    @Test
    void startAndUpdateRequireASpecAndStopNeedsNone() {
        assertThrows(NullPointerException.class, () ->
                new SSustainedVfxPacket(SSustainedVfxPacket.Op.START, 1, 1, -1, BREATH, null));
        assertDoesNotThrow(() -> SSustainedVfxPacket.stop(1));
    }
}
