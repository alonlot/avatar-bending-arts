package com.avatarbending.block.air;

import com.avatarbending.block.air.entity.GatePanelBlockEntity;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.temple.TierLadder;
import com.avatarbending.core.air.temple.TrialKind;
import com.avatarbending.core.air.temple.TrialParams;
import com.avatarbending.registry.AirBlockEntities;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.GateCourse;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The hub post of one airbending-gate panel (spec 4 stage 1). Only airbending spins the gates:
 * an airbender who has passed the gates (or is Adept+) may right-click to spin the whole course
 * at a real chi cost, or Plan 4B's techniques call {@link #spinByAirbending}. A pupil's attempt
 * is spun for them by the course's start mat (ruling R-NPC).
 */
public class GatePanelBlock extends BaseEntityBlock {
    public static final float SPIN_CHI = 10f;
    public static final int PRACTICE_TICKS = 200;
    private static final VoxelShape POST = Block.box(6, 0, 6, 10, 16, 10);

    public GatePanelBlock(Properties properties) { super(properties); }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return POST; }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new GatePanelBlockEntity(pos, state); }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return createTickerHelper(type, AirBlockEntities.GATE_PANEL.get(), GatePanelBlockEntity::clientTick);
        }
        return createTickerHelper(type, AirBlockEntities.GATE_PANEL.get(), GatePanelBlockEntity::serverTick);
    }

    /** "set spinning ... by a master or by a pupil who has already completed the exercise". */
    public static boolean maySpin(ServerPlayer p) {
        return AirAccess.isAirbender(p)
                && (AirAccess.isTierCleared(p, TierLadder.index(TrialKind.GATES, 0))
                    || AirAccess.tier(p).allows(MasteryTier.ADEPT));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) return InteractionResult.PASS;
        if (!maySpin(sp)) {
            sp.displayClientMessage(Component.translatable("message.avatarbending.gates.cannot_spin"), true);
            TempleSfx.play(level, pos, TempleSfx.Moment.REFUSED);
            return InteractionResult.CONSUME;
        }
        boolean paid = AirAccess.bender(sp).map(s -> s.chi().spend(SPIN_CHI)).orElse(false);
        if (!paid) {
            sp.displayClientMessage(Component.translatable("message.avatarbending.gates.no_chi"), true);
            return InteractionResult.CONSUME;
        }
        GateCourse.spinAround(sl, pos, TrialParams.of(TrialKind.GATES, 0).speed(), PRACTICE_TICKS);
        return InteractionResult.CONSUME;
    }

    /** Plan 4B hook: any air technique striking a panel spins the course (chi already paid). */
    public static boolean spinByAirbending(ServerLevel level, BlockPos pos, ServerPlayer bender, float power) {
        if (!(level.getBlockState(pos).getBlock() instanceof GatePanelBlock) || !maySpin(bender)) return false;
        float p = Float.isFinite(power) ? Math.max(0f, Math.min(1f, power)) : 0f;
        float slow = TrialParams.of(TrialKind.GATES, 0).speed();
        float fast = TrialParams.of(TrialKind.GATES, 3).speed();
        return GateCourse.spinAround(level, pos, slow + (fast - slow) * p, PRACTICE_TICKS) > 0;
    }
}
