package com.avatarbending.client.vfx;

import com.avatarbending.vfx.FlameParticleOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import org.jetbrains.annotations.Nullable;

/**
 * Binds FlameParticleOptions to FlameParticle via the SpriteSet Forge hands this provider at
 * RegisterParticleProvidersEvent time. The SpriteSet is populated from this particle's entry in
 * assets/avatarbending/particles/flame_ember.json (texture id "avatarbending:flame_sheet",
 * resolving to flame_sheet.png's frames via the "particle" directory atlas source - see
 * assets/minecraft/atlases/particles.json's convention, which strips the "particle" source
 * folder from the resulting sprite id, matching vanilla's own flame.json referencing
 * "minecraft:flame" rather than "minecraft:particle/flame"). Rendering itself binds the shared
 * particle atlas texture (see AvatarParticleRenderTypes), not this provider - a ParticleProvider
 * has no rendering role of its own beyond handing out the sprite-driven Particle instance.
 *
 * <p>Passes the whole {@link FlameParticleOptions} through (Plan 1D task F3 amendment C): the
 * ramp, scale, lifetime, turbulence and emissive level it carries all reach the particle; the
 * provider used to forward only the scale and silently drop the colour.
 */
public class FlameParticleProvider implements ParticleProvider<FlameParticleOptions> {

    private final SpriteSet sprites;

    public FlameParticleProvider(SpriteSet sprites) {
        this.sprites = sprites;
    }

    @Nullable
    @Override
    public Particle createParticle(FlameParticleOptions options, ClientLevel level,
                                    double x, double y, double z,
                                    double dx, double dy, double dz) {
        return new FlameParticle(level, x, y, z, dx, dy, dz, sprites, options);
    }
}
