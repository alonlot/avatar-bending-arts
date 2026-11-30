package com.avatarbending.block.air.entity;

import com.avatarbending.core.air.temple.SandPaintingGrid;
import com.avatarbending.registry.AirBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Holds one SandPaintingGrid; fades it every FADE_CHECK ticks; syncs every change. */
public class SandPaintingBlockEntity extends BlockEntity {
    public static final int FADE_CHECK = 200;
    private final SandPaintingGrid grid = new SandPaintingGrid();

    public SandPaintingBlockEntity(BlockPos pos, BlockState state) {
        super(AirBlockEntities.SAND_PAINTING.get(), pos, state);
    }

    public SandPaintingGrid grid() { return grid; }

    public void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SandPaintingBlockEntity be) {
        if (level.getGameTime() % FADE_CHECK == 0 && be.grid.fade(level.getGameTime())) be.changed();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putByteArray("Sand", grid.colors());
        tag.putLongArray("Laid", grid.paintedAt());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        grid.load(tag.getByteArray("Sand"), tag.getLongArray("Laid"));
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
