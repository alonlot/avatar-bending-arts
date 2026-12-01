package com.avatarbending.world.earth;

import com.avatarbending.core.earth.EarthGrip;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Line skating (earth spec #13 shift with cables; Republic City police on the power lines): with
 * a cable spool held, ride a line (chain, bars, rail, any metal) under the feet along the
 * horizontal look, gravity held. Sneaking or leaving the line lets go.
 */
public final class LineSkatingBehaviour implements StatusBehaviour {
    static final double SPEED = 0.7;

    @Override
    public void tick(ServerPlayer player, float magnitude) {
        BlockPos under = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
        boolean onLine = Metal.holdsSpool(player) && !player.isShiftKeyDown()
                && (Metal.isLine(player.level(), under) || Metal.isLine(player.level(), under.below()));
        if (!onLine) {
            EarthGravity.release(player);
            return;
        }
        EarthGravity.hold(player, EarthGrip.NONE);
        Vec3 dir = EarthTargets.horizontalLook(player).scale(SPEED);
        player.setDeltaMovement(dir.x, 0.0, dir.z);
        player.hurtMarked = true;
        MetalbendingVfx.skate(player, dir);
    }

    @Override
    public void end(ServerPlayer player) {
        EarthGravity.release(player);
    }
}
