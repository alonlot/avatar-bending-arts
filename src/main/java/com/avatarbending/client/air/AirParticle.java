package com.avatarbending.client.air;

import com.avatarbending.primitive.ColorRamp;
import com.avatarbending.vfx.air.AirParticleOptions;
import com.avatarbending.vfx.air.AirSprite;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * One air particle (wisp, streak, swirl arc or dust). The frames are greyscale; colour and alpha come
 * only from the emitter's ramp, sampled over life on the 20 Hz tick. Translucent (air is seen
 * through, it does not glow) and lifted to a minimum light level so pale air does not turn black at
 * night. The motion (curl, orbit, spiral) is {@link AirSprite}'s pure maths; this class only applies
 * it. Streaks and swirl arcs roll their quad so the texture's horizontal axis follows the velocity
 * as seen from the camera.
 */
public class AirParticle extends TextureSheetParticle {
    private static final int MIN_BLOCK_LIGHT = 10;

    private final SpriteSet sprites;
    private final AirSprite kind;
    private final ColorRamp ramp;
    private final float baseSize;
    private final int hand;
    private final float spin;
    private final double[] vel = new double[3];

    protected AirParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz,
                          SpriteSet sprites, AirParticleOptions options) {
        super(level, x, y, z, dx, dy, dz);
        this.sprites = sprites;
        this.kind = options.sprite();
        this.ramp = options.rampEnum().ramp();
        this.baseSize = kind.baseSize() * options.scale();
        this.hand = kind.hand(random.nextDouble());
        this.spin = kind.alignedToVelocity() ? 0f : (0.04f + 0.06f * random.nextFloat()) * hand;
        vel[0] = dx;
        vel[1] = dy;
        vel[2] = dz;
        kind.startInto(vel, hand);
        this.xd = vel[0];
        this.yd = vel[1];
        this.zd = vel[2];
        this.lifetime = options.lifetime();
        this.hasPhysics = false;
        this.gravity = kind.gravity();
        this.friction = kind.friction();
        this.roll = random.nextFloat() * Mth.TWO_PI;
        if (kind.alignedToVelocity()) this.roll = alignedRoll(this.roll);
        this.oRoll = this.roll;
        this.quadSize = baseSize;
        tint();
        setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        oRoll = roll;
        super.tick();
        if (!isAlive()) return;
        vel[0] = xd;
        vel[1] = yd;
        vel[2] = zd;
        kind.turnInto(vel, hand);
        xd = vel[0];
        zd = vel[2];
        roll = kind.alignedToVelocity() ? alignedRoll(roll) : roll + spin;
        tint();
        setSpriteFromAge(sprites);
    }

    /** The roll that lays the quad's +X along the velocity projected on the screen, unwrapped toward {@code current}. */
    private float alignedRoll(float current) {
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vector3f left = camera.getLeftVector();
        Vector3f up = camera.getUpVector();
        double sx = xd * left.x() + yd * left.y() + zd * left.z();
        double sy = xd * up.x() + yd * up.y() + zd * up.z();
        if (sx * sx + sy * sy < 1e-10) return current;
        float target = (float) Math.atan2(sy, sx);
        // Streaks and arcs are symmetric end to end: take the nearest of target and target + PI.
        float d = Mth.wrapDegrees((target - current) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
        if (d > Mth.HALF_PI) d -= Mth.PI;
        else if (d < -Mth.HALF_PI) d += Mth.PI;
        return current + d;
    }

    private void tint() {
        float life = lifetime <= 0 ? 1f : Math.min(1f, age / (float) lifetime);
        float[] rgba = ramp.sample(life);
        setColor(rgba[0], rgba[1], rgba[2]);
        setAlpha(rgba[3]);
        quadSize = baseSize * (1f + kind.growth() * life);
    }

    @Override
    protected int getLightColor(float partialTick) {
        int base = super.getLightColor(partialTick);
        return LightTexture.pack(Math.max(MIN_BLOCK_LIGHT, LightTexture.block(base)), LightTexture.sky(base));
    }

    @Override
    public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }

    public record Provider(SpriteSet sprites) implements ParticleProvider<AirParticleOptions> {
        @Nullable
        @Override
        public Particle createParticle(AirParticleOptions options, ClientLevel level, double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new AirParticle(level, x, y, z, dx, dy, dz, sprites, options);
        }
    }
}
