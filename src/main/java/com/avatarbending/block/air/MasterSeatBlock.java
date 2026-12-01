package com.avatarbending.block.air;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.air.temple.MasterBrackets;
import com.avatarbending.world.air.AirAccess;
import com.avatarbending.world.air.AirTempleData;
import com.avatarbending.world.air.TempleSfx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * The master's seat (ruling R-NPC stand-in for the master NPC; R-SEATSITE: at the Hanging
 * Temple). Right-click to be taught every Master technique your cleared tiers have earned (one
 * per six, MasterBrackets; ruling R-BRACKET-TIER). Performing the air scooter beside it, with
 * at least thirty tiers, is the canon invention path (spec 4 stage 2).
 */
public class MasterSeatBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final int WITNESS_RADIUS = 6;
    public static final String AIR_SCOOTER = "avatarbending:air_scooter";
    private static final VoxelShape SEAT = Block.box(0, 0, 0, 16, 8, 16);

    public MasterSeatBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SEAT; }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        visit(sp, pos, Abilities.REGISTRY::get);
        return InteractionResult.CONSUME;
    }

    /**
     * One visit to the seat, exactly as a right-click performs it: refuses non-airbenders and the
     * barred (spec 8), otherwise teaches what the tiers have earned. The lookup is injectable so
     * GameTests can supply Plan 4B's ability ids before 4B registers them. Returns the ids taught.
     */
    public static List<String> visit(ServerPlayer sp, BlockPos pos, Function<String, Optional<Ability>> lookup) {
        if (!AirAccess.isAirbender(sp)) {
            sp.displayClientMessage(Component.translatable("message.avatarbending.master_seat.not_airbender"), true);
            return List.of();
        }
        if (AirAccess.isBarred(sp)) {
            sp.displayClientMessage(Component.translatable("message.avatarbending.master_seat.barred"), false);
            TempleSfx.play(sp.level(), pos, TempleSfx.Moment.REFUSED);
            return List.of();
        }
        List<String> taught = teach(sp, lookup);
        if (taught.isEmpty()) {
            int next = MasterBrackets.nextThreshold(AirAccess.clearedTierCount(sp));
            sp.displayClientMessage(next < 0
                    ? Component.translatable("message.avatarbending.master_seat.nothing_more")
                    : Component.translatable("message.avatarbending.master_seat.next", next), false);
        }
        return taught;
    }

    /**
     * Teaches every earned, registered, not-yet-known Master technique through the normal
     * BenderState.learn rules. Unregistered ids (Plan 4B not yet merged) are skipped and taught
     * on a later visit. Barred players are refused by the caller, not here.
     */
    public static List<String> teach(ServerPlayer p, Function<String, Optional<Ability>> lookup) {
        List<String> learned = new ArrayList<>();
        Optional<BenderState> maybe = AirAccess.bender(p);
        if (maybe.isEmpty()) return learned;
        BenderState state = maybe.get();
        for (String id : MasterBrackets.earned(AirAccess.clearedTierCount(p), AirAccess.isTattooed(p))) {
            if (state.hasLearned(id)) continue;
            Optional<Ability> ability = lookup.apply(id);
            if (ability.isEmpty()) continue;
            BenderState.LearnResult r = state.learn(ability.get().id(), ability.get().element(), ability.get().requiredTier());
            if (r == BenderState.LearnResult.LEARNED) {
                learned.add(id);
                p.displayClientMessage(Component.translatable("message.avatarbending.master_seat.taught",
                        Component.translatable("ability.avatarbending." + ability.get().translationKey())), false);
            } else if (r == BenderState.LearnResult.TIER_TOO_LOW) {
                // the cast refusal's own wording ("%s needs Adept/Master mastery"); the generic
                // message.avatarbending.tier_too_low is the scroll's "not skilled enough to read this"
                p.displayClientMessage(Component.translatable("message.avatarbending.cast.tier_too_low."
                        + ability.get().requiredTier().getSerializedName(),
                        Component.translatable("ability.avatarbending." + ability.get().translationKey())), true);
            }
        }
        if (!learned.isEmpty()) {
            BenderCapability.sync(p);
            TempleSfx.play(p.level(), p.blockPosition(), TempleSfx.Moment.SEAT_TEACH);
        }
        return learned;
    }

    /**
     * Plan 4B hook: the rider of an active air scooter. Canon: Aang passed thirty-five tiers and
     * invented the air scooter; performing it for the master is the invention path. Requires a
     * seat within WITNESS_RADIUS, at least 30 cleared tiers, the scooter actually known, and an
     * unbarred bender. Returns true when the witness is (or already was) recorded.
     */
    public static boolean witnessAirScooter(ServerLevel level, ServerPlayer rider) {
        if (!AirAccess.isAirbender(rider) || AirAccess.isBarred(rider)) return false;
        if (!AirAccess.bender(rider).map(s -> s.hasLearned(AIR_SCOOTER)).orElse(false)) return false;
        if (!MasterBrackets.inventionEligible(AirAccess.clearedTierCount(rider))) return false;
        BlockPos seat = seatNear(level, rider.blockPosition());
        if (seat == null) return false;
        if (AirTempleData.get(level.getServer()).addInventor(rider.getUUID())) {
            rider.displayClientMessage(Component.translatable("message.avatarbending.master_seat.invention"), false);
            TempleSfx.play(level, seat, TempleSfx.Moment.INVENTION);
        }
        return true;
    }

    private static BlockPos seatNear(ServerLevel level, BlockPos from) {
        int r = WITNESS_RADIUS;
        for (BlockPos p : BlockPos.betweenClosed(from.offset(-r, -3, -r), from.offset(r, 3, r))) {
            if (level.getBlockState(p).getBlock() instanceof MasterSeatBlock) return p.immutable();
        }
        return null;
    }
}
