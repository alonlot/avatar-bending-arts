package com.avatarbending.client.creatures.model;

import com.avatarbending.entity.creatures.FlyingBisonEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * The flying bison calf's own model (geometry and keyframes generated from
 * {@code build_scripts/creatures/flying_bison_calf.py}): a broad flat face, a round shaggy barrel,
 * six short legs and a raised beaver tail. Per frame: reset the pose, walk plus idle, the head look,
 * then the one-shots (graze, groan) on top. Calves never fly, so only the ground states are used.
 */
public class FlyingBisonCalfModel extends HierarchicalModel<FlyingBisonEntity> {
    private final ModelPart root;
    private final ModelPart head;

    public FlyingBisonCalfModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("base").getChild("body").getChild("head");
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(FlyingBisonEntity bison, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        animateWalk(FlyingBisonCalfAnimations.WALK, limbSwing, limbSwingAmount, 2.0f, 3.5f);
        animate(bison.idleState, FlyingBisonCalfAnimations.IDLE, ageInTicks);
        head.yRot += Mth.clamp(netHeadYaw, -35f, 35f) * Mth.DEG_TO_RAD * 0.6f;
        head.xRot += Mth.clamp(headPitch, -20f, 25f) * Mth.DEG_TO_RAD * 0.6f;
        animate(bison.grazeState, FlyingBisonCalfAnimations.GRAZE, ageInTicks);
        animate(bison.groanState, FlyingBisonCalfAnimations.GROAN, ageInTicks);
    }
}
