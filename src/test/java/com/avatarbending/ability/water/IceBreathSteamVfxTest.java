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

    @Test
    void theFogBankIsFewHugeNearOpaqueSprites() {
        Vec3 c = new Vec3(0, 5, 0);
        int total = 0;
        for (int age : new int[] {0, 10, 30, 36, 60, 100, 200}) {
            VfxSpec spec = IceBreathVfx.fogBank(c, 16, age);
            assertEquals(0, spec.ribbons().size());
            for (VfxSpec.Emitter e : spec.emitters()) {
                assertEquals(com.avatarbending.primitive.VfxRamp.VAPOR_FOG, e.ramp());
                assertTrue(e.scale() >= 10f, "big soft sprites, was " + e.scale());
                assertTrue(e.baseCount() <= 2);
                assertTrue(e.radius() <= 16.0001f, "never past the 16 block cap");
                total += e.baseCount();
            }
            assertTrue(spec.emitters().size() <= 12, "few emitters");
        }
        assertTrue(IceBreathVfx.fogBank(c, 16, 100).emitters().size() <= 4, "steady state: a few puffs per update");
        assertTrue(total > 0);
    }

    @Test
    void theFogRollsOutwardAndStaysLow() {
        double early = IceBreathVfx.fogBank(new Vec3(0, 5, 0), 16, 4).emitters().stream().mapToDouble(VfxSpec.Emitter::radius).max().orElse(0);
        double late = IceBreathVfx.fogBank(new Vec3(0, 5, 0), 16, 36).emitters().stream().mapToDouble(VfxSpec.Emitter::radius).max().orElse(0);
        assertTrue(late > early + 4, "the rings widen while it rolls");
        double top = IceBreathVfx.fogBank(new Vec3(0, 5, 0), 16, 36).emitters().stream().mapToDouble(e -> e.origin().y).max().orElse(0);
        assertTrue(top - 4 <= 5.0, "the layers stay within a bank some 3-8 blocks tall, top at " + top);
    }

    @Test
    void theFogRampIsNearlyOpaqueGreyWhite() {
        var ramp = com.avatarbending.primitive.VfxRamp.VAPOR_FOG.ramp();
        float[] mid = ramp.sample(0.4f);
        assertEquals(CondensationRulesAlpha.ALPHA, mid[3], 1e-3);
        assertTrue(mid[0] >= 0.66f && mid[0] <= 0.76f && mid[2] >= 0.72f && mid[2] <= 0.81f, "#acb4bc..#bec5cb");
        assertTrue(mid[3] > com.avatarbending.primitive.VfxRamp.VAPOR.ramp().sample(0.2f)[3], "denser than the small steam");
    }

    private static final class CondensationRulesAlpha {
        static final float ALPHA = com.avatarbending.core.water.CondensationRules.FOG_ALPHA;
    }
}
