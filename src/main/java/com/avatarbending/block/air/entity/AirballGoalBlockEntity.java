package com.avatarbending.block.air.entity;

import com.avatarbending.AvatarBending;
import com.avatarbending.registry.AirBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** "A wooden square with an embedded circle that spins on a vertical axis when struck" (spec 8). */
public class AirballGoalBlockEntity extends BlockEntity implements SpinningBoard {
    private static final ResourceLocation BOARD = new ResourceLocation(AvatarBending.MODID, "textures/block/airball_goal_board.png");
    public static final float SPIN_SPEED = 0.45f;

    private float angle;
    private float prevAngle;
    private int spinTicks;
    @Nullable private UUID ball;

    public AirballGoalBlockEntity(BlockPos pos, BlockState state) {
        super(AirBlockEntities.AIRBALL_GOAL.get(), pos, state);
    }

    public void spin(int ticks) {
        spinTicks = Math.max(0, Math.min(400, ticks));
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public boolean isSpinning() { return spinTicks > 0; }

    @Nullable public UUID ball() { return ball; }

    public void setBall(@Nullable UUID id) { ball = id; setChanged(); }

    public static void tick(Level level, BlockPos pos, BlockState state, AirballGoalBlockEntity be) {
        be.prevAngle = be.angle;
        if (be.spinTicks > 0) {
            be.angle += SPIN_SPEED * Math.min(1f, be.spinTicks / 20f); // spins down
            be.spinTicks--;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("SpinTicks", spinTicks);
        if (ball != null) tag.putUUID("Ball", ball);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        spinTicks = Math.max(0, Math.min(400, tag.getInt("SpinTicks")));
        ball = tag.hasUUID("Ball") ? tag.getUUID("Ball") : null;
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override
    public AABB getRenderBoundingBox() { return new AABB(worldPosition).inflate(1.0, 1.0, 1.0); }

    @Override public float renderAngle(float partial) { return prevAngle + (angle - prevAngle) * partial; }
    @Override public float boardHalfWidth() { return 0.9f; }
    @Override public float boardHeight() { return 1.8f; }
    @Override public float boardBaseY() { return -0.4f; }
    @Override public ResourceLocation boardTexture() { return BOARD; }
}
