package com.avatarbending.item.festival;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/** Festival toy: right-click for a small puff of flame and sparks. No damage. */
public class PaperDragonItem extends Item {
    public static final int COOLDOWN_TICKS = 20;

    public PaperDragonItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player,
                                                           @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.pass(stack);
        if (level instanceof ServerLevel server) {
            Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(1.2));
            server.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 6, 0.15, 0.15, 0.15, 0.02);
            server.sendParticles(ParticleTypes.FIREWORK, at.x, at.y, at.z, 8, 0.2, 0.2, 0.2, 0.05);
            level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH,
                    SoundSource.PLAYERS, 0.5f, 1.4f);
        }
        player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
