package com.avatarbending.client.creatures.model;

import com.avatarbending.entity.creatures.CatOwlEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * The cat owl's model (generated from {@code build_scripts/creatures/cat_owl.py}; modelled at twice
 * its size, the renderer halves it). Perched it turns its head far left and right; asleep its
 * eyelids close and its head sinks; in flight it beats or holds its wings; the pounce is a one-shot.
 */
public class CatOwlModel extends HierarchicalModel<CatOwlEntity> {
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart eyelids;

    public CatOwlModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("base").getChild("body").getChild("head");
        this.eyelids = head.getChild("eyelids");
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(CatOwlEntity owl, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean sleeping = owl.isOwlSleeping();
        eyelids.visible = sleeping;
        animate(owl.perchState, CatOwlAnimations.PERCH, ageInTicks);
        animate(owl.sleepState, CatOwlAnimations.SLEEP, ageInTicks);
        animate(owl.flyState, CatOwlAnimations.FLY, ageInTicks);
        animate(owl.glideState, CatOwlAnimations.GLIDE, ageInTicks);
        if (!sleeping) {
            head.yRot += Mth.clamp(netHeadYaw, -60f, 60f) * Mth.DEG_TO_RAD * 0.5f;
            head.xRot += Mth.clamp(headPitch, -30f, 30f) * Mth.DEG_TO_RAD * 0.5f;
        }
        animate(owl.pounceState, CatOwlAnimations.POUNCE, ageInTicks);
    }
}
