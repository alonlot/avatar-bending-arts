package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Fire Whip's looks as data: the cast flare, the anchored lash ribbons and the crack. */
class FireWhipVfxTest {

    private static final Vec3 ORIGIN = new Vec3(10.15, 65.32, -3.5);

    private static List<double[][]> arcs(int lashes) {
        double[][] fan = FireWhipGeometry.fan(new double[] {0, 0, 1}, lashes, FireWhipCurve.BARRAGE_STEP_DEGREES);
        double[] base = {ORIGIN.x, ORIGIN.y, ORIGIN.z};
        List<double[][]> out = new ArrayList<>();
        for (int i = 0; i < fan.length; i++) {
            double[] tip = {base[0] + fan[i][0] * 8, base[1] + fan[i][1] * 8, base[2] + fan[i][2] * 8};
            out.add(FireWhipGeometry.arc(base, tip, i % 2 == 0 ? 1 : -1, FireWhipCurve.LIFT_FRACTION,
                    FireWhipCurve.ARC_POINTS));
        }
        return out;
    }

    @Test
    void theLashIsARopeOfThreeRibbonsPerArcTheFirstBeingTheExactCurveAsOffsetsFromTheConstruct() {
        List<double[][]> arcs = arcs(1);
        VfxSpec spec = FireWhipVfx.lash(ORIGIN, arcs, VfxRamp.FIRE, 0f, 0.3f);

        assertEquals(4, spec.ribbons().size(), "body, outer layer, core and licks");
        VfxSpec.Ribbon ribbon = spec.ribbons().get(0);
        assertFalse(ribbon.isAnchorTrail(), "the lash draws its own curve, not the entity's path");
        assertEquals(FireWhipCurve.ARC_POINTS, ribbon.points().size());
        assertEquals(0.0, ribbon.points().get(0).length(), 1e-9, "the root is at the construct (offset zero)");
        double[] tip = arcs.get(0)[FireWhipCurve.ARC_POINTS - 1];
        Vec3 expected = new Vec3(tip[0] - ORIGIN.x, tip[1] - ORIGIN.y, tip[2] - ORIGIN.z);
        assertEquals(0.0, expected.distanceTo(ribbon.points().get(ribbon.points().size() - 1)), 1e-9,
                "the ribbon ends (hottest) at the tip, relative to the construct");
    }

    @Test
    void theBarrageFitsTheSpecCapsAndDrawsOneRibbonPerLash() {
        VfxSpec spec = FireWhipVfx.lash(ORIGIN, arcs(FireWhipCurve.BARRAGE_LASHES), VfxRamp.FIRE, 0f, 0.22f);
        assertEquals(FireWhipCurve.BARRAGE_LASHES * 3, spec.ribbons().size(), "body, outer and core per lash (licks dropped to fit the cap)");
        assertTrue(spec.ribbons().size() <= VfxSpec.MAX_RIBBONS);
        assertTrue(spec.meshes().size() <= VfxSpec.MAX_MESHES);
        assertTrue(spec.emitters().size() <= VfxSpec.MAX_EMITTERS);
        assertFalse(spec.emitters().isEmpty());
        assertEquals(1, spec.heatSources().size());
        // Even the most the construct may carry must still be a valid spec.
        assertDoesNotThrow(() -> FireWhipVfx.lash(ORIGIN, arcs(5), VfxRamp.BLUE_FIRE, 1f, 0.3f));
    }

    @Test
    void chargeMakesTheLashThickerAndDenser() {
        VfxSpec tap = FireWhipVfx.lash(ORIGIN, arcs(1), VfxRamp.FIRE, 0f, 0.3f);
        VfxSpec full = FireWhipVfx.lash(ORIGIN, arcs(1), VfxRamp.FIRE, 1f, 0.3f);
        assertTrue(full.ribbons().get(0).width() > tap.ribbons().get(0).width());
        int tapCount = tap.emitters().stream().mapToInt(VfxSpec.Emitter::baseCount).sum();
        int fullCount = full.emitters().stream().mapToInt(VfxSpec.Emitter::baseCount).sum();
        assertTrue(fullCount > tapCount);
        assertDoesNotThrow(() -> FireWhipVfx.lash(ORIGIN, arcs(1), VfxRamp.FIRE, Float.NaN, 0.3f), "NaN power counts as 0");
    }

    @Test
    void everyPartHonoursTheRamp() {
        for (VfxRamp ramp : new VfxRamp[] {VfxRamp.FIRE, VfxRamp.BLUE_FIRE}) {
            VfxSpec lash = FireWhipVfx.lash(ORIGIN, arcs(3), ramp, 0.5f, 0.3f);
            FireVfxAssert.followsRamp(lash, ramp);
            lash.ribbons().forEach(r -> assertTrue(ramp == VfxRamp.BLUE_FIRE ? r.ramp() == ramp
                    : r.ramp().name().startsWith("WHIP_"), "ribbon ramp " + r.ramp()));
            VfxSpec cast = FireWhipVfx.cast(ORIGIN, new Vec3(0, 0, 1), ramp);
            FireVfxAssert.followsRamp(cast, ramp);
            VfxSpec crack = FireWhipVfx.crack(List.of(new Vec3(0, 65, 8)), ramp, 0.5f);
            FireVfxAssert.followsRamp(crack, ramp);
        }
    }

