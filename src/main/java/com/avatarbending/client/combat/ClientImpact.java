package com.avatarbending.client.combat;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.anim.HitStopHold;
import com.avatarbending.core.combat.FlashCountdown;
import com.avatarbending.vfx.CombatClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client end of {@code SImpactFlashPacket}: remembers which bodies render white (a countdown in
 * client ticks, see {@link FlashCountdown}, so the level's game time and its sync packets play no
 * part) and applies the client-only hit-stop. {@code flashStrength} 0 turns the white flash off.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID, value = Dist.CLIENT)
public final class ClientImpact {
    private static final FlashCountdown FLASHES = new FlashCountdown();

    private ClientImpact() {}

    public static void onHit(int entityId, int ticks, boolean heavy, int attackerId) {
        AvatarBending.LOGGER.info("[combat] flash packet {} {} {}", entityId, ticks, heavy ? "heavy" : "light");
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
        FLASHES.start(entityId, ticks);
    }

    /** Whether the body is white at the current client tick. */
    public static boolean isFlashing(Entity entity) {
        if (FLASHES.isEmpty() || !CombatClientConfig.flashesOn()) return false;
        return FLASHES.active(entity.getId());
    }

    /** True once per flash, when its white pass first renders (the caller logs it). */
    static boolean firstRender(Entity entity) {
        return FLASHES.firstRender(entity.getId());
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || FLASHES.isEmpty()) return;
        if (Minecraft.getInstance().isPaused()) return;
        FLASHES.tick();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        FLASHES.clear();
        ScreenFlash.reset();
    }
}
