package com.avatarbending.block.water;

import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.water.SwampElderRules;
import com.avatarbending.core.water.WaterProfiles;
import com.avatarbending.worldgen.water.WaterTrials;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The Foggy Swamp elder's seat in the banyan-grove tree's root chamber (water spec section 3:
 * "Meditating at it is the hook for Plantbending, and the Foggy Swamp elder is the NPC who
 * teaches it"; D4, D10, D11). After the full-moon rite, a water bender holding sixteen emeralds
 * in the main hand buys Plantbending (ruling C-13). A bloodbender is refused (ruling C-8).
 */
public class SwampElderSeatBlock extends WaterFacingBlock {

    public static final String PLANTBENDING_ID = "avatarbending:plantbending";
    public static final String PHASE_CHANGE_ID = "avatarbending:phase_change";

    public SwampElderSeatBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            trade(serverLevel, pos, serverPlayer);
        }
        return InteractionResult.CONSUME;
    }

    public static void trade(ServerLevel level, BlockPos pos, ServerPlayer player) {
        BenderState state = WaterTrials.state(player);
        if (state == null) return;
        ItemStack held = player.getMainHandItem();
        int emeralds = held.is(Items.EMERALD) ? held.getCount() : 0;
        boolean water = state.getElement() == Element.WATER;
        SwampElderRules.Verdict verdict = SwampElderRules.decide(water, WaterProfiles.get(player).isBloodbender(),
                state.hasLearned(PHASE_CHANGE_ID), state.hasLearned(PLANTBENDING_ID), emeralds);
        switch (verdict) {
            case SELL -> {
                if (state.learn(PLANTBENDING_ID, Element.WATER, MasteryTier.MASTER) != BenderState.LearnResult.LEARNED) {
                    return;
                }
                held.shrink(SwampElderRules.PRICE_EMERALDS);
                BenderCapability.sync(player);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.0,
                        pos.getZ() + 0.5, 20, 0.5, 0.5, 0.5, 0.02);
                WaterTrials.play(level, pos, SoundEvents.PLAYER_LEVELUP, 0.8f);
                WaterTrials.say(player, "swamp_elder_teaches");
            }
            case NOT_WATER -> WaterTrials.say(player, "swamp_elder_not_water");
            case BLOODBENDER -> WaterTrials.say(player, "swamp_elder_refuses_bloodbender");
            case NEEDS_PHASE_CHANGE -> WaterTrials.say(player, "swamp_elder_needs_rite");
            case ALREADY_KNOWN -> WaterTrials.say(player, "swamp_elder_already_taught");
            case NEEDS_EMERALDS -> WaterTrials.say(player, "swamp_elder_price", SwampElderRules.PRICE_EMERALDS);
        }
    }
}
