package com.avatarbending.client.earth;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FistGeometryTest {

    @Test
    void knuckleBlockIsMuchWiderThanTheForearmAndTheSleeveTapersToTheWrist() {
        List<ArmBox> sleeve = FistGeometry.sleeve(true);
        List<ArmBox> fist = FistGeometry.fist(true);
        assertTrue(FistGeometry.maxWidth(fist) >= 1.5f * FistGeometry.maxWidth(sleeve) - 0.5f,
                "the fist must read clearly bigger than the sleeve");
        for (int i = 1; i < sleeve.size(); i++) {
            assertTrue(sleeve.get(i).sx() < sleeve.get(i - 1).sx(), "sleeve narrows toward the wrist");
            assertTrue(sleeve.get(i).sz() < sleeve.get(i - 1).sz());
        }
    }

    @Test
    void fistOutlineIsRoundedNotASlab() {
        List<ArmBox> fist = FistGeometry.fist(true).subList(0, 5);
        assertTrue(fist.get(0).sx() < fist.get(2).sx() && fist.get(4).sx() < fist.get(2).sx(), "bevelled top and bottom");
        assertTrue(fist.get(1).sx() < fist.get(2).sx() && fist.get(3).sx() < fist.get(2).sx(), "stepped sides");
    }

    @Test
    void centreOfMassOfTheFistIsForwardOfTheWrist() {
        // -z is the front of the arm; the sleeve and wrist sit on the arm axis (z 0).
        assertTrue(FistGeometry.centreOfMassZ(FistGeometry.fist(true)) < -2f);
        assertTrue(FistGeometry.centreOfMassZ(FistGeometry.fist(true)) < FistGeometry.centreOfMassZ(FistGeometry.sleeve(true)));
    }

    @Test
    void thumbNubSitsOnTheInnerSideAndMirrorsForTheLeftArm() {
        List<ArmBox> r = FistGeometry.fist(true);
        List<ArmBox> l = FistGeometry.fist(false);
        ArmBox thumbR = r.get(r.size() - 1);
        ArmBox thumbL = l.get(l.size() - 1);
        assertTrue(thumbR.x() > 1f, "right thumb toward the body (+x)");
        assertTrue(thumbL.x() + thumbL.sx() < -1f, "left thumb toward the body (-x)");
        assertEquals(thumbR.sx(), thumbL.sx());
        assertTrue(thumbR.z() < FistGeometry.centreOfMassZ(r), "thumb points forward");
    }

    @Test
    void growthEasesFromZeroToOne() {
        assertEquals(0f, FistGeometry.grow(0f, 5f));
        assertEquals(1f, FistGeometry.grow(9f, 5f));
        assertTrue(FistGeometry.grow(2f, 5f) > 0.4f);
    }

    @Test
    void scalingShrinksABoxAboutThePivot() {
        ArmBox b = new ArmBox(-4, 8, -3, 6, 4, 6).scaledAbout(0.5f, -1f, 9f, 0f);
        assertEquals(3f, b.sx(), 1e-5);
        assertEquals(-2.5f, b.x(), 1e-5);
    }

    @Test
    void capsStudsAndThumbAreAccentStone() {
        assertTrue(FistGeometry.accent(0) && FistGeometry.accent(4) && FistGeometry.accent(5) && FistGeometry.accent(9));
        assertFalse(FistGeometry.accent(2));
    }
}
