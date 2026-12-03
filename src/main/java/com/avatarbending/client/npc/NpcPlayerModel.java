package com.avatarbending.client.npc;

import com.avatarbending.client.anim.NpcAnimDriver;
import com.avatarbending.client.anim.RigAttachmentModel;
import com.avatarbending.npc.NpcBenderEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;

/** The player model, posed by the NPC's current bending clip after vanilla's walk/look pose. */
public class NpcPlayerModel extends PlayerModel<NpcBenderEntity> {
    public NpcPlayerModel(ModelPart root, boolean slim) {
        super(root, slim);
    }

    @Override
    public void setupAnim(NpcBenderEntity npc, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        super.setupAnim(npc, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        if (NpcAnimDriver.apply(npc, this, ageInTicks - npc.tickCount)) {
            RigAttachmentModel.apply(this);
            hat.copyFrom(head);
            jacket.copyFrom(body);
            leftSleeve.copyFrom(leftArm);
            rightSleeve.copyFrom(rightArm);
            leftPants.copyFrom(leftLeg);
            rightPants.copyFrom(rightLeg);
        }
    }
}
