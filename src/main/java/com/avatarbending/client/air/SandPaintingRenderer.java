package com.avatarbending.client.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.block.air.entity.SandPaintingBlockEntity;
import com.avatarbending.core.air.temple.SandPaintingGrid;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;

/** Coloured grains as flat squares a hair above the stone's top face. */
public class SandPaintingRenderer implements BlockEntityRenderer<SandPaintingBlockEntity> {
    private static final ResourceLocation GRAIN = new ResourceLocation(AvatarBending.MODID, "textures/block/sand_grain.png");
    private static final float LIFT = 1.002f;

    public SandPaintingRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(SandPaintingBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        SandPaintingGrid grid = be.grid();
        if (grid.paintedCells() == 0) return;
        var vc = buffers.getBuffer(RenderType.entityCutoutNoCull(GRAIN));
        var last = pose.last();
        float s = 1f / SandPaintingGrid.SIZE;
        for (int v = 0; v < SandPaintingGrid.SIZE; v++) {
            for (int u = 0; u < SandPaintingGrid.SIZE; u++) {
                int c = grid.colorAt(u, v);
                if (c < 0) continue;
                float[] rgb = DyeColor.byId(c).getTextureDiffuseColors();
                int r = (int) (rgb[0] * 255), g = (int) (rgb[1] * 255), b = (int) (rgb[2] * 255);
                float x0 = u * s, z0 = v * s, x1 = x0 + s, z1 = z0 + s;
                AirQuads.quad(vc, last.pose(), last.normal(), x0, LIFT, z1, x1, LIFT, z1, x1, LIFT, z0, x0, LIFT, z0,
                        0, 1, 0, r, g, b, 255, light, overlay);
            }
        }
    }
}
