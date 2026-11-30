package com.avatarbending.core.air;

import com.avatarbending.AvatarBending;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * "The airbender attacked" (Air spec lines 97 and 102). One stamp ends being a passive reed,
 * resets the reed streak, keeps the fight going and pauses meditation. Every way a player strikes
 * reaches it: a left-click swing ({@link AttackEntityEvent}), and any damage they cause, bows,
 * tridents and constructs included ({@link LivingAttackEvent} whose causing entity is the player).
 *
 * <p>{@link #markAttacked} is also the hook Plan 4B's air abilities call on cast (server side),
 * so a cast that deals no damage still ends the passive state.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AirCombat {

    private AirCombat() {}

    /** Plan 4B: call on every offensive air cast. Server side; a no-op without AirData. */
    public static void markAttacked(ServerPlayer player) {
        long now = player.level().getGameTime();
        AirData.of(player).ifPresent(data -> {
            data.setLastAttackGameTime(now);
            data.setReedStreak(0);
            data.markCombat(now);
        });
    }

    @SubscribeEvent
    public static void onSwing(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) markAttacked(player);
    }

    /**
     * Indirect attacks (arrows, tridents, explosions the player caused). LOWEST and receiving
     * cancelled events: a blow the target evaded or another mod vetoed was still an attack by the
     * player. A zero-damage post is a veto probe, not a blow.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onDamageCaused(LivingAttackEvent event) {
        if (event.getAmount() <= 0f) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        if (player == event.getEntity()) return; // hurting oneself is not attacking
        markAttacked(player);
    }
}
