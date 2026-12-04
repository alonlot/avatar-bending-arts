package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.ability.fire.CombustionCharge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Staging of the combustion misfire take ({@link ShowcaseRoster#PROFILE_COMBUSTION_MISFIRE}): a few ticks into the
 * charge something hits the caster (a small blow, as a thrown stone would), which makes the charge misfire at the
 * head exactly as in play. Armed by {@link ShowcaseStage}; fires once, gives up after 30 s.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class CombustionStage {
    /** Ticks of charge held when the blow lands (the rings are up by then). */
    private static final int BLOW_AT = 9;
    private static final int GIVE_UP_TICKS = 600;
    private static final float BLOW = 2f;

    private static ServerPlayer caster;
    private static long giveUpAt;

    private CombustionStage() {}

    static void arm(ServerPlayer player, boolean misfireTake) {
        caster = misfireTake ? player : null;
        giveUpAt = player.serverLevel().getGameTime() + GIVE_UP_TICKS;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || caster == null) return;
        if (caster.isRemoved() || caster.serverLevel().getGameTime() > giveUpAt) {
            caster = null;
            return;
        }
        if (CombustionCharge.heldTicks(caster) >= BLOW_AT) {
            ServerPlayer hit = caster;
            caster = null;
            // The showcase caster is creative (invulnerable to ordinary damage, so the hurt event would never fire):
            // the blow uses a source that bypasses invulnerability, which still runs the real LivingHurtEvent path.
            hit.invulnerableTime = 0;
            hit.hurt(hit.serverLevel().damageSources().genericKill(), BLOW);
        }
    }
}
