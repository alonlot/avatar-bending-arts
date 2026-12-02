package com.avatarbending.item.festival;

import com.avatarbending.core.fire.ChiliBuff;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/** Fire flakes and chili: food with a short "spicy" flame burst; the chili also feeds a firebender's chi. */
public class SpicyFoodItem extends Item {
    private final boolean chiBuff;

    public SpicyFoodItem(Properties properties, boolean chiBuff) {
        super(properties);
        this.chiBuff = chiBuff;
    }

    @Override
    public @NotNull ItemStack finishUsingItem(@NotNull ItemStack stack, @NotNull Level level,
                                              @NotNull LivingEntity eater) {
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.FLAME, eater.getX(), eater.getEyeY() - 0.2, eater.getZ(),
                    6, 0.2, 0.1, 0.2, 0.02);
            if (chiBuff && eater instanceof ServerPlayer player) ChiliBuff.apply(player);
        }
        return super.finishUsingItem(stack, level, eater);
    }
}
