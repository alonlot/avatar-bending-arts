package com.avatarbending.item;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * Yuyan Archer ammunition (Fire spec section 5): any bow that fires this arrow looses a burning
 * arrow. {@code AbstractArrow#onHitEntity} sets a burning arrow's victim alight for five seconds,
 * so the arrow only has to stay lit for its whole flight; vanilla's Flame enchantment uses 100
 * seconds for the same reason, and so does this. No block is placed or changed by this item.
 *
 * <p>It is an {@link ArrowItem} subclass, so Forge's Infinity rule (plain arrows only) does not
 * make it free, and it must be in the {@code minecraft:arrows} item tag for bows to accept it
 * (see {@code data/minecraft/tags/items/arrows.json}).
 */
public class FlamingArrowItem extends ArrowItem {
    /** Burning time on the arrow itself (the victim's burn time is vanilla's own five seconds). */
    public static final int ARROW_BURN_SECONDS = 100;

    public FlamingArrowItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull AbstractArrow createArrow(@NotNull Level level, @NotNull ItemStack stack,
                                              @NotNull LivingEntity shooter) {
        AbstractArrow arrow = super.createArrow(level, stack, shooter);
        arrow.setSecondsOnFire(ARROW_BURN_SECONDS);
        return arrow;
    }
}
