package com.avatarbending.client.water;

import com.avatarbending.primitive.ColorRamp;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.water.WaterDropOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import org.jetbrains.annotations.Nullable;

/**
 * One water droplet / wisp of mist. The sprite sheet is greyscale; colour and alpha come only from
 * the emitter's ramp (1B Amendment C), sampled over life each client tick (time advances on the
 * 20 Hz tick, never per frame - CONTROLLER_RULES). Translucent, not additive, and lit by the world:
 * water reflects light, it does not emit it. Uses the inherited {@code Particle.age} - no shadowing
 * field (1B Amendment H).
 */
public class WaterDropParticle extends TextureSheetParticle {
    private final SpriteSet sprites;
    private final ColorRamp ramp;
    private final float baseSize;
    private final VfxRamp rampEnum;

    protected WaterDropParticle(ClientLevel level, double x, double y, double z,
                                double dx, double dy, double dz, SpriteSet sprites, WaterDropOptions options) {
        super(level, x, y, z, dx, dy, dz);
        this.rampEnum = options.rampEnum();
        this.sprites = sprites;
        this.ramp = rampEnum.ramp();
        this.baseSize = 0.22f * options.scale();
        this.xd = dx;
        this.yd = dy;
        this.zd = dz;
        this.lifetime = options.lifetime();
        this.hasPhysics = false;
        this.gravity = rampEnum == VfxRamp.VAPOR ? -0.02f : rampEnum == VfxRamp.VAPOR_FOG ? -0.002f : 0.05f;
        this.friction = 0.92f;
        this.quadSize = baseSize;
        tint();
        setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (!isAlive()) return;
        tint();
        setSpriteFromAge(sprites);
    }

    private void tint() {
        float life = lifetime <= 0 ? 1f : Math.min(1f, age / (float) lifetime);
        float[] rgba = ramp.sample(life);
        setColor(rgba[0], rgba[1], rgba[2]);
        setAlpha(rgba[3]);
        quadSize = baseSize * (1f + 0.4f * life);
    }

    /** The fog bank is lit by the open sky wherever a sprite drifts (never the dark patches of a sprite sunk in the floor). */
    @Override
    protected int getLightColor(float partialTick) {
        int light = super.getLightColor(partialTick);
        if (rampEnum != VfxRamp.VAPOR_FOG) return light;
        int sky = Math.max((light >> 20) & 15, 13);
        int block = (light >> 4) & 15;
        return (sky << 20) | (block << 4);
    }

    @Override
    public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }

    public record Provider(SpriteSet sprites) implements ParticleProvider<WaterDropOptions> {
        @Nullable
        @Override
        public Particle createParticle(WaterDropOptions options, ClientLevel level, double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new WaterDropParticle(level, x, y, z, dx, dy, dz, sprites, options);
        }
    }
}
