package com.avatarbending.item;

import com.avatarbending.entity.StilettoEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/** Mai's throwing stiletto (Fire spec section 5). Right-click throws one; see {@link StilettoEntity}. */
public class StilettoItem extends Item {
    /** Ticks before another can be thrown: keeps a held stack from becoming an entity firehose. */
    public static final int THROW_COOLDOWN_TICKS = 16;
    private static final float THROW_SPEED = 2.0f;
    private static final float THROW_INACCURACY = 1.0f;

    public StilettoItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player,
                                                           @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean creative = player.getAbilities().instabuild;
        if (!level.isClientSide) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.7f, 1.2f);
            StilettoEntity entity = new StilettoEntity(level, player);
            entity.setItem(stack);
            // A creative player's stiletto is not consumed, so it must not drop one either.
            entity.setRetrievable(!creative);
            entity.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f,
                    THROW_SPEED, THROW_INACCURACY);
            level.addFreshEntity(entity);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        player.getCooldowns().addCooldown(this, THROW_COOLDOWN_TICKS);
        if (!creative) stack.shrink(1);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
