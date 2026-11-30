package com.avatarbending.core.air.bending;

import com.avatarbending.primitive.TargetingMath;
import com.avatarbending.primitive.TargetingMath.Vec;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The blocks a gust cone fills, for area world edits (Breath of Wind's gale): the centre of every
 * block whose centre lies inside the cone, nearest first so a per-cast edit budget is spent on the
 * near blocks. These are VOLUMETRIC samples, not ray hits, so callers may floor them with
 * BlockPos.containing (CONTROLLER_RULES 7 is about seeding from a ray hit). Pure. Bounded.
 */
public final class ConeSampler {
    public static final int MAX_POINTS = 512;
    /** Hard bound on the scanned box (blocks per axis from the apex). */
    public static final int MAX_REACH = 24;

    private ConeSampler() {}

    public static List<Vec> blockCentres(Vec apex, Vec dir, double range, double halfAngleDegrees) {
        List<Vec> out = new ArrayList<>();
        if (!apex.isFinite() || !dir.isFinite() || !(range > 0) || PushMath.normalize(dir).equals(Vec.ZERO)) return out;
        int reach = (int) Math.ceil(Math.min(range, MAX_REACH));
        int ax = (int) Math.floor(apex.x()), ay = (int) Math.floor(apex.y()), az = (int) Math.floor(apex.z());
        for (int x = ax - reach; x <= ax + reach; x++) {
            for (int y = ay - reach; y <= ay + reach; y++) {
                for (int z = az - reach; z <= az + reach; z++) {
                    Vec c = new Vec(x + 0.5, y + 0.5, z + 0.5);
                    if (TargetingMath.inCone(apex, dir, c, range, halfAngleDegrees)) out.add(c);
                }
            }
        }
        out.sort(Comparator.comparingDouble(c -> c.minus(apex).length()));
        return out.size() > MAX_POINTS ? new ArrayList<>(out.subList(0, MAX_POINTS)) : out;
    }
}
