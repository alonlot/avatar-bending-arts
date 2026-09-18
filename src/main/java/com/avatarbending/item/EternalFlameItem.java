package com.avatarbending.item;

import com.avatarbending.core.EternalFlameTemperature;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Eternal Flame (carriable). Canon (Fire spec sections 2 and 5): "must be held at constant
 * temperature ... too small and it dies, too large and it spirals out of control." The rule
 * itself (decay, feed, die/surge bounds, and the explicit non-canon numbers) lives in the pure
 * {@link EternalFlameTemperature}; this class only stores the value in NBT and applies the
 * outcome in the world, server side.
 */
public class EternalFlameItem extends Item {
    /** NBT key on the stack, {@code float}, 0.0-1.0. */
    public static final String TEMPERATURE = "Temperature";

    public EternalFlameItem(Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.RARE).fireResistant());
    }

    public static float temperature(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(TEMPERATURE)
                ? tag.getFloat(TEMPERATURE) : EternalFlameTemperature.START_TEMP;
    }

    public static void setTemperature(ItemStack stack, float value) {
        stack.getOrCreateTag().putFloat(TEMPERATURE, EternalFlameTemperature.clamp(value));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);

        setTemperature(stack, EternalFlameTemperature.feed(temperature(stack)));
        level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 0.6f, 1.6f);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(level instanceof ServerLevel serverLevel)) return;

        EternalFlameTemperature.Tick result = EternalFlameTemperature.tick(temperature(stack));
        setTemperature(stack, result.temperature());

        switch (result.outcome()) {
            case DIED -> {
                stack.shrink(1);
                if (entity instanceof Player player) {
                    player.displayClientMessage(
                            Component.translatable("message.avatarbending.eternal_flame_died"), true);
                }
            }
            case SURGED -> {
                // Spiraled out of control: a punishing but recoverable failure, not a hard
                // game-over. The temperature has already been settled back to RESET_TEMP.
                if (entity instanceof LivingEntity living) {
                    living.setSecondsOnFire(3);
                    serverLevel.sendParticles(ParticleTypes.LAVA,
                            living.getX(), living.getY() + 1, living.getZ(), 10, 0.3, 0.3, 0.3, 0.02);
                }
                if (entity instanceof Player player) {
                    player.displayClientMessage(
                            Component.translatable("message.avatarbending.eternal_flame_surged"), true);
                }
            }
            case BURNING -> {
                if (selected && entity.tickCount % 10 == 0) {
                    int count = (int) (result.temperature() * 6) + 1;
                    serverLevel.sendParticles(ParticleTypes.SMALL_FLAME,
                            entity.getX(), entity.getY() + 0.9, entity.getZ(), count, 0.1, 0.1, 0.1, 0.01);
                }
            }
        }
    }

    /**
     * inventoryTick rewrites the Temperature NBT every server tick, so the client receives a new
     * stack every tick. Forge's default compares stacks by identity, which would replay the
     * re-equip bob every tick; only a slot change or a different item should.
     */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !newStack.is(oldStack.getItem());
    }

    /**
     * Same cause: Forge's default uses isSameItemSameTags for non-damageable items, which would
     * reset mining progress every tick while the flame is held.
     */
    @Override
    public boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {
        return !newStack.is(oldStack.getItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        String key = switch (EternalFlameTemperature.state(temperature(stack))) {
            case WAVERING -> "tooltip.avatarbending.eternal_flame.wavering";
            case ROARING -> "tooltip.avatarbending.eternal_flame.roaring";
            case STEADY -> "tooltip.avatarbending.eternal_flame.steady";
        };
        tooltip.add(Component.translatable(key));
    }
}
