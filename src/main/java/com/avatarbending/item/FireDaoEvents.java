package com.avatarbending.item;

import com.avatarbending.AvatarBending;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The damage half of the dao's "firebending channeled down the blades" (see {@link FireDaoItem}).
 *
 * <p>It is a hurt-event hook rather than a second {@code target.hurt(...)} inside
 * {@code hurtEnemy}: a second hurt in the same tick lands inside the target's invulnerability
 * window and is discarded unless it exceeds the first hit, so a "+2" follow-up never applied. The
 * event adds the bonus to the one hit that is already going through.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class FireDaoEvents {
    private FireDaoEvents() {}

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        // Server only (ServerPlayer), melee only (PLAYER_ATTACK, not magic or thrown damage from the
        // same player), and only while a dao is actually in the main hand.
        if (!(event.getSource().getDirectEntity() instanceof ServerPlayer player)) return;
        if (!event.getSource().is(DamageTypes.PLAYER_ATTACK)) return;
        if (!(player.getMainHandItem().getItem() instanceof FireDaoItem)) return;
        if (!FireDaoItem.isChanneling(player)) return;
        event.setAmount(event.getAmount() + FireDaoItem.CHANNELED_BONUS_DAMAGE);
    }
}
