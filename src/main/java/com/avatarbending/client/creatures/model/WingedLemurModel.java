package com.avatarbending.client.creatures.model;

import com.avatarbending.entity.creatures.WingedLemurEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The winged lemur's model (geometry and keyframes generated from
 * {@code build_scripts/creatures/winged_lemur.py}, rulings C-1/C-2). Layering per frame: reset the
 * pose; in the air the glide pose (or a flap, which replaces it); on the ground sit, or the hop and
 * idle; then the head look and the eat one-shot. Folded, the arm membranes are drawn gathered
 * (shorter) against the flanks; spread, they hide and the flank skin sheet (wrist to ankle, anchored on the
 * body) shows instead. {@link #setupShoulder} poses the model for the
 * player's shoulder layer.
 */
public class WingedLemurModel extends HierarchicalModel<WingedLemurEntity> {
    private static final Vector3f CACHE = new Vector3f();
    private final ModelPart root;
    private final ModelPart base;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart wingLeft;
    private final ModelPart wingRight;
    private final ModelPart membraneLeft;
    private final ModelPart membraneRight;

    public WingedLemurModel(ModelPart root) {
        this.root = root;
        this.base = root.getChild("base");
        this.body = base.getChild("body");
        this.head = body.getChild("head");
        this.wingLeft = body.getChild("arm_left").getChild("wing_left");
        this.wingRight = body.getChild("arm_right").getChild("wing_right");
        this.membraneLeft = body.getChild("membrane_left");
        this.membraneRight = body.getChild("membrane_right");
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(WingedLemurEntity lemur, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean spread = lemur.isGliding() || lemur.flapState.isStarted();
        if (lemur.flapState.isStarted()) {
            animate(lemur.flapState, WingedLemurAnimations.FLAP, ageInTicks);
        } else if (lemur.isGliding()) {
            animate(lemur.glideState, WingedLemurAnimations.GLIDE, ageInTicks);
        } else if (lemur.isInSittingPose()) {
            animate(lemur.sitState, WingedLemurAnimations.SIT, ageInTicks);
        } else {
            animateWalk(WingedLemurAnimations.WALK, limbSwing, limbSwingAmount, 2.5f, 2.5f);
            animate(lemur.idleState, WingedLemurAnimations.IDLE, ageInTicks);
        }
        if (!spread) {
            head.yRot += Mth.clamp(netHeadYaw, -50f, 50f) * Mth.DEG_TO_RAD * 0.7f;
            head.xRot += Mth.clamp(headPitch, -30f, 30f) * Mth.DEG_TO_RAD * 0.7f;
        }
        animate(lemur.eatState, WingedLemurAnimations.EAT, ageInTicks);
        foldWings(!spread);
        if (lemur.isBaby()) head.xScale = head.yScale = head.zScale = 1.25f;
    }

    private void foldWings(boolean folded) {
        // gathered against the flank when folded; stretched wide when spread
        float z = folded ? 0.3f : 1.0f;
        float y = folded ? 0.45f : 1.0f;
        wingLeft.zScale = wingRight.zScale = z;
        wingLeft.yScale = wingRight.yScale = y;
        // the arm strips are the folded look; the body-anchored flank skin (wrist to ankle) is the open one
        wingLeft.visible = wingRight.visible = folded;
        membraneLeft.visible = membraneRight.visible = !folded;
    }

    /** Poses the model perched on a shoulder (the player layer); {@code ageInTicks} drives the loop. */
    public void setupShoulder(float ageInTicks, float netHeadYaw) {
        root.getAllParts().forEach(ModelPart::resetPose);
        long ms = (long) (ageInTicks * 50f);
        KeyframeAnimations.animate(this, WingedLemurAnimations.SHOULDER, ms, 1.0f, CACHE);
        head.yRot += Mth.clamp(netHeadYaw, -40f, 40f) * Mth.DEG_TO_RAD * 0.5f;
        foldWings(true);
    }

    /** Moves {@code pose} to the lemur's mouth (for the carried fruit), in model units. */
    public void translateToMouth(PoseStack pose) {
        root.translateAndRotate(pose);
        base.translateAndRotate(pose);
        body.translateAndRotate(pose);
        head.translateAndRotate(pose);
        pose.translate(0f, -1.0f / 16f, -12.5f / 16f);
    }
}
