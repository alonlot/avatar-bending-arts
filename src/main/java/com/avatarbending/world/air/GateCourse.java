package com.avatarbending.world.air;

import com.avatarbending.block.air.entity.GatePanelBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Spins every gate panel of one course (all panels within RADIUS of a mat or a struck panel). */
public final class GateCourse {
    public static final int RADIUS = 24;

    private GateCourse() {}

    public static int spinAround(ServerLevel level, BlockPos centre, float speed, int ticks) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-RADIUS, -3, -RADIUS), centre.offset(RADIUS, 3, RADIUS))) {
            if (level.getBlockEntity(p) instanceof GatePanelBlockEntity be) {
                be.spin(speed, ticks);
                n++;
            }
        }
        if (n > 0) TempleSfx.play(level, centre, TempleSfx.Moment.GATE_SPIN);
        return n;
    }
}
