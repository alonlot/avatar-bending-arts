package com.avatarbending.vfx.water;

import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.WaterParticles;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * One water_drop emission: which {@link VfxRamp} tints the greyscale sprite, its scale and its
 * lifetime. Lives in a common package (loaded by the common particle registry) and imports no
 * client type. {@code ramp} is the ramp's WIRE ID (never an ordinal: other elements append
 * ramps), and an unknown id resolves to {@link VfxRamp#WATER}. Decoding is bounded
 * (CONTROLLER_RULES 4): ramp id normalised, NaN/infinite scale replaced, lifetime capped.
 */
public record WaterDropOptions(int ramp, float scale, int lifetime) implements ParticleOptions {
    public static final float MIN_SCALE = 0.05f;
    public static final float MAX_SCALE = 24f;   // fog-bank sprites are ~10 blocks wide
    public static final int MAX_LIFETIME = 200;

    public static final Codec<WaterDropOptions> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("ramp").forGetter(WaterDropOptions::ramp),
            Codec.FLOAT.fieldOf("scale").forGetter(WaterDropOptions::scale),
            Codec.INT.fieldOf("lifetime").forGetter(WaterDropOptions::lifetime)
    ).apply(i, WaterDropOptions::bounded));

    @SuppressWarnings("deprecation")
    public static final Deserializer<WaterDropOptions> DESERIALIZER = new Deserializer<>() {
        @Override
        public WaterDropOptions fromCommand(ParticleType<WaterDropOptions> type, StringReader reader)
                throws CommandSyntaxException {
            reader.expect(' ');
            int ramp = reader.readInt();
            reader.expect(' ');
            float scale = reader.readFloat();
            reader.expect(' ');
            int lifetime = reader.readInt();
            return bounded(ramp, scale, lifetime);
        }

        @Override
        public WaterDropOptions fromNetwork(ParticleType<WaterDropOptions> type, FriendlyByteBuf buf) {
            return bounded(buf.readVarInt(), buf.readFloat(), buf.readVarInt());
        }
    };

    public static WaterDropOptions of(VfxRamp ramp, float scale, int lifetime) {
        return bounded(ramp.wireId(), scale, lifetime);
    }

    /** Normalises every field: unknown ramp id -> WATER, non-finite scale -> MIN, lifetime 1..MAX. */
    public static WaterDropOptions bounded(int rampWireId, float scale, int lifetime) {
        int r = VfxRamp.byWireId(rampWireId) == null ? VfxRamp.WATER.wireId() : rampWireId;
        float s = Float.isFinite(scale) ? Math.max(MIN_SCALE, Math.min(MAX_SCALE, scale)) : MIN_SCALE;
        int l = Math.max(1, Math.min(MAX_LIFETIME, lifetime));
        return new WaterDropOptions(r, s, l);
    }

    public VfxRamp rampEnum() {
        VfxRamp r = VfxRamp.byWireId(ramp);
        return r == null ? VfxRamp.WATER : r;
    }

    @Override
    public ParticleType<WaterDropOptions> getType() { return WaterParticles.WATER_DROP.get(); }

    @Override
    public void writeToNetwork(FriendlyByteBuf buf) {
        buf.writeVarInt(ramp);
        buf.writeFloat(scale);
        buf.writeVarInt(lifetime);
    }

    @Override
    public String writeToString() {
        return ForgeRegistries.PARTICLE_TYPES.getKey(getType()) + " " + ramp + " " + scale + " " + lifetime;
    }
}
