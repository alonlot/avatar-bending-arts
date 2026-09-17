package com.avatarbending.ability;

/** An ability that can actually run on the server. Minecraft-aware. */
public interface ServerAbility extends Ability {
    void execute(AbilityContext ctx);
}
