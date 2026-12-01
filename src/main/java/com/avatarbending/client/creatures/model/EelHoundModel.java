package com.avatarbending.client.creatures.model;

import com.avatarbending.entity.creatures.EelHoundEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** The eel hound's model (generated from build_scripts/creatures/eel_hound.py): swim in water, wriggle on land. */
public class EelHoundModel extends HierarchicalModel<EelHoundEntity> {
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart saddle;
    private final ModelPart reins;

    public EelHoundModel(ModelPart root) {
        this.root = root;
        ModelPart body = root.getChild("base").getChild("body");
        this.head = body.getChild("neck").getChild("head");
        this.saddle = body.getChild("saddle");
        this.reins = head.getChild("reins");
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public void setupAnim(EelHoundEntity e, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                          float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        saddle.visible = e.isSaddled();
        reins.visible = e.isSaddled() && e.isVehicle();
        if (e.isInWater()) {
            // always swimming in water; faster strokes the faster it goes
            animate(e.swimState, EelHoundAnimations.SWIM, ageInTicks, 0.6f + Math.min(2.0f, limbSwingAmount * 3f));
            root.getChild("base").xRot = Mth.clamp(-e.getXRot(), -40f, 40f) * Mth.DEG_TO_RAD * 0.6f;
        } else {
            animateWalk(EelHoundAnimations.WALK, limbSwing, limbSwingAmount, 2.0f, 2.5f);
            animate(e.idleState, EelHoundAnimations.IDLE, ageInTicks);
        }
        head.yRot += Mth.clamp(netHeadYaw, -30f, 30f) * Mth.DEG_TO_RAD * 0.4f;
        animate(e.leapState, EelHoundAnimations.LEAP, ageInTicks);
        animate(e.callState, EelHoundAnimations.CALL, ageInTicks);
        animate(e.attackState, EelHoundAnimations.ATTACK, ageInTicks);
    }
}
