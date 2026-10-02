package com.avatarbending.network;

import com.avatarbending.ability.VfxSpec;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Ruling R29: the cast-start flag survives the wire, in both states. */
class SPlayVfxPacketCodecTest {

    private static VfxSpec spec() {
        return VfxSpec.builder()
                .emitter(VfxSpec.Emitter.point(new Vec3(1, 2, 3)).sprite(VfxSpec.FLAME_EMBER).count(4))
                .build();
    }

    private static SPlayVfxPacket roundTrip(SPlayVfxPacket msg) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SPlayVfxPacket.encode(msg, buf);
        SPlayVfxPacket back = SPlayVfxPacket.decode(buf);
        assertEquals(0, buf.readableBytes());
        return back;
    }

    @Test
    void castStartFlagRoundTripsTrueAndFalse() {
        ResourceLocation id = new ResourceLocation("avatarbending", "fire_fists");
        assertTrue(roundTrip(new SPlayVfxPacket(5, id, spec(), true)).castStart());
        assertFalse(roundTrip(new SPlayVfxPacket(5, id, spec(), false)).castStart());
        assertEquals(5, roundTrip(new SPlayVfxPacket(5, id, spec(), false)).casterId());
    }
}
