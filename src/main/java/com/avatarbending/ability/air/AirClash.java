package com.avatarbending.ability.air;

import com.avatarbending.core.combat.clash.ClashBody;
import com.avatarbending.core.combat.clash.ClashProfiles;
import com.avatarbending.entity.BendingConstruct;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.server.combat.clash.ClashRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Clash registration of the air currents that the shared auto-registration leaves out: a deflecting current (the
 * Air Swipe fan) used to be skipped there, so it never clashed. It registers through the public
 * {@link ClashRegistry#register} hook with the profile of its ability id and a contact radius of its own hit
 * (the hit box half width {@code hitRadius + halfWidth}, so a 3.6-6.6 wide fan meets a shot anywhere across its
 * width). Non-deflecting currents (blast, kick, blades, ball) still register through the shared path.
 */
public final class AirClash {
    private AirClash() {}

    /** True for a moving, profiled shot of a non-air element: the fan leaves that meeting to the clash registry. */
    public static boolean leavesToClash(BendingConstruct other) {
        if (other.abilityId() == null) return false;
        Optional<ClashProfiles.Profile> profile = ClashProfiles.get(other.abilityId().toString());
        if (profile.isEmpty() || profile.get().element() == com.avatarbending.core.Element.AIR) return false;
        double dx = other.getX() - other.xo, dy = other.getY() - other.yo, dz = other.getZ() - other.zo;
        return dx * dx + dy * dy + dz * dz >= MOVING_MIN * MOVING_MIN;
    }

    /** The registry treats a shot as flying from this many blocks per tick (its own MOVING_MIN). */
    private static final double MOVING_MIN = 0.1;

    /** Registers a deflecting current as a clash body; returns whether it did (no profile: no clash). */
    public static boolean register(ServerLevel level, AirProjectileConstruct current) {
        AirProjectileConstruct.Params params = current.params();
        if (params == null || !params.deflects() || current.abilityId() == null) return false;
        Optional<ClashProfiles.Profile> profile = ClashProfiles.get(current.abilityId().toString());
        if (profile.isEmpty()) return false;
        ClashProfiles.Profile p = profile.get();
        double radius = Math.max(p.radius(), params.hitRadius() + params.halfWidth());
        ClashRegistry.register(level, current.ownerId(),
                () -> ClashProfiles.scaled(p, current.lookPower(), false, false),
                () -> current.getBoundingBox().getCenter(), null, radius, new ClashRegistry.Callbacks() {
                    @Override public void destroy() { current.discard(); }
                    @Override public void weaken(double fraction) { current.trimLife(fraction); }
                    @Override public void hold(int ticks) { current.extendLife(ticks); }
                    @Override public boolean live() { return !current.isRemoved() && current.isAlive(); }
                });
        return true;
    }
}
