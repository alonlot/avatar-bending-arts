package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class IceDodgingScoringTest {
    private static final long PAR = 100;

    @Test
    void parIsDistanceAtBoatSpeedWithAFloor() {
        assertEquals(100, IceDodgingScoring.parTicks(35.0));
        assertEquals(IceDodgingScoring.MIN_PAR_TICKS, IceDodgingScoring.parTicks(1.0));
    }

    @Test
    void theFastestCleanLineEarnsTheMarkOfTheWise() {
        assertEquals(IceDodgingScoring.Mark.WISE, IceDodgingScoring.choose(90, PAR, 0f, 0));
    }

    @Test
    void aSlowCleanRunEarnsTheMarkOfTheTrusted() {
        assertEquals(IceDodgingScoring.Mark.TRUSTED, IceDodgingScoring.choose(190, PAR, 0f, 0));
    }

    @Test
    void takingTheHitsEarnsTheMarkOfTheBrave() {
        assertEquals(IceDodgingScoring.Mark.BRAVE, IceDodgingScoring.choose(150, PAR, 8f, 2));
    }

    @Test
    void aFastButBumpyRunIsStillWise() {
        assertEquals(IceDodgingScoring.Mark.WISE, IceDodgingScoring.choose(95, PAR, 1f, 3));
    }

    @Test
    void tiesGoBraveThenWiseThenTrusted() {
        // brave 1, wise 1 (at par), trusted 1: all tie, the rarer achievement wins
        assertEquals(IceDodgingScoring.Mark.BRAVE, IceDodgingScoring.choose(PAR, PAR, 6f, 0));
        // wise 1 and trusted 1 tie with no damage: Wise
        assertEquals(IceDodgingScoring.Mark.WISE, IceDodgingScoring.choose(PAR, PAR, 0f, 0));
    }

    @Test
    void aTerribleRunWithNothingToItsNameIsNotWise() {
        // very slow, many collisions, no damage: every score is 0
        assertEquals(0f, IceDodgingScoring.wiseScore(500, PAR));
        assertEquals(0f, IceDodgingScoring.trustedScore(9));
        assertEquals(IceDodgingScoring.Mark.TRUSTED, IceDodgingScoring.choose(500, PAR, 0f, 9));
    }

    @Test
    void scoresAreClampedToTheUnitRange() {
        assertEquals(1f, IceDodgingScoring.wiseScore(10, PAR));
        assertEquals(0f, IceDodgingScoring.wiseScore(500, PAR));
        assertEquals(1f, IceDodgingScoring.braveScore(40f));
        assertEquals(0f, IceDodgingScoring.trustedScore(12));
    }

    @Test
    void markIdsRoundTripAndUnknownIdsAreRejected() {
        for (IceDodgingScoring.Mark m : IceDodgingScoring.Mark.values()) {
            assertEquals(m, IceDodgingScoring.Mark.byId(m.id()));
        }
        assertNull(IceDodgingScoring.Mark.byId("cowardly"));
        assertEquals("wise", IceDodgingScoring.sanitizeMarkId("wise"));
        assertEquals("", IceDodgingScoring.sanitizeMarkId("<script>"));
        assertEquals("", IceDodgingScoring.sanitizeMarkId(null));
    }
}
