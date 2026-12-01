package com.avatarbending.item.water;

import com.avatarbending.AvatarBending;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Spirit Oasis vial's revival (water spec 5: it revived Aang after a fatal lightning strike).
 * Like the Totem of Undying it cancels a lethal hit from anywhere in the inventory, but cannot
 * stop damage that bypasses invulnerability (/kill, the void; ruling B-10).
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class SpiritVialEvents {
    private SpiritVialEvents() {}

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && tryRevive(player, event.getSource())) {
            event.setCanceled(true);
        }
    }

    public static boolean tryRevive(ServerPlayer player, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        ItemStack vial = findVial(player);
        if (vial.isEmpty()) return false;
        vial.shrink(1);
        player.setHealth(player.getMaxHealth());
        player.removeAllEffects();
        player.clearFire();
        player.setTicksFrozen(0);
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
        player.serverLevel().sendParticles(ParticleTypes.GLOW, player.getX(), player.getY() + 1.0, player.getZ(),
                30, 0.4, 0.8, 0.4, 0.05);
        player.serverLevel().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.5, player.getZ(),
                20, 0.3, 0.6, 0.3, 0.08);
        GearSounds.play(player, GearSounds.VIAL_REVIVE);
        player.displayClientMessage(Component.translatable("message.avatarbending.spirit_vial.revived"), false);
        return true;
    }

    private static ItemStack findVial(Player player) {
        if (player.getOffhandItem().getItem() instanceof SpiritOasisVialItem) return player.getOffhandItem();
        if (player.getMainHandItem().getItem() instanceof SpiritOasisVialItem) return player.getMainHandItem();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() instanceof SpiritOasisVialItem) return stack;
        }
        return ItemStack.EMPTY;
    }
}
