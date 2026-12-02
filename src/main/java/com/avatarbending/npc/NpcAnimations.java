package com.avatarbending.npc;

import com.avatarbending.network.Net;
import net.minecraftforge.network.PacketDistributor;

/** Server side of NPC animation (spec 1.4): tells every watcher which clip the NPC plays now. */
public final class NpcAnimations {
    private NpcAnimations() {}

    /** Plays {@code clipId} on the NPC for every tracking player; an empty id fades back to neutral. */
    public static void send(NpcBenderEntity npc, String clipId) {
        if (npc.level().isClientSide) return;
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> npc), new SNpcAnimPacket(npc.getId(), clipId));
    }

    /** The lane-owned stagger clip in the nation's style. */
    public static String hitClip(NpcNation nation) { return "avatarbending:npc_" + nation.key() + "_hit"; }

    /** The lane-owned combat-idle loop in the nation's style. */
    public static String guardClip(NpcNation nation) { return "avatarbending:npc_" + nation.key() + "_guard"; }

    /** The lane-owned windup in the nation's style: the long anticipation (Tai Chi circle, bow stance, horse stance, turning palms). */
    public static String windupClip(NpcNation nation) { return "avatarbending:npc_" + nation.key() + "_windup"; }

    /** The lane-owned hands-draw-back after a strike (water: the pull of the push-pull). */
    public static String pullBackClip(NpcNation nation) { return "avatarbending:npc_" + nation.key() + "_pullback"; }

    /** The lane-owned teaching gesture in the nation's style (presents the technique, then demonstrates). */
    public static String teachClip(NpcNation nation) { return "avatarbending:npc_" + nation.key() + "_teach"; }

    /** The lane-owned shout gesture in the nation's style. */
    public static String barkClip(NpcNation nation) { return "avatarbending:npc_" + nation.key() + "_bark"; }
}
