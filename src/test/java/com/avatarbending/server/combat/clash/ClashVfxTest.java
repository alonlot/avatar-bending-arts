package com.avatarbending.server.combat.clash;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.core.Element;
import com.avatarbending.core.combat.clash.ClashBody;
import com.avatarbending.core.combat.clash.ClashShape;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClashVfxTest {
    @Test
    void equalFireClashIsATwoColourStarburstWithNoSmoke() {
        ClashBody fire = new ClashBody(Element.FIRE, 1.0, ClashShape.SHOT);
        for (int ticks : new int[] {1, 12, 16, 40}) {
            VfxSpec s = ClashVfx.starburst(new Vec3(0, 1, 0), fire, fire, ticks);
            assertTrue(s.meshes().stream().anyMatch(m -> m.ramp() == VfxRamp.CLASH_FLASH), "white core");
            assertTrue(s.meshes().stream().anyMatch(m -> m.ramp() == VfxRamp.FIRE), "element colour");
            for (VfxSpec.Mesh m : s.meshes()) {
                assertTrue(m.lifetimeTicks() <= 20, "mesh life " + m.lifetimeTicks());
                assertFalse(m.ramp() == VfxRamp.SMOKE || m.ramp() == VfxRamp.STEAM);
            }
            for (VfxSpec.Emitter e : s.emitters()) {
                assertFalse(e.ramp() == VfxRamp.SMOKE || e.ramp() == VfxRamp.STEAM || e.ramp() == VfxRamp.AIR_GREY);
                assertTrue(e.lifetimeTicks() <= 20);
            }
        }
        assertEquals(16, ClashVfx.starburst(Vec3.ZERO, fire, fire, 16).meshes().get(0).lifetimeTicks());
    }
}
