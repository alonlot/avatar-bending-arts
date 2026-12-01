package com.avatarbending.client.earth;

import com.avatarbending.ability.earth.SandSpoutShape;
import com.avatarbending.entity.earth.SandSpoutConstruct;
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
import net.minecraft.world.level.block.state.BlockState;

/**
 * P-15: the sand spout is the sand block's own model, many times: a tall stack of thin, turning
 * slabs shaped as a funnel - narrow at the foot, flaring toward the top under the rider's feet
 * ({@link SandSpoutShape#width}) - each slab a good way further round than the one below and set a
 * little off the axis along a helix, so the whole column reads as a corkscrew of sand and not a
 * pillar of blocks. Three streams of small sand clumps climb it on a spiral the whole way up and
 * vanish at the rider's feet (never beside the rider). Height interpolates between ticks.
 */
public class SandSpoutRenderer extends EntityRenderer<SandSpoutConstruct> {
    /** Height of one slab of the column, in blocks. */
    private static final float SLAB = 0.18f;
    private static final float SPIN_DEG_PER_TICK = 30f;
    private static final float TWIST_DEG_PER_SLAB = 31f;
    private static final int STREAMS = 3;
    private static final int CLUMPS_PER_STREAM = 8;

    private final BlockRenderDispatcher blocks;

    public SandSpoutRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.blocks = ctx.getBlockRenderDispatcher();
        this.shadowRadius = 0.9f;
    }

    /** Width of the column at fraction {@code f} (0 foot .. 1 top) of its height. */
    static float width(float f) {
        return SandSpoutShape.width(f);
    }

    @Override
    public void render(SandSpoutConstruct entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        BlockState sand = entity.sand();
        float height = entity.height();
        if (height <= 0.05f) return;
        float t = entity.tickCount + partialTick;
        int slabs = Math.max(1, Mth.ceil(height / SLAB));
        for (int i = 0; i < slabs; i++) {
            float y0 = i * SLAB;
            float h = Math.min(SLAB, height - y0);
            if (h <= 0.01f) break;
            float f = (y0 + h / 2f) / height;
            float w = width(f);
            // the axis swings round on a helix whose sweep grows with the funnel: a corkscrew
            float helix = t * 0.5f - i * 0.45f;
            float sweep = 0.04f + 0.3f * f * f;
            // the sand is alive: each slab breathes in and out as it turns
            w *= 1f + 0.14f * Mth.sin(t * 0.45f + i * 1.7f) * (0.4f + f);
            pose.pushPose();
            pose.translate(Mth.cos(helix) * sweep, y0, Mth.sin(helix) * sweep);
            pose.mulPose(Axis.YP.rotationDegrees(t * SPIN_DEG_PER_TICK + i * TWIST_DEG_PER_SLAB));
            pose.translate(-w / 2.0, 0.0, -w / 2.0);
            pose.scale(w, h + 0.04f, w);
            blocks.renderSingleBlock(sand, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        // streams of sand climbing the funnel on a spiral, vanishing at the rider's feet
        for (int k = 0; k < STREAMS; k++) {
            for (int m = 0; m < CLUMPS_PER_STREAM; m++) {
                float u = (t * 0.035f + m / (float) CLUMPS_PER_STREAM + k * 0.11f) % 1f;
                float y = u * height;
                float a = t * 0.5f + k * (Mth.TWO_PI / STREAMS) + y * 1.3f;
                float r = width(u) / 2f + 0.3f + 0.5f * u + 0.08f * Mth.sin(t * 0.3f + m);
                float c = 0.2f * Mth.clamp((1f - u) * 5f, 0.3f, 1f);
                pose.pushPose();
                pose.translate(Mth.cos(a) * r, y, Mth.sin(a) * r);
                pose.mulPose(Axis.YP.rotationDegrees(t * 40f + m * 30f));
                pose.translate(-c / 2.0, 0.0, -c / 2.0);
                pose.scale(c, c, c);
                blocks.renderSingleBlock(sand, pose, buffers, light, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
        }
        // a dense ring of sand whirling round the rider's feet and shins (below the knees, clear of the torso)
        for (int k = 0; k < 8; k++) {
            float a = t * 0.9f + k * (Mth.TWO_PI / 8f);
            float y = height + 0.05f + 0.7f * (0.5f + 0.5f * Mth.sin(t * 0.25f + k * 2.1f));
            float r = 0.62f + 0.12f * Mth.sin(t * 0.4f + k);
            float c = 0.15f;
            pose.pushPose();
            pose.translate(Mth.cos(a) * r, y, Mth.sin(a) * r);
            pose.mulPose(Axis.YP.rotationDegrees(t * 55f + k * 40f));
            pose.translate(-c / 2.0, 0.0, -c / 2.0);
            pose.scale(c, c, c);
            blocks.renderSingleBlock(sand, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(SandSpoutConstruct entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
