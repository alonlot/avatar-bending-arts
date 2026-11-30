package com.avatarbending.client.creatures.model;

import com.avatarbending.entity.creatures.BadgermoleEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * The badgermole's model (geometry and keyframes generated from
 * {@code build_scripts/creatures/badgermole.py}, rulings C-1/C-2). Layering per frame: reset the
 * pose, the walk cycle, one looping state (idle sniffing, sniffing a still player, digging, the
 * tranquil sway), a small head turn toward what it hears, then the one-shots (rear-up warning,
 * claw swipe).
 */
public class BadgermoleModel extends HierarchicalModel<BadgermoleEntity> {
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart saddle;

    public BadgermoleModel(ModelPart root) {
        this.root = root;
        ModelPart body = root.getChild("base").getChild("hips").getChild("body");
        this.head = body.getChild("head");
        this.saddle = body.getChild("saddle");
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(BadgermoleEntity mole, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        saddle.visible = mole.isSaddled();
        animateWalk(BadgermoleAnimations.WALK, limbSwing, limbSwingAmount, 2.2f, 2.5f);
        animate(mole.idleState, BadgermoleAnimations.IDLE, ageInTicks);
        animate(mole.sniffState, BadgermoleAnimations.SNIFF, ageInTicks);
        animate(mole.digState, BadgermoleAnimations.DIG, ageInTicks);
        animate(mole.tranquilState, BadgermoleAnimations.TRANQUIL, ageInTicks);
        head.yRot += Mth.clamp(netHeadYaw, -30f, 30f) * Mth.DEG_TO_RAD * 0.5f;
        head.xRot += Mth.clamp(headPitch, -15f, 20f) * Mth.DEG_TO_RAD * 0.4f;
        animate(mole.warnState, BadgermoleAnimations.WARN, ageInTicks);
        animate(mole.swipeState, BadgermoleAnimations.SWIPE, ageInTicks);
    }
}
