package com.avatarbending.ability.fire;

import com.avatarbending.ability.VfxSpec;
import com.avatarbending.primitive.MeshKind;
import com.avatarbending.primitive.VfxRamp;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The look of the flat sheets as data: horizontal, the sheet's size, anchored, ramp-following. */
class FireSheetVfxTest {

    private static final Vec3 EAST = new Vec3(1, 0, 0);
    private static final Vec3 UP = new Vec3(0, 1, 0);

    @Test
    void theWaveInFlightIsAnAnchoredLowSheetAsWideAndHighAsItsHitBox() {
        VfxSpec spec = FireSheetVfx.waveFlight(VfxRamp.FIRE, new Vec3(0.6, -0.3, 0.8)); // a tilted look is flattened
        assertTrue(spec.hasAnchorTrail(), "a trail ribbon follows the real path");
        VfxSpec.Mesh wall = spec.meshes().stream().filter(m -> m.kind() == MeshKind.WALL).findFirst().orElseThrow();
        assertEquals(FireSheetMath.WAVE_WIDTH / 2.0, wall.radius(), 1e-6, "the curtain is as wide as the hit box");
        assertEquals(FireSheetMath.WAVE_HEIGHT, wall.length(), 1e-6, "and as high");
        assertEquals(0.0, wall.axis().y, 1e-9, "an upright curtain facing along the horizontal travel");
        VfxSpec.Mesh edge = spec.meshes().stream().filter(m -> m.kind() == MeshKind.CRESCENT).findFirst().orElseThrow();
        assertEquals(UP, edge.axis(), "the leading edge lies in the horizontal plane");
        assertTrue(edge.radius() * 2 >= FireSheetMath.WAVE_WIDTH, "it spans the width");
        for (VfxSpec.Mesh m : spec.meshes()) {
            assertTrue(Math.abs(m.origin().y) < 1e-9, "everything is at the sheet's own height (anchor-relative)");
            assertEquals(VfxRamp.FIRE, m.ramp());
        }
    }

    @Test
    void theCrescentInFlightIsABroadHorizontalCrescentOfTheRightWidth() {
        VfxSpec spec = FireSheetVfx.crescentFlight(VfxRamp.FIRE, EAST);
        VfxSpec.Mesh main = spec.meshes().stream().filter(m -> m.kind() == MeshKind.CRESCENT)
                .max((a, b) -> Float.compare(a.radius(), b.radius())).orElseThrow();
        assertEquals(UP, main.axis(), "horizontal");
        assertEquals(EAST, main.side(), "bulging in the travel direction");
        assertTrue(main.radius() * 2 >= FireSheetMath.CRESCENT_WIDTH && main.radius() * 2 <= FireSheetMath.CRESCENT_WIDTH + 0.5,
                "about 3.5 blocks across, got " + main.radius() * 2);
        assertTrue(spec.hasAnchorTrail());
    }

    @Test
    void theWrapIsAHorizontalCrescentRoundTheWaistAboutThreeAndAHalfBlocksAcross() {
        Vec3 waist = new Vec3(10, 65, 20);
        VfxSpec spec = FireSheetVfx.wrap(waist, new Vec3(0, 0.4, 1), VfxRamp.FIRE);
        assertFalse(spec.hasAnchorTrail(), "a one-shot cast-time effect");
        VfxSpec.Mesh m = spec.meshes().get(0);
        assertEquals(MeshKind.CRESCENT, m.kind());
        assertEquals(UP, m.axis());
        assertEquals(waist, m.origin(), "centred on the caster's waist");
        assertEquals(FireSheetMath.CRESCENT_WIDTH, m.radius() * 2, 1e-6);
        assertTrue(m.arcDegrees() >= 200f, "it wraps most of the way round the body");
        for (Vec3 p : spec.ribbons().get(0).points()) {
            assertEquals(65.0, p.y, 1e-9, "the swirl is level");
            assertTrue(p.distanceTo(waist) <= m.radius() + 1e-6, "inside the crescent's reach");
        }
    }

    @Test
    void everySheetEffectFollowsTheRampSoBlueFireStaysBlue() {
        for (VfxSpec spec : new VfxSpec[] {
                FireSheetVfx.waveFlight(VfxRamp.BLUE_FIRE, EAST), FireSheetVfx.waveLaunch(Vec3.ZERO, VfxRamp.BLUE_FIRE, EAST),
                FireSheetVfx.waveTail(Vec3.ZERO, VfxRamp.BLUE_FIRE, EAST),
                FireSheetVfx.crescentFlight(VfxRamp.BLUE_FIRE, EAST), FireSheetVfx.crescentTail(Vec3.ZERO, VfxRamp.BLUE_FIRE, EAST),
                FireSheetVfx.sheetImpact(Vec3.ZERO, VfxRamp.BLUE_FIRE, EAST), FireSheetVfx.wrap(Vec3.ZERO, EAST, VfxRamp.BLUE_FIRE)}) {
            spec.meshes().forEach(m -> assertEquals(VfxRamp.BLUE_FIRE, m.ramp()));
            spec.ribbons().forEach(r -> assertEquals(VfxRamp.BLUE_FIRE, r.ramp()));
        }
    }

    @Test
    void theTailCurlsAndFadesWithinAboutHalfASecond() {
        VfxSpec tail = FireSheetVfx.waveTail(Vec3.ZERO, VfxRamp.FIRE, EAST);
        int longest = tail.meshes().stream().mapToInt(VfxSpec.Mesh::lifetimeTicks).max().orElseThrow();
        assertTrue(longest >= FireSheetMath.TAIL_TICKS - 2 && longest <= FireSheetMath.TAIL_TICKS + 2, "tail ticks " + longest);
        assertTrue(tail.meshes().stream().anyMatch(m -> m.kind() == MeshKind.CRESCENT && m.spin() != 0f), "it curls (turns)");
    }

    @Test
    void aStraightUpOrDownTravelStillBuildsSpecs() {
        assertDoesNotThrow(() -> FireSheetVfx.waveFlight(VfxRamp.FIRE, new Vec3(0, 1, 0)));
        assertDoesNotThrow(() -> FireSheetVfx.crescentFlight(VfxRamp.FIRE, new Vec3(0, -1, 0)));
        assertDoesNotThrow(() -> FireSheetVfx.wrap(Vec3.ZERO, new Vec3(0, 1, 0), VfxRamp.FIRE));
    }
}
