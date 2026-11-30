package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.air.AirSprite;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AirVfxTest {
    private static final Set<VfxRamp> AIR_RAMPS = EnumSet.of(VfxRamp.AIR, VfxRamp.AIR_STREAK, VfxRamp.AIR_DUST);

    private static List<VfxSpec> oneShots() {
        return List.of(
                AirVfx.puff(Vec3.ZERO, new Vec3(0, 0, 1), 1f), AirVfx.fizzle(Vec3.ZERO), AirVfx.impact(Vec3.ZERO, 1f),
                AirVfx.gust(Vec3.ZERO, new Vec3(1, 0, 0), 8f, 30f, 1f), AirVfx.ring(Vec3.ZERO, 4f, 1f),
                AirVfx.crescent(Vec3.ZERO, new Vec3(0, 0, 1), 1.5f, 1f), AirVfx.headSphere(new Vec3(0, 1.6, 0)));
    }

    private static List<VfxSpec> sustained() {
        List<VfxSpec> out = new ArrayList<>(List.of(AirVfx.column(1.5f, 6f, 1f), AirVfx.shell(1.5f, 1f),
                AirVfx.stream(new Vec3(0, 0, 1), 8f, 20f), AirVfx.funnel(new Vec3(1, 0, 0), 5f)));
        for (AirProjectileConstruct.Shape s : AirProjectileConstruct.Shape.values()) out.add(AirVfx.flight(s, 1f, 2f));
        return out;
    }

    @Test
    void airLooksLikeAirNotFire() {
        List<VfxSpec> all = new ArrayList<>(oneShots());
        all.addAll(sustained());
        for (VfxSpec spec : all) {
            assertTrue(spec.heatSources().isEmpty(), "air never adds heat haze or bloom");
            boolean airSprite = false;
            for (VfxSpec.Emitter e : spec.emitters()) {
                assertNotEquals(VfxSpec.FLAME_EMBER, e.sprite(), "air has no flame embers");
                if (AirSprite.byId(e.sprite()) != null) {
                    airSprite = true;
                    assertTrue(AIR_RAMPS.contains(e.ramp()), "air sprites use an air ramp, got " + e.ramp());
                }
            }
            assertTrue(airSprite, "every air look is drawn with air's own sprites");
            for (VfxSpec.Ribbon r : spec.ribbons()) assertEquals(VfxRamp.AIR, r.ramp());
        }
    }

    @Test
    void sustainedSpecsKeepPerTickCountsSmall() {
        // VfxSpec: a sustained emitter's base count is PER CLIENT TICK - keep it 1..6.
        for (VfxSpec spec : sustained()) {
            for (VfxSpec.Emitter e : spec.emitters()) {
                assertTrue(e.baseCount() >= 1 && e.baseCount() <= 6, "per-tick count " + e.baseCount());
            }
        }
    }

    @Test
    void swirlRingsSpinAtTheirOwnRadius() {
        VfxSpec shell = AirVfx.shell(1.5f, 1f);
        int swirls = 0;
        for (VfxSpec.Emitter e : shell.emitters()) {
            if (!AirVfx.SWIRL.equals(e.sprite())) continue;
            swirls++;
            assertEquals(AirSprite.orbitSpeed(e.radius()), e.speed(), 1e-6, "radial speed sized to orbit this ring");
            assertEquals(1.0, e.axis().y, 1e-9, "swirl rings are horizontal");
        }
        assertTrue(swirls >= 2, "a vortex shell is stacked rings");
    }

    @Test
    void theColumnFlaresUpwardWithDustAtItsFoot() {
        VfxSpec col = AirVfx.column(1f, 6f, 1f);
        double lowR = Double.MAX_VALUE, highR = 0, lowY = Double.MAX_VALUE, highY = -1;
        boolean dust = false;
        for (VfxSpec.Emitter e : col.emitters()) {
            if (AirVfx.DUST.equals(e.sprite())) {
                dust = true;
                assertEquals(VfxRamp.AIR_DUST, e.ramp());
                assertTrue(e.origin().y < 0.5, "dust at the foot");
            }
            if (AirVfx.SWIRL.equals(e.sprite())) {
                if (e.origin().y < lowY) { lowY = e.origin().y; lowR = e.radius(); }
                if (e.origin().y > highY) { highY = e.origin().y; highR = e.radius(); }
            }
        }
        assertTrue(dust, "a dust swirl at the feet");
        assertTrue(highR > lowR, "a tornado widens toward the top");
    }

    @Test
    void theAirRampFadesInAndOutAndIsPale() {
        float[] mid = VfxRamp.AIR.ramp().sample(0.3f);
        assertTrue(mid[0] > 0.8f && mid[1] > 0.8f && mid[2] > 0.9f, "near white");
        assertTrue(mid[2] >= mid[0], "white-blue, not warm");
        assertTrue(mid[3] < 0.5f, "low alpha: moving air, not light");
        assertSame(VfxRamp.AIR, VfxRamp.byWireId(10), "wire id 10 (R4B-RAMP)");
        for (VfxRamp r : AIR_RAMPS) assertTrue(r.wireId() >= 8 && r.wireId() <= 15, "air ids 8-15 (drift E23)");
    }
}
