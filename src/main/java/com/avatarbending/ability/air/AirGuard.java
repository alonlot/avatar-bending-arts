package com.avatarbending.ability.air;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.air.bending.ChannelRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The air techniques that act when the BENDER is struck: Air Shield's cushion ("cushion the
 * forceful fist"), stunning stance's return, the cocoon's negation. The listeners call public static
 * seams the GameTests drive directly (plan deviation 16). Other handlers may cancel the same events
 * (4A's dodge, drift E35): nothing here assumes it is the only one, and a cancelled event is skipped.
 * Server side only.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class AirGuard {
    /** CONSTANT: "cushion the forceful fist" halves a blow (shield on melee, stance on its one blow). */
    public static final float CUSHION = 0.5f;

    /** Benders whose stance took a blow, by the server tick it landed: that blow's knockback is refused. */
    private static final Map<UUID, Integer> STEADIED = new HashMap<>();

    private AirGuard() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer p)) return;
        if (blocks(p, event.getSource())) {
            event.setCanceled(true);
            raisedGuard(p, AirShield.CocoonChannel.class).ifPresent(c -> c.negated(p, event.getSource().getEntity()));
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer p)) return;
        event.setAmount(adjust(p, event.getSource(), event.getAmount()));
    }

    @SubscribeEvent
    public static void onKnockBack(LivingKnockBackEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && keepsFooting(p)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) { STEADIED.clear(); }

    /** A player leaving or dying leaves no entry behind (review m7). */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) { forget(event.getEntity().getUUID()); }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) forget(p.getUUID());
    }

    static void forget(UUID id) { STEADIED.remove(id); }

    /** Entries held (tests). */
    public static int steadiedCount() { return STEADIED.size(); }

    /** Marks {@code p}'s stance as having just taken a blow (tests; {@link #adjust} does this). */
    public static void steady(ServerPlayer p) { STEADIED.put(p.getUUID(), p.server.getTickCount()); }

    /** The cocoon negates everything except /kill and the void (R4B-COCOON). */
    public static boolean blocks(ServerPlayer p, DamageSource source) {
        return raisedGuard(p, AirShield.CocoonChannel.class).isPresent()
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /**
     * The damage the bender actually takes. Stunning stance takes the next blow from a living
     * attacker at half, returns the blast and keeps the bender's footing, then ends; a raised shield
     * cushions every melee blow by half (projectiles it turns aside instead).
     */
    public static float adjust(ServerPlayer p, DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        Optional<AirShield.StanceChannel> stance = raisedGuard(p, AirShield.StanceChannel.class);
        if (attacker instanceof LivingEntity l && l != p && stance.isPresent()) {
            stance.get().counter(p, l);
            steady(p);
            AirChannels.stop(p, null, AirChannel.Slot.GUARD, ChannelRules.EndReason.FINISHED);
            return amount * CUSHION;
        }
        if (isMelee(source) && raisedGuard(p, AirShield.ShieldChannel.class).isPresent()) return amount * CUSHION;
        return amount;
    }

    /** True during the tick a stunning stance took its blow: that blow does not move the bender. */
    public static boolean keepsFooting(ServerPlayer p) {
        Integer at = STEADIED.get(p.getUUID());
        if (at == null) return false;
        if (at != p.server.getTickCount()) {
            STEADIED.remove(p.getUUID());
            return false;
        }
        return true;
    }

    /** A blow struck in person: a living attacker hitting directly, not a projectile. */
    static boolean isMelee(DamageSource s) {
        return s.getEntity() instanceof LivingEntity && s.getDirectEntity() == s.getEntity()
                && !s.is(DamageTypeTags.IS_PROJECTILE);
    }

    private static <T extends AirShield.Guard> Optional<T> raisedGuard(ServerPlayer p, Class<T> type) {
        return AirChannels.find(p, type).filter(AirShield.Guard::raised);
    }
}
