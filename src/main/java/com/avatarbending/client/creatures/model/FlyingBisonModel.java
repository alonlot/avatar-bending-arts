package com.avatarbending.client.creatures.model;

import com.avatarbending.entity.creatures.FlyingBisonEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * The flying bison's model (geometry and keyframes generated from
 * {@code build_scripts/creatures/flying_bison.py}, rulings C-1/C-2). Layering per frame: reset the
 * pose, the looping base state (walk + idle on the ground, fly or glide in the air, rest lying
 * down), the head look, then the one-shots on top (takeoff, land, tail slam, graze, groan).
 */
public class FlyingBisonModel extends HierarchicalModel<FlyingBisonEntity> {
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart saddle;
    private final ModelPart reins;

    public FlyingBisonModel(ModelPart root) {
        this.root = root;
        ModelPart base = root.getChild("base");
        ModelPart body = base.getChild("body");
        this.head = body.getChild("head");
        this.tail = body.getChild("tail");
        this.saddle = body.getChild("saddle");
        this.reins = head.getChild("reins");
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(FlyingBisonEntity bison, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean saddled = bison.isSaddled();
        saddle.visible = saddled;
        reins.visible = saddled;

        if (bison.isFlying()) {
            animate(bison.flyState, FlyingBisonAnimations.FLY, ageInTicks);
            animate(bison.glideState, FlyingBisonAnimations.GLIDE, ageInTicks);
        } else if (bison.isResting()) {
            animate(bison.restState, FlyingBisonAnimations.REST, ageInTicks);
        } else {
            animateWalk(FlyingBisonAnimations.WALK, limbSwing, limbSwingAmount, 1.6f, 3.0f);
            animate(bison.idleState, FlyingBisonAnimations.IDLE, ageInTicks);
        }
        if (!bison.isFlying()) {
            head.yRot += Mth.clamp(netHeadYaw, -35f, 35f) * Mth.DEG_TO_RAD * 0.6f;
            head.xRot += Mth.clamp(headPitch, -20f, 25f) * Mth.DEG_TO_RAD * 0.6f;
        }
        animate(bison.takeoffState, FlyingBisonAnimations.TAKEOFF, ageInTicks);
        animate(bison.landState, FlyingBisonAnimations.LAND, ageInTicks);
        animate(bison.tailSlamState, FlyingBisonAnimations.TAIL_SLAM, ageInTicks);
        animate(bison.grazeState, FlyingBisonAnimations.GRAZE, ageInTicks);
        animate(bison.groanState, FlyingBisonAnimations.GROAN, ageInTicks);

        if (bison.isBaby()) {
            // a calf: a head 1.6 times the adult's against the body, a short round tail stub
            head.xScale = head.yScale = head.zScale = 1.6f;
            tail.xScale = 0.55f;
            tail.yScale = 1.25f;
            tail.zScale = 0.4f;
        }
    }
}
