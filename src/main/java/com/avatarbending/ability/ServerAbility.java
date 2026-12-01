package com.avatarbending.ability;

import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/** An ability that can actually run on the server. Minecraft-aware. */
public interface ServerAbility extends Ability {
    void execute(AbilityContext ctx);

    /**
     * A world condition the cast needs, checked by the element's cast gate BEFORE chi and cooldown are
     * spent (so a cast that could do nothing costs nothing).
     *
     * @return the lang key of the refusal shown on the action bar, or null when the cast may go ahead
     */
    @Nullable
    default String precondition(ServerPlayer player) { return null; }

    /**
     * Whether this cast would only undo the ability's own lasting effect (a worn armor taken off). Such a
     * cast is allowed during the cooldown and costs no chi, and starts no cooldown.
     */
    default boolean isToggleOff(ServerPlayer player) { return false; }
}
