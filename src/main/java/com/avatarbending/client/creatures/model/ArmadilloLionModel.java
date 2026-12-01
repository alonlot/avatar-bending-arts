package com.avatarbending.client.creatures.model;

import com.avatarbending.entity.creatures.ArmadilloLionEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * The armadillo lion's model (geometry and keyframes generated from
 * {@code build_scripts/creatures/armadillo_lion.py}, rulings C-1/C-2). Two shapes: the lion (body,
 * legs, maned head) and the curled ball, shown instead while the synced curled flag is set and
 * spun by the roll animation. Layering: reset, the walk or the low stalking walk, idle, a head
 * turn, then the one-shots (roar, bite, curl, uncurl).
 */
public class ArmadilloLionModel extends HierarchicalModel<ArmadilloLionEntity> {
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart ball;
    private final ModelPart[] legs;

    public ArmadilloLionModel(ModelPart root) {
        this.root = root;
        ModelPart base = root.getChild("base");
        this.body = base.getChild("body");
        this.head = body.getChild("head");
        this.ball = base.getChild("ball");
        this.legs = new ModelPart[]{base.getChild("leg_front_left"), base.getChild("leg_front_right"),
                base.getChild("leg_back_left"), base.getChild("leg_back_right")};
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ArmadilloLionEntity lion, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean curled = lion.isCurled();
        ball.visible = curled;
        body.visible = !curled;
        for (ModelPart leg : legs) leg.visible = !curled;
        if (curled) {
            animate(lion.rollState, ArmadilloLionAnimations.ROLL, ageInTicks);
            return;
        }
        if (lion.isStalking()) {
            animateWalk(ArmadilloLionAnimations.STALK, limbSwing, Math.max(limbSwingAmount, 0.35f), 2.0f, 2.5f);
        } else {
            animateWalk(ArmadilloLionAnimations.WALK, limbSwing, limbSwingAmount, 2.2f, 2.5f);
        }
        animate(lion.idleState, ArmadilloLionAnimations.IDLE, ageInTicks);
        head.yRot += Mth.clamp(netHeadYaw, -40f, 40f) * Mth.DEG_TO_RAD * 0.6f;
        head.xRot += Mth.clamp(headPitch, -20f, 20f) * Mth.DEG_TO_RAD * 0.5f;
        animate(lion.roarState, ArmadilloLionAnimations.ROAR, ageInTicks);
        animate(lion.biteState, ArmadilloLionAnimations.BITE, ageInTicks);
        animate(lion.curlState, ArmadilloLionAnimations.CURL, ageInTicks);
        animate(lion.uncurlState, ArmadilloLionAnimations.UNCURL, ageInTicks);
    }
}
