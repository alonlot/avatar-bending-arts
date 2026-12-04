package com.avatarbending.client.avatar;

import com.avatarbending.client.anim.NpcAnimDriver;
import com.avatarbending.client.anim.PlayerAnimDriver;
import com.avatarbending.npc.NpcBenderEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

/** Plays the big-move clips the server names on a player or an NPC bender (an empty id fades to neutral). */
public final class AvatarMovePoseClient {
    private AvatarMovePoseClient() {}

    public static void play(int entityId, String clipId) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        var entity = level.getEntity(entityId);
        if (entity instanceof AbstractClientPlayer player) {
            if (clipId.isEmpty()) PlayerAnimDriver.recoverToNeutral(player);
            else PlayerAnimDriver.play(player, new ResourceLocation(clipId), false);
        } else if (entity instanceof NpcBenderEntity) {
            NpcAnimDriver.play(entityId, clipId);
        }
    }
}
