package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.network.VfxSpecCodec;
import com.avatarbending.primitive.EmitterShape;
import com.avatarbending.primitive.VfxRamp;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The look of Fire Stream's jet as data (Plan 1D task 6). */
class FireStreamVfxTest {

    private static final Vec3 MUZZLE = new Vec3(10.5, 65.0, -3.5);
    private static final Vec3 END = new Vec3(10.5, 65.0, 16.5);

    @Test
    void theJetIsOneSolidFlameVolumeAndARibbonAlongTheSameAxis() {
        VfxSpec spec = FireStreamVfx.beam(MUZZLE, END, VfxRamp.FIRE, 0.5f, false);

        assertTrue(spec.emitters().stream().noneMatch(e -> e.shape() == EmitterShape.LINE),
                "no embers scattered along the beam: they read as pale discs next to the solid flame");
        assertTrue(spec.emitters().stream().noneMatch(e -> e.shape() == EmitterShape.CONE),
                "no flame particles streamed from the palm: they hang below the beam as soft pale discs");
        var cone = spec.meshes().stream().filter(m -> m.kind() == com.avatarbending.primitive.MeshKind.CONE).findFirst().orElseThrow();
        assertEquals(MUZZLE, cone.origin());
        assertEquals(1.0, cone.axis().z, 1e-9, "the flame volume runs along the jet");
        assertEquals(0.0, cone.axis().x, 1e-9);

        assertEquals(1, spec.ribbons().size());
        List<Vec3> pts = spec.ribbons().get(0).points();
        assertEquals(MUZZLE, pts.get(0), "caster end first");
        assertEquals(END, pts.get(pts.size() - 1));
        assertFalse(spec.ribbons().get(0).isAnchorTrail(), "a one-shot play cannot carry an anchor trail");
        assertFalse(spec.hasAnchorTrail());
    }

    @Test
    void theRampIsHonouredEverywhereIncludingBlueFireAtMaster() {
        for (VfxRamp ramp : new VfxRamp[] {VfxRamp.FIRE, VfxRamp.BLUE_FIRE}) {
            VfxSpec spec = FireStreamVfx.beam(MUZZLE, END, ramp, 1f, true);
            FireVfxAssert.followsRamp(spec, ramp);
            spec.ribbons().forEach(r -> assertEquals(ramp, r.ramp()));
        }
    }

    @Test
    void chargeMakesTheTorrentWiderDenserFasterAndBrighter() {
        VfxSpec tap = FireStreamVfx.beam(MUZZLE, END, VfxRamp.FIRE, 0f, false);
        VfxSpec full = FireStreamVfx.beam(MUZZLE, END, VfxRamp.FIRE, 1f, false);

        assertTrue(full.ribbons().get(0).width() > tap.ribbons().get(0).width());
        assertTrue(full.ribbons().get(0).brightness() > tap.ribbons().get(0).brightness());
        assertTrue(full.heatSources().get(0).intensity() > tap.heatSources().get(0).intensity());
    }

    @Test
    void aLongerJetHasALongerFlameVolume() {
        VfxSpec shortJet = FireStreamVfx.beam(MUZZLE, MUZZLE.add(0, 0, 4), VfxRamp.FIRE, 0f, false);
        VfxSpec longJet = FireStreamVfx.beam(MUZZLE, MUZZLE.add(0, 0, 14), VfxRamp.FIRE, 0f, false);
        var shortCone = shortJet.meshes().stream().filter(m -> m.kind() == com.avatarbending.primitive.MeshKind.CONE).findFirst().orElseThrow();
        var longCone = longJet.meshes().stream().filter(m -> m.kind() == com.avatarbending.primitive.MeshKind.CONE).findFirst().orElseThrow();
        assertTrue(longCone.length() > shortCone.length());
    }

    @Test
    void anImpactAddsABurstAndHeatAtTheEndOnly() {
        VfxSpec open = FireStreamVfx.beam(MUZZLE, END, VfxRamp.FIRE, 0.5f, false);
        VfxSpec hit = FireStreamVfx.beam(MUZZLE, END, VfxRamp.FIRE, 0.5f, true);

        assertTrue(hit.emitters().size() > open.emitters().size(), "the hit adds its burst");
        assertTrue(hit.heatSources().size() > open.heatSources().size());
        assertTrue(hit.meshes().stream().anyMatch(m -> m.kind() == com.avatarbending.primitive.MeshKind.FLASH
                && m.origin().equals(END)), "a flash where the jet lands");
        VfxSpec.Emitter burst = hit.emitters().get(hit.emitters().size() - 1);
        assertEquals(EmitterShape.SPHERE, burst.shape());
        assertEquals(END, burst.origin());
        assertEquals(END, hit.heatSources().get(hit.heatSources().size() - 1).position());
    }

