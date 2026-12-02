package com.avatarbending.item;

import com.avatarbending.core.EternalFlameTemperature;
import com.avatarbending.sound.FireCues;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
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
        FireCues.play(level, player, "eternal_flame.feed");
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
                boolean offhand = slot == 40;
                if ((selected || offhand) && entity instanceof LivingEntity holder) {
                    spawnHeldFlame(serverLevel, holder, offhand, result.temperature());
                }
            }
        }
    }

    /**
     * A small living flame above the hand that holds the item: a few flame particles per tick and an
     * occasional small-flame pop. The hand sits to the side of the body (from yaw and which hand), a little
     * ahead of it, so the flame is seen at the hand and not at the hip.
     */
    private static void spawnHeldFlame(ServerLevel level, LivingEntity holder, boolean offhand, float temperature) {
        boolean rightSide = (holder.getMainArm() == HumanoidArm.RIGHT) != offhand;
        double yaw = Math.toRadians(holder.yBodyRot);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);       // forward
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);      // the holder's right
        double side = rightSide ? 0.36 : -0.36;
        double x = holder.getX() + rx * side + fx * 0.38;
        double y = holder.getY() + holder.getBbHeight() * 0.62;
        double z = holder.getZ() + rz * side + fz * 0.38;
        int count = 2 + (temperature > 0.55f ? 1 : 0);
        level.sendParticles(ParticleTypes.FLAME, x, y, z, count, 0.04, 0.05, 0.04, 0.004);
        int t = holder.tickCount;
        if (t % 7 == 0) {
            level.sendParticles(ParticleTypes.SMALL_FLAME, x, y + 0.12, z, 2, 0.06, 0.06, 0.06, 0.01);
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
