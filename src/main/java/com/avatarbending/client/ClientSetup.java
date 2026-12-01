package com.avatarbending.client;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.vfx.FlameParticleProvider;
import com.avatarbending.registry.FireEntities;
import com.avatarbending.registry.FireItems;
import com.avatarbending.registry.ModParticles;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {

    private static net.minecraft.client.particle.SpriteSet smokeSprites;

    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.FLAME_EMBER.get(), FlameParticleProvider::new);
        // VFX engine upgrade: smoke, embers, sparks, flash, spray, mist, dust, debris, wind.
        for (com.avatarbending.vfx.VfxSprite sprite : com.avatarbending.vfx.VfxSprite.values()) {
            if (sprite == com.avatarbending.vfx.VfxSprite.SMOKE) {
                event.registerSpriteSet(ModParticles.type(sprite), sprites -> {
                    smokeSprites = sprites;
                    return new com.avatarbending.client.vfx.VfxParticle.Provider(sprites);
                });
            } else {
                event.registerSpriteSet(ModParticles.type(sprite), com.avatarbending.client.vfx.VfxParticle.Provider::new);
            }
        }
        // Vanilla large_smoke (what every burning fire block throws) draws on the OPAQUE particle sheet as
        // hard dark squares: the black "ash" specks over every fire take. The mod's soft smoke stands in.
        event.registerSpecial(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, (type, level, x, y, z, dx, dy, dz) ->
                smokeSprites == null ? null : new com.avatarbending.client.vfx.VfxParticle.Provider(smokeSprites)
                        .createParticle(new com.avatarbending.vfx.VfxParticleOptions(com.avatarbending.vfx.VfxSprite.SMOKE,
                                com.avatarbending.primitive.VfxRamp.SMOKE, 1.3f, 36, 0.02f, 0f), level, x, y, z, dx, dy, dz));
    }

    /** Plan 1E Task 10: the thrown stiletto is drawn as its own item sprite (it implements ItemSupplier). */
    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(FireEntities.STILETTO.get(), ThrownItemRenderer::new);
    }

    /**
     * Plan 1E Task 10: the composite bow's model overrides key off the "pull" and "pulling" item
     * properties, which vanilla registers for Items.BOW only. Same formulas as vanilla's.
     */
    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            Item bow = FireItems.COMPOSITE_BOW.get();
            ItemProperties.register(bow, new ResourceLocation("pull"), (stack, level, entity, seed) -> {
                if (entity == null) return 0.0F;
                return entity.getUseItem() != stack ? 0.0F
                        : (float) (stack.getUseDuration() - entity.getUseItemRemainingTicks()) / 20.0F;
            });
            ItemProperties.register(bow, new ResourceLocation("pulling"), (stack, level, entity, seed) ->
                    entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
        });
    }
}
