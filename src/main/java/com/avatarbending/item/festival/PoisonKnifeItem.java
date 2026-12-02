package com.avatarbending.item.festival;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A small dagger with a poison compartment in the handle: a hit poisons the target. */
public class PoisonKnifeItem extends SwordItem {
    public static final int POISON_TICKS = 100;

    public PoisonKnifeItem(Properties properties) {
        super(Tiers.IRON, 0, -1.6f, properties.durability(120));
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        target.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TICKS, 0), attacker);
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.avatarbending.poison_knife.lore").withStyle(ChatFormatting.GRAY));
    }
}
