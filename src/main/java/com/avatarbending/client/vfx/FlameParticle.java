package com.avatarbending.client.vfx;

import com.avatarbending.primitive.ColorRamp;
import com.avatarbending.primitive.CurlNoise;
import com.avatarbending.primitive.FlameCurve;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;

/**
 * One flame ember: an animated soft sprite driven by curl-noise turbulence, additively blended,
 * carrying its own emissive light rather than sampling the block light grid (which would make it
 * go dark at night, wrong for a light source).
 */
public class FlameParticle extends TextureSheetParticle {

    private static final ColorRamp FIRE_RAMP = new ColorRamp(
            new ColorRamp.Stop(0.00f, 1.00f, 0.95f, 0.55f, 0.00f),
            new ColorRamp.Stop(0.10f, 1.00f, 0.85f, 0.30f, 0.95f),
            new ColorRamp.Stop(0.55f, 0.98f, 0.45f, 0.08f, 0.85f),
            new ColorRamp.Stop(1.00f, 0.35f, 0.10f, 0.05f, 0.00f));

    private static final CurlNoise TURBULENCE = new CurlNoise(20260917L);
    private static final double TURBULENCE_STRENGTH = 0.045;

    private final SpriteSet sprites;
    private final float tint;
    private double age = 0;

    protected FlameParticle(ClientLevel level, double x, double y, double z,
                             double dx, double dy, double dz,
                             SpriteSet sprites, float baseScale) {
        super(level, x, y, z, dx, dy, dz);
        this.sprites = sprites;
        this.tint = baseScale;
        this.xd = dx;
        this.yd = dy * 0.6 + 0.02; // flames bias upward regardless of emission direction
        this.zd = dz;
        this.lifetime = 20 + this.random.nextInt(10); // 1.0-1.5s
        this.hasPhysics = false; // a flame ember does not collide with blocks
        this.quadSize = 0.5f * baseScale;
        setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        xo = x; yo = y; zo = z;
        if (age >= lifetime) { remove(); return; }
        age++;

        float lifeFraction = (float) (age / lifetime);
        double[] curl = TURBULENCE.sample(x * 0.6, y * 0.6, z * 0.6, age * 0.05);
        double turbulence = FlameCurve.turbulenceAt(lifeFraction) * TURBULENCE_STRENGTH;

        xd += curl[0] * turbulence;
        yd += curl[1] * turbulence * 0.5; // less vertical churn, or flames would boil upward too fast
        zd += curl[2] * turbulence;
        yd += 0.006; // buoyancy: flames still rise on average despite the churn

        move(xd, yd, zd);
        xd *= 0.96;
        zd *= 0.96;

        quadSize = 0.5f * tint * FlameCurve.scaleAt(lifeFraction);

        float[] rgba = FIRE_RAMP.sample(lifeFraction);
        setColor(rgba[0], rgba[1], rgba[2]);
        setAlpha(rgba[3]);

        setSpriteFromAge(sprites);
    }

    @Override
    public int getLightColor(float partialTick) {
        // Full-bright: this particle IS the light source, so it must not go dark on its own
        // shadowed side or at night. This is the standard "emissive particle" trick in 1.20.1:
        // returning LightTexture.FULL_BRIGHT instead of sampling the level's light layers.
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return AvatarParticleRenderTypes.FLAME_ADDITIVE;
    }
}
