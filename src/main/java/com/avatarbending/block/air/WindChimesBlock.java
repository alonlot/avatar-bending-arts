package com.avatarbending.block.air;

import com.avatarbending.block.air.entity.PresidingMasterBlockEntity;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Wind chimes (spec 7: "chimes are ringable by any air ability"; spec 9: "wind chimes
 * throughout the temples"). Ringing them is the sound that ends an anointing, so every ring is
 * reported to presiding masters within NOTIFY_RADIUS.
 */
public class WindChimesBlock extends Block {
    public static final int NOTIFY_RADIUS = 12;
    private static final VoxelShape SHAPE = Block.box(5, 2, 5, 11, 16, 11);

    public WindChimesBlock(Properties properties) { super(properties); }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SHAPE; }

    /** Plan 4B hook. The ringer may be null (the presiding master, or the wind). */
    public static boolean ringByAir(ServerLevel level, BlockPos pos, @Nullable ServerPlayer ringer) {
        if (!(level.getBlockState(pos).getBlock() instanceof WindChimesBlock)) return false;
        TempleSfx.play(level, pos, TempleSfx.Moment.CHIMES);
        int r = NOTIFY_RADIUS;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-r, -6, -r), pos.offset(r, 6, r))) {
            if (level.getBlockEntity(p) instanceof PresidingMasterBlockEntity be) be.onChimesRung(level);
        }
        return true;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(300) == 0) { // the wind rings them now and then (ambience, client only)
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 0.3f, 1.2f + random.nextFloat() * 0.4f, false);
        }
    }
}
