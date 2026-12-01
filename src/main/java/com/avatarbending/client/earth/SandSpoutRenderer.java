package com.avatarbending.client.earth;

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
 * P-15: the sand spout is the sand block's own model, many times: a stack of thin, turning slabs
 * that is wide at the foot (sand drawn in off the ground), pinched in the middle and flared again
 * at the top where the rider stands, each slab a little further round than the one below so the
 * column visibly twists; two small clumps of sand orbit it at different heights, the stream the
 * column is made of. Height interpolates between ticks (the server grows it 0.35-0.6 per tick).
 */
public class SandSpoutRenderer extends EntityRenderer<SandSpoutConstruct> {
    /** Height of one slab of the column, in blocks. */
    private static final float SLAB = 0.5f;
    private static final float SPIN_DEG_PER_TICK = 24f;

    private final BlockRenderDispatcher blocks;

    public SandSpoutRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.blocks = ctx.getBlockRenderDispatcher();
        this.shadowRadius = 0.7f;
    }

    /** Width of the column at fraction {@code f} (0 foot .. 1 top) of its height. */
    static float width(float f) {
        float waist = 0.62f;
        if (f < 0.25f) return Mth.lerp(f / 0.25f, 1.25f, waist + 0.1f);
        if (f > 0.8f) return Mth.lerp((f - 0.8f) / 0.2f, waist, 1.05f);
        return waist + 0.1f * Mth.sin(f * 9f);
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
            pose.pushPose();
            pose.translate(0.0, y0, 0.0);
            pose.mulPose(Axis.YP.rotationDegrees(t * SPIN_DEG_PER_TICK + i * 17f));
            // a slight wobble off the axis: a column of moving sand, not a pillar
            pose.translate(Mth.sin(t * 0.3f + i) * 0.05f, 0.0, Mth.cos(t * 0.27f + i) * 0.05f);
            pose.translate(-w / 2.0, 0.0, -w / 2.0);
            pose.scale(w, h, w);
            blocks.renderSingleBlock(sand, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        // two clumps of sand streaming round the column
        for (int k = 0; k < 2; k++) {
            float a = (t * 0.35f + k * Mth.PI) ;
            float y = (height * 0.5f) * (1f + Mth.sin(t * 0.12f + k * 2f) * 0.8f);
            float r = 0.75f + 0.2f * Mth.sin(t * 0.2f + k);
            float c = 0.26f;
            pose.pushPose();
            pose.translate(Mth.cos(a) * r, Math.max(0f, Math.min(height, y)), Mth.sin(a) * r);
            pose.mulPose(Axis.YP.rotationDegrees(t * 40f));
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
