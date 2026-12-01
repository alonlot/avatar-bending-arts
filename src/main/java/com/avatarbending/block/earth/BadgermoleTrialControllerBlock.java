package com.avatarbending.block.earth;

import com.avatarbending.registry.EarthBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * The heart of the badgermole cavern (earth spec 3, master gate): the den's centre floor block,
 * unbreakable, no drops, carved like chiseled stone bricks. Its block entity runs the trial and the
 * cavern upkeep on the server.
 */
public class BadgermoleTrialControllerBlock extends BaseEntityBlock {
    public BadgermoleTrialControllerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BadgermoleTrialControllerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type,
                EarthBlockEntities.BADGERMOLE_TRIAL_CONTROLLER.get(), BadgermoleTrialControllerBlockEntity::serverTick);
    }
}
