package com.avatarbending.block.earth;

import com.avatarbending.ability.earth.MireVfx;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Earthbent thick mud (earth spec #7 Mire's R, canon <i>thick mud</i>): "sticky and slowing
 * rather than sinking" - it keeps a floor, but walking through it crawls (speed factor) and a
 * jump barely leaves it (jump factor), both set on the block's properties. Every few steps it
 * squelches. Made only by earthbending; no item; drops nothing.
 */
public class ThickMudBlock extends Block {
    public ThickMudBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (level instanceof ServerLevel server && entity.tickCount % 8 == 0
                && entity.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4) {
            MireVfx.squelch(server, entity.position(), state);
        }
        super.stepOn(level, pos, state, entity);
    }
}
