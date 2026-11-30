package com.avatarbending.item.air;

import com.avatarbending.core.air.WhistleRange;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Air spec line 387 and §9 lines 489-491: pitch "above human hearing, so it appears silent" -
 * the player hears a faint air-puff and nothing else, while animals react. The keyed-bison field
 * ({@link #BONDED_BISON_TAG}) is written on Bonding Day by the creatures lane's flying bison, and a
 * keyed whistle calls that bison from any distance ({@code entity.creatures.BisonCall}).
 */
public class BisonWhistleItem extends Item {
    /** See {@link WhistleRange#CALL_RANGE}. */
    public static final double CALL_RANGE = WhistleRange.CALL_RANGE;
    /** See {@link WhistleRange#MAX_CALL_RANGE}: the cap {@link #blow} clamps any range to. */
    public static final double MAX_CALL_RANGE = WhistleRange.MAX_CALL_RANGE;
    public static final int COOLDOWN_TICKS = 40;
    /**
     * Long, in the animal's Forge persistent data (saved with the entity): the game time it last
     * heard the whistle. Written for every animal that reacts; nothing reads it yet. It is the hook
     * for Phase 5's flying bison (R-BISON), which answers a whistle heard within a short window,
     * and it is how the GameTests observe who heard.
     */
    public static final String HEARD_KEY = "avatarbending:heard_bison_whistle";
    /** Reserved for Phase 5 Bonding Day: the UUID of the one bison this whistle is keyed to. */
    public static final String BONDED_BISON_TAG = "BondedBison";

    public BisonWhistleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.success(stack);
        }
        blow(serverPlayer, CALL_RANGE);
        com.avatarbending.entity.creatures.BisonCall.answer(serverPlayer, stack); // creatures lane: the keyed bison
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        return InteractionResultHolder.success(stack);
    }

    /**
     * Blows the whistle. Public so Plan 4B's Breath of Wind (Air spec line 77, "amplify a
     * whistle") can call it with a larger range; the range is clamped to [0, MAX_CALL_RANGE].
     * Stamps {@link #HEARD_KEY} on every animal that heard it. @return how many animals heard it.
     */
    public static int blow(ServerPlayer player, double requestedRange) {
        double range = WhistleRange.clamp(requestedRange);
        Level level = player.level();
        level.playSound(null, player.blockPosition(), SoundEvents.HORSE_BREATHE,
                SoundSource.PLAYERS, 0.15f, 1.9f);
        long now = level.getGameTime();
        int heard = 0;
        for (Animal animal : level.getEntitiesOfClass(Animal.class,
                player.getBoundingBox().inflate(range), Animal::isAlive)) {
            if (animal.distanceToSqr(player) > range * range) continue;
            animal.getNavigation().stop();
            animal.getLookControl().setLookAt(player, 30f, 30f);
            animal.getPersistentData().putLong(HEARD_KEY, now);
            heard++;
        }
        return heard;
    }

    public static Optional<UUID> bondedBison(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.hasUUID(BONDED_BISON_TAG)
                ? Optional.of(tag.getUUID(BONDED_BISON_TAG)) : Optional.empty();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("item.avatarbending.bison_whistle.lore")
                .withStyle(ChatFormatting.GRAY));
    }
}
