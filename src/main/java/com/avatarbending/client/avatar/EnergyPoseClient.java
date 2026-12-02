package com.avatarbending.client.avatar;

import com.avatarbending.client.anim.PlayerAnimDriver;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

/** The energybending stance on a player: right thumb to the target's forehead, left hand on the chest. */
public final class EnergyPoseClient {
    public static final ResourceLocation CLIP = new ResourceLocation("avatarbending", "energybend_pose");

    private EnergyPoseClient() {}

    public static void set(int entityId, boolean on) {
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(entityId) instanceof AbstractClientPlayer player)) return;
        if (on) PlayerAnimDriver.play(player, CLIP, false);
        else PlayerAnimDriver.recoverToNeutral(player);
    }
}
