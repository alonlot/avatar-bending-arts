package com.avatarbending.client.vfx;

import com.avatarbending.primitive.ColorRamp;
import com.avatarbending.primitive.CurlNoise;
import com.avatarbending.primitive.vfx.Billboards;
import com.avatarbending.primitive.vfx.View;
import com.avatarbending.vfx.VfxParticleOptions;
import com.avatarbending.vfx.VfxSprite;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * One particle of a {@link VfxSprite} sheet (VFX engine upgrade). Each sprite has its own motion
 * profile: smoke rises, swells and thins; embers drift up on curl-noise heat and flicker; sparks
 * fly as velocity-stretched streaks, fall and bounce; a flash pops and fades; spray and debris fall
 * under gravity; mist and dust drift and spread; wind streaks follow their velocity. Colour and
 * alpha come from the options' ramp over the particle's life. Emissive sprites are drawn with the
 * vfx_particle shader and lend a glow to the bloom; the rest are lit by the world and alpha blended.
 */
public class VfxParticle extends TextureSheetParticle {

    private static final CurlNoise TURBULENCE = new CurlNoise(20261130L);

    private final VfxSprite kind;
    private final SpriteSet sprites;
    private final ColorRamp ramp;
    private final boolean flat;
    private final float baseSize;
    private final double turbulence;
    private final boolean emissive;
    private final float spin;
    private final float flickerPhase;

