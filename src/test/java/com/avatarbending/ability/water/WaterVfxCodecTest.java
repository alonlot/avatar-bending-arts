package com.avatarbending.ability.water;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.network.VfxSpecCodec;
import com.avatarbending.primitive.EmitterShape;
import com.avatarbending.primitive.VfxRamp;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** A water spec survives 1D's single codec (row E16) with its sprite and blue ramp intact. */
class WaterVfxCodecTest {
    private static VfxSpec roundTrip(VfxSpec spec) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        VfxSpecCodec.write(buf, spec);
        return VfxSpecCodec.read(buf);
    }

    @Test
    void streamSpecRoundTripsThroughTheGenericCodec() {
        VfxSpec spec = WaterVfx.stream(new Vec3(0, 1.6, 0), new Vec3(0, 1.2, 6), WaterPhase.LIQUID, 1f);
        VfxSpec back = roundTrip(spec);
        assertEquals(spec, back);
        assertEquals(WaterVfx.SPRITE, back.emitters().get(0).sprite());
        assertEquals(VfxRamp.WATER, back.emitters().get(0).ramp());
        assertTrue(back.ribbons().get(0).points().size() >= 5, "the stream ribbon is a real arc");
    }

    @Test
    void everyBuilderProducesAValidSpecThatRoundTrips() {
        Vec3 at = new Vec3(1, 2, 3);
        VfxSpec[] specs = {
                WaterVfx.burst(at, WaterPhase.ICE, 500, 2.0),
                WaterVfx.cone(at, new Vec3(0, 0, 1), 6, 25, WaterPhase.VAPOR),
                WaterVfx.ring(at, 3.0, WaterPhase.LIQUID),
                WaterVfx.glow(at, 1.5),
                WaterVfx.blood(at),
        };
        for (VfxSpec s : specs) assertEquals(s, roundTrip(s));
    }

    @Test
    void coneCarriesItsHalfAngleAndTheBaseCountIsCappedServerSide() {
        VfxSpec.Emitter cone = WaterVfx.cone(Vec3.ZERO, new Vec3(0, 0, 1), 6, 25, WaterPhase.VAPOR).emitters().get(0);
        assertEquals(EmitterShape.CONE, cone.shape());
        assertEquals(25f, cone.halfAngleDegrees(), 1e-6);
        VfxSpec.Emitter huge = WaterVfx.burst(Vec3.ZERO, WaterPhase.LIQUID, 100_000, 1).emitters().get(0);
        assertEquals(WaterVfx.MAX_BASE_COUNT, huge.baseCount());
        assertEquals(0f, huge.emissive(), "water is lit by the world, not emissive");
    }

    @Test
    void rampFollowsPhase() {
        assertEquals(VfxRamp.WATER, WaterVfx.ramp(WaterPhase.LIQUID));
        assertEquals(VfxRamp.ICE, WaterVfx.ramp(WaterPhase.ICE));
        assertEquals(VfxRamp.VAPOR, WaterVfx.ramp(WaterPhase.VAPOR));
    }

    /** Fix batch minor: every radius is clamped to the engine's 0..1024 and made finite first. */
    @Test
    void radiiAreClampedAndFiniteSoNoBuilderThrows() {
        double[] bad = {Double.NaN, -5, 1e9, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY};
        for (double r : bad) {
            VfxSpec[] specs = {
                    WaterVfx.burst(Vec3.ZERO, WaterPhase.LIQUID, 8, r),
                    WaterVfx.ring(Vec3.ZERO, r, WaterPhase.ICE),
                    WaterVfx.glow(Vec3.ZERO, r),
                    WaterVfx.cone(Vec3.ZERO, new Vec3(0, 0, 1), r, 20, WaterPhase.VAPOR),
            };
            for (VfxSpec s : specs) {
                for (VfxSpec.Emitter e : s.emitters()) {
                    assertTrue(Float.isFinite(e.radius()) && e.radius() >= 0f && e.radius() <= 1024f,
                            "radius " + r + " must clamp, got " + e.radius());
                    assertTrue(Double.isFinite(e.axis().length()), "axis must be finite for range " + r);
                }
                assertEquals(s, roundTrip(s));
            }
        }
    }

    /** Fix batch minor: the splash box is bounded (a huge radius would scan millions of blocks). */
    @Test
    void splashRadiusIsAtLeastOneAndBounded() {
        assertEquals(1, WaterWorldEdit.splashRadius(0));
        assertEquals(1, WaterWorldEdit.splashRadius(-7));
        assertEquals(2, WaterWorldEdit.splashRadius(2));
        assertEquals(WaterWorldEdit.MAX_SPLASH_RADIUS, WaterWorldEdit.splashRadius(Integer.MAX_VALUE));
        assertTrue(WaterWorldEdit.MAX_SPLASH_RADIUS <= 8);
    }
}
