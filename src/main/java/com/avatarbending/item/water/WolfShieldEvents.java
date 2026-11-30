package com.avatarbending.item.water;

import com.avatarbending.AvatarBending;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The functional notch of the wolf shield (water spec 4, ruling B-1): while the shield is raised
 * and the bone-headed spear is in the other hand, every blocked hit from an attacker in reach is
 * answered by a spear thrust through the notch. Vanilla consumes the attack key while an item is
 * in use, so the thrust fires here, on the server, where the block happens.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class WolfShieldEvents {
    public static final double REACH = 3.5;
    public static final int COOLDOWN_TICKS = 20;

    private WolfShieldEvents() {}

    @SubscribeEvent
    public static void onShieldBlock(ShieldBlockEvent event) {
        counterThrust(event.getEntity(), event.getDamageSource());
    }

    /** The thrust through the notch; true when it landed. */
    public static boolean counterThrust(LivingEntity blocker, DamageSource source) {
        if (blocker.level().isClientSide || !blocker.isUsingItem()) return false;
        if (!(blocker.getUseItem().getItem() instanceof WolfShieldItem)) return false;
        InteractionHand spearHand = blocker.getUsedItemHand() == InteractionHand.MAIN_HAND
                ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack spear = blocker.getItemInHand(spearHand);
        if (!(spear.getItem() instanceof BoneSpearItem)) return false;
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == blocker || !attacker.isAlive()) return false;
        if (attacker.distanceToSqr(blocker) > REACH * REACH) return false;
        if (blocker instanceof Player player && player.getCooldowns().isOnCooldown(spear.getItem())) return false;

        DamageSource thrust = blocker instanceof Player player
                ? blocker.damageSources().playerAttack(player)
                : blocker.damageSources().mobAttack(blocker);
        boolean hit = attacker.hurt(thrust, BoneSpearItem.THRUST_DAMAGE);
        if (hit) {
            if (blocker instanceof Player player) player.getCooldowns().addCooldown(spear.getItem(), COOLDOWN_TICKS);
            spear.hurtAndBreak(1, blocker, e -> e.broadcastBreakEvent(spearHand));
            GearSounds.play(blocker, GearSounds.WOLF_SHIELD_THRUST);
        }
        return hit;
    }
}
