package com.avatarbending.client.creatures;

import com.avatarbending.client.creatures.model.CatOwlModel;
import com.avatarbending.entity.creatures.CatOwlEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Renders the cat owl (creatures spec 3.11): its model is built at twice its size for texture detail. */
public class CatOwlRenderer extends SimpleCreatureRenderer<CatOwlEntity, CatOwlModel> {
    /** The model's scale-up in build_scripts/creatures/cat_owl.py (K). */
    static final float MODEL_SCALE = 2.0f;

    public CatOwlRenderer(EntityRendererProvider.Context context) {
        super(context, new CatOwlModel(context.bakeLayer(CreatureClient.CAT_OWL)), "cat_owl", 0.25f);
    }

    @Override
    protected void scale(CatOwlEntity entity, PoseStack pose, float partialTick) {
        float s = 1.0f / MODEL_SCALE;
        pose.scale(s, s, s);
        shadowRadius = 0.25f;
    }
}
