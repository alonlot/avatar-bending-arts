package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxSpec;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AirAreaVfxTest {
    @Test
    void theWakeBodyCurtainsStandFootToHeadAroundTheAnchor() {
        // Review finding 12. Red if wakeBody's WALL meshes lose their `foot = -h / 2` lowering (the body floats a half-height high).
        float h = 2f;
        VfxSpec spec = AirAreaVfx.wakeBody(new Vec3(0, 0, 1), 0.5f, h, 0.5f);
        assertTrue(spec.meshes().size() >= 3, "a body of layered curtains");
        for (VfxSpec.Mesh m : spec.meshes()) {
            assertEquals(-h / 2f, m.origin().y, 1e-4, "each curtain starts at the foot");
            assertTrue(m.length() <= h + 1e-4 && m.length() > 0.8f * h, "and rises about one body height");
        }
    }
}
