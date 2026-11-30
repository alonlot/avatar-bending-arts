package com.avatarbending.world.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block (or block entity) that reacts to earthbending: canon's hardware-less earthbent gates,
 * Omashu palace doors and chute loading points (earth spec 4, P-19). Implemented by Plan 3C.
 * Called on the server thread only.
 */
public interface EarthPulseReceiver {
    void onEarthPulse(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer bender, EarthPulseKind kind);
}
