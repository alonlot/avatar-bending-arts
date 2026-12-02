package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The Flame Knives effects as data: they build (the VfxSpec caps throw on overflow) and honour the ramp. */
class FlameKnivesVfxTest {
    private static final Vec3 HAND = new Vec3(0, 65.5, 0);
    private static final Vec3 END = new Vec3(0, 65.5, 8);

    private static List<Vec3> arc() {
        return FlameKnivesVfx.toVec3(FlameKnivesMath.slashArc(0, 65.6, 0, 0, 0, 1));
    }

    @Test
    void slashIsAThinCrescentBladeOfNestedRibbonsAlongTheArc() {
        VfxSpec spec = FlameKnivesVfx.slash(arc(), VfxRamp.FIRE);
        assertEquals(3, spec.ribbons().size(), "outer, body and core layers");
        VfxSpec.Ribbon outer = spec.ribbons().get(0), body = spec.ribbons().get(1), core = spec.ribbons().get(2);
        assertEquals(FlameKnivesMath.SLASH_POINTS, outer.points().size(), "the outer layer spans the whole arc");
        assertEquals(FlameKnivesVfx.enlarge(arc(), FlameKnivesVfx.SLASH_VISUAL_SCALE), outer.points(), "the blade is the hit arc drawn larger");
        assertTrue(body.points().size() < outer.points().size(), "the body stops short of the trailing end: it fades there");
        assertEquals(outer.points().get(outer.points().size() - 1), body.points().get(body.points().size() - 1),
                "every layer reaches the leading edge");
        assertEquals(outer.points().get(outer.points().size() - 1), core.points().get(core.points().size() - 1));
        assertTrue(core.points().size() < body.points().size(), "the hot core is only along the leading part");
        assertTrue(core.width() <= 0.15f && core.width() < body.width() && body.width() < outer.width(),
                "nested widths, a thin hot core: " + core.width() + " " + body.width() + " " + outer.width());
        assertEquals(VfxRamp.WHIP_OUTER, outer.ramp());
        assertEquals(VfxRamp.WHIP_BODY, body.ramp());
        assertEquals(VfxRamp.WHIP_CORE, core.ramp());
        for (VfxSpec.Ribbon r : spec.ribbons()) {
            assertFalse(r.isAnchorTrail(), "a one-shot play cannot carry an anchor trail");
            assertTrue(r.lifetimeTicks() >= 6 && r.lifetimeTicks() <= 8, "lives 6-8 ticks: " + r.lifetimeTicks());
        }
        // Sweep of 90-120 degrees seen from the caster's eye (0, 65.6, 0), about 1.5-2.7 blocks across.
        Vec3 eye = new Vec3(0, 65.6, 0);
        Vec3 first = arc().get(0).subtract(eye), last = arc().get(arc().size() - 1).subtract(eye); // the hit arc itself
        double degrees = Math.toDegrees(Math.acos(first.normalize().dot(last.normalize())));
        assertTrue(degrees >= 90 && degrees <= 120, "the blade sweeps 90-120 degrees, got " + degrees);
        double across = outer.points().get(0).distanceTo(outer.points().get(outer.points().size() - 1));
        assertTrue(across >= 1.5 * 1.6 && across <= 2.7 * 1.9, "1.6-1.9 times the hit arc across, got " + across);
        assertTrue(spec.meshes().isEmpty(), "no square card: no crescent, orb or flash mesh");
        assertFalse(spec.emitters().isEmpty());
        for (VfxSpec.Emitter e : spec.emitters()) {
            assertNotEquals(VfxSpec.FLAME_EMBER, e.sprite(), "toolkit sparks and embers only");
        }
        assertFalse(spec.heatSources().isEmpty());
    }

    @Test
    void slashOfADegenerateArcIsEmptyNotAnException() {
        VfxSpec spec = FlameKnivesVfx.slash(List.of(), VfxRamp.FIRE);
        assertTrue(spec.ribbons().isEmpty());
        assertTrue(spec.emitters().isEmpty());
    }

    @Test
    void theRampIsHonouredByEveryPartOfEveryEffect() {
        for (VfxRamp ramp : new VfxRamp[] {VfxRamp.FIRE, VfxRamp.BLUE_FIRE}) {
            List<VfxSpec> specs = List.of(
                    FlameKnivesVfx.slash(arc(), ramp),
                    FlameKnivesVfx.blowtorch(HAND, END, List.of(new Vec3(0, 65, 4)), ramp),
                    FlameKnivesVfx.touch(HAND, END, true, ramp));
            FireVfxAssert.followsLayeredRamp(specs.get(0), ramp);
            FireVfxAssert.followsLayeredRamp(specs.get(1), ramp); // torch: orange shell, hot body, pale core
            FireVfxAssert.followsRamp(specs.get(2), ramp);
            specs.get(2).ribbons().forEach(r -> assertEquals(ramp, r.ramp()));
        }
    }

