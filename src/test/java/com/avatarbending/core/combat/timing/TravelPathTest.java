package com.avatarbending.core.combat.timing;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TravelPathTest {
    private static final double[][] LINE_12 = {{0, 0, 0}, {12, 0, 0}};

    @Test
    void aTwelveBlockPathAtTwoBlocksPerTickTakesSixTicks() {
        List<TravelPath.Segment> segs = TravelPath.allSegments(LINE_12, 2.0);
        assertEquals(6, segs.size());
        for (TravelPath.Segment s : segs) assertEquals(2.0, s.length(), 1e-9);
        assertEquals(12.0, segs.get(5).end()[0], 1e-9);
    }

    @Test
    void segmentsAreContiguousAndNeverApplyTheWholePathInOneTick() {
        TravelPath p = new TravelPath(LINE_12, 3.0);
        double prevTo = 0;
        int ticks = 0;
        for (TravelPath.Segment s = p.advance(); s != null; s = p.advance()) {
            assertEquals(prevTo, s.from(), 1e-9);
            assertTrue(s.length() <= 3.0 + 1e-9);
            prevTo = s.to();
            ticks++;
        }
        assertEquals(4, ticks);
        assertEquals(12.0, prevTo, 1e-9);
        assertTrue(p.finished());
        assertNull(p.advance());
    }

    @Test
    void speedIsClampedToTheSpecRange() {
        assertEquals(1.5, new TravelPath(LINE_12, 0.1).speed(), 0);
        assertEquals(3.0, new TravelPath(LINE_12, 10).speed(), 0);
        assertEquals(2.2, new TravelPath(LINE_12, 2.2).speed(), 0);
    }

    @Test
    void theLastSegmentIsShortAndTicksToEndRoundsUp() {
        TravelPath p = new TravelPath(new double[][] {{0, 0, 0}, {0, 0, 10}}, 3.0);
        assertEquals(4, p.ticksToEnd());
        TravelPath.Segment last = null;
        for (TravelPath.Segment s = p.advance(); s != null; s = p.advance()) last = s;
        assertNotNull(last);
        assertEquals(1.0, last.length(), 1e-9);
        assertEquals(10.0, last.end()[2], 1e-9);
    }

    @Test
    void followsABendInThePath() {
        double[][] bent = {{0, 0, 0}, {3, 0, 0}, {3, 0, 3}};
        TravelPath p = new TravelPath(bent, 2.0);
        p.advance(); // 0..2 on the first leg
        TravelPath.Segment s = p.advance(); // 2..4 crosses the corner
        assertEquals(2.0, s.start()[0], 1e-9);
        assertEquals(3.0, s.end()[0], 1e-9);
        assertEquals(1.0, s.end()[2], 1e-9);
        assertEquals(6.0, p.totalLength(), 1e-9);
    }

    @Test
    void rejectsDegeneratePaths() {
        assertThrows(IllegalArgumentException.class, () -> new TravelPath(new double[][] {{0, 0, 0}}, 2));
        assertThrows(IllegalArgumentException.class,
                () -> new TravelPath(new double[][] {{1, 1, 1}, {1, 1, 1}}, 2));
    }
}
