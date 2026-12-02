package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The steam screen is soft steam rising off the water: no streak ribbons, small, short-lived puffs. */
class IceBreathSteamVfxTest {
    @Test
    void steamBodyHasNoRibbonsAndShortSmallPuffs() {
        for (double radius : new double[] {1.5, 2.5, 4.0, 6.0}) {
            VfxSpec spec = IceBreathVfx.cloud(new Vec3(3, 5, 3), radius, true, 17);
            assertEquals(0, spec.ribbons().size(), "no streak ribbons in steam");
            assertTrue(!spec.emitters().isEmpty());
            for (VfxSpec.Emitter e : spec.emitters()) {
                assertTrue(e.lifetimeTicks() >= 40 && e.lifetimeTicks() <= 60, "2-3 s life, was " + e.lifetimeTicks());
                assertTrue(e.scale() <= 3.2f, "small puffs, was " + e.scale());
                assertTrue(e.baseCount() <= 6, "few puffs per update");
            }
        }
    }

    @Test
    void steamRisesFromTheSurfaceBelowTheCloudCentre() {
        Vec3 centre = new Vec3(3, 5, 3);
        VfxSpec spec = IceBreathVfx.cloud(centre, 4.0, true, 0);
        double lowest = Double.MAX_VALUE;
        for (VfxSpec.Emitter e : spec.emitters()) lowest = Math.min(lowest, e.origin().y);
        assertTrue(lowest < centre.y - 0.5, "the puffs start at the water, not at the cloud's middle");
    }

    @Test
    void theMistStillHasItsOwnBody() {
        VfxSpec mist = IceBreathVfx.cloud(new Vec3(0, 0, 0), 3.0, false, 3);
        assertTrue(mist.ribbons().size() > 0);
    }
}
