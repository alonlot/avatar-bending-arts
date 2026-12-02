package com.avatarbending.client.creatures.model;

import com.avatarbending.entity.creatures.HogMonkeyEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * The hog monkey's model (geometry and keyframes generated from
 * {@code build_scripts/creatures/hog_monkey.py}, rulings C-1/C-2). Layering: reset, the climb or
 * the walk (a faster scamper while panicking), idle, a head turn, then the leap one-shot.
 */
public class HogMonkeyModel extends HierarchicalModel<HogMonkeyEntity> {
    private final ModelPart root;
    private final ModelPart head;

    public HogMonkeyModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("base").getChild("body").getChild("head");
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(HogMonkeyEntity monkey, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean climbing = monkey.isClimbingWall();
        if (climbing) {
            animate(monkey.climbState, HogMonkeyAnimations.CLIMB, ageInTicks);
        } else {
            if (monkey.isPanicking()) {
                animateWalk(HogMonkeyAnimations.PANIC, limbSwing, limbSwingAmount, 2.2f, 2.5f);
            } else {
                animateWalk(HogMonkeyAnimations.WALK, limbSwing, limbSwingAmount, 2.2f, 2.5f);
            }
            animate(monkey.idleState, HogMonkeyAnimations.IDLE, ageInTicks);
            head.yRot += Mth.clamp(netHeadYaw, -50f, 50f) * Mth.DEG_TO_RAD * 0.7f;
            head.xRot += Mth.clamp(headPitch, -30f, 30f) * Mth.DEG_TO_RAD * 0.7f;
        }
        animate(monkey.leapState, HogMonkeyAnimations.LEAP, ageInTicks);
    }
}
