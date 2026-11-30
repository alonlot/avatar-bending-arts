package com.avatarbending.vfx.water;

import com.avatarbending.primitive.VfxRamp;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** CONTROLLER_RULES: bounded decoders - clamp counts, reject NaN/infinite floats, cap lifetimes. */
class WaterDropOptionsTest {
    @Test
    void networkRoundTripCarriesTheWireIdNotTheOrdinal() {
        WaterDropOptions o = WaterDropOptions.of(VfxRamp.ICE, 1.5f, 30);
        assertEquals(VfxRamp.ICE.wireId(), o.ramp());
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        o.writeToNetwork(buf);
        WaterDropOptions back = WaterDropOptions.DESERIALIZER.fromNetwork(null, buf);
        assertEquals(o, back);
        assertSame(VfxRamp.ICE, back.rampEnum());
    }

    @Test
    void decoderClampsHostileValues() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(9999);
        buf.writeFloat(Float.NaN);
        buf.writeVarInt(1_000_000);
        WaterDropOptions o = WaterDropOptions.DESERIALIZER.fromNetwork(null, buf);
        assertEquals(VfxRamp.WATER.wireId(), o.ramp(), "unknown ramp wire id falls back to WATER");
        assertSame(VfxRamp.WATER, o.rampEnum());
        assertEquals(WaterDropOptions.MIN_SCALE, o.scale(), 1e-6, "NaN scale replaced by the minimum");
        assertEquals(WaterDropOptions.MAX_LIFETIME, o.lifetime(), "lifetime capped");
    }

    @Test
    void decoderRejectsInfinityAndNegativeLifetime() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(-5);
        buf.writeFloat(Float.POSITIVE_INFINITY);
        buf.writeVarInt(-3);
        WaterDropOptions o = WaterDropOptions.DESERIALIZER.fromNetwork(null, buf);
        assertEquals(VfxRamp.WATER.wireId(), o.ramp());
        assertEquals(WaterDropOptions.MIN_SCALE, o.scale(), 1e-6);
        assertEquals(1, o.lifetime());
    }

    @Test
    void anotherElementsRampIsStillAValidWaterDropTint() {
        // Wire ids are what travels; a ramp from another element (e.g. FIRE, id 0) must survive.
        WaterDropOptions o = WaterDropOptions.bounded(VfxRamp.FIRE.wireId(), 1f, 10);
        assertSame(VfxRamp.FIRE, o.rampEnum());
    }
}
