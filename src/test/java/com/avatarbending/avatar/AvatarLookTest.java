package com.avatarbending.avatar;

import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Pins the show-scale look of energybending light and the Avatar State orbiting rings. */
class AvatarLookTest {
    @Test
    void energyBlueIsTheShowCyan() {
        float[] c = VfxRamp.ENERGY_BLUE.ramp().sample(0.5f);
        assertEquals(0x62 / 255f, c[0], 0.02f);
        assertEquals(0xC7 / 255f, c[1], 0.02f);
        assertEquals(0xEE / 255f, c[2], 0.02f);
    }

    @Test
    void energyColumnsAreShowScale() {
        assertEquals(55, Energybending.CHANNEL_TICKS);
        assertEquals(1.7, Energybending.COLUMN_BASE, 1e-9);
        assertEquals(12.0, Energybending.COLUMN_LEN, 1e-9);
        float glow = Energybending.CORE_WIDTH * Energybending.GLOW_SCALE;
        assertTrue(glow > 0.85f && glow < 1.0f, "glow about 0.9 wide: " + glow);
    }

    @Test
    void energyFanSpreadsAboutTenDegrees() {
        Vec3[] d = Energybending.fanDirs(new Vec3(1, 0, 0), new Vec3(0, 0, 1));
        assertTrue(d.length >= 4);
        for (Vec3 v : d) assertEquals(1.0, v.length(), 1e-9);
        double angle = Math.toDegrees(Math.acos(d[0].dot(d[1])));
        assertEquals(10.0, angle, 0.5);
        assertTrue(d[1].x > 0 && d[2].x < 0);
    }

    @Test
    void avatarRingsMatchTheShow() {
        assertEquals(1.8f, AvatarStateVfx.FIRE_RING_RADIUS, 1e-6);
        assertEquals(0.3f, AvatarStateVfx.FIRE_RING_THICKNESS, 1e-6);
        assertTrue(AvatarStateVfx.ROCKS >= 3 && AvatarStateVfx.ROCKS <= 4);
        assertTrue(AvatarStateVfx.ORBIT_RADIUS < AvatarStateVfx.SHELL_RADIUS);
        assertEquals(30.0, Math.toDegrees(AvatarStateVfx.ORBIT_TILT), 1e-6);
    }

    @Test
    void duringABigMoveTheRibbonsAreThinnerAndFurtherOutSoTheBodyReads() {
        assertTrue(AvatarStateVfx.MOVE_RIBBON_WIDTH < AvatarStateVfx.AIR_RIBBON_WIDTH);
        assertTrue(AvatarStateVfx.MOVE_RIBBON_RADIUS > AvatarStateVfx.SHELL_RADIUS + 0.5);
    }

    @Test
    void orbitStaysInsideTheSphereAndRisesOnlyAFewTenths() {
        for (double a = 0; a < Math.PI * 2; a += 0.3) {
            Vec3 p = AvatarStateVfx.orbitPoint(a, AvatarStateVfx.ORBIT_RADIUS, AvatarStateVfx.ORBIT_TILT, 0);
            assertTrue(Math.hypot(p.x, p.z) <= AvatarStateVfx.ORBIT_RADIUS + 1e-9);
            assertTrue(Math.abs(p.y - 1.1) <= AvatarStateVfx.ORBIT_RADIUS * 0.5 + 1e-9);
        }
    }
}
