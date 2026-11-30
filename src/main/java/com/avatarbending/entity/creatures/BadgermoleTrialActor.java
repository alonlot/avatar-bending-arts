package com.avatarbending.entity.creatures;

import net.minecraft.core.BlockPos;

import java.util.List;

/**
 * Beat 3 of the badgermole trial ("copy the badgermoles", earth spec 3) performed by a creature.
 * The badgermole entity implements this and is attached to the cavern's trial controller; while
 * it is pacified the controller hands it the route (the tremor pads of the sequence, in order)
 * instead of pulsing the pads itself.
 */
public interface BadgermoleTrialActor {
    /** Walk the route (pad floor blocks, in order), stamping on each pad. */
    void leadRoute(List<BlockPos> route);

    /** Calm and willing to lead right now. */
    boolean isPacified();
}
