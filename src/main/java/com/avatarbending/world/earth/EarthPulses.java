package com.avatarbending.world.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Delivers an earth pulse to whatever was hit (P-19). Plan 3B calls this from every earth hit. */
public final class EarthPulses {
    private EarthPulses() {}

    /** @return true if a receiver handled the pulse. */
    public static boolean deliver(ServerLevel level, BlockPos pos, ServerPlayer bender, EarthPulseKind kind) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof EarthPulseReceiver receiver) {
            receiver.onEarthPulse(level, pos, state, bender, kind);
            return true;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof EarthPulseReceiver receiver) {
            receiver.onEarthPulse(level, pos, state, bender, kind);
            return true;
        }
        return false;
    }
}
