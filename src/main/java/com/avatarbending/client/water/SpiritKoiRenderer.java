package com.avatarbending.client.water;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.water.SpiritKoi;
import net.minecraft.client.model.CodModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Tui and La on vanilla's cod model, with their own white/black textures (CodModel UV layout). */
public class SpiritKoiRenderer extends MobRenderer<SpiritKoi, CodModel<SpiritKoi>> {

    private static final ResourceLocation TUI =
            new ResourceLocation(AvatarBending.MODID, "textures/entity/water_spirit_koi_tui.png");
    private static final ResourceLocation LA =
            new ResourceLocation(AvatarBending.MODID, "textures/entity/water_spirit_koi_la.png");

    public SpiritKoiRenderer(EntityRendererProvider.Context context) {
        super(context, new CodModel<>(context.bakeLayer(ModelLayers.COD)), 0.2f);
    }

    /** The spirits glow: they are lit at full brightness whatever the water and the hour. */
    @Override
    protected int getBlockLightLevel(SpiritKoi koi, net.minecraft.core.BlockPos pos) {
        return 15;
    }

    /** A little larger than ambient fish, so the pair reads from the bank. */
    @Override
    protected void scale(SpiritKoi koi, com.mojang.blaze3d.vertex.PoseStack pose, float partialTick) {
        pose.scale(1.6f, 1.6f, 1.6f);
    }

    @Override
    public ResourceLocation getTextureLocation(SpiritKoi koi) {
        return koi.getVariant() == SpiritKoi.LA ? LA : TUI;
    }
}
