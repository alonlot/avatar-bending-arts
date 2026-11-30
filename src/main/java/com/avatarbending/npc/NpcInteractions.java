package com.avatarbending.npc;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Right-click on an NPC (spec 4, 3.1): greeting by default; masters teach and sages recognise the
 * Avatar (wired by the teaching and Avatar tasks through {@link #HANDLERS}).
 */
public final class NpcInteractions {
    /** A handler returns true when it consumed the interaction. Checked in order. */
    public interface Handler {
        boolean handle(NpcBenderEntity npc, Player player);
    }

    private static final java.util.List<Handler> HANDLERS = new java.util.concurrent.CopyOnWriteArrayList<>();

    private NpcInteractions() {}

    public static void addHandler(Handler handler) { HANDLERS.add(handler); }

    public static void interact(NpcBenderEntity npc, Player player) {
        npc.getLookControl().setLookAt(player);
        for (Handler h : HANDLERS) if (h.handle(npc, player)) return;
        npc.bark(NpcBarks.Situation.GREET, 1f);
        player.displayClientMessage(Component.translatable("npc.avatarbending.greet." + npc.nation().key(),
                npc.getDisplayName()), true);
    }
}
