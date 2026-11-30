package com.avatarbending.vfx.air;

import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.AirParticles;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;

/**
 * One air particle: which {@link AirSprite} (fixed by the particle type), which {@link VfxRamp}
 * tints it (by WIRE ID, never an ordinal), its scale and lifetime. Common code: no client types.
 * Decoding is bounded (CONTROLLER_RULES 4): unknown ramp id -> AIR, non-finite scale -> MIN,
 * lifetime 1..MAX.
 */
public record AirParticleOptions(AirSprite sprite, int ramp, float scale, int lifetime) implements ParticleOptions {
    public static final float MIN_SCALE = 0.05f;
    public static final float MAX_SCALE = 6f;
    public static final int MAX_LIFETIME = 200;

    public static AirParticleOptions of(AirSprite sprite, VfxRamp ramp, float scale, int lifetime) {
        return bounded(sprite, ramp.wireId(), scale, lifetime);
    }

    public static AirParticleOptions bounded(AirSprite sprite, int rampWireId, float scale, int lifetime) {
        int r = VfxRamp.byWireId(rampWireId) == null ? VfxRamp.AIR.wireId() : rampWireId;
        float s = Float.isFinite(scale) ? Math.max(MIN_SCALE, Math.min(MAX_SCALE, scale)) : MIN_SCALE;
        int l = Math.max(1, Math.min(MAX_LIFETIME, lifetime));
        return new AirParticleOptions(sprite, r, s, l);
    }

    public VfxRamp rampEnum() {
        VfxRamp r = VfxRamp.byWireId(ramp);
        return r == null ? VfxRamp.AIR : r;
    }

    public static Codec<AirParticleOptions> codec(AirSprite sprite) {
        return RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("ramp").forGetter(AirParticleOptions::ramp),
                Codec.FLOAT.fieldOf("scale").forGetter(AirParticleOptions::scale),
                Codec.INT.fieldOf("lifetime").forGetter(AirParticleOptions::lifetime)
        ).apply(i, (r, s, l) -> bounded(sprite, r, s, l)));
    }

    @SuppressWarnings("deprecation")
    public static Deserializer<AirParticleOptions> deserializer(AirSprite sprite) {
        return new Deserializer<>() {
            @Override
            public AirParticleOptions fromCommand(ParticleType<AirParticleOptions> type, StringReader reader)
                    throws CommandSyntaxException {
                reader.expect(' ');
                int ramp = reader.readInt();
                reader.expect(' ');
                float scale = reader.readFloat();
                reader.expect(' ');
                int lifetime = reader.readInt();
                return bounded(sprite, ramp, scale, lifetime);
            }

            @Override
            public AirParticleOptions fromNetwork(ParticleType<AirParticleOptions> type, FriendlyByteBuf buf) {
                return bounded(sprite, buf.readVarInt(), buf.readFloat(), buf.readVarInt());
            }
        };
    }

    @Override
    public ParticleType<AirParticleOptions> getType() { return AirParticles.type(sprite); }

    @Override
    public void writeToNetwork(FriendlyByteBuf buf) {
        buf.writeVarInt(ramp);
        buf.writeFloat(scale);
        buf.writeVarInt(lifetime);
    }

    @Override
    public String writeToString() {
        return sprite.id() + " " + ramp + " " + scale + " " + lifetime;
    }
}
