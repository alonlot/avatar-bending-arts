package com.avatarbending.block;

import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;

/**
 * The Caldera Town firebending academy's awakening brazier (Fire spec section 3; master spec
 * sections 8 and 9): a non-bender who uses it awakens as a Novice firebender.
 *
 * <p><b>Deviation, stated explicitly (master spec section 4 rule):</b> canon names the academy
 * as the awakening trial's location but does not describe the ceremony itself. This brazier
 * interaction is this mod's own filling-in, not a wiki fact.
 *
 * <p>Server-authoritative: the client only returns SUCCESS for the hand swing; the element and
 * tier change happen on the server and are then synced. Anyone who already bends (any element,
 * any tier) is refused and left unchanged, so an Adept or Master firebender is never demoted.
 */
public class AwakeningBrazierBlock extends Block {
    public AwakeningBrazierBlock(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull InteractionResult use(BlockState state, Level level, BlockPos pos,
                                           Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }

        BenderData.of(serverPlayer).ifPresent(data -> {
            var s = data.state();
            // awaken() refuses anyone whose element is already set; checking its result (not
            // only getElement()) keeps the tier write below unreachable for existing benders.
            if (s.getElement() != Element.NONE || !s.awaken(Element.FIRE)) {
                serverPlayer.displayClientMessage(
                        Component.translatable("message.avatarbending.already_a_bender"), true);
                return;
            }
            s.setTier(MasteryTier.NOVICE);
            BenderCapability.sync(serverPlayer);
            // Vanilla placeholder; Plan 1E Task 11 swaps in the custom awakening cue.
            level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0f, 0.7f);
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 1.0,
                        pos.getZ() + 0.5, 30, 0.4, 0.6, 0.4, 0.03);
            }
            serverPlayer.displayClientMessage(
                    Component.translatable("message.avatarbending.awakened_fire"), false);
        });
        return InteractionResult.CONSUME;
    }
}
