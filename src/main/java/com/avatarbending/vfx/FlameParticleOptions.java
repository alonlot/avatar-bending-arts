package com.avatarbending.vfx;

import com.avatarbending.primitive.VfxRamp;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;

import java.util.Locale;

/**
 * Per-emission parameters of one {@code avatarbending:flame_ember} particle: which colour ramp
 * it samples over its life, its size, base lifetime, curl-noise turbulence and self-light.
 *
 * <p>Plan 1D task F3 amendment C: this used to carry raw r/g/b that the provider silently
 * discarded (colour came only from the particle's hard-coded FIRE ramp, and the sprite baked
 * orange in on top), so blue fire could not exist. It now carries the {@link VfxRamp} id and the
 * particle samples THAT ramp over a greyscale sprite.
 *
 * <p>Amendment I: lives in the common {@code com.avatarbending.vfx} package, not under
 * {@code client}, because common code loads it ({@code ModParticles} on both sides). It must never
 * import a client type; {@code ClientBoundaryTest} scans this package.
 *
 * @param lifetime base life in ticks; the particle adds up to 50% random on top.
 * @param emissive 0 = lit by the world, 1 = full bright.
 */
public record FlameParticleOptions(VfxRamp ramp, float scale, int lifetime, float turbulence,
                                   float emissive) implements ParticleOptions {

    public static final int MAX_LIFETIME = 400;
    public static final float DEFAULT_TURBULENCE = 0.045f;

    public FlameParticleOptions {
        if (ramp == null) ramp = VfxRamp.FIRE;
        scale = finiteClamp(scale, 0f, 64f, 1f);
        lifetime = Math.max(1, Math.min(MAX_LIFETIME, lifetime));
        turbulence = finiteClamp(turbulence, 0f, 16f, DEFAULT_TURBULENCE);
        emissive = finiteClamp(emissive, 0f, 1f, 1f);
    }

    public static final Codec<FlameParticleOptions> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.STRING.xmap(FlameParticleOptions::rampByName, r -> r.name().toLowerCase(Locale.ROOT))
                    .fieldOf("ramp").forGetter(FlameParticleOptions::ramp),
            Codec.FLOAT.fieldOf("scale").forGetter(FlameParticleOptions::scale),
            Codec.INT.fieldOf("lifetime").forGetter(FlameParticleOptions::lifetime),
            Codec.FLOAT.fieldOf("turbulence").forGetter(FlameParticleOptions::turbulence),
            Codec.FLOAT.fieldOf("emissive").forGetter(FlameParticleOptions::emissive)
    ).apply(inst, FlameParticleOptions::new));

    /** {@code /particle avatarbending:flame_ember <ramp> <scale> <lifetime> <turbulence> <emissive>} */
    public static final Deserializer<FlameParticleOptions> DESERIALIZER = new Deserializer<>() {
        @Override
        public FlameParticleOptions fromCommand(ParticleType<FlameParticleOptions> type, StringReader reader)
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
            return new FlameParticleOptions(ramp, scale, lifetime, turbulence, emissive);
        }

        @Override
        public FlameParticleOptions fromNetwork(ParticleType<FlameParticleOptions> type, FriendlyByteBuf buf) {
            // Bounded: unknown ramp ids fall back to FIRE; the constructor clamps everything else.
            VfxRamp ramp = VfxRamp.byWireId(buf.readVarInt());
            return new FlameParticleOptions(ramp, buf.readFloat(), buf.readVarInt(), buf.readFloat(),
                    buf.readFloat());
        }
    };

    @Override
    public ParticleType<FlameParticleOptions> getType() {
        return com.avatarbending.registry.ModParticles.FLAME_EMBER.get();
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
        return net.minecraftforge.registries.ForgeRegistries.PARTICLE_TYPES.getKey(getType())
                + " " + ramp.name().toLowerCase(Locale.ROOT) + " " + scale + " " + lifetime
                + " " + turbulence + " " + emissive;
    }

    private static VfxRamp rampByName(String name) {
        for (VfxRamp r : VfxRamp.values()) {
            if (r.name().equalsIgnoreCase(name)) return r;
        }
        return VfxRamp.FIRE;
    }

    private static float finiteClamp(float v, float min, float max, float fallback) {
        if (!Float.isFinite(v)) return fallback;
        return Math.max(min, Math.min(max, v));
    }
}
