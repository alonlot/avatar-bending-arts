package com.avatarbending.client.anim;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;

/** Runs {@link RigAttachment} on a humanoid model's real ModelParts. */
public final class RigAttachmentModel {

    private RigAttachmentModel() {}

    /** Copies head, body, arms and legs in, re-attaches them, copies back. Overlay parts are the caller's job. */
    public static void apply(HumanoidModel<?> m) {
        RigAttachment.Part head = read(m.head);
        RigAttachment.Part body = read(m.body);
        RigAttachment.Part rightArm = read(m.rightArm);
        RigAttachment.Part leftArm = read(m.leftArm);
        RigAttachment.Part rightLeg = read(m.rightLeg);
        RigAttachment.Part leftLeg = read(m.leftLeg);
        RigAttachment.attach(head, body, rightArm, leftArm, rightLeg, leftLeg);
        write(head, m.head);
        write(body, m.body);
        write(rightArm, m.rightArm);
        write(leftArm, m.leftArm);
        write(rightLeg, m.rightLeg);
        write(leftLeg, m.leftLeg);
    }

    private static RigAttachment.Part read(ModelPart p) {
        return new RigAttachment.Part(p.x, p.y, p.z, p.xRot, p.yRot, p.zRot);
    }

    private static void write(RigAttachment.Part s, ModelPart p) {
        p.x = s.x; p.y = s.y; p.z = s.z;
        p.xRot = s.xRot; p.yRot = s.yRot; p.zRot = s.zRot;
    }
}
