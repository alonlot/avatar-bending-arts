package com.avatarbending.ability.air;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AirLookTest {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Vec3 Z = new Vec3(0, 0, 1);

    private static VfxSpec.Mesh only(VfxSpec.Builder b) {
        VfxSpec spec = b.build();
        assertEquals(1, spec.meshes().size());
        return spec.meshes().get(0);
    }

    @Test
    void aVortexShellIsASpinningAirShellClamped() {
        VfxSpec.Mesh dome = only(AirLook.vortexShell(VfxSpec.builder(), Vec3.ZERO, UP, 2f, 90f, 0.5f, 8, 1f));
        assertEquals(MeshKind.SHELL, dome.kind());
        assertEquals(VfxRamp.AIR, dome.ramp());
        assertEquals(90f, dome.arcDegrees());
        assertTrue(dome.spin() > 0, "it turns");
        VfxSpec.Mesh wild = only(AirLook.vortexShell(VfxSpec.builder(), Vec3.ZERO, Vec3.ZERO, 500f, 999f, 99f, 0, Float.NaN));
        assertTrue(wild.radius() <= 16f && wild.arcDegrees() <= 180f && wild.spin() <= 8f && wild.lifetimeTicks() >= 1);
        assertEquals(1.0, wild.axis().y, 1e-9, "a zero axis falls back to up");
    }

    @Test
    void suctionFlowsInTowardThePalm() {
        Vec3 palm = new Vec3(0, 1.3, 0);
        VfxSpec spec = AirLook.suction(VfxSpec.builder(), palm, Z, 8f, 1.2f, 12, 1f).build();
        VfxSpec.Mesh cone = spec.meshes().get(0);
        assertEquals(MeshKind.CONE, cone.kind());
        assertTrue(cone.spin() < 0, "a negative spin makes the wind painter flow toward the apex");
        assertEquals(palm, cone.origin(), "the apex is the palm");
        assertEquals(2, spec.ribbons().size(), "two wound ribbons");
        for (VfxSpec.Ribbon r : spec.ribbons()) {
            List<Vec3> pts = r.points();
            assertTrue(pts.get(pts.size() - 1).distanceTo(palm) < 0.2, "wind flows first to last: it ends at the palm");
            assertTrue(pts.get(0).distanceTo(palm) > 6, "it starts out at the mouth");
        }
    }

    @Test
    void aGustConeFlowsOutward() {
        VfxSpec.Mesh cone = only(AirLook.gustCone(VfxSpec.builder(), Vec3.ZERO, Z, 6f, 2f, 1f, 10, 1f));
        assertTrue(cone.spin() > 0);
        assertEquals(6f, cone.length());
        assertTrue(cone.arcDegrees() < 90f, "a gust starts narrow at the apex");
    }

    @Test
    void aHelixWindsRoundItsAxisFromStartToEnd() {
        Vec3 from = new Vec3(0, 0, 5), to = Vec3.ZERO;
        List<Vec3> h = AirLook.helix(from, to, 1f, 0.2f, 1.5f, 0f, 20);
        assertEquals(20, h.size());
        assertEquals(1.0, h.get(0).distanceTo(from), 1e-6, "starts on its radius round the start");
        assertEquals(0.2, h.get(19).distanceTo(to), 1e-6, "ends tight round the end");
        double minX = 0, maxX = 0;
        for (Vec3 p : h) { minX = Math.min(minX, p.x); maxX = Math.max(maxX, p.x); }
        assertTrue(minX < -0.3 && maxX > 0.3, "it winds round, not straight");
    }

    @Test
    void aCrescentBladesBellyIsWhereItIsAsked() {
        Vec3 belly = new Vec3(1, 1, 3);
        VfxSpec.Mesh m = AirLook.crescentMesh(belly, Z, UP, 1.5f, 0.3f, 140f, 8, 1f);
        assertEquals(MeshKind.CRESCENT, m.kind());
        Vec3 edgeMid = m.origin().add(m.side().scale(m.radius()));
        assertTrue(edgeMid.distanceTo(belly) < 1e-6, "outer edge middle at the belly");
        assertTrue(m.side().dot(Z) > 0.99, "the belly leads along the heading");
    }

    @Test
    void everyTravellingCurrentHasAWindBody() {
        List<VfxSpec.Mesh> bodies = new ArrayList<>();
        for (AirProjectileConstruct.Shape s : AirProjectileConstruct.Shape.values()) {
            VfxSpec.Mesh m = AirLook.currentBody(s, 0.5f, 0.8f, Z, 3f);
            assertEquals(s == AirProjectileConstruct.Shape.PACKET || s == AirProjectileConstruct.Shape.SWEEP ? VfxRamp.AIR_CYAN : VfxRamp.AIR,
                    m.ramp(), s + " is wind (the blast packet is the cyan tube)");
            assertEquals(Vec3.ZERO, m.origin().add(m.kind() == MeshKind.CRESCENT ? m.side().scale(m.radius()) : Vec3.ZERO),
                    s + ": centred on the current");
            bodies.add(m);
        }
        assertEquals(MeshKind.CONE, AirLook.currentBody(AirProjectileConstruct.Shape.PACKET, 0.5f, 0f, Z, 3f).kind(), "the packet is a tapered tube");
        assertEquals(MeshKind.ORB, AirLook.currentBody(AirProjectileConstruct.Shape.BALL, 0.5f, 0.6f, Z, 3f).kind());
        assertEquals(MeshKind.CRESCENT, AirLook.currentBody(AirProjectileConstruct.Shape.CRESCENT, 0.5f, 1.5f, Z, 3f).kind());
        VfxSpec.Mesh blade = AirLook.currentBody(AirProjectileConstruct.Shape.BLADE, 0.5f, 1.5f, Z, 3f);
        VfxSpec.Mesh swipe = AirLook.currentBody(AirProjectileConstruct.Shape.CRESCENT, 0.5f, 1.5f, Z, 3f);
        assertTrue(blade.length() > swipe.length() && blade.radius() > swipe.radius(), "the staff's blade is a bolder, longer crescent than the swipe's, readable at recorder distance");
        VfxSpec.Mesh bullet = AirLook.currentBody(AirProjectileConstruct.Shape.BULLET, 0.5f, 0f, Z, 3f);
        VfxSpec.Mesh ball = AirLook.currentBody(AirProjectileConstruct.Shape.BALL, 0.5f, 0.6f, Z, 3f);
        assertTrue(bullet.radius() < ball.radius() / 2, "a pressure-point bullet is tiny next to a ball of air");
        assertTrue(AirLook.currentBody(AirProjectileConstruct.Shape.PACKET, 1f, 0f, Z, 0.2f).length() <= 0.2f,
                "the tail never reaches back past where the current came from");
    }

    @Test
    void airMeshesStayUnderFullAlphaAndNeverFire() {
        VfxSpec.Builder b = VfxSpec.builder();
        AirLook.vortexShell(b, Vec3.ZERO, UP, 2f, 180f, 1f, 8, 1f);
        AirLook.ball(b, Vec3.ZERO, 0.5f, Z, 1f, 8, 1f);
        AirLook.gustCone(b, Vec3.ZERO, Z, 5f, 2f, 1f, 8, 1f);
        AirLook.column(b, Vec3.ZERO, UP, 6f, 0.8f, 2f, 1f, 8, 1f);
        AirLook.crescentBlade(b, Vec3.ZERO, Z, UP, 1f, 0.3f, 140f, 8, 1f);
        AirLook.compressedRing(b, Vec3.ZERO, Z, 0.5f, 0.1f, 8);
        AirLook.shockRing(b, Vec3.ZERO, UP, 3f, 10, 1f);
        AirLook.puff(b, Vec3.ZERO, 0.5f, 8);
        VfxSpec spec = b.build();
        assertEquals(8, spec.meshes().size());
        for (VfxSpec.Mesh m : spec.meshes()) {
            assertEquals(VfxRamp.AIR, m.ramp(), m.kind() + " is wind");
            assertTrue(m.intensity() <= 1f, "air is not light: intensity " + m.intensity());
        }
        assertTrue(spec.heatSources().isEmpty() && spec.shakes().isEmpty() && spec.decals().isEmpty());
        VfxSpec.Mesh col = spec.meshes().get(3);
        assertEquals(0.4f, col.arcDegrees() / 360f, 1e-4, "a column's base radius rides in arcDegrees");
    }
}
