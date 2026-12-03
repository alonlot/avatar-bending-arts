package com.avatarbending.client.combat;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.anim.HitStopHold;
import com.avatarbending.vfx.CombatClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/**
 * Client end of {@code SImpactFlashPacket}: remembers which bodies render white (until a game
 * tick) and applies the client-only hit-stop. {@code flashStrength} 0 turns the white flash off.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class ClientImpact {
    /** Entity id -> client game time after which the body is no longer white. */
    private static final Map<Integer, Long> FLASH_UNTIL = new HashMap<>();

    private ClientImpact() {}

    public static void onHit(int entityId, int ticks, boolean heavy, int attackerId) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        if (CombatClientConfig.flashesOn()) flash(level, entityId, ticks);
        int stop = CombatClientConfig.hitStopTicks();
        if (heavy && stop > 0) {
            Entity target = level.getEntity(entityId);
            if (target != null) HitStopHold.hold(target, stop);
            Entity attacker = attackerId >= 0 ? level.getEntity(attackerId) : null;
            if (attacker != null) HitStopHold.hold(attacker, stop);
        }
    }

    /** Makes the body white for {@code ticks} client ticks from now (also used by the break-out burst). */
    public static void flash(ClientLevel level, int entityId, int ticks) {
        if (ticks <= 0) return;
        FLASH_UNTIL.put(entityId, level.getGameTime() + ticks);
    }

    /** Whether the body is white at the current client tick. */
    public static boolean isFlashing(Entity entity) {
        if (FLASH_UNTIL.isEmpty() || !CombatClientConfig.flashesOn()) return false;
        Long until = FLASH_UNTIL.get(entity.getId());
        if (until == null) return false;
        if (entity.level().getGameTime() >= until) {
            FLASH_UNTIL.remove(entity.getId());
            return false;
        }
        return true;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        FLASH_UNTIL.clear();
        ScreenFlash.reset();
    }
}