    @Test
    void anyChargeAndTheLongestJetStayInsideTheSpecCaps() {
        // The VfxSpec constructors throw on overflow; the codec must also accept the result.
        Vec3 far = MUZZLE.add(0, 0, FireStreamCurve.CHARGED_RANGE);
        for (float charge : new float[] {0f, 0.5f, 1f, Float.NaN, 7f, -2f}) {
            VfxSpec spec = FireStreamVfx.beam(MUZZLE, far, VfxRamp.BLUE_FIRE, charge, true);
            for (VfxSpec.Emitter e : spec.emitters()) {
                assertTrue(e.baseCount() <= VfxSpec.MAX_BASE_COUNT, "count " + e.baseCount());
            }
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            VfxSpecCodec.write(buf, spec);
            VfxSpec decoded = VfxSpecCodec.read(buf);
            assertEquals(0, buf.readableBytes());
            assertEquals(spec.emitters().size(), decoded.emitters().size());
        }
    }

    @Test
    void nanChargeBehavesAsATap() {
        VfxSpec nan = FireStreamVfx.beam(MUZZLE, END, VfxRamp.FIRE, Float.NaN, false);
        VfxSpec tap = FireStreamVfx.beam(MUZZLE, END, VfxRamp.FIRE, 0f, false);
        assertEquals(tap.ribbons().get(0).width(), nan.ribbons().get(0).width());
        assertEquals(tap.ribbons().get(0).width(), nan.ribbons().get(0).width());
    }

    @Test
    void aZeroLengthJetStillBuilds() {
        VfxSpec spec = FireStreamVfx.beam(MUZZLE, MUZZLE, VfxRamp.FIRE, 0.5f, true);
        assertFalse(spec.emitters().isEmpty());
    }

    @Test
    void aFullTorrentIsVisiblyThickerThanATap() {
        VfxSpec tap = FireStreamVfx.beam(MUZZLE, END, VfxRamp.FIRE, 0f, false);
        VfxSpec full = FireStreamVfx.beam(MUZZLE, END, VfxRamp.FIRE, 1f, false);
        var tapCone = tap.meshes().stream().filter(m -> m.kind() == com.avatarbending.primitive.MeshKind.CONE).findFirst().orElseThrow();
        var fullCone = full.meshes().stream().filter(m -> m.kind() == com.avatarbending.primitive.MeshKind.CONE).findFirst().orElseThrow();
        assertTrue(fullCone.radius() > tapCone.radius(), "the flame volume is wider: " + tapCone.radius() + " -> " + fullCone.radius());
        assertTrue(fullCone.radius() * 2f <= 1.5f, "but a full stream stays about 1.2-1.5 blocks across so the targets stay readable");
        assertTrue(full.ribbons().get(0).width() > tap.ribbons().get(0).width(), "and so is the core ribbon");
        assertTrue(full.ribbons().get(0).width() <= 0.5f, "a thin hot core, 0.3-0.5 block");
    }

    @Test
    void aFlowPulseIsTheJetWithoutTheOpeningFlashOrImpactBurst() {
        VfxSpec first = FireStreamVfx.beam(MUZZLE, END, VfxRamp.FIRE, 1f, true);
        VfxSpec pulse = FireStreamVfx.flow(MUZZLE, END, VfxRamp.FIRE, 1f);
        assertFalse(pulse.meshes().stream().anyMatch(m -> m.kind() == com.avatarbending.primitive.MeshKind.FLASH));
        assertTrue(pulse.meshes().stream().anyMatch(m -> m.kind() == com.avatarbending.primitive.MeshKind.CONE), "the flame volume stays");
        assertTrue(pulse.emitters().size() < first.emitters().size());
        assertEquals(1, pulse.ribbons().size());
    }

    @Test
    void theCastFlareIsASmallSpecAtTheFist() {
        VfxSpec cast = FireStreamVfx.cast(MUZZLE, VfxRamp.FIRE);
        assertFalse(cast.emitters().isEmpty() && cast.meshes().isEmpty());
        assertTrue(cast.ribbons().isEmpty(), "no jet yet: it leaves on the strike beat");
    }
}
