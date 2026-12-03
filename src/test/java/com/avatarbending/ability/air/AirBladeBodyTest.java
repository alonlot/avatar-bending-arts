package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The flying blade is drawn as a bold crescent (visuals wider than the hit edge), the staff's wider and flatter. */
class AirBladeBodyTest {
    private static final Vec3 Z = new Vec3(0, 0, 1);

    private static double chord(VfxSpec.Mesh m) {
        return 2.0 * m.radius() * Math.sin(Math.toRadians(m.arcDegrees() / 2.0));
    }

    @Test
    void theHandBladeIsAboutAMetreAcross() {
        VfxSpec.Mesh m = AirLook.bladeBody(Z, false);
        assertEquals(MeshKind.CRESCENT, m.kind());
        assertEquals(AirLook.BLADE_HAND_CHORD, chord(m), 1e-3);
        assertTrue(chord(m) >= 0.9 - 1e-3 && chord(m) <= 1.3 + 1e-3, "fight feel 2.4: 0.9 to 1.3 blocks, " + chord(m));
        assertTrue(m.lifetimeTicks() >= 3 && m.lifetimeTicks() <= 5, "lives 3-5 ticks, " + m.lifetimeTicks());
        assertTrue(m.length() >= 0.4, "a bold body, not a razor line");
    }

    @Test
    void theStaffBladeIsWiderAndFlatter() {
        VfxSpec.Mesh hand = AirLook.bladeBody(Z, false);
        VfxSpec.Mesh staff = AirLook.bladeBody(Z, true);
        assertEquals(AirLook.BLADE_STAFF_CHORD, chord(staff), 1e-3);
        assertTrue(chord(staff) >= 3.0, "about 3 blocks, " + chord(staff));
        assertTrue(staff.arcDegrees() < hand.arcDegrees(), "a flatter arc");
        assertTrue(Math.abs(staff.axis().y) > Math.abs(hand.axis().y), "banked flatter: its plane normal is nearer to up");
    }

    @Test
    void theBellyLeadsAlongTheHeading() {
        for (boolean staff : new boolean[] {false, true}) {
            VfxSpec.Mesh m = AirLook.bladeBody(Z, staff);
            assertTrue(m.side().dot(Z) > 0.99, "the belly leads");
            assertEquals(0.0, m.origin().add(m.side().scale(m.radius())).length(), 1e-6, "centred on the current");
        }
    }
}
