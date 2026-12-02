package com.avatarbending.client.npc;

import com.avatarbending.AvatarBending;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.npc.NpcSkins;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;

/** Renders an NPC bender on the vanilla player model with its nation/role skin (spec 1.4). */
public class NpcBenderRenderer extends HumanoidMobRenderer<NpcBenderEntity, NpcPlayerModel> {
    public NpcBenderRenderer(EntityRendererProvider.Context context) {
        super(context, new NpcPlayerModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                context.getModelManager()));
        addLayer(new DaiLiHatLayer(this, context.bakeLayer(DaiLiHatLayer.LAYER).getChild("hat")));
    }

    @Override
    public ResourceLocation getTextureLocation(NpcBenderEntity npc) {
        return new ResourceLocation(AvatarBending.MODID, "textures/entity/npc/"
                + NpcSkins.textureName(npc.nation(), npc.getRole(), npc.getRank(), npc.getSkin()) + ".png");
    }
}
