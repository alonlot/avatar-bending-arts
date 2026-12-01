package com.avatarbending.client.creatures.model;

import com.avatarbending.entity.creatures.KoiEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;

/** The koi's model (generated from build_scripts/creatures/koi.py): swims in water, flops on land. */
public class KoiModel extends HierarchicalModel<KoiEntity> {
    private final ModelPart root;

    public KoiModel(ModelPart root) {
        this.root = root;
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public void setupAnim(KoiEntity koi, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                          float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        animate(koi.swimState, KoiAnimations.SWIM, ageInTicks, 0.7f + limbSwingAmount * 3f);
        animate(koi.flopState, KoiAnimations.FLOP, ageInTicks);
    }
}
