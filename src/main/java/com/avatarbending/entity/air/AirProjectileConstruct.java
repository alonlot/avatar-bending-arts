package com.avatarbending.entity.air;

import com.avatarbending.entity.BendingConstruct;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Skeleton (Plan 4B Task 4) so {@code AirForce} and {@code AirVfx} compile; Plan 4B Task 5 replaces
 * this file wholesale with the one travelling air current.
 */
public class AirProjectileConstruct extends BendingConstruct {
    /** The silhouettes of a travelling current (Task 5 gives each its look and hit shape). */
    public enum Shape { PACKET, BULLET, BALL, CRESCENT, BLADE, WAKE }

    public AirProjectileConstruct(EntityType<? extends AirProjectileConstruct> type, Level level) {
        super(type, level);
    }

    /** Sends the current along {@code direction}, owned by {@code newOwner} from now on (Task 5). */
    public void redirect(Vec3 direction, @Nullable ServerPlayer newOwner) {}

    @Override
    protected void constructTick() { discard(); }
}
