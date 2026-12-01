package com.avatarbending.block.air;

import com.avatarbending.block.air.entity.SandPaintingBlockEntity;
import com.avatarbending.core.air.temple.SandPaintingGrid;
import com.avatarbending.registry.AirBlockEntities;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * A blank stone surface for impermanent sand painting (spec 5: Avatar's quarters, "a blank stone
 * surface surrounded by vials of coloured sand"; spec 7). Right-click its top with a coloured-sand
 * vial to lay a 2x2 grain where you point; paintings fade after a day and any air blows them away.
 */
public class SandPaintingBlock extends BaseEntityBlock {
    public SandPaintingBlock(Properties properties) { super(properties); }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new SandPaintingBlockEntity(pos, state); }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, AirBlockEntities.SAND_PAINTING.get(), SandPaintingBlockEntity::serverTick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        int dye = AirAccess.sandDyeId(player.getItemInHand(hand));
        if (dye < 0 || hit.getDirection() != Direction.UP) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof SandPaintingBlockEntity be)) return InteractionResult.PASS;
        int u = (int) Math.floor((hit.getLocation().x - pos.getX()) * SandPaintingGrid.SIZE);
        int v = (int) Math.floor((hit.getLocation().z - pos.getZ()) * SandPaintingGrid.SIZE);
        u = Math.max(0, Math.min(SandPaintingGrid.SIZE - 1, u));
        v = Math.max(0, Math.min(SandPaintingGrid.SIZE - 1, v));
        if (be.grid().paint(u, v, dye, level.getGameTime())) {
            be.changed();
            TempleSfx.play(level, pos, TempleSfx.Moment.SAND_PAINT);
        }
        return InteractionResult.CONSUME;
    }

    /** Plan 4B hook: any gust across the surface scatters the painting (canon impermanence). */
    public static boolean blowAway(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof SandPaintingBlockEntity be)) return false;
        if (!be.grid().blowAway()) return false;
        be.changed();
        level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 20, 0.4, 0.05, 0.4, 0.02);
        TempleSfx.play(level, pos, TempleSfx.Moment.SAND_SCATTER);
        return true;
    }
}