    @Test
    void theCrackBurstsAtEveryTipAndHasHeat() {
        List<Vec3> tips = List.of(new Vec3(0, 65, 8), new Vec3(2, 65, 7.5), new Vec3(-2, 65, 7.5));
        VfxSpec crack = FireWhipVfx.crack(tips, VfxRamp.FIRE, 0f);
        List<VfxSpec.Emitter> flames = FireVfxAssert.flames(crack);
        assertEquals(tips.size(), flames.size());
        for (int i = 0; i < tips.size(); i++) {
            assertEquals(tips.get(i), flames.get(i).origin(), "a burst exactly at tip " + i);
        }
        assertEquals(tips.size(), crack.meshes().stream().filter(m -> m.kind() == com.avatarbending.primitive.MeshKind.FLASH).count(),
                "a flash at every tip");
        assertEquals(tips.size(), crack.meshes().stream().filter(m -> m.kind() == com.avatarbending.primitive.MeshKind.SHOCKWAVE).count(),
                "and a snap ring at every tip");
        assertEquals(1, crack.heatSources().size());
        assertTrue(FireWhipVfx.crack(List.of(), VfxRamp.FIRE, 0f).emitters().isEmpty(), "no tips, no burst");
    }

    @Test
    void theCastFlareIsAtTheShoulderAndNeedsNoRibbon() {
        VfxSpec cast = FireWhipVfx.cast(ORIGIN, new Vec3(0, 0, 1), VfxRamp.FIRE);
        assertFalse(cast.emitters().isEmpty());
        assertTrue(cast.ribbons().isEmpty(), "the lash is the construct's, not the cast flare's");
        for (VfxSpec.Emitter e : cast.emitters()) {
            assertEquals(0.0, e.origin().distanceTo(ORIGIN), 1e-9);
        }
        assertFalse(cast.hasAnchorTrail(), "a one-shot play cannot carry an anchor trail");
        assertDoesNotThrow(() -> FireWhipVfx.cast(ORIGIN, new Vec3(0, 1, 0), VfxRamp.FIRE), "a vertical look is fine");
    }

    @Test
    void theRopeIsThickWithAWiderRedOuterLayerAndNoVanillaStyleFlames() {
        VfxSpec spec = FireWhipVfx.lash(ORIGIN, arcs(1), VfxRamp.FIRE, 0f, 0.3f);
        VfxSpec.Ribbon body = spec.ribbons().get(0), outer = spec.ribbons().get(1), core = spec.ribbons().get(2),
                licks = spec.ribbons().get(3);
        assertEquals(body.width() * 0.25f, core.width(), 1e-4f, "the hot core is a quarter of the body");
        assertTrue(core.points().size() < body.points().size(), "and only on the first part of the length");
        assertTrue(body.width() >= 0.6f, "a visible rope, not a streak: " + body.width());
        assertTrue(outer.width() > body.width() && licks.width() < body.width());
        assertTrue(outer.brightness() >= body.brightness(), "the outer layer carries the saturated orange-red; the body stays dim so the layers do not wash out to white");
        assertEquals(outer.points().size(), body.points().size() + 1, "the outer layer starts behind the fist");
        assertTrue(FireVfxAssert.flames(spec).isEmpty(), "the lash sheds soft glow sprites, not flame particles");
        assertTrue(FireVfxAssert.flames(FireWhipVfx.cast(ORIGIN, new Vec3(0, 0, 1), VfxRamp.FIRE)).isEmpty(),
                "nor does the cast flare at the hands");
    }

    @Test
    void theCrackIsABigBrightFlashWithASparkBurstAndARingThatLastsAFewTicks() {
        VfxSpec crack = FireWhipVfx.crack(List.of(new Vec3(0, 65, 8)), VfxRamp.FIRE, 0f);
        VfxSpec.Mesh flash = crack.meshes().stream().filter(m -> m.kind() == com.avatarbending.primitive.MeshKind.FLASH)
                .findFirst().orElseThrow();
        assertTrue(flash.radius() >= 2f && flash.intensity() >= 2.5f, "readable from 6-8 blocks");
        assertTrue(flash.lifetimeTicks() >= 4 && flash.lifetimeTicks() <= 6);
        assertTrue(crack.emitters().stream().anyMatch(e -> e.sprite().equals(com.avatarbending.vfx.VfxSprite.SPARK.id())
                && e.baseCount() >= 12), "a radial spark burst");
        assertTrue(crack.emitters().stream().anyMatch(e -> e.sprite().equals(com.avatarbending.vfx.VfxSprite.FLASH.id())),
                "a starburst sprite");
    }

    @Test
    void aBarrageLashIsASlimRopeWithItsOwnFractionAndNoBrighterHaze() {
        List<double[][]> two = arcs(2);
        VfxSpec slim = FireWhipVfx.lash(ORIGIN, two, VfxRamp.FIRE, 0f, 0.22f, new double[] {1.0, 0.34}, true);
        VfxSpec wide = FireWhipVfx.lash(ORIGIN, two, VfxRamp.FIRE, 0f, 0.22f, new double[] {1.0, 0.34}, false);
        assertEquals(wide.ribbons().size(), slim.ribbons().size());
        VfxSpec.Ribbon slimOuter = slim.ribbons().get(1), wideOuter = wide.ribbons().get(1);
        assertTrue(slimOuter.width() < wideOuter.width(), "the barrage's outer layer is thinner");
        assertTrue(slimOuter.width() <= slim.ribbons().get(0).width() * 1.5f, "only a little wider than the body");
        assertTrue(slimOuter.brightness() <= 1.0f, "no extra brightness on the outer layer (no haze)");
    }

    @Test
    void aSmallCrackIsSmallerAndDimmerThanAFullOne() {
        VfxSpec full = FireWhipVfx.crack(List.of(new Vec3(0, 65, 8)), VfxRamp.FIRE, 0f, false);
        VfxSpec small = FireWhipVfx.crack(List.of(new Vec3(0, 65, 8)), VfxRamp.FIRE, 0f, true);
        assertTrue(small.meshes().get(0).radius() < full.meshes().get(0).radius());
        assertTrue(small.meshes().get(0).intensity() < full.meshes().get(0).intensity());
    }
}
