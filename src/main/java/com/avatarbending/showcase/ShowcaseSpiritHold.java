package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.air.SpiritProjectionConstruct;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Recorder staging only (never active outside a showcase take): the projected spirit drifts away along
 * the caster's look, out of the locked camera's frame within seconds. In the spiritual_projection take
 * it is held {@link #SIDE} blocks to the side of the meditating body, on the camera side (the caster's
 * right), so the frame shows body and ghost both large, side by side, with open floor and sky behind.
 * No ability code is involved.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class ShowcaseSpiritHold {
    /** CONSTANT: how far to the camera side of the body the free spirit is held (blocks). */
    public static final double SIDE = 2.5;
    private static volatile boolean armed;
    private static final Map<UUID, Vec3> HELD = new HashMap<>();

    private ShowcaseSpiritHold() {}

    /** A seeking spirit must travel to its bond, so only the free-drifting spirit is ever held. */
    static boolean holdsSpirit(boolean seeking) { return !seeking; }

    /** Beside the body ({@link #SIDE} to the caster's right, the camera side) at the body's depth and the ghost's height. */
    static Vec3 holdSpot(Vec3 body, float bodyYaw, double ghostY) {
        double rad = Math.toRadians(bodyYaw);
        return new Vec3(body.x - Math.cos(rad) * SIDE, ghostY, body.z - Math.sin(rad) * SIDE);
    }

    static void arm(boolean on) {
        armed = on;
        HELD.clear();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.LevelTickEvent event) {
        if (!armed || event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        for (SpiritProjectionConstruct s : level.getEntities(com.avatarbending.registry.AirAbilityEntities.SPIRIT_PROJECTION.get(), e -> true)) {
            if (!holdsSpirit(s.isSeeking())) continue;
            Vec3 held = HELD.get(s.getUUID());
            if (held == null) {
                Player owner = s.projectionOwner().map(level::getPlayerByUUID).orElse(null);
                if (owner == null) continue;
                held = holdSpot(owner.position(), owner.getYRot(), owner.getY());
                HELD.put(s.getUUID(), held);
            }
            s.setPos(held.x, held.y, held.z);
        }
    }
}
