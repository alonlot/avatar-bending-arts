package com.avatarbending.client;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.FireEntities;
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
 * Every {@code BendingConstruct} needs a client renderer registered, or the client throws the
 * first time it tries to draw one near a player. Each renders NOTHING: a construct's look comes
 * from the VfxSpec seam (the construct emitter), not from the entity renderer. Each ability task
 * that adds a construct type adds one registration line here.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ConstructRenderers {
    private ConstructRenderers() {}

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(FireEntities.FIRE_PROJECTILE.get(), NoopRenderer::new);
        event.registerEntityRenderer(FireEntities.FIRE_BLADE_DISC.get(), NoopRenderer::new);
        event.registerEntityRenderer(FireEntities.BLAZING_RING_CONSTRUCT.get(), NoopRenderer::new);
        event.registerEntityRenderer(FireEntities.FIRE_DART.get(), NoopRenderer::new);
        event.registerEntityRenderer(FireEntities.FIRE_VOLLEY.get(), NoopRenderer::new);
        event.registerEntityRenderer(FireEntities.FIRE_WHIP.get(), NoopRenderer::new);
        event.registerEntityRenderer(FireEntities.FLAME_SHIELD_CONSTRUCT.get(), NoopRenderer::new);
        event.registerEntityRenderer(FireEntities.FLAME_CHARGE_CONSTRUCT.get(), NoopRenderer::new);
        event.registerEntityRenderer(FireEntities.JET_PROPULSION_CONSTRUCT.get(), NoopRenderer::new);
        event.registerEntityRenderer(FireEntities.FIRE_BREATH.get(), NoopRenderer::new);
        event.registerEntityRenderer(FireEntities.LIGHTNING_BOLT_CONSTRUCT.get(), NoopRenderer::new);
    }

    /** Renders nothing: the particles, ribbon and heat haze are VFX-seam effects anchored to the entity. */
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
