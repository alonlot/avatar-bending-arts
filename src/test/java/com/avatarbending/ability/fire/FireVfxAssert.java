package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.VfxRamp;
import com.avatarbending.vfx.VfxSprite;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Shared checks for the fire look on the VFX engine: smoke keeps its own grey, everything else follows the ramp. */
final class FireVfxAssert {
    private FireVfxAssert() {}

    /** Every flame-coloured emitter and every mesh of {@code spec} uses {@code ramp}; smoke sprites use SMOKE. */
    static void followsRamp(VfxSpec spec, VfxRamp ramp) {
        for (VfxSpec.Emitter e : spec.emitters()) {
            if (e.sprite().equals(VfxSprite.SMOKE.id())) {
                assertEquals(VfxRamp.SMOKE, e.ramp(), "smoke stays grey");
            } else if (e.sprite().equals(VfxSprite.DUST.id())) {
                org.junit.jupiter.api.Assertions.assertTrue(e.ramp() == VfxRamp.DUST_LIGHT || e.ramp() == VfxRamp.DUST_DARK, "dust puffs are flat beige or brown");
            } else {
                assertEquals(ramp, e.ramp(), "emitter " + e.sprite());
            }
        }
        spec.meshes().forEach(m -> assertEquals(ramp, m.ramp(), "mesh " + m.kind()));
    }

    /**
     * As {@link #followsRamp} for specs drawn in the saturated orange-red layers (the Fire Whip's
     * {@code WHIP_*} ramps): with {@code FIRE} every flame part uses FIRE or one of those layers; with
     * {@code BLUE_FIRE} every flame part is exactly BLUE_FIRE (no orange leaks into a blue fire).
     */
    static void followsLayeredRamp(VfxSpec spec, VfxRamp ramp) {
        java.util.function.Predicate<VfxRamp> ok = r -> ramp == VfxRamp.BLUE_FIRE ? r == ramp
                : r == VfxRamp.FIRE || r == VfxRamp.WHIP_BODY || r == VfxRamp.WHIP_OUTER
                        || r == VfxRamp.WHIP_LICKS || r == VfxRamp.WHIP_CORE;
        for (VfxSpec.Emitter e : spec.emitters()) {
            if (e.sprite().equals(VfxSprite.SMOKE.id())) {
                assertEquals(VfxRamp.SMOKE, e.ramp(), "smoke stays grey");
            } else if (e.sprite().equals(VfxSprite.DUST.id())) {
                org.junit.jupiter.api.Assertions.assertTrue(e.ramp() == VfxRamp.DUST_LIGHT || e.ramp() == VfxRamp.DUST_DARK, "dust puffs are flat beige or brown");
            } else {
                org.junit.jupiter.api.Assertions.assertTrue(ok.test(e.ramp()), "emitter " + e.sprite() + " " + e.ramp());
            }
        }
        spec.meshes().forEach(m -> org.junit.jupiter.api.Assertions.assertTrue(ok.test(m.ramp()), "mesh " + m.kind()));
        spec.ribbons().forEach(r -> org.junit.jupiter.api.Assertions.assertTrue(ok.test(r.ramp()), "ribbon"));
    }

    /** The flame (FLAME_EMBER) emitters only, the ones the older tests reason about. */
    static List<VfxSpec.Emitter> flames(VfxSpec spec) {
        return spec.emitters().stream().filter(e -> e.sprite().equals(VfxSpec.FLAME_EMBER)).toList();
    }
}
