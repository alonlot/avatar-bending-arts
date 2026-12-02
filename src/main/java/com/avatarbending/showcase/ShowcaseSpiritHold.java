package com.avatarbending.showcase;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.air.SpiritProjectionConstruct;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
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
 * it is held where it first comes within {@link #STOP} blocks of a dummy, so the frame shows the ghost
 * standing by the target for the rest of the take. No ability code is involved.
 */
@Mod.EventBusSubscriber(modid = AvatarBending.MODID)
public final class ShowcaseSpiritHold {
    static final double STOP = 2.0;
    private static volatile boolean armed;
    private static final Map<UUID, Vec3> HELD = new HashMap<>();

    private ShowcaseSpiritHold() {}

    /** A seeking spirit must travel to its bond, so only the free-drifting spirit is ever held. */
    static boolean holdsSpirit(boolean seeking) { return !seeking; }

    /** Beside the target at the target's depth (same distance from the camera), on the camera side, at the ghost's height. */
    static Vec3 holdSpot(Vec3 target, Vec3 ghost) {
        return new Vec3(target.x - 3.0, ghost.y, target.z);
    }

    /** The staged zombie (the first dummy) is the one the ghost stands clear of; any other mob when there is none. */
    private static Vec3 zombieOr(ServerLevel level, SpiritProjectionConstruct s, LivingEntity fallback) {
        for (net.minecraft.world.entity.monster.Zombie z : level.getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class,
                s.getBoundingBox().inflate(15, 4, 15))) {
            if (z.getType() == net.minecraft.world.entity.EntityType.ZOMBIE) return z.position();
        }
        return fallback.position();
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
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, s.getBoundingBox().inflate(STOP, 3, STOP),
                        l -> !(l instanceof Player))) {
                    double dx = e.getX() - s.getX(), dz = e.getZ() - s.getZ();
                    if (dx * dx + dz * dz <= STOP * STOP) { held = holdSpot(zombieOr(level, s, e), s.position()); HELD.put(s.getUUID(), held); break; }
                }
            }
            if (held != null) s.setPos(held.x, held.y, held.z);
        }
    }
}
