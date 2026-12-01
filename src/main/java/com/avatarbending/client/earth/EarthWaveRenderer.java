package com.avatarbending.client.earth;

import com.avatarbending.entity.earth.EarthWaveConstruct;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * P-15: Earth Wave's crest drawn from the ground's own block models (the block it is rolling over,
 * and the one it rolled off churning behind). A ridden wave is a mound under the rider with a lip
 * curling up in front, shoulders to both sides and three chunks of the trail tumbling in its wake
 * (they churn faster the faster it goes); the outward surge is three such crests abreast; the
 * elevator is the one chunk of ground, grinding with a fine tremor.
 *
 * <p>Local frame: origin at the entity's feet (the ground's top), +Z = the travel direction.
 */
public class EarthWaveRenderer extends EntityRenderer<EarthWaveConstruct> {
    private final BlockRenderDispatcher blocks;

    public EarthWaveRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.blocks = ctx.getBlockRenderDispatcher();
        this.shadowRadius = 0.8f;
    }

    @Override
    public void render(EarthWaveConstruct entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        BlockState crest = drawable(entity.carried());
        BlockState trail = drawable(entity.trail());
        if (crest == null) crest = trail;
        if (crest != null) {
            if (trail == null) trail = crest;
            float t = entity.tickCount + partialTick;
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            switch (entity.mode()) {
                case WAVE -> wave(pose, buffers, light, crest, trail, entity.crestScale(), entity.speed(), t, 0f);
                case SURGE -> {
                    for (int w = -1; w <= 1; w++) {
                        pose.pushPose();
                        pose.translate(w * 1.0, 0, Math.abs(w) * -0.25);
                        wave(pose, buffers, light, crest, trail, entity.crestScale(), entity.speed(), t, w * 47f);
                        pose.popPose();
                    }
                }
                case ELEVATOR -> {
                    float tremor = Mth.sin(t * 2.3f) * 1.2f;
                    cube(pose, buffers, light, crest, 0, (float) entity.crestTop() - 1f, 0, 1f, 1f, 1f, tremor, -tremor * 0.7f);
                }
            }
            pose.popPose();
        }
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    /** One crest: mound, curling lip, shoulders, and the trail churning behind. */
    private void wave(PoseStack pose, MultiBufferSource buffers, int light, BlockState crest, BlockState trail,
                      float k, float speed, float t, float phase) {
        float h = 0.8f * k;
        float heave = Mth.sin(t * 0.9f + phase) * 0.03f * k;
        // the mound under the rider, its front a little higher
        cube(pose, buffers, light, crest, 0f, heave, 0f, 1.15f * k, h, 1.3f * k, -6f, 0f);
        // the lip curling up and over in front
        float curl = -28f + Mth.sin(t * 1.3f + phase) * 6f;
        cube(pose, buffers, light, crest, 0f, h * 0.45f + heave, 0.62f * k, 1.0f * k, 0.55f * h, 0.5f * k, curl, 0f);
        // shoulders thrown off to both sides
        for (int s = -1; s <= 1; s += 2) {
            cube(pose, buffers, light, crest, s * 0.62f * k, 0f, 0.05f * k, 0.5f * k, 0.6f * h, 0.9f * k,
                    -4f, -s * (12f + Mth.sin(t * 1.1f + s + phase) * 4f));
        }
        // the wake: chunks of the ground rolled off, tumbling as they churn back into it
        float spin = t * (20f + 140f * speed);
        float[] sizes = {0.62f, 0.48f, 0.34f};
        for (int i = 0; i < sizes.length; i++) {
            float s = sizes[i] * k;
            float z = -(0.6f + 0.45f * (i + 1)) * k;
            float x = Mth.sin(t * 0.7f + i * 1.9f + phase) * 0.22f * k;
            float y = -0.18f + Math.max(0f, Mth.sin(t * 0.5f + i * 2.1f + phase)) * 0.25f * s;
            cube(pose, buffers, light, i == 0 ? crest : trail, x, y, z, s, s, s, spin + i * 70f, (spin * 0.6f) + i * 40f);
        }
    }

    /** Draws {@code state}'s block model as a box centred at (cx, cz), bottom at cy, rotated about its centre. */
    private void cube(PoseStack pose, MultiBufferSource buffers, int light, BlockState state,
                      float cx, float cy, float cz, float sx, float sy, float sz, float pitch, float roll) {
        pose.pushPose();
        pose.translate(cx, cy + sy / 2f, cz);
        if (pitch != 0f) pose.mulPose(Axis.XP.rotationDegrees(pitch));
        if (roll != 0f) pose.mulPose(Axis.ZP.rotationDegrees(roll));
        pose.translate(-sx / 2f, -sy / 2f, -sz / 2f);
        pose.scale(sx, sy, sz);
        blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private static BlockState drawable(BlockState state) {
        return state != null && state.getRenderShape() == RenderShape.MODEL ? state : null;
    }

    @Override
    public ResourceLocation getTextureLocation(EarthWaveConstruct entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