    protected VfxParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz,
                          SpriteSet sprites, VfxParticleOptions o) {
        super(level, x, y, z, dx, dy, dz);
        this.kind = o.sprite();
        this.sprites = sprites;
        this.ramp = o.ramp().ramp();
        this.flat = o.ramp().flat();
        this.turbulence = o.turbulence();
        this.emissive = kind.emissive() && o.emissive() > 0.5f;
        this.xd = dx;
        this.yd = dy;
        this.zd = dz;
        int base = o.lifetime();
        this.lifetime = base + random.nextInt(Math.max(1, base / 3));
        this.spin = (random.nextFloat() - 0.5f) * 0.12f;
        this.flickerPhase = random.nextFloat() * 6.28f;
        this.roll = this.oRoll = random.nextFloat() * 6.28f;
        float s = o.scale();
        switch (kind) {
            case SMOKE -> { baseSize = 0.35f * s; gravity = 0f; friction = 0.9f; hasPhysics = false; }
            case EMBER -> { baseSize = 0.06f * s; gravity = 0f; friction = 0.94f; hasPhysics = false; }
            case SPARK -> { baseSize = 0.035f * s; gravity = 0.55f; friction = 0.93f; hasPhysics = true; }
            case FLASH -> { baseSize = 0.9f * s; gravity = 0f; friction = 0.5f; hasPhysics = false; lifetime = Math.max(3, base); }
            case SPRAY -> { baseSize = 0.14f * s; gravity = 0.8f; friction = 0.98f; hasPhysics = true; }
            case MIST -> { baseSize = 0.5f * s; gravity = 0f; friction = 0.93f; hasPhysics = false; }
            case DUST -> { baseSize = 0.25f * s; gravity = 0.06f; friction = 0.9f; hasPhysics = true; }
            case DEBRIS -> { baseSize = 0.1f * s; gravity = 1.0f; friction = 0.98f; hasPhysics = true; }
            case BLOB -> { baseSize = 0.2f * s; gravity = 0.9f; friction = 0.97f; hasPhysics = true; }
            default -> { baseSize = 0.3f * s; gravity = 0f; friction = 0.96f; hasPhysics = false; } // WIND
        }
        this.quadSize = baseSize;
        if (animatedByAge()) setSpriteFromAge(sprites);
        else pickSprite(sprites);
        applyLook(0f);
    }

    private boolean animatedByAge() {
        return kind == VfxSprite.SMOKE || kind == VfxSprite.FLASH;
    }

    @Override
    public void tick() {
        super.tick(); // ages, gravity, friction, move, removal
        if (removed) return;
        float life = age / (float) lifetime;
        switch (kind) {
            case SMOKE -> yd += 0.0035; // buoyant
            case EMBER -> {
                double[] curl = TURBULENCE.sample(x * 0.8, y * 0.8, z * 0.8, age * 0.06);
                double t = Math.max(0.02, turbulence);
                xd += curl[0] * t;
                yd += curl[1] * t * 0.4 + 0.004;
                zd += curl[2] * t;
            }
            case MIST -> yd += 0.0008;
            default -> { }
        }
        oRoll = roll;
        if (kind == VfxSprite.SMOKE || kind == VfxSprite.MIST || kind == VfxSprite.DEBRIS || kind == VfxSprite.DUST) {
            roll += spin * (kind == VfxSprite.DEBRIS ? 4f : 1f);
        }
        quadSize = baseSize * sizeAt(life);
        if (animatedByAge()) setSpriteFromAge(sprites);
        applyLook(life);
    }

    private float sizeAt(float life) {
        return switch (kind) {
            case SMOKE -> 1f + 1.6f * (1f - (1f - life) * (1f - life));
            case FLASH -> 0.6f + 0.6f * (float) Math.sqrt(life);
            case MIST -> 1f + 1.2f * life;
            case DUST -> 1f + 0.8f * life;
            case EMBER -> 1f - 0.5f * life;
            case BLOB -> life < 0.6f ? 1f : Math.max(0.1f, 1f - 0.9f * (life - 0.6f) / 0.4f); // a solid blob that shrinks away
            default -> 1f;
        };
    }

    private void applyLook(float life) {
        float[] rgba = ramp.sample(kind == VfxSprite.BLOB ? 0.35f : life); // a blob keeps one flat colour
        setColor(rgba[0], rgba[1], rgba[2]);
        float a = rgba[3];
        switch (kind) {
            case EMBER -> a *= 0.7f + 0.3f * Mth.sin(age * 1.3f + flickerPhase);
            case FLASH -> a = (1f - life) * (1f - life);
            case DEBRIS -> a = Math.min(1f, (1f - life) * 4f);
            case SPRAY -> a = Math.min(0.9f, (1f - life) * 3f);
            case BLOB -> a = life < 0.8f ? 1f : (1f - life) / 0.2f; // opaque, gone in the last fifth
            case SMOKE -> a = Math.min(0.95f, a * 1.7f); // cartoon smoke is solid; the ramp's alpha is for embers
            default -> { }
        }
        setAlpha(Math.max(0f, Math.min(1f, a)));
    }

    @Override
    public void render(VertexConsumer consumer, Camera camera, float partialTick) {
        double px = Mth.lerp(partialTick, xo, x);
        double py = Mth.lerp(partialTick, yo, y);
        double pz = Mth.lerp(partialTick, zo, z);
        if (kind == VfxSprite.SPARK || kind == VfxSprite.WIND) {
            renderStreak(consumer, camera, partialTick, px, py, pz);
        } else {
            super.render(consumer, camera, partialTick);
        }
        if (emissive) VfxDrawQueue.glowSprite(px, py, pz, Math.max(0.15, quadSize * 2.0), rCol, gCol, bCol, alpha * (flat ? 0.08f : 0.3f));
    }

    /** A quad stretched along the velocity, turned to face the camera (sparks, wind lines). */
    private void renderStreak(VertexConsumer consumer, Camera camera, float partialTick,
                              double px, double py, double pz) {
        Vec3 cam = camera.getPosition();
        double speed = Math.sqrt(xd * xd + yd * yd + zd * zd);
        double len = kind == VfxSprite.SPARK ? Math.max(0.08, Math.min(1.2, speed * 3.0)) : baseSize * 4.0;
        if (speed < 1e-6) speed = 1e-6;
        double ex = px - xd / speed * len, ey = py - yd / speed * len, ez = pz - zd / speed * len;
        int light = getLightColor(partialTick);
        float u0 = getU0(), u1 = getU1(), v0 = getV0(), v1 = getV1();
        View view = new View(0, 0, 0, 1, 0, 0, 0, 1, 0);
        Billboards.axial((x, y, z, u, v, r, g, b, a) -> consumer.vertex(x, y, z)
                        .uv(u0 + (u1 - u0) * u, v0 + (v1 - v0) * v).color(r, g, b, a).uv2(light).endVertex(),
                view, ex - cam.x, ey - cam.y, ez - cam.z, px - cam.x, py - cam.y, pz - cam.z, quadSize,
                rCol, gCol, bCol, alpha, 0.15f, 1f);
    }

    @Override
    public int getLightColor(float partialTick) {
        return emissive ? LightTexture.FULL_BRIGHT : super.getLightColor(partialTick);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return emissive ? (flat ? AvatarParticleRenderTypes.VFX_FLAT : AvatarParticleRenderTypes.VFX_EMISSIVE) : ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    /** The provider registered for every {@link VfxSprite} particle type. */
    public static final class Provider implements ParticleProvider<VfxParticleOptions> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(VfxParticleOptions options, ClientLevel level, double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new VfxParticle(level, x, y, z, dx, dy, dz, sprites, options);
        }
    }
}
