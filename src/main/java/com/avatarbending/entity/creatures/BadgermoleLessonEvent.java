package com.avatarbending.entity.creatures;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.Event;
import org.jetbrains.annotations.Nullable;

/**
 * "The badgermoles have taught this player" (earth spec 3, master gate; creatures ruling C-4: the
 * teacher only teaches, the earth lane certifies). Posted on {@code MinecraftForge.EVENT_BUS}; the
 * badgermole cavern's trial controller posts it with its own position when a student passes all
 * three beats. A plain event with no logic: listeners decide what the lesson grants.
 */
public class BadgermoleLessonEvent extends Event {
    private final ServerPlayer player;
    @Nullable
    private final BlockPos controller;

    public BadgermoleLessonEvent(ServerPlayer player) {
        this(player, null);
    }

    public BadgermoleLessonEvent(ServerPlayer player, @Nullable BlockPos controller) {
        this.player = player;
        this.controller = controller == null ? null : controller.immutable();
    }

    public ServerPlayer getPlayer() { return player; }

    /** The trial controller block where the lesson was passed, or null when not taught in a cavern. */
    @Nullable
    public BlockPos getController() { return controller; }
}
