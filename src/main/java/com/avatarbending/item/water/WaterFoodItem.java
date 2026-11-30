package com.avatarbending.item.water;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Sea prunes, seaweed bread, seaweed noodles, seaweed cookies (water spec 5): Water Tribe
 * cuisine that restores a little chi to a waterbender and keeps the eater warm for a while.
 */
public class WaterFoodItem extends Item {
    private final float chiRestore;
    private final int warmthTicks;
    private final boolean returnsBowl;

    public WaterFoodItem(Properties properties, float chiRestore, int warmthTicks, boolean returnsBowl) {
        super(properties);
        this.chiRestore = chiRestore;
        this.warmthTicks = warmthTicks;
        this.returnsBowl = returnsBowl;
    }

    public float chiRestore() {
        return chiRestore;
    }

    public int warmthTicks() {
        return warmthTicks;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (entity instanceof ServerPlayer player) WaterFoodEffects.apply(player, chiRestore, warmthTicks);
        if (!returnsBowl || (entity instanceof Player p && p.getAbilities().instabuild)) return result;
        if (result.isEmpty()) return new ItemStack(Items.BOWL);
        if (entity instanceof Player p) {
            ItemStack bowl = new ItemStack(Items.BOWL);
            if (!p.getInventory().add(bowl)) p.drop(bowl, false);
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY));
    }
}
