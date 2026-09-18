package com.avatarbending.ability;

import com.avatarbending.core.BenderState;
import net.minecraft.server.level.ServerPlayer;

/**
 * @param charge 0.0 for a tap, up to 1.0 for a fully held charge.
 */
public record AbilityContext(ServerPlayer player, BenderState state, float charge) {}
