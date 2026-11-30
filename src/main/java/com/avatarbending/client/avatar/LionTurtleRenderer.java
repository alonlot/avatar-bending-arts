package com.avatarbending.client.avatar;

import com.avatarbending.AvatarBending;
import com.avatarbending.avatar.LionTurtleEntity;
import com.avatarbending.registry.AvatarItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.TurtleModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Placeholder Lion Turtle (finding F-6): the vanilla turtle model at eight times scale with the
 * vanilla turtle texture referenced at runtime (no art shipped). A dedicated model is owed.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class LionTurtleRenderer extends MobRenderer<LionTurtleEntity, LionTurtleRenderer.Model> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("minecraft", "textures/entity/turtle/big_sea_turtle.png");

    public LionTurtleRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model(ctx.bakeLayer(ModelLayers.TURTLE)), 3.0f);
    }

    @Override
    protected void scale(LionTurtleEntity entity, PoseStack pose, float partialTick) { pose.scale(8f, 8f, 8f); }

    @Override
    public ResourceLocation getTextureLocation(LionTurtleEntity entity) { return TEXTURE; }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AvatarItems.LION_TURTLE.get(), LionTurtleRenderer::new);
    }

    /** Adapts the turtle model (typed to {@link Turtle}) to the Lion Turtle: a still pose. */
    public static class Model extends EntityModel<LionTurtleEntity> {
        private final TurtleModel<Turtle> turtle;

        Model(ModelPart root) { this.turtle = new TurtleModel<>(root); }

        @Override
        public void setupAnim(LionTurtleEntity e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {}

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer consumer, int light, int overlay, float r, float g, float b, float a) {
            turtle.renderToBuffer(pose, consumer, light, overlay, r * 0.8f, g * 0.85f, b * 0.7f, a);
        }
    }
}
