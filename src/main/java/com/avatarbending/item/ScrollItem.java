package com.avatarbending.item;

import com.avatarbending.ability.Abilities;
import com.avatarbending.core.BenderCapability;
import com.avatarbending.core.BenderData;
import com.avatarbending.core.BenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A scroll teaches exactly one ability, and refuses if the element or tier is wrong. */
public class ScrollItem extends Item {
    private final String abilityId;

    public ScrollItem(Properties properties, String abilityId) {
        super(properties);
        this.abilityId = abilityId;
    }

    public String abilityId() { return abilityId; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.success(stack);
        }

        var maybe = Abilities.REGISTRY.get(abilityId);
        if (maybe.isEmpty()) {
            // Ability not registered (its element's abilities are not merged into this build): say so
            // instead of failing silently, and keep the scroll.
            serverPlayer.displayClientMessage(Component.translatable("message.avatarbending.scroll_inert"), true);
            return InteractionResultHolder.fail(stack);
        }
        var ability = maybe.get();

        var holder = BenderData.of(player);
        if (!holder.isPresent()) return InteractionResultHolder.fail(stack);

        BenderState state = holder.resolve().orElseThrow().state();
        BenderState.LearnResult result =
                state.learn(ability.id(), ability.element(), ability.requiredTier());

        switch (result) {
            case LEARNED -> {
                stack.shrink(1);
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                        SoundSource.PLAYERS, 0.7f, 1.4f);
                serverPlayer.displayClientMessage(
                        Component.translatable("message.avatarbending.learned",
                                Component.translatable("ability.avatarbending."
                                        + ability.translationKey())), true);
                BenderCapability.sync(serverPlayer);
            }
            case ALREADY_KNOWN -> serverPlayer.displayClientMessage(
                    Component.translatable("message.avatarbending.already_known"), true);
            case WRONG_ELEMENT -> serverPlayer.displayClientMessage(
                    Component.translatable("message.avatarbending.wrong_element"), true);
            case TIER_TOO_LOW -> serverPlayer.displayClientMessage(
                    Component.translatable("message.avatarbending.tier_too_low"), true);
            case NOT_A_BENDER -> serverPlayer.displayClientMessage(
                    Component.translatable("message.avatarbending.not_a_bender"), true);
        }
        return InteractionResultHolder.success(stack);
    }
}
