package com.avatarbending.vfx;

import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.registry.ModParticles;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Locale;

/**
 * Options of every {@link VfxSprite} particle: which sprite, the colour ramp, size, base lifetime,
 * turbulence and self-light - the same knobs as {@link FlameParticleOptions}, so a
 * {@code VfxSpec.Emitter} drives either. Values are clamped on construction, so a bad packet can
 * only ever make a small, short particle.
 */
public record VfxParticleOptions(VfxSprite sprite, VfxRamp ramp, float scale, int lifetime, float turbulence,
                                 float emissive) implements ParticleOptions {

    public VfxParticleOptions {
        if (sprite == null) sprite = VfxSprite.SMOKE;
        if (ramp == null) ramp = sprite.defaultRamp();
        scale = clamp(scale, 0f, 64f, 1f);
        lifetime = Math.max(1, Math.min(FlameParticleOptions.MAX_LIFETIME, lifetime));
        turbulence = clamp(turbulence, 0f, 16f, FlameParticleOptions.DEFAULT_TURBULENCE);
        emissive = clamp(emissive, 0f, 1f, 1f);
    }

    /** The codec of one sprite's particle type (the sprite is the type, not a field). */
    public static Codec<VfxParticleOptions> codec(VfxSprite sprite) {
        return RecordCodecBuilder.create(inst -> inst.group(
                Codec.STRING.xmap(VfxParticleOptions::rampByName, r -> r.name().toLowerCase(Locale.ROOT))
                        .fieldOf("ramp").forGetter(VfxParticleOptions::ramp),
                Codec.FLOAT.fieldOf("scale").forGetter(VfxParticleOptions::scale),
                Codec.INT.fieldOf("lifetime").forGetter(VfxParticleOptions::lifetime),
                Codec.FLOAT.fieldOf("turbulence").forGetter(VfxParticleOptions::turbulence),
                Codec.FLOAT.fieldOf("emissive").forGetter(VfxParticleOptions::emissive)
        ).apply(inst, (ramp, scale, life, turb, em) -> new VfxParticleOptions(sprite, ramp, scale, life, turb, em)));
    }

    @SuppressWarnings("deprecation")
    public static Deserializer<VfxParticleOptions> deserializer(VfxSprite sprite) {
        return new Deserializer<>() {
            @Override
            public VfxParticleOptions fromCommand(ParticleType<VfxParticleOptions> type, StringReader reader)
                    throws CommandSyntaxException {
                reader.expect(' ');
                VfxRamp ramp = rampByName(reader.readUnquotedString());
                reader.expect(' ');
                float scale = reader.readFloat();
                reader.expect(' ');
                int lifetime = reader.readInt();
                reader.expect(' ');
                float turbulence = reader.readFloat();
                reader.expect(' ');
                float emissive = reader.readFloat();
                return new VfxParticleOptions(sprite, ramp, scale, lifetime, turbulence, emissive);
            }

            @Override
            public VfxParticleOptions fromNetwork(ParticleType<VfxParticleOptions> type, FriendlyByteBuf buf) {
                VfxRamp ramp = VfxRamp.byWireId(buf.readVarInt());
                return new VfxParticleOptions(sprite, ramp, buf.readFloat(), buf.readVarInt(), buf.readFloat(),
                        buf.readFloat());
            }
        };
    }

    @Override
    public ParticleType<VfxParticleOptions> getType() {
        return ModParticles.type(sprite);
    }

    @Override
    public void writeToNetwork(FriendlyByteBuf buf) {
        buf.writeVarInt(ramp.wireId());
        buf.writeFloat(scale);
        buf.writeVarInt(lifetime);
        buf.writeFloat(turbulence);
        buf.writeFloat(emissive);
    }

    @Override
    public String writeToString() {
        return ForgeRegistries.PARTICLE_TYPES.getKey(getType()) + " " + ramp.name().toLowerCase(Locale.ROOT) + " "
                + scale + " " + lifetime + " " + turbulence + " " + emissive;
    }

    private static VfxRamp rampByName(String name) {
        for (VfxRamp r : VfxRamp.values()) {
            if (r.name().equalsIgnoreCase(name)) return r;
        }
        return VfxRamp.FIRE;
    }

    private static float clamp(float v, float min, float max, float fallback) {
        if (!Float.isFinite(v)) return fallback;
        return Math.max(min, Math.min(max, v));
    }
}
