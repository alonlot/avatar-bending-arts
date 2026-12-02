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
        VfxSpec mist = IceBreathVfx.cloud(new Vec3(0, 0, 0), 3.0, false, 30);
        assertEquals(0, mist.ribbons().size(), "soft puffs, no streak ribbons");
        assertTrue(mist.emitters().size() >= 3);
    }

    @Test
    void theMistBuildsOnlyAfterTheExhaleArrivesAndStaysThin() {
        assertTrue(IceBreathVfx.cloud(new Vec3(0, 0, 0), 3.0, false, 0).emitters().isEmpty(), "nothing at the targets at the cast");
        assertEquals(0f, IceBreathVfx.buildUp(4), 1e-6);
        assertEquals(1f, IceBreathVfx.buildUp(14), 1e-6);
        assertTrue(IceBreathVfx.buildUp(9) > 0f && IceBreathVfx.buildUp(9) < 1f);
        VfxSpec full = IceBreathVfx.cloud(new Vec3(0, 0, 0), 3.0, false, 40);
        for (VfxSpec.Emitter e : full.emitters()) assertTrue(e.baseCount() <= 8, "a thin fog, count " + e.baseCount());
    }

    @Test
    void theExhaleRunsFromTheMouthAlongTheLook() {
        VfxSpec p = IceBreathVfx.exhale(new Vec3(0, 1.6, 0), new Vec3(0, 0, 5), 5);
        assertTrue(!p.emitters().isEmpty());
        for (VfxSpec.Emitter e : p.emitters()) assertEquals(1.6, e.origin().y, 1e-6);
    }

    @Test
    void theDrillContactThrowsDustAndGritOutOfItsFace() {
        VfxSpec c = WaterSpoutVfx.contact(new Vec3(0, 2, 4), new Vec3(0, 0, -1));
        assertTrue(c.emitters().size() >= 3);
        assertTrue(WaterSpoutVfx.contact(new Vec3(0, 2, 4), Vec3.ZERO).emitters().size() >= 3, "a zero normal still renders");
    }

    @Test
    void theTunnelMouthPuffIsBiggerThanTheMeltFrontPuff() {
        float puff = 0, front = 0;
        for (VfxSpec.Emitter e : PhaseChangeVfx.mouthPuff(new Vec3(0, 2, 3), new Vec3(0, 0, -1)).emitters()) puff = Math.max(puff, e.scale());
        for (VfxSpec.Emitter e : PhaseChangeVfx.meltFront(new Vec3(0, 2, 3), new Vec3(0, 0, -1)).emitters()) front = Math.max(front, e.scale());
        assertTrue(puff > front, puff + " vs " + front);
    }
}