    @Test
    void blowtorchDrawsAtMostTheCapOfCutSparks() {
        List<Vec3> many = new ArrayList<>();
        for (int i = 0; i < 40; i++) many.add(new Vec3(0, 65, 1 + i * 0.2));
        VfxSpec spec = FlameKnivesVfx.blowtorch(HAND, END, many, VfxRamp.FIRE);
        long sparks = spec.emitters().stream().filter(e -> e.sprite().getPath().equals("lava")).count();
        assertEquals(FlameKnivesMath.BEAM_MAX_CUTS, sparks);
        assertTrue(spec.emitters().size() <= VfxSpec.MAX_EMITTERS);
    }

    @Test
    void blowtorchIsAShortWideConeLitForTheWholeCast() {
        Vec3 far = new Vec3(0, 65, 9);
        VfxSpec spec = FlameKnivesVfx.blowtorch(HAND, far, List.of(), VfxRamp.FIRE);
        List<VfxSpec.Mesh> cones = spec.meshes().stream().filter(m -> m.kind() == com.avatarbending.primitive.MeshKind.CONE).toList();
        assertEquals(3, cones.size(), "shell, body and core");
        for (VfxSpec.Mesh m : cones) {
            assertTrue(m.length() <= 1.5f, "short: " + m.length());
            assertTrue(m.lifetimeTicks() >= 20, "lit for the whole cast: " + m.lifetimeTicks());
        }
        assertTrue(cones.get(0).radius() >= 0.4f, "wide at the far end");
        assertTrue(cones.get(0).radius() > cones.get(2).radius(), "shell wider than core");
        spec.ribbons().forEach(r -> assertTrue(r.points().get(r.points().size() - 1).distanceTo(HAND) <= 1.5, "no long beam"));
    }

    @Test
    void blowtorchGlowsOnAWorkedBlockOnly() {
        VfxSpec open = FlameKnivesVfx.blowtorch(HAND, END, List.of(), VfxRamp.FIRE);
        VfxSpec worked = FlameKnivesVfx.blowtorch(HAND, END, List.of(), new Vec3(0, 65, 2.5), new Vec3(0, 0, -1), VfxRamp.FIRE);
        assertTrue(open.decals().isEmpty());
        assertEquals(1, worked.decals().size());
        assertEquals(com.avatarbending.primitive.DecalKind.HEAT, worked.decals().get(0).kind());
        assertTrue(worked.emitters().size() > open.emitters().size());
        assertTrue(worked.emitters().size() <= VfxSpec.MAX_EMITTERS);
        VfxSpec pulse = FlameKnivesVfx.blowtorchPulse(HAND, new Vec3(0, 0, 1), new Vec3(0, 65, 2.5), new Vec3(0, 0, -1), VfxRamp.FIRE);
        assertFalse(pulse.emitters().isEmpty());
    }

    @Test
    void blowtorchWithNoCutsStillShowsTheJetAndATip() {
        VfxSpec spec = FlameKnivesVfx.blowtorch(HAND, END, List.of(), VfxRamp.FIRE);
        assertEquals(1, spec.ribbons().size());
        assertTrue(spec.emitters().size() >= 2, "the tongues at the tip");
        assertEquals(0, spec.emitters().stream().filter(e -> e.sprite().getPath().equals("lava")).count(), "no cut, no molten spark");
    }

    @Test
    void blowtorchOfZeroLengthIsJustATip() {
        VfxSpec spec = FlameKnivesVfx.blowtorch(HAND, HAND, List.of(), VfxRamp.FIRE);
        assertTrue(spec.ribbons().isEmpty());
        assertTrue(spec.meshes().isEmpty());
        assertTrue(spec.emitters().isEmpty());
    }

    @Test
    void noFlameKnivesEffectUsesTheDefaultFlameSpriteAtTheHandsOrTheBlock() {
        for (VfxSpec s : List.of(
                FlameKnivesVfx.slash(arc(), VfxRamp.FIRE),
                FlameKnivesVfx.blowtorch(HAND, END, List.of(new Vec3(0, 65, 4)), VfxRamp.FIRE),
                FlameKnivesVfx.touch(HAND, END, true, new Vec3(0, 65, 2), VfxRamp.FIRE),
                FlameKnivesVfx.touch(HAND, END, false, VfxRamp.FIRE))) {
            for (VfxSpec.Emitter e : s.emitters()) {
                assertNotEquals(VfxSpec.FLAME_EMBER, e.sprite(), "toolkit sprites only");
            }
        }
    }

    @Test
    void touchShowsSparksOnlyWhenABlockChanged() {
        VfxSpec idle = FlameKnivesVfx.touch(HAND, END, false, VfxRamp.FIRE);
        VfxSpec smelt = FlameKnivesVfx.touch(HAND, END, true, VfxRamp.FIRE);
        assertTrue(smelt.emitters().size() > idle.emitters().size());
        assertTrue(smelt.heatSources().size() > idle.heatSources().size());
    }
}
