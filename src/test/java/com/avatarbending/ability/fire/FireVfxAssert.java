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
            } else {
                assertEquals(ramp, e.ramp(), "emitter " + e.sprite());
            }
        }
        spec.meshes().forEach(m -> assertEquals(ramp, m.ramp(), "mesh " + m.kind()));
    }

    /** The flame (FLAME_EMBER) emitters only, the ones the older tests reason about. */
    static List<VfxSpec.Emitter> flames(VfxSpec spec) {
        return spec.emitters().stream().filter(e -> e.sprite().equals(VfxSpec.FLAME_EMBER)).toList();
    }
}
