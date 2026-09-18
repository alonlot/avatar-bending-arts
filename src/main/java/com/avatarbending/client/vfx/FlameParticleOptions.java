package com.avatarbending.client.vfx;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;

/**
 * The colour and scale of one flame emission, chosen per element/ability (blue fire at Fire's
 * mastery gate, orange for the common case). Carried from server to client by
 * ServerLevel.sendParticles.
 */
public record FlameParticleOptions(float r, float g, float b, float scale) implements ParticleOptions {

    public static final Codec<FlameParticleOptions> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.FLOAT.fieldOf("r").forGetter(FlameParticleOptions::r),
            Codec.FLOAT.fieldOf("g").forGetter(FlameParticleOptions::g),
            Codec.FLOAT.fieldOf("b").forGetter(FlameParticleOptions::b),
            Codec.FLOAT.fieldOf("scale").forGetter(FlameParticleOptions::scale)
    ).apply(inst, FlameParticleOptions::new));

    public static final Deserializer<FlameParticleOptions> DESERIALIZER = new Deserializer<>() {
        @Override
        public FlameParticleOptions fromCommand(ParticleType<FlameParticleOptions> type, StringReader reader)
                throws CommandSyntaxException {
            reader.expect(' ');
            float r = (float) reader.readDouble();
            reader.expect(' ');
            float g = (float) reader.readDouble();
            reader.expect(' ');
            float b = (float) reader.readDouble();
            reader.expect(' ');
            float scale = (float) reader.readDouble();
            return new FlameParticleOptions(r, g, b, scale);
        }

        @Override
        public FlameParticleOptions fromNetwork(ParticleType<FlameParticleOptions> type, FriendlyByteBuf buf) {
            return new FlameParticleOptions(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat());
        }
    };

    @Override
    public ParticleType<FlameParticleOptions> getType() {
        return com.avatarbending.registry.ModParticles.FLAME_EMBER.get();
    }

    @Override
    public void writeToNetwork(FriendlyByteBuf buf) {
        buf.writeFloat(r);
        buf.writeFloat(g);
        buf.writeFloat(b);
        buf.writeFloat(scale);
    }

    @Override
    public String writeToString() {
        return net.minecraftforge.registries.ForgeRegistries.PARTICLE_TYPES.getKey(getType())
                + " " + r + " " + g + " " + b + " " + scale;
    }

    /** A warm orange-yellow default, used when an ability does not specify a colour. */
    public static FlameParticleOptions defaultFire(float scale) {
        return new FlameParticleOptions(1.0f, 0.55f, 0.15f, scale);
    }

    // BlockStateParser import retained for parity with vanilla deserializers that parse block
    // arguments; unused here since this particle takes no block state.
    static { assert BlockStateParser.class != null; }
}
