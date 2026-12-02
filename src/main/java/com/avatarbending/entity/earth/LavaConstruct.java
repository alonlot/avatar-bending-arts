package com.avatarbending.entity.earth;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** A lava construct (disc, column or moat) that Cool to Stone can turn, whoever made it (ruling L-3). */
public interface LavaConstruct {
    /** Cools this construct now; {@code cooler} is the bender doing it. */
    void coolNow(ServerPlayer cooler);

    /** Distance from {@code point} to the nearest part of this construct. */
    double distanceTo(Vec3 point);
}
