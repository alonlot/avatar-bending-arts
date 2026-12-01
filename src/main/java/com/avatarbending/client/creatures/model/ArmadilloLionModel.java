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

    private static final float CURL_SECONDS = 0.5f;
    private static final float BALL_RADIUS = 9.5f;

    private void growBall(float scale) {
        ball.visible = true;
        ball.xScale = scale;
        ball.yScale = scale;
        ball.zScale = scale;
        ball.y += (1f - scale) * BALL_RADIUS;   // keep it resting on the ground
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ArmadilloLionEntity lion, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        ball.xScale = ball.yScale = ball.zScale = 1f;   // growBall scales it; resetPose may not reset scale
        boolean curled = lion.isCurled();
        ball.visible = curled;
        body.visible = !curled;
        for (ModelPart leg : legs) leg.visible = !curled;
        if (curled) {
            animate(lion.rollState, ArmadilloLionAnimations.ROLL, ageInTicks);
            return;
        }
        // rolling up: over the last part of the curl the ball grows from small as the lion hides;
        // the uncurl reverses it
        ball.visible = false;
        if (lion.curlState.isStarted()) {
            float t = lion.curlState.getAccumulatedTime() / 1000f / CURL_SECONDS;
            if (t > 0.55f) {
                growBall(0.6f + 0.4f * Math.min(1f, (t - 0.55f) / 0.45f));
                boolean hide = t > 0.85f;
                body.visible = !hide;
                for (ModelPart leg : legs) leg.visible = !hide;
            }
        } else if (lion.uncurlState.isStarted()) {
            float t = lion.uncurlState.getAccumulatedTime() / 1000f / CURL_SECONDS;
            if (t < 0.5f) {
                growBall(1.0f - 0.4f * Math.min(1f, t / 0.5f));
                boolean hide = t < 0.15f;
                body.visible = !hide;
                for (ModelPart leg : legs) leg.visible = !hide;
            }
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
