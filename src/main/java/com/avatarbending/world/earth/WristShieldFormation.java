package com.avatarbending.world.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.core.earth.EarthEquipmentRules;
import com.avatarbending.item.earth.WristShieldItem;
import com.avatarbending.registry.EarthSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Kyoshi Warrior wrist shields combine edge to edge to shield the whole unit (earth spec 6; plan
 * Task 5 ruling): a shield is "raised" while it is the item in use (no 5-tick vanilla delay), and
 * any player within {@link EarthEquipmentRules#FORMATION_RADIUS} blocks horizontally of
 * {@link EarthEquipmentRules#FORMATION_MIN_SHIELDS} or more raised shields (their own included)
 * takes {@link EarthEquipmentRules#FORMATION_FACTOR} of projectile damage, from any direction.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class WristShieldFormation {
    /** Vertical tolerance: the unit stands on one level, not stacked on a stair. */
    public static final double VERTICAL_TOLERANCE = 1.5;

    private WristShieldFormation() {}

    public static boolean shieldRaised(Player player) {
        return player.isUsingItem() && player.getUseItem().getItem() instanceof WristShieldItem;
    }

    public static int raisedShieldsNear(Player victim, List<? extends Player> nearby) {
        double r = EarthEquipmentRules.FORMATION_RADIUS;
        int count = 0;
        for (Player p : nearby) {
            if (!shieldRaised(p)) continue;
            double dx = p.getX() - victim.getX();
            double dz = p.getZ() - victim.getZ();
            if (dx * dx + dz * dz <= r * r && Math.abs(p.getY() - victim.getY()) <= VERTICAL_TOLERANCE) count++;
        }
        return count;
    }

    public static float formationFactor(Player victim, List<? extends Player> nearby, boolean projectile) {
        return EarthEquipmentRules.formationFactor(raisedShieldsNear(victim, nearby), projectile);
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player victim) || victim.level().isClientSide) return;
        if (!event.getSource().is(DamageTypeTags.IS_PROJECTILE)) return;
        double r = EarthEquipmentRules.FORMATION_RADIUS + 0.5;
        List<Player> nearby = new ArrayList<>(victim.level().getEntitiesOfClass(Player.class,
                victim.getBoundingBox().inflate(r, VERTICAL_TOLERANCE, r)));
        if (!nearby.contains(victim)) nearby.add(victim);
        float factor = formationFactor(victim, nearby, true);
        if (factor < 1f) {
            event.setAmount(event.getAmount() * factor);
            victim.level().playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                    EarthSounds.WRIST_SHIELD_LOCK.get(), SoundSource.PLAYERS, 0.8f, 1.0f);
        }
    }
}
