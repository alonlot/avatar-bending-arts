package com.avatarbending.client.vfx;

import com.avatarbending.primitive.ColorRamp;
import com.avatarbending.primitive.CurlNoise;
import com.avatarbending.primitive.FlameCurve;
import com.avatarbending.vfx.FlameParticleOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;

/**
 * One flame ember: an animated soft sprite driven by curl-noise turbulence, additively blended.
 *
 * <p>Plan 1D task F3:
 * <ul>
 *   <li>Amendment C - colour comes ONLY from the {@link com.avatarbending.primitive.VfxRamp} named
 *       in its {@link FlameParticleOptions} (the sprite sheet is greyscale), so a BLUE_FIRE
 *       emission really renders blue. The FIRE stops that used to be hard-coded here moved,
 *       unchanged, to {@code VfxRamp.FIRE}.</li>
 *   <li>Amendment H - this class used to declare its own {@code double age}, shadowing
 *       {@code Particle.age}; {@code setSpriteFromAge} reads the inherited int, which therefore
 *       never advanced, freezing any multi-sprite set on frame 0. It now uses the inherited
 *       field. (flame_ember.json currently lists one animated atlas sprite, so the freeze was not
 *       yet visible - it would have been the moment a second sprite was added.)</li>
 *   <li>Lifetime, turbulence strength and self-light come from the options too.</li>
 * </ul>
 */
public class FlameParticle extends TextureSheetParticle {

    private static final CurlNoise TURBULENCE = new CurlNoise(20260917L);

    private final SpriteSet sprites;
    private final float baseScale;
    private final ColorRamp ramp;
    private final double turbulenceStrength;
    private final int packedEmissive;
    private final boolean fullBright;
    private final boolean flat;

    protected FlameParticle(ClientLevel level, double x, double y, double z,
                             double dx, double dy, double dz,
                             SpriteSet sprites, FlameParticleOptions options) {
        super(level, x, y, z, dx, dy, dz);
        this.sprites = sprites;
        this.baseScale = options.scale();
        this.ramp = options.ramp().ramp();
        this.flat = options.ramp().flat();
        this.turbulenceStrength = options.turbulence();
        int emissiveLevel = Math.round(options.emissive() * 15f);
        this.fullBright = emissiveLevel >= 15;
        this.packedEmissive = LightTexture.pack(emissiveLevel, emissiveLevel);
        this.xd = dx;
        this.yd = dy * 0.6 + 0.02; // flames bias upward regardless of emission direction
        this.zd = dz;
        // Base + up to 50% jitter; the Plan 1B default (base 20) reproduces its 20-29 ticks.
        int base = options.lifetime();
        this.lifetime = base + this.random.nextInt(Math.max(1, base / 2));
        this.hasPhysics = false; // a flame ember does not collide with blocks
        this.quadSize = 0.5f * baseScale;
        applyRamp(0f);
        setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        xo = x; yo = y; zo = z;
        if (age >= lifetime) { remove(); return; }
        age++; // the inherited Particle.age - see amendment H above

        float lifeFraction = age / (float) lifetime;
        double[] curl = TURBULENCE.sample(x * 0.6, y * 0.6, z * 0.6, age * 0.05);
        double turbulence = FlameCurve.turbulenceAt(lifeFraction) * turbulenceStrength;

        xd += curl[0] * turbulence;
        yd += curl[1] * turbulence * 0.5; // less vertical churn, or flames would boil upward too fast
        zd += curl[2] * turbulence;
        yd += 0.006; // buoyancy: flames still rise on average despite the churn

        move(xd, yd, zd);
        xd *= 0.96;
        zd *= 0.96;

        quadSize = 0.5f * baseScale * FlameCurve.scaleAt(lifeFraction);
        applyRamp(lifeFraction);
        setSpriteFromAge(sprites);
    }

    private void applyRamp(float lifeFraction) {
        float[] rgba = ramp.sample(lifeFraction);
        setColor(rgba[0], rgba[1], rgba[2]);
        setAlpha(rgba[3]);
    }

    @Override
    public int getLightColor(float partialTick) {
        // Emissive: at full emission this particle IS the light source and must not go dark on
        // its shadowed side or at night (LightTexture.FULL_BRIGHT, the Plan 1B behaviour). Lower
        // emission raises the world light to at least that level instead.
        if (fullBright) return LightTexture.FULL_BRIGHT;
        int world = super.getLightColor(partialTick);
        return LightTexture.pack(
                Math.max(LightTexture.block(world), LightTexture.block(packedEmissive)),
                Math.max(LightTexture.sky(world), LightTexture.sky(packedEmissive)));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return flat ? AvatarParticleRenderTypes.VFX_FLAT : AvatarParticleRenderTypes.VFX_EMISSIVE;
    }

    /** Also lends a soft glow to the bloom buffer (VFX engine upgrade); a no-op without bloom. */
    @Override
    public void render(com.mojang.blaze3d.vertex.VertexConsumer consumer, net.minecraft.client.Camera camera,
                       float partialTick) {
        super.render(consumer, camera, partialTick);
        if (fullBright) {
            double px = net.minecraft.util.Mth.lerp(partialTick, xo, x);
            double py = net.minecraft.util.Mth.lerp(partialTick, yo, y);
            double pz = net.minecraft.util.Mth.lerp(partialTick, zo, z);
            VfxDrawQueue.glowSprite(px, py, pz, quadSize * 1.4, rCol, gCol, bCol, alpha * (flat ? 0.08f : 0.3f));
        }
    }
}
