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

/** A scroll teaches exactly one ability family, and refuses if the element or tier is wrong. */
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

        var holder = BenderData.of(player);
        if (!holder.isPresent()) return InteractionResultHolder.fail(stack);

        BenderState state = holder.resolve().orElseThrow().state();
        // Learning teaches the whole family: a scroll for a variant id learns the family root
        // (with the root's element and tier), so the learned set only ever holds roots.
        var family = Abilities.REGISTRY.learn(state, abilityId);
        if (family.isEmpty()) {
            // learn() is empty for an id that is not registered (its element's abilities are not in
            // this build) or, defensively, for a registered variant whose root is missing. Only the
            // unknown-id case is an "inert scroll": say so instead of failing silently. Either way
            // the scroll is kept.
            if (Abilities.REGISTRY.get(abilityId).isEmpty()) {
                serverPlayer.displayClientMessage(Component.translatable("message.avatarbending.scroll_inert"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        var ability = family.get().root();
        BenderState.LearnResult result = family.get().result();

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
