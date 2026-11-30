package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxSpec;
import net.minecraft.world.phys.Vec3;

/** Skeleton (Plan 4B Task 2); Plan 4B Task 4 replaces this file with the real air looks. */
public final class AirVfx {
    private AirVfx() {}

    public static VfxSpec puff(Vec3 at, Vec3 dir, float power) { return VfxSpec.builder().build(); }

    public static VfxSpec fizzle(Vec3 at) { return VfxSpec.builder().build(); }
}
