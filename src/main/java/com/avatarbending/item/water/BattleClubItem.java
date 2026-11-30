package com.avatarbending.item.water;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The Water Tribe battle club (water spec 5): carved from a polar bear femur, a heavy ball head and
 * a hooking notch for catching enemy weapons. The notch disarms: a hit that lands while the club is
 * off cooldown knocks the target's main-hand item to the ground (pick-up delay 2 s) and puts the
 * club on a 3 s cooldown.
 */
public class BattleClubItem extends WaterMeleeItem {
    public static final int DISARM_COOLDOWN_TICKS = 60;
    public static final int PICKUP_DELAY_TICKS = 40;
    /** Game time before which a club swung by a non-player cannot disarm again (players use item cooldowns). */
    private static final String READY_AT = "avatarbending_disarm_ready_at";

    public BattleClubItem(Tier tier, Properties properties) {
        super(tier, 4.0f, -3.0f, properties);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        tryDisarm(stack, target, attacker);
        return super.hurtEnemy(stack, target, attacker);
    }

    /** Hooks {@code target}'s main-hand item out with the notch. True if something was knocked away. */
    public static boolean tryDisarm(ItemStack club, LivingEntity target, LivingEntity attacker) {
        Level level = attacker.level();
        if (level.isClientSide) return false;
        if (attacker instanceof Player player) {
            if (player.getCooldowns().isOnCooldown(club.getItem())) return false;
        } else if (club.hasTag() && level.getGameTime() < club.getTag().getLong(READY_AT)) {
            return false;
        }
        ItemStack held = target.getMainHandItem();
        if (held.isEmpty()) return false;
        target.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        ItemEntity dropped = target.spawnAtLocation(held.copy(), 0.5f);
        if (dropped != null) dropped.setPickUpDelay(PICKUP_DELAY_TICKS);
        if (attacker instanceof Player player) {
            player.getCooldowns().addCooldown(club.getItem(), DISARM_COOLDOWN_TICKS);
        } else {
            club.getOrCreateTag().putLong(READY_AT, level.getGameTime() + DISARM_COOLDOWN_TICKS);
        }
        GearSounds.play(target, GearSounds.BATTLE_CLUB_DISARM);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY));
    }
}
