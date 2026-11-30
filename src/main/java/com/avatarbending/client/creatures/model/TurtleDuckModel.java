package com.avatarbending.client.creatures.model;

import com.avatarbending.entity.creatures.TurtleDuckEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;

/** The turtle duck's model (generated from build_scripts/creatures/turtle_duck.py). */
public class TurtleDuckModel extends HierarchicalModel<TurtleDuckEntity> {
    private final ModelPart root;
    private final ModelPart head;

    public TurtleDuckModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("base").getChild("body").getChild("neck").getChild("head");
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public void setupAnim(TurtleDuckEntity d, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                          float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        if (d.isInWater()) {
            animate(d.swimState, TurtleDuckAnimations.SWIM, ageInTicks, 0.6f + limbSwingAmount * 2f);
        } else {
            animateWalk(TurtleDuckAnimations.WALK, limbSwing, limbSwingAmount, 3.0f, 2.5f);
            animate(d.idleState, TurtleDuckAnimations.IDLE, ageInTicks);
        }
        head.yRot += netHeadYaw * ((float) Math.PI / 180f) * 0.6f;
        animate(d.dabbleState, TurtleDuckAnimations.DABBLE, ageInTicks);
        if (d.isBaby()) head.xScale = head.yScale = head.zScale = 1.5f;
    }
}
