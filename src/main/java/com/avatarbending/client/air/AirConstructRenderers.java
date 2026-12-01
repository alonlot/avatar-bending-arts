package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.AirAbilityEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Plan 4B: renderers for air's constructs, in air's own class (LANE_RULES: client.ConstructRenderers
 * belongs to the vfx-engine lane). A travelling current draws its own body ({@link AirCurrentRenderer}:
 * AirLook's wind ball or wind blade on the VFX toolkit - it must read even when it lives three ticks);
 * the particles it sheds arrive through the VfxSpec seam from
 * {@code ability.air.AirVfx}, anchored to the entity. {@link NoopRenderer} is for constructs whose
 * whole look is a VFX-seam effect. One line per type.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AirConstructRenderers {
    private AirConstructRenderers() {}

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AirAbilityEntities.AIR_SCOOTER.get(), com.avatarbending.client.ConstructVfxRenderer::new); // air mobility: draws its anchored meshes
        event.registerEntityRenderer(AirAbilityEntities.CLOUD_PLATFORM.get(), com.avatarbending.client.ConstructVfxRenderer::new); // air mobility: draws its anchored meshes
        event.registerEntityRenderer(AirAbilityEntities.SPIRIT_PROJECTION.get(), SpiritProjectionRenderer::new); // air mobility
        event.registerEntityRenderer(AirAbilityEntities.AIR_PROJECTILE.get(), AirCurrentRenderer::new);
        event.registerEntityRenderer(AirAbilityEntities.AIR_FUNNEL.get(), com.avatarbending.client.ConstructVfxRenderer::new);
        event.registerEntityRenderer(AirAbilityEntities.AIR_VORTEX.get(), com.avatarbending.client.ConstructVfxRenderer::new);
    }

    /** Renders nothing: the wind is a VFX-seam effect anchored to the entity. */
    static final class NoopRenderer<T extends Entity> extends EntityRenderer<T> {
        private static final ResourceLocation BLANK =
                new ResourceLocation("minecraft", "textures/entity/creeper/creeper.png");

        NoopRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

        @Override
        public ResourceLocation getTextureLocation(T entity) { return BLANK; }

        @Override
        public void render(T entity, float entityYaw, float partialTicks, PoseStack pose,
                           MultiBufferSource buffer, int light) {
            // Intentionally nothing: visuals arrive through the VfxSpec seam.
        }
    }
}
