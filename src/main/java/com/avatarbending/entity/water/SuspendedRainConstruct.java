package com.avatarbending.entity.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.ability.water.WaterVfx;
import com.avatarbending.core.water.WaterPhase;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * #12 shift, suspending rain: during rain every droplet near the bender freezes in place for a few
 * seconds (the suspended rain in front of Yon Rha). The client draws the hanging drops
 * ({@code WaterBodyRenderer.droplets}) over a field of {@link #RADIUS} blocks that settles from
 * falling rain into stillness in the first ticks.
 *
 * <p><b>D7</b>: it also halts projectiles through the field - canon shows only an atmospheric
 * effect; the defensive function is what makes it worth a slot. Halted projectiles hang weightless
 * until the field ends (or its bender is gone), then fall as they were.
 */
public class SuspendedRainConstruct extends WaterConstruct {
    public static final double RADIUS = 8.0;
    public static final int LIFE_TICKS = 100;
    /** The drops finish stopping this many ticks after the cast (the render's settle time). */
    public static final int SETTLE_TICKS = 8;

    private final Map<UUID, Boolean> held = new HashMap<>();
    private int halted;

    public SuspendedRainConstruct(EntityType<? extends SuspendedRainConstruct> type, Level level) {
        super(type, level);
    }

    public int haltedCount() { return halted; }

    /** Frozen rain is a haze of ice glints, not a block. */
    @Override public boolean rendersAsBlock() { return false; }

    @Override
    protected void waterTick(@Nullable ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        Vec3 centre = owner != null ? owner.position().add(0, 1, 0) : position();
        setPos(centre.x, centre.y, centre.z);
        for (Projectile p : level.getEntitiesOfClass(Projectile.class, new AABB(centre, centre).inflate(RADIUS),
                p -> p.isAlive() && (owner == null || p.getOwner() != owner)
                        && p.position().distanceToSqr(centre) <= RADIUS * RADIUS)) {
            if (!held.containsKey(p.getUUID())) {
                held.put(p.getUUID(), p.isNoGravity());
                halted++;
            }
            p.setDeltaMovement(Vec3.ZERO);
            p.setNoGravity(true);
            p.hasImpulse = true;
            p.hurtMarked = true;
        }
    }

    private void release() {
        if (!(level() instanceof ServerLevel level)) return;
        for (Map.Entry<UUID, Boolean> e : held.entrySet()) {
            Entity entity = level.getEntity(e.getKey());
            if (entity instanceof Projectile p && p.isAlive()) p.setNoGravity(e.getValue());
        }
        held.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        release();
        super.remove(reason);
    }

    /** A faint glitter on top of the mesh drops: the field's cold. */
    @Override
    protected VfxSpec vfxSpec() {
        return WaterVfx.burst(position(), WaterPhase.ICE, 6, RADIUS * 0.7);
    }
}
