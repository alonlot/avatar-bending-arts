package com.avatarbending.block;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.fire.PadStepDedupe;
import com.avatarbending.worldgen.fire.DancingDragonTrial;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;

/**
 * A pressure foot-pad of the sunstone chamber's Dancing Dragon trial (Fire spec section 3:
 * "twenty statues, each showing one step of the form, and pressure foot-pads that raise a
 * pedestal").
 *
 * <p>Each of the 20 pads in a chamber is this same block with a different {@link #STEP} value
 * baked in by the sunstone chamber structure script (Task 7). Stepping on pad N reports
 * "step N was performed" to {@link DancingDragonTrial} (Task 4); the pad itself has no idea
 * whether that was the right step - sequencing is the trial's job, not the block's.
 */
public class DragonStepPlateBlock extends Block {
    public static final IntegerProperty STEP = IntegerProperty.create("step", 0, 19);
    public static final BooleanProperty POWERED = BooleanProperty.create("powered");

    private static final VoxelShape SHAPE = Shapes.box(0.0625, 0.0, 0.0625, 0.9375, 0.0625, 0.9375);
    /** Ticks a stepped-on pad stays powered before it resets. */
    public static final int RESET_TICKS = 10;

    /** Who fired which pad when: a bounded, per-player gate (server thread only; see {@link PadStepDedupe}). */
    private static final PadStepDedupe STEPPED = new PadStepDedupe(RESET_TICKS);

    /** Drops a player's dedupe entry on logout and everything on server stop, so the table never holds stale players. */
    @Mod.EventBusSubscriber(modid = AvatarBending.MODID)
    public static final class Housekeeping {
        private Housekeeping() {}

        @SubscribeEvent
        public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
            STEPPED.forget(event.getEntity().getUUID());
        }

        @SubscribeEvent
        public static void onServerStopping(ServerStoppingEvent event) {
            STEPPED.clear();
        }
    }

    public DragonStepPlateBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STEP, 0).setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STEP, POWERED);
    }

    @Override
    public @NotNull VoxelShape getShape(BlockState state, BlockGetter level,
                                         BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) return;
        if (!(entity instanceof Player player)) return;
        // 1.20.1's Entity#checkInsideBlocks calls entityInside for every block the bounding
        // box overlaps, ignoring the block's shape. Without this guard, a player standing on
        // the shared corner of two diagonally adjacent pads would fire both in the same tick,
        // in loop order rather than form order. Only the pad under the player's feet counts.
        if (!entity.blockPosition().equals(pos)) return;

        // POWERED is the pad's visual state only. Whether this step is reported is decided per performer:
        // progress belongs to the player (Ruling R16), so a performer arriving while another is on (or has
        // just powered) the same pad must still advance, and a performer who stays on the pad is reported once
        // per RESET_TICKS, not every tick the pad overlaps them.
        if (!state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, true), 3);
            level.scheduleTick(pos, this, RESET_TICKS);
        }
        if (!STEPPED.tryFire(player.getUUID(), pos.asLong(), level.getGameTime())) return;
        DancingDragonTrial.onStep(serverLevel, pos, player, state.getValue(STEP));
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, false), 3);
        }
    }

    // 1.20.1 signature (4 args); the plan's 2-arg form is from a later Minecraft version.
    @Override
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos,
                                  PathComputationType type) {
        return true;
    }
}
