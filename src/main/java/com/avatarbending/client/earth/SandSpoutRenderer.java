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
        float waist = 0.8f;
        if (f < 0.25f) return Mth.lerp(f / 0.25f, 1.6f, waist + 0.25f);
        if (f > 0.8f) return Mth.lerp((f - 0.8f) / 0.2f, waist, 1.3f);
        return waist + 0.1f * Mth.sin(f * 9f);
    }

    @Override
    public void render(SandSpoutConstruct entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        BlockState sand = entity.sand();
        float height = entity.height();
        if (height <= 0.05f) return;
        float t = entity.tickCount + partialTick;
        // the column: layers of sand from the ground to the top, each a turning core slab ringed by
        // sand chunks thrown round it (a different phase, radius and spin per chunk), so it reads as
        // one churning whirl of sand, not a pillar of blocks
        int layers = Math.max(1, Mth.ceil(height / SLAB));
        for (int i = 0; i < layers; i++) {
            float y0 = i * SLAB;
            float h = Math.min(SLAB, height - y0);
            if (h <= 0.01f) break;
            float f = (y0 + h / 2f) / height;
            float w = width(f);
            piece(pose, buffers, light, sand, 0f, y0, 0f, w, h, w, t * SPIN_DEG_PER_TICK + i * 17f,
                    Mth.sin(t * 0.3f + i) * 0.05f, Mth.cos(t * 0.27f + i) * 0.05f);
            int chunks = f < 0.2f || f > 0.85f ? 4 : 3;
            for (int k = 0; k < chunks; k++) {
                float a = t * (0.42f + 0.05f * (i % 3)) + i * 0.9f + k * Mth.TWO_PI / chunks;
                float r = w * 0.5f + 0.22f + 0.12f * Mth.sin(t * 0.21f + i * 1.7f + k);
                float c = 0.3f + 0.1f * Mth.sin(i * 2.3f + k * 1.1f);
                float y = y0 + h * 0.5f + 0.1f * Mth.sin(t * 0.33f + k * 2f + i);
                piece(pose, buffers, light, sand, Mth.cos(a) * r, y - c / 2f, Mth.sin(a) * r, c, c * 0.8f, c,
                        t * 47f + k * 90f + i * 31f, 0f, 0f);
            }
        }
        // churning skirt on the ground: two rings of wide flat chunks sliding in toward the foot
        for (int k = 0; k < 9; k++) {
            float a = -t * 0.3f + k * Mth.TWO_PI / 9f;
            float r = 1.35f + 0.45f * Mth.sin(t * 0.17f + k * 1.3f) + (k % 2) * 0.35f;
            float c = 0.45f + 0.15f * Mth.sin(k * 1.9f);
            piece(pose, buffers, light, sand, Mth.cos(a) * r, 0f, Mth.sin(a) * r, c, 0.22f, c, t * 31f + k * 40f, 0f, 0f);
        }
        // sand spilling off the top round the rider's feet
        for (int k = 0; k < 6; k++) {
            float a = t * 0.5f + k * Mth.TWO_PI / 6f;
            float r = 0.95f + 0.2f * Mth.sin(t * 0.25f + k);
            float c = 0.28f;
            piece(pose, buffers, light, sand, Mth.cos(a) * r, height - 0.1f + 0.2f * Mth.sin(t * 0.3f + k * 2f), Mth.sin(a) * r,
                    c, c * 0.7f, c, t * 55f + k * 60f, 0f, 0f);
        }
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    /** One sand block drawn as a box at (x, y, z) (its low corner, in the column's frame), turned about Y. */
    private void piece(PoseStack pose, MultiBufferSource buffers, int light, BlockState sand,
                       float x, float y, float z, float w, float h, float d, float yawDeg, float ox, float oz) {
        pose.pushPose();
        pose.translate(x + ox, y, z + oz);
        pose.mulPose(Axis.YP.rotationDegrees(yawDeg));
        pose.translate(-w / 2.0, 0.0, -d / 2.0);
        pose.scale(w, h, d);
        blocks.renderSingleBlock(sand, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(SandSpoutConstruct entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
