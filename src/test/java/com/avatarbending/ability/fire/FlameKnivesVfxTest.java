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
    void slashIsARibbonThroughTheArcWithEmbersAndHeat() {
        VfxSpec spec = FlameKnivesVfx.slash(arc(), VfxRamp.FIRE);
        assertEquals(1, spec.ribbons().size());
        assertEquals(FlameKnivesMath.SLASH_POINTS, spec.ribbons().get(0).points().size());
        assertFalse(spec.ribbons().get(0).isAnchorTrail(), "a one-shot play cannot carry an anchor trail");
        assertFalse(spec.emitters().isEmpty());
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
            for (VfxSpec s : specs) {
                s.emitters().forEach(e -> assertEquals(ramp, e.ramp()));
                s.ribbons().forEach(r -> assertEquals(ramp, r.ramp()));
            }
        }
    }

    @Test
    void blowtorchDrawsAtMostTheCapOfCutSparks() {
        List<Vec3> many = new ArrayList<>();
        for (int i = 0; i < 40; i++) many.add(new Vec3(0, 65, 1 + i * 0.2));
        VfxSpec spec = FlameKnivesVfx.blowtorch(HAND, END, many, VfxRamp.FIRE);
        long sparks = spec.emitters().stream().filter(e -> !VfxSpec.FLAME_EMBER.equals(e.sprite())).count();
        assertEquals(FlameKnivesMath.BEAM_MAX_CUTS, sparks);
        assertTrue(spec.emitters().size() <= VfxSpec.MAX_EMITTERS);
    }

    @Test
    void blowtorchWithNoCutsStillShowsTheJetAndATip() {
        VfxSpec spec = FlameKnivesVfx.blowtorch(HAND, END, List.of(), VfxRamp.FIRE);
        assertEquals(1, spec.ribbons().size());
        assertTrue(spec.emitters().size() >= 2, "the line of embers and the tip");
        assertEquals(0, spec.emitters().stream()
                .filter(e -> !VfxSpec.FLAME_EMBER.equals(e.sprite())).count(), "no cut, no spark");
    }

    @Test
    void blowtorchOfZeroLengthIsJustATip() {
        VfxSpec spec = FlameKnivesVfx.blowtorch(HAND, HAND, List.of(), VfxRamp.FIRE);
        assertTrue(spec.ribbons().isEmpty());
        assertEquals(1, spec.emitters().size());
    }

    @Test
    void touchShowsSparksOnlyWhenABlockChanged() {
        VfxSpec idle = FlameKnivesVfx.touch(HAND, END, false, VfxRamp.FIRE);
        VfxSpec smelt = FlameKnivesVfx.touch(HAND, END, true, VfxRamp.FIRE);
        assertTrue(smelt.emitters().size() > idle.emitters().size());
        assertTrue(smelt.heatSources().size() > idle.heatSources().size());
    }
}
