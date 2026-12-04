package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The scooter's looks match the show: a solid teal ball, two bands, a shadow, a dust trail, broad mount arcs, a dismount burst. */
class AirScooterLookTest {

    @Test
    void theBallIsASolidTealSphereAboutOneBlockAcrossWithTwoBandsAShadowAndADustTrail() {
        assertEquals(0.5f, AirMobilityVfx.BALL_RADIUS, 1e-6);
        VfxSpec ball = AirMobilityVfx.scooterBall(false, false);
        VfxSpec.Mesh body = ball.meshes().stream().filter(m -> m.kind() == MeshKind.SHELL).findFirst().orElseThrow();
        assertEquals(VfxRamp.AIR_TEAL, body.ramp());
        assertEquals(0.5f, body.radius(), 1e-6);
        assertTrue(body.length() >= 1f, "a filled body, not a line cage");
        assertEquals(0.5, body.origin().y, 1e-6, "centre half a block up: the top is a block above the feet");
        assertEquals(2, ball.meshes().stream().filter(m -> m.kind() == MeshKind.RING && m.ramp() == VfxRamp.AIR).count(),
                "two lighter swirl bands");
        assertTrue(ball.meshes().stream().anyMatch(m -> m.kind() == MeshKind.POOL && m.ramp() == VfxRamp.AIR_GREY), "a ground shadow");
        assertTrue(ball.ribbons().stream().anyMatch(r -> r.isAnchorTrail() && r.ramp() == VfxRamp.AIR_DUST), "a rolling dust trail");
    }

    @Test
    void thePassengerBallKeepsItsGrownSize() {
        VfxSpec.Mesh body = AirMobilityVfx.scooterBall(false, true).meshes().stream()
                .filter(m -> m.kind() == MeshKind.SHELL).findFirst().orElseThrow();
        assertEquals(AirMobilityVfx.BALL_RADIUS_PASSENGER, body.radius(), 1e-6);
    }

    @Test
    void theMountDrawsBroadArcsAndTheDismountASprayOfStreaks() {
        VfxSpec mount = AirMobilityVfx.scooterMount(Vec3.ZERO, new Vec3(0, 0, 1), 0.5f);
        long arcs = mount.ribbons().stream().filter(r -> r.ramp() == VfxRamp.AIR_STREAK).count();
        assertTrue(arcs >= 3 && arcs <= 4, "3-4 arcs");
        for (VfxSpec.Ribbon r : mount.ribbons()) {
            assertTrue(r.lifetimeTicks() >= 4 && r.lifetimeTicks() <= 6, "traced over 4-6 ticks");
            assertTrue(r.width() >= 0.4f, "broad");
        }
        VfxSpec off = AirMobilityVfx.scooterDismount(new Vec3(0, 0.5, 0), new Vec3(0, 0, 1));
        assertTrue(off.ribbons().size() >= 10 && off.ribbons().size() <= 12);
        for (VfxSpec.Ribbon r : off.ribbons()) assertTrue(r.lifetimeTicks() >= 6 && r.lifetimeTicks() <= 8);
    }
}
