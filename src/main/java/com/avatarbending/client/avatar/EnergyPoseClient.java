package com.avatarbending.client.avatar;

import com.avatarbending.client.anim.PlayerAnimDriver;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

import java.util.HashSet;
import java.util.Set;

/** The energybending stance on a player: right thumb to the target's forehead, left hand on the chest. */
public final class EnergyPoseClient {
    public static final ResourceLocation CLIP = new ResourceLocation("avatarbending", "energybend_pose");

    private static final Set<Integer> ON = new HashSet<>();

    private EnergyPoseClient() {}

    /** Ids of the players whose stance is on; the keeper in client/anim re-plays the clip for them if another clip displaced it. */
    public static Set<Integer> active() { return ON; }

    public static void clear() { ON.clear(); }

    public static void set(int entityId, boolean on) {
        if (on) ON.add(entityId); else ON.remove(entityId);
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(entityId) instanceof AbstractClientPlayer player)) return;
        if (on) PlayerAnimDriver.play(player, CLIP, false);
        else PlayerAnimDriver.recoverToNeutral(player);
    }
}
