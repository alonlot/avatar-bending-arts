package com.avatarbending.item;

import com.avatarbending.AvatarBending;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The damage half of the dao's "firebending channeled down the blades" (see {@link FireDaoItem}).
 *
 * <p>It is a hurt-event hook rather than a second {@code target.hurt(...)} inside
 * {@code hurtEnemy}: a second hurt in the same tick lands inside the target's invulnerability
 * window and is discarded unless it exceeds the first hit, so a "+2" follow-up never applied. The
 * event adds the bonus to the one hit that is already going through.
 *
 * <p>The bonus applies only to a real melee swing (Ruling R26). Fire Fists deals its damage with
 * {@code damageSources().playerAttack(player)}, the same type as a swing, and sweep victims take the
 * same type too, so the damage type alone cannot tell them apart. Forge fires
 * {@link AttackEntityEvent} at the very start of {@code Player#attack} for the primary target only
 * (never for sweep victims), strictly before that attack's hurt, so the swing is recorded as a
 * marker (player, primary target id, game tick) which the hurt hook consumes. A hurt that has no
 * matching marker (Fire Fists, a sweep victim, a second hurt) gets no bonus.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class FireDaoEvents {
    private FireDaoEvents() {}

    /** A real swing: who is the primary target and on which tick. */
    private record Swing(int targetId, long gameTime) {}

    /** One entry per player at most; removed on use and on logout, so it cannot grow past the player count. */
    private static final Map<UUID, Swing> SWINGS = new HashMap<>();

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        Player attacker = event.getEntity();
        if (!(attacker instanceof ServerPlayer player)) return;
        SWINGS.put(player.getUUID(), new Swing(event.getTarget().getId(), player.level().getGameTime()));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SWINGS.remove(event.getEntity().getUUID());
    }

    /** Visible for tests: the number of players with an unconsumed swing marker. */
    public static int pendingSwingMarkers() {
        return SWINGS.size();
    }

    /** Consumes the marker; true only if it is for this victim on this same tick. */
    private static boolean consumeSwing(ServerPlayer player, int victimId) {
        Swing swing = SWINGS.remove(player.getUUID());
        return swing != null && swing.targetId() == victimId && swing.gameTime() == player.level().getGameTime();
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        // Server only (ServerPlayer), melee only (PLAYER_ATTACK, not magic or thrown damage from the
        // same player), and only while a dao is actually in the main hand.
        if (!(event.getSource().getDirectEntity() instanceof ServerPlayer player)) return;
        if (!event.getSource().is(DamageTypes.PLAYER_ATTACK)) return;
        if (!(player.getMainHandItem().getItem() instanceof FireDaoItem)) return;
        if (!FireDaoItem.isChanneling(player)) return;
        if (!consumeSwing(player, event.getEntity().getId())) return;
        event.setAmount(event.getAmount() + FireDaoItem.CHANNELED_BONUS_DAMAGE);
    }
}
